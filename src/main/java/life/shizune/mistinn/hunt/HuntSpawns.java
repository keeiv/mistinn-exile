package life.shizune.mistinn.hunt;

import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.registry.HuntEntities;
import life.shizune.mistinn.wild.SpireShaper;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.core.registries.Registries;
import life.shizune.mistinn.Mistinn;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import org.jspecify.annotations.Nullable;

/**
 * Where the great beasts are met. Every so often, for each hunter out in the world, one may come: each kind has its
 * rule ({@link Rule}), saying where a hunter must be standing for it, and whether it walks in over the open ground some
 * way off ({@link Arrival#ROAM}) or digs up through the rock toward the hunter ({@link Arrival#DIG}). Of the kinds whose
 * rule fits, one is chosen. Only hunters who could stand a blow are sought out, and never with another of the same kind
 * already near.
 */
public final class HuntSpawns {
	/** How often each hunter is weighed, and the chance each time. */
	public static final int EVERY = 600;
	public static final int CHANCE = 24;
	/** Nothing of the same kind within this far, and no more than this many in the world. */
	public static final double APART = 128.0;
	public static final int MOST = 6;
	/** How far off a roaming beast is put, and how far a digging one digs from. */
	public static final int NEAREST = 40;
	public static final int FARTHEST = 60;
	public static final int DIG_FROM = 14;
	/** How far to every side there is to be water about one that is met out on it. */
	private static final int LAKE = 6;
	/** How far about whoever comes there it is to be dry. */
	private static final int SHORE = 26;
	/** Below this height a hunter is deep enough for the diggers. */
	public static final int DEEP = 16;
	/** Armour a hunter needs on before the beasts come for them. */
	public static final int SEASONED = 12;

	public static final ResourceKey<Biome> SALT_EMBERS = ResourceKey.create(Registries.BIOME, Mistinn.id("salt_embers"));

	/** Ticks a beast that came to a hunter is still about when nobody has been near it: after that it has wandered off. */
	public static final long STAYS = 72000L;
	/** On a beast that came to a hunter: when it was last about in ground that was loaded. */
	public static final AttachmentType<Long> ABOUT = AttachmentRegistry.create(Mistinn.id("beast_about"), builder -> builder.persistent(Codec.LONG));

	/** How a beast comes to a hunter. */
	public enum Arrival {
		/** Out on the open ground, some way off. */
		ROAM,
		/** Up through the rock, at the hunter. */
		DIG
	}

	/** Whether a hunter standing here is where a kind is met. */
	@FunctionalInterface
	public interface Where {
		boolean test(ServerLevel level, ServerPlayer hunter);
	}

	/** One kind's rule: where it is met, and how it comes. */
	public record Rule(EntityType<? extends GreatBeast> type, Where where, Arrival arrival) {
	}

	private static final List<Rule> RULES = new ArrayList<>(List.of(
		new Rule(HuntEntities.GRINDMAW, (level, hunter) -> hunter.getBlockY() < DEEP, Arrival.DIG),
		new Rule(HuntEntities.CINDERBACK, (level, hunter) -> hunter.getBlockY() >= DEEP && badlands(level.getBiome(hunter.blockPosition()))
			&& level.canSeeSky(hunter.blockPosition().above()), Arrival.ROAM)));

	private HuntSpawns() {
	}

	/** Adds a kind's rule. */
	public static void rule(final Rule rule) {
		RULES.add(rule);
	}

	/** Every kind's rule, in the order they were added. */
	public static List<Rule> rules() {
		return List.copyOf(RULES);
	}

	private static boolean badlands(final Holder<Biome> biome) {
		return biome.is(BiomeTags.IS_BADLANDS) || biome.is(SpireShaper.SPIRES) || biome.is(SALT_EMBERS);
	}

