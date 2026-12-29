package life.shizune.mistinn.epic;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.elite.EliteService;
import life.shizune.mistinn.salt.SaltService;
import life.shizune.mistinn.salt.Spoils;
import life.shizune.mistinn.udasru.UdasruMap;
import life.shizune.mistinn.udasru.UdasruPlaces;
import life.shizune.mistinn.udasru.UdasruRegion;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jspecify.annotations.Nullable;

/**
 * 大地的獵物: out in Udasru's wild country a great creature now and then comes looking, as the big game of a hunting
 * land does. One at a time for each hunter, a long way from the capital, the towns, the inn, the fog shore and the four
 * beasts' grounds; never while the capital is held, the anchor's crown is open or the Helm stands. Each is one of the
 * land's own creatures grown large, an elite with two titles and its own name and bar, and it pays well in salt. What a
 * hunter is hunting is kept with them, so a save opened again does not send a second.
 */
public final class EpicHunts {
	/** How often the land looks for a hunter to send something after. */
	public static final int EVERY = 200;
	/** How long a hunt waits for its hunter before the creature wanders off. */
	public static final int LASTS = 12_000;
	/** Between one hunt and the next. */
	public static final int REST = 6_000;
	public static final int REST_SPREAD = 3_000;
	/** Where a creature comes from: this far from its hunter. */
	public static final int NEAR = 48;
	public static final int FAR = 76;
	/** What one pays. */
	public static final int SALT = 400;
	public static final String TAG = "mistinn.epic_hunt";

	/** The hunt a hunter is on (or none), and when the next may come. */
	public record Hunt(Optional<UUID> quarry, long until, long next) {
		public static final Hunt NONE = new Hunt(Optional.empty(), 0L, 0L);
		public static final Codec<Hunt> CODEC = RecordCodecBuilder.create(i -> i.group(
			UUIDUtil.CODEC.optionalFieldOf("quarry").forGetter(Hunt::quarry),
			Codec.LONG.fieldOf("until").forGetter(Hunt::until),
			Codec.LONG.fieldOf("next").forGetter(Hunt::next)).apply(i, Hunt::new));
	}

	public static final AttachmentType<Hunt> HUNT = AttachmentRegistry.<Hunt>create(Mistinn.id("epic_hunt"), builder -> builder
		.persistent(Hunt.CODEC)
		.copyOnDeath());

	/** When a quarry's hunt is over, kept with the quarry too: a hunter may be away when it comes back into the world. */
	public static final AttachmentType<Long> OVER = AttachmentRegistry.create(Mistinn.id("epic_hunt_over"), builder -> builder.persistent(Codec.LONG));

	/** A kind of quarry: who it is, how large, what it wears on its head (so the sun spares it). */
	private record Kind(String id, EntityType<? extends Mob> type, double scale, @Nullable ItemStack helmet) {
	}

