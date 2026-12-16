package life.shizune.mistinn.hunt;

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
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.core.registries.Registries;
import life.shizune.mistinn.Mistinn;
import org.jspecify.annotations.Nullable;

/**
 * Where the great beasts are met. Every so often, for each hunter out in the world, one may come: a cinderback out on
 * the badlands and the salt embers, some way off, or a grindmaw deep under the ground, digging up toward the hunter.
 * Only hunters who could stand a blow are sought out, and never with another of the same kind already near.
 */
public final class HuntSpawns {
	/** How often each hunter is weighed, and the chance each time. */
	public static final int EVERY = 600;
	public static final int CHANCE = 24;
	/** Nothing of the same kind within this far, and no more than this many in the world. */
	public static final double APART = 128.0;
	public static final int MOST = 6;
	/** How far off a cinderback is put, and how far a grindmaw digs from. */
	public static final int NEAREST = 40;
	public static final int FARTHEST = 60;
	public static final int DIG_FROM = 14;
	/** Below this height a hunter is deep enough for a grindmaw. */
	public static final int DEEP = 16;
	/** Armour a hunter needs on before the beasts come for them. */
	public static final int SEASONED = 12;

	public static final ResourceKey<Biome> SALT_EMBERS = ResourceKey.create(Registries.BIOME, Mistinn.id("salt_embers"));

	private HuntSpawns() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % EVERY != 0) {
				return;
			}
			ServerLevel level = server.overworld();
			if (level.getDifficulty() == Difficulty.PEACEFUL) {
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
		if (player.getBlockY() < DEEP) {
			if (room(level, player, HuntEntities.GRINDMAW)) {
				digUp(level, player);
			}
			return;
		}
		Holder<Biome> biome = level.getBiome(player.blockPosition());
		boolean badlands = biome.is(BiomeTags.IS_BADLANDS) || biome.is(SpireShaper.SPIRES) || biome.is(SALT_EMBERS);
		if (badlands && level.canSeeSky(player.blockPosition().above()) && room(level, player, HuntEntities.CINDERBACK)) {
			roam(level, player);
		}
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

	/** A cinderback is out on the open ground some way off. */
	public static @Nullable Cinderback roam(final ServerLevel level, final ServerPlayer player) {
		RandomSource random = level.getRandom();
		for (int tries = 0; tries < 8; tries++) {
			float angle = random.nextFloat() * Mth.TWO_PI;
			int far = Mth.nextInt(random, NEAREST, FARTHEST);
			BlockPos column = BlockPos.containing(player.getX() + Mth.cos(angle) * far, 0, player.getZ() + Mth.sin(angle) * far);
			if (!level.isLoaded(column)) {
				continue;
			}
			BlockPos ground = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
			if (!level.getFluidState(ground.below()).isEmpty() || !level.noCollision(HuntEntities.CINDERBACK.getSpawnAABB(ground.getX() + 0.5, ground.getY(), ground.getZ() + 0.5))) {
				continue;
			}
			Cinderback beast = HuntEntities.CINDERBACK.create(level, EntitySpawnReason.EVENT);
			if (beast == null) {
				return null;
			}
			beast.snapTo(ground.getX() + 0.5, ground.getY(), ground.getZ() + 0.5, random.nextFloat() * 360.0F, 0.0F);
			beast.finalizeSpawn(level, level.getCurrentDifficultyAt(ground), EntitySpawnReason.EVENT, null);
			level.addFreshEntity(beast);
			player.sendSystemMessage(Component.translatable("message.mistinn.hunt.cinderback_near").withStyle(ChatFormatting.GOLD));
			return beast;
		}
		return null;
	}

	/** A grindmaw has heard the hunter's digging, and comes up through the rock at them. */
	public static @Nullable Grindmaw digUp(final ServerLevel level, final ServerPlayer player) {
		RandomSource random = level.getRandom();
		float angle = random.nextFloat() * Mth.TWO_PI;
		BlockPos from = BlockPos.containing(player.getX() + Mth.cos(angle) * DIG_FROM, player.getY() - 4.0, player.getZ() + Mth.sin(angle) * DIG_FROM);
		if (!level.isLoaded(from) || from.getY() <= level.getMinY() + 2) {
			return null;
		}
		Grindmaw beast = HuntEntities.GRINDMAW.create(level, EntitySpawnReason.EVENT);
		if (beast == null) {
			return null;
		}
		beast.snapTo(from.getX() + 0.5, from.getY(), from.getZ() + 0.5, random.nextFloat() * 360.0F, 0.0F);
		beast.finalizeSpawn(level, level.getCurrentDifficultyAt(from), EntitySpawnReason.EVENT, null);
		level.addFreshEntity(beast);
		beast.dig(player);
		player.sendSystemMessage(Component.translatable("message.mistinn.hunt.grindmaw_near").withStyle(ChatFormatting.GOLD));
		return beast;
	}
}