	public static void register() {
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			// without this every one ever left behind would still be standing where it was left
			Long about = entity instanceof GreatBeast ? entity.getAttached(ABOUT) : null;
			if (about != null && level.getGameTime() - about > STAYS) {
				entity.discard();
			}
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % EVERY != 0) {
				return;
			}
			ServerLevel level = server.overworld();
			for (Rule rule : RULES) {
				for (GreatBeast beast : level.getEntities(rule.type(), b -> b.hasAttached(ABOUT))) {
					beast.setAttached(ABOUT, level.getGameTime());
				}
			}
			if (level.getDifficulty() == Difficulty.PEACEFUL || !level.isSpawningMonsters()) {
				return;
			}
			for (ServerPlayer player : level.players()) {
				if (!player.isSpectator() && !player.isCreative() && player.getArmorValue() >= SEASONED
					&& level.getRandom().nextInt(CHANCE) == 0) {
					weigh(level, player);
				}
			}
		});
	}

	private static void weigh(final ServerLevel level, final ServerPlayer player) {
		List<Rule> fit = new ArrayList<>();
		for (Rule rule : RULES) {
			if (rule.where().test(level, player) && room(level, player, rule.type())) {
				fit.add(rule);
			}
		}
		if (!fit.isEmpty()) {
			bring(level, player, fit.get(level.getRandom().nextInt(fit.size())));
		}
	}

	/** Brings one of this rule's kind to the hunter, the way it comes; null if there was nowhere for it. */
	public static @Nullable GreatBeast bring(final ServerLevel level, final ServerPlayer player, final Rule rule) {
		return rule.arrival() == Arrival.DIG ? digUp(level, player, rule.type()) : roam(level, player, rule.type());
	}

	/** Whether another of this kind may come near this hunter. */
	private static boolean room(final ServerLevel level, final ServerPlayer player, final EntityType<? extends GreatBeast> type) {
		int all = 0;
		for (GreatBeast beast : level.getEntities(type, b -> true)) {
			if (beast.distanceToSqr(player) < APART * APART || ++all >= MOST) {
				return false;
			}
		}
		return true;
	}

	/** A beast of this kind is out on the open ground some way off. */
	public static @Nullable GreatBeast roam(final ServerLevel level, final ServerPlayer player, final EntityType<? extends GreatBeast> type) {
		return called(level, player, type, -1);
	}

	/** As {@link #roam}, but at this level of frenzy, or none for 0; under 0, whatever the wild would have made of it. */
	public static @Nullable GreatBeast called(final ServerLevel level, final ServerPlayer player, final EntityType<? extends GreatBeast> type, final int frenzy) {
		RandomSource random = level.getRandom();
		// one that water bears is out on the water, if there is any about
		int wet = treadsWater(type) ? 96 : 0;
		for (int tries = 0; tries < 8 + wet; tries++) {
			float angle = random.nextFloat() * Mth.TWO_PI;
			int far = Mth.nextInt(random, NEAREST, FARTHEST);
			BlockPos column = BlockPos.containing(player.getX() + Mth.cos(angle) * far, 0, player.getZ() + Mth.sin(angle) * far);
			if (!level.isLoaded(column)) {
				continue;
			}
			BlockPos ground = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
			if (tries < wet ? !openWater(level, ground) : !level.getFluidState(ground.below()).isEmpty()) {
				continue;
			}
			if (!level.noCollision(type.getSpawnAABB(ground.getX() + 0.5, ground.getY(), ground.getZ() + 0.5))) {
				continue;
			}
			GreatBeast beast = type.create(level, EntitySpawnReason.EVENT);
			if (beast == null) {
				return null;
			}
			beast.snapTo(ground.getX() + 0.5, ground.getY(), ground.getZ() + 0.5, random.nextFloat() * 360.0F, 0.0F);
			beast.finalizeSpawn(level, level.getCurrentDifficultyAt(ground), EntitySpawnReason.EVENT, null);
			beast.setAttached(ABOUT, level.getGameTime());
			if (frenzy <= 0 && !(beast instanceof Firstborn)) {
				beast.setMark(BeastMark.roll(random, level.getCurrentDifficultyAt(ground)));
			}
			if (frenzy < 0) {
				Frenzy.wild(beast, player);
			}
			Frenzy.drive(beast, frenzy);
			level.addFreshEntity(beast);
			BeastTracks.cameBy(level, player, beast);
			player.sendSystemMessage(Component.translatable("message.mistinn.hunt." + beast.kind() + "_near").withStyle(ChatFormatting.GOLD));
			Frenzy.warn(beast, player);
			return beast;
		}
		return null;
	}

	/** Whether water bears one of this kind, so that it is met out on that. */
	static boolean treadsWater(final EntityType<?> type) {
		return type == HuntEntities.ROUGEVEIL;
	}

	/** Whether there is land here and water about as far off as a beast is met, going by what country it is: nothing has to be there yet. */
	static boolean byWater(final ServerLevel level, final BlockPos at) {
		if (water(level, at.getX(), at.getZ())) {
			return false;
		}
		boolean wet = false;
		for (int i = 0; i < 8; i++) {
			double round = i * Math.PI / 4.0;
			if (water(level, at.getX() + (int) (Math.sin(round) * SHORE), at.getZ() + (int) (Math.cos(round) * SHORE))) {
				// no room there to set anybody down
				return false;
			}
			wet |= water(level, at.getX() + (int) (Math.sin(round) * (NEAREST + 6)), at.getZ() + (int) (Math.cos(round) * (NEAREST + 6)));
		}
		return wet;
	}

	private static boolean water(final ServerLevel level, final int x, final int z) {
		Holder<Biome> country = level.getUncachedNoiseBiome(x >> 2, level.getSeaLevel() >> 2, z >> 2);
		return country.is(BiomeTags.IS_OCEAN) || country.is(BiomeTags.IS_RIVER);
	}

	/** Whether this is over still water with more of it all round. */
	private static boolean openWater(final ServerLevel level, final BlockPos at) {
		for (int i = 0; i < 9; i++) {
			BlockPos under = at.offset((i % 3 - 1) * LAKE, -1, (i / 3 - 1) * LAKE);
			if (!level.isLoaded(under) || !level.getFluidState(under).is(FluidTags.WATER) || !level.getFluidState(under).isSource() || !level.getBlockState(under.above()).isAir()) {
				return false;
			}
		}
		return true;
	}

	/** A beast of this kind has heard the hunter's digging, and comes up through the rock at them. */
	public static @Nullable GreatBeast digUp(final ServerLevel level, final ServerPlayer player, final EntityType<? extends GreatBeast> type) {
		RandomSource random = level.getRandom();
		float angle = random.nextFloat() * Mth.TWO_PI;
		BlockPos from = BlockPos.containing(player.getX() + Mth.cos(angle) * DIG_FROM, player.getY() - 4.0, player.getZ() + Mth.sin(angle) * DIG_FROM);
		if (!level.isLoaded(from) || from.getY() <= level.getMinY() + 2) {
			return null;
		}
		GreatBeast beast = type.create(level, EntitySpawnReason.EVENT);
		if (beast == null) {
			return null;
		}
		beast.snapTo(from.getX() + 0.5, from.getY(), from.getZ() + 0.5, random.nextFloat() * 360.0F, 0.0F);
		beast.finalizeSpawn(level, level.getCurrentDifficultyAt(from), EntitySpawnReason.EVENT, null);
		beast.setAttached(ABOUT, level.getGameTime());
		beast.setMark(BeastMark.roll(random, level.getCurrentDifficultyAt(from)));
		Frenzy.wild(beast, player);
		level.addFreshEntity(beast);
		beast.dig(player);
		if (beast.isRemoved()) {
			// it found no room to come up in
			return null;
		}
		player.sendSystemMessage(Component.translatable("message.mistinn.hunt." + beast.kind() + "_near").withStyle(ChatFormatting.GOLD));
		Frenzy.warn(beast, player);
		return beast;
	}
}