	private EpicHunts() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % EVERY == 37 && EpicService.active(server)) {
				look(server);
			}
		});
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (entity.level() instanceof ServerLevel level) {
				brought(level, entity, source.getEntity() instanceof ServerPlayer killer ? killer : null);
			}
		});
		// a quarry whose hunt ended while it lay out of reach is gone when it comes back into the world
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity.entityTags().contains(TAG)) {
				// one from before this was kept has a whole hunt left, counted from now
				long over = entity.getAttachedOrSet(OVER, level.getGameTime() + LASTS);
				if (level.getGameTime() >= over || !hunted(level.getServer(), entity.getUUID())) {
					entity.discard();
				}
			}
		});
	}

	/** Whether any hunter is still on this creature's trail (one not here keeps theirs until they come back). */
	static boolean hunted(final MinecraftServer server, final UUID quarry) {
		if (server.getPlayerList().getPlayers().isEmpty()) {
			// the world is still opening: nobody to ask yet
			return true;
		}
		for (ServerPlayer hunter : server.getPlayerList().getPlayers()) {
			Hunt hunt = hunter.getAttachedOrElse(HUNT, Hunt.NONE);
			if (hunt.quarry().isPresent() && hunt.quarry().get().equals(quarry)) {
				return true;
			}
		}
		// in a single-player world the one hunter is here; on a shared one an absent hunter's quarry waits for them
		return !server.isSingleplayer();
	}

	/** Which of the land's creatures a region sends (none for the sea, the shore, the capital, the rivers and the highland). */
	private static @Nullable Kind kind(final UdasruRegion region) {
		return switch (region) {
			case BELL_PLAINS, ANCHOR_HILLS -> new Kind("plains", EntityTypes.ZOMBIE, 1.8, new ItemStack(Items.IRON_HELMET));
			case SALT_FLATS, SALT_MARSH, BELL_BAY -> new Kind("salt", EntityTypes.HUSK, 1.9, null);
			case OLD_WOODS -> new Kind("woods", EntityTypes.SKELETON, 1.7, new ItemStack(Items.LEATHER_HELMET));
			case FROST_RIDGE -> new Kind("frost", EntityTypes.STRAY, 1.7, new ItemStack(Items.CHAINMAIL_HELMET));
			case RUST_WASTES -> new Kind("rust", EntityTypes.WITHER_SKELETON, 1.4, null);
			default -> null;
		};
	}

	/** Whether this spot is wild country a hunt may come to: far from every place people live or a beast keeps. */
	public static boolean wild(final BlockPos at) {
		UdasruRegion region = UdasruRegion.byId(UdasruMap.get().region(at.getX(), at.getZ()));
		if (region == null || kind(region) == null || at.getZ() > UdasruPlaces.FOG_WALL_Z - 60) {
			return false;
		}
		if (away(at, UdasruPlaces.CAPITAL, UdasruPlaces.CAPITAL_RADIUS + 70) && away(at, UdasruPlaces.MIST_INN, 220)) {
			for (BlockPos town : List.of(UdasruPlaces.SALT_TOWN, UdasruPlaces.BELL_PORT, UdasruPlaces.WOODS_VILLAGE, UdasruPlaces.FROST_GATE,
				UdasruPlaces.FORGE_TOWN)) {
				if (!away(at, town, 110)) {
					return false;
				}
			}
			for (UdasruPlaces.GreatBell bell : UdasruPlaces.GreatBell.values()) {
				if (Math.hypot(at.getX() - bell.x, at.getZ() - bell.z) < 240) {
					return false;
				}
			}
			for (UdasruPlaces.Tower tower : UdasruPlaces.Tower.values()) {
				if (Math.hypot(at.getX() - tower.x, at.getZ() - tower.z) < 50) {
					return false;
				}
			}
			return true;
		}
		return false;
	}

	private static boolean away(final BlockPos at, final BlockPos place, final double distance) {
		return Math.hypot(at.getX() - place.getX(), at.getZ() - place.getZ()) >= distance;
	}

	/** Whether the road lets a hunt come now: once the first tower has rung, and not while the capital, crown or Helm calls. */
	public static boolean season(final EpicState state) {
		EpicStep at = state.at();
		return state.towers() != 0 && at != EpicStep.DEFEND && at != EpicStep.CROWN && at != EpicStep.HELM && at != EpicStep.NAME;
	}

	/** The land looks at each hunter: a hunt ended is closed, and one who has rested in the wild is sent something. */
	public static void look(final MinecraftServer server) {
		ServerLevel level = server.overworld();
		long now = level.getGameTime();
		boolean open = season(EpicService.state(server));
		for (ServerPlayer hunter : level.players()) {
			if (!hunter.isAlive() || hunter.isSpectator()) {
				continue;
			}
			Hunt hunt = hunter.getAttachedOrElse(HUNT, Hunt.NONE);
			if (hunt.quarry().isPresent()) {
				Entity quarry = level.getEntity(hunt.quarry().get());
				if (now >= hunt.until()) {
					// it wandered off
					if (quarry != null) {
						quarry.discard();
					}
					rest(hunter, now);
				} else if (quarry != null && !quarry.isAlive()) {
					rest(hunter, now);
				}
				continue;
			}
			if (open && now >= hunt.next() && wild(hunter.blockPosition())) {
				send(level, hunter, now);
			}
		}
	}

	private static void rest(final ServerPlayer hunter, final long now) {
		hunter.setAttached(HUNT, new Hunt(Optional.empty(), 0L, now + REST + hunter.getRandom().nextInt(REST_SPREAD)));
	}

	/** Sends a creature after the hunter from somewhere out of sight in the wild round them; nothing if there is no such place. */
	private static void send(final ServerLevel level, final ServerPlayer hunter, final long now) {
		RandomSource random = hunter.getRandom();
		for (int tries = 0; tries < 12; tries++) {
			double angle = random.nextDouble() * Math.PI * 2.0;
			int distance = Mth.nextInt(random, NEAR, FAR);
			int x = Mth.floor(hunter.getX() + Math.cos(angle) * distance);
			int z = Mth.floor(hunter.getZ() + Math.sin(angle) * distance);
			if (!level.hasChunkAt(new BlockPos(x, 0, z))) {
				continue;
			}
			BlockPos ground = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z));
			if (!wild(ground) || !level.getFluidState(ground).isEmpty() || !level.getFluidState(ground.below()).isEmpty()) {
				continue;
			}
			Kind kind = kind(UdasruRegion.byId(UdasruMap.get().region(x, z)));
			Mob mob = kind.type().create(level, EntitySpawnReason.EVENT);
			if (mob == null) {
				return;
			}
			mob.snapTo(ground.getX() + 0.5, ground.getY(), ground.getZ() + 0.5, random.nextFloat() * 360.0F, 0.0F);
			grow(mob, kind, random);
			// the hunter is on its trail before it comes into the world, or the world would take it for one left behind
			hunter.setAttached(HUNT, new Hunt(Optional.of(mob.getUUID()), now + LASTS, 0L));
			mob.setAttached(OVER, now + LASTS);
			level.addFreshEntityWithPassengers(mob);
			// a far bell, not a roar: the land tells of it, it does not leap out
			level.playSound(null, hunter.blockPosition(), SoundEvents.BELL_RESONATE, SoundSource.AMBIENT, 0.8F, 0.6F);
			hunter.sendSystemMessage(Component.translatable("epic.mistinn.hunt.sighted", mob.getDisplayName(),
				Component.translatable("epic.mistinn.hunt.dir." + direction(ground.getX() - hunter.getX(), ground.getZ() - hunter.getZ())), distance)
				.withStyle(ChatFormatting.GOLD));
			Mistinn.LOGGER.info("Epic hunt: {} sent after {} at {}", kind.id(), hunter.getPlainTextName(), ground);
			return;
		}
	}

	/** Grows a creature into quarry: large, long-lived, an elite of two titles, with the land's name for it. */
	private static void grow(final Mob mob, final Kind kind, final RandomSource random) {
		mob.addTag(TAG);
		mob.setPersistenceRequired();
		if (kind.helmet() != null) {
			// it is there against the sun, which would wear it through
			ItemStack helmet = kind.helmet().copy();
			helmet.set(net.minecraft.core.component.DataComponents.UNBREAKABLE, net.minecraft.util.Unit.INSTANCE);
			mob.setItemSlot(EquipmentSlot.HEAD, helmet);
			mob.setDropChance(EquipmentSlot.HEAD, 0.0F);
		}
		net.minecraft.world.entity.ai.attributes.AttributeInstance scale = mob.getAttribute(Attributes.SCALE);
		if (scale != null) {
			scale.setBaseValue(kind.scale());
		}
		net.minecraft.world.entity.ai.attributes.AttributeInstance health = mob.getAttribute(Attributes.MAX_HEALTH);
		if (health != null) {
			health.addPermanentModifier(new AttributeModifier(Mistinn.id("epic_hunt_life"), 2.0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
		}
		net.minecraft.world.entity.ai.attributes.AttributeInstance follow = mob.getAttribute(Attributes.FOLLOW_RANGE);
		if (follow != null) {
			follow.setBaseValue(Math.max(follow.getBaseValue(), 64.0));
		}
		EliteService.make(mob, EliteService.pick(mob, random, 2));
		mob.setCustomName(Component.translatable("epic.mistinn.hunt.name", Component.translatable("epic.mistinn.hunt.kind." + kind.id()))
			.withStyle(ChatFormatting.GOLD));
		mob.setCustomNameVisible(true);
		mob.setHealth(mob.getMaxHealth());
	}

	/** A quarry turned into another kind (a zombie drowned): it is as large as it was, and its hunter is after what it has become. */
	public static void turned(final Mob from, final Mob to) {
		if (!from.entityTags().contains(TAG) || !(from.level() instanceof ServerLevel level)) {
			return;
		}
		to.setAttached(OVER, from.getAttached(OVER));
		for (net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> grown : List.of(Attributes.SCALE, Attributes.FOLLOW_RANGE)) {
			to.getAttribute(grown).setBaseValue(from.getAttributeBaseValue(grown));
		}
		for (ServerPlayer hunter : level.getServer().getPlayerList().getPlayers()) {
			Hunt hunt = hunter.getAttachedOrElse(HUNT, Hunt.NONE);
			if (hunt.quarry().isPresent() && hunt.quarry().get().equals(from.getUUID())) {
				hunter.setAttached(HUNT, new Hunt(Optional.of(to.getUUID()), hunt.until(), hunt.next()));
			}
		}
	}

	/** A quarry down: those who drew its blood split its salt, and whoever it was sent after rests before the next. */
	public static void brought(final ServerLevel level, final Entity quarry, final @Nullable ServerPlayer killer) {
		if (!quarry.entityTags().contains(TAG)) {
			return;
		}
		ServerPlayer owner = null;
		for (ServerPlayer hunter : level.getServer().getPlayerList().getPlayers()) {
			Hunt hunt = hunter.getAttachedOrElse(HUNT, Hunt.NONE);
			if (hunt.quarry().isPresent() && hunt.quarry().get().equals(quarry.getUUID())) {
				rest(hunter, level.getGameTime());
				owner = hunter;
			}
		}
		// whoever it was sent after may be away: those who brought it down are paid all the same
		ServerPlayer first = killer != null ? killer : owner;
		if (first != null) {
			List<ServerPlayer> hunters = quarry instanceof LivingEntity fallen ? Spoils.sharers(first, fallen, 0.0) : List.of(first);
			int each = Spoils.share(SALT, hunters.size());
			for (ServerPlayer paid : hunters) {
				SaltService.share(paid, each);
				life.shizune.mistinn.achievement.AchievementService.grant(paid, life.shizune.mistinn.achievement.Achievement.EPIC_HUNT);
				paid.sendSystemMessage(Component.translatable("epic.mistinn.hunt.done", quarry.getDisplayName(), each).withStyle(ChatFormatting.GOLD));
			}
			level.playSound(null, quarry.blockPosition(), SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 2.0F, 1.2F);
		}
	}

	/** One of eight directions, as the hunter would say it: n, ne, e, se, s, sw, w, nw. */
	static String direction(final double dx, final double dz) {
		double angle = Math.toDegrees(Math.atan2(dx, -dz));
		int sector = Math.floorMod((int) Math.round(angle / 45.0), 8);
		return new String[] {"n", "ne", "e", "se", "s", "sw", "w", "nw"}[sector];
	}
}
