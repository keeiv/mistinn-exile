package life.shizune.mistinn.tide;

import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.hardship.Hardship;
import life.shizune.mistinn.registry.MistinnEntities;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.registry.MistinnSounds;
import life.shizune.mistinn.salt.SaltService;
import life.shizune.mistinn.shore.SaltCorpse;
import life.shizune.mistinn.story.WorldMode;
import life.shizune.mistinn.team.PartyScale;
import life.shizune.mistinn.world.WorldDay;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.Prediction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 屍骸之路: on quiet nights after the fourth day, a silent column of salt corpses and armoured
 * escorts may cross the road ahead of a hunter. A hunter who creeps near enough to watch it by, and is
 * not noticed, has a quiet boon when it fades into the mist; one who only keeps away has nothing. Breaking
 * their march turns the column to battle, with escorts holding the formation together and richer spoils
 * for clearing the road.
 */
public final class CorpseRoad {
	/** Nightly chance on a normal world when no fog tide is up. */
	public static final float CHANCE = 0.14F;
	/** No procession before the fourth night. */
	public static final long FIRST_NIGHT = 4L;
	/** Distance ahead of the anchor hunter where the column appears. */
	public static final double AHEAD = 38.0;
	/** Half-length of the road segment crossed by the column. */
	public static final double HALF_SPAN = 24.0;
	/** Maximum ticks a quiet march lasts before fading into the mist. */
	public static final int MARCH_TICKS = 2400;
	/** Alert radii: upright hunters are noticed further out than crouched ones. */
	public static final double ALERT_UPRIGHT = 12.0;
	public static final double ALERT_CROUCH = 6.0;
	/** How near a hunter comes to the marching column to have watched it by: nearer than this, and not noticed. */
	public static final double WITNESS_RANGE = 24.0;
	/** Radius within which hunters are told of the column, and share in a road cleared. */
	public static final double REWARD_RANGE = 64.0;
	/** Base salt for clearing the column (plus extra per additional hunter) and for letting it pass. */
	public static final int CLEAR_SALT_BASE = 180;
	public static final int CLEAR_SALT_EXTRA = 40;
	public static final int PASS_SALT = 80;
	/** Speed boon granted to quiet witnesses after the procession fades (ticks). */
	public static final int PASS_SPEED_TICKS = 900;

	public static final String WALKER_TAG = "mistinn.corpse_road_walker";
	public static final String ESCORT_TAG = "mistinn.corpse_road_escort";

	private static final Identifier MARCH_RANGE_ID = Mistinn.id("corpse_road_march");
	private static final Identifier ESCORT_HP_ID = Mistinn.id("corpse_road_escort_hp");
	private static final double ABANDON_RANGE = 96.0;

	/** Last night weighed for a procession on this overworld. */
	public static final AttachmentType<Long> LAST_NIGHT = AttachmentRegistry.<Long>create(Mistinn.id("corpse_road_night"), builder -> builder
		.persistent(Codec.LONG));

	/** For tests: the next dark night weighed triggers a procession regardless of odds or day. */
	public static boolean certain;

	private static @Nullable Procession active;

	private CorpseRoad() {
	}

	/** Hooks server ticks, damage/death reactions and cleanup for the procession event. */
	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(CorpseRoad::tick);
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> active = null);
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (isMember(entity) && (active == null || !active.members.contains(entity.getUUID()))) {
				entity.discard();
			}
		});
		ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) -> {
			if (active != null && !active.alerted && active.members.contains(entity.getUUID())
				&& entity.level() instanceof ServerLevel level) {
				ServerPlayer attacker = source.getEntity() instanceof ServerPlayer player ? player : null;
				alert(level, active, attacker);
			}
		});
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (active != null && active.members.contains(entity.getUUID())
				&& entity.level() instanceof ServerLevel level) {
				onMemberDeath(level, active, entity);
			}
		});
	}

	/** Whether a procession is currently marching or fighting in the overworld. */
	public static boolean active() {
		return active != null;
	}

	/** Whether the procession has been disturbed and turned to fight. */
	public static boolean alerted() {
		return active != null && active.alerted;
	}

	/** Who marches in the procession now, by id (for tests). */
	public static Set<UUID> members() {
		return active == null ? Set.of() : Set.copyOf(active.members);
	}

	/** Test hook: the march has gone on as long as it goes on; the next look at it sees it out. */
	public static void hasten() {
		if (active != null) {
			active.startedAt -= MARCH_TICKS;
		}
	}

	/** Nightly trigger chance scaled by world hardship. */
	public static float chance(final MinecraftServer server) {
		return switch (Hardship.of(server)) {
			case EASY -> CHANCE * 2.0F / 3.0F;
			case NORMAL -> CHANCE;
			case RUST_ANCHOR -> CHANCE * 4.0F / 3.0F;
			case HUNTER -> CHANCE;
		};
	}

	private static boolean isMember(final Entity entity) {
		return entity.entityTags().contains(WALKER_TAG) || entity.entityTags().contains(ESCORT_TAG);
	}

	private static void tick(final MinecraftServer server) {
		int now = server.getTickCount();
		if (now % 10 != 0) {
			return;
		}
		ServerLevel level = server.overworld();
		if (active != null) {
			tickActive(level, active, now);
			return;
		}
		if (now % 40 != 0 || !TideService.night(level)) {
			return;
		}
		long night = Math.floorDiv(level.getOverworldClockTime(), 24000L);
		long weighed = level.getAttachedOrElse(LAST_NIGHT, -1L);
		if (weighed == night) {
			return;
		}
		if (!certain && !allowed(level)) {
			return;
		}
		ServerPlayer anchor = pickAnchor(level);
		if (anchor == null) {
			return;
		}
		level.setAttached(LAST_NIGHT, night);
		if (certain || level.getRandom().nextFloat() < chance(server)) {
			certain = false;
			summon(level, anchor);
		}
	}

	private static boolean allowed(final ServerLevel level) {
		MinecraftServer server = level.getServer();
		return WorldDay.reached(level, FIRST_NIGHT)
			&& level.getDifficulty() != Difficulty.PEACEFUL
			&& !WorldMode.still(server)
			&& !TideService.up(server)
			&& level.getGameRules().get(GameRules.SPAWN_MOBS)
			&& level.getGameRules().get(GameRules.SPAWN_MONSTERS);
	}

	private static @Nullable ServerPlayer pickAnchor(final ServerLevel level) {
		List<ServerPlayer> candidates = new ArrayList<>();
		for (ServerPlayer player : level.players()) {
			if (!eligibleHunter(player)) {
				continue;
			}
			int surface = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, player.getBlockX(), player.getBlockZ());
			if (Math.abs(surface - player.getY()) <= 10.0) {
				candidates.add(player);
			}
		}
		if (candidates.isEmpty()) {
			return null;
		}
		return candidates.get(level.getRandom().nextInt(candidates.size()));
	}

	private static boolean eligibleHunter(final ServerPlayer player) {
		return player.isAlive() && !player.isSpectator() && !player.isCreative();
	}

	/** Attempts to form a procession crossing the ground ahead of {@code anchor}. */
	public static boolean summon(final ServerLevel level, final ServerPlayer anchor) {
		RandomSource random = level.getRandom();
		Vec3 look = Vec3.directionFromRotation(0.0F, anchor.getYRot()).normalize();
		if (look.lengthSqr() < 0.01) {
			look = new Vec3(1.0, 0.0, 0.0);
		}
		Vec3 side = new Vec3(-look.z, 0.0, look.x);
		if (random.nextBoolean()) {
			side = side.scale(-1.0);
		}
		Vec3 centre = anchor.position().add(look.scale(AHEAD));
		Vec3 start = centre.subtract(side.scale(HALF_SPAN));
		Vec3 end = centre.add(side.scale(HALF_SPAN));

		int hunters = PartyScale.nearby(level, anchor.position(), REWARD_RANGE);
		int extra = Math.max(0, hunters - 1);
		int walkerCount = 6 + 2 * extra;
		int escortCount = 1 + extra / 2;

		Set<UUID> members = new HashSet<>();
		Set<UUID> escorts = new HashSet<>();
		int total = walkerCount + escortCount;
		for (int i = 0; i < total; i++) {
			boolean escort = i < escortCount;
			double along = -i * 1.9;
			double lateral = (i % 2 == 0 ? -1.1 : 1.1);
			Vec3 raw = start.add(side.scale(along)).add(look.scale(lateral));
			BlockPos pos = findGround(level, Mth.floor(raw.x), Mth.floor(raw.z), anchor.getY());
			if (pos == null) {
				continue;
			}
			SaltCorpse corpse = spawnMember(level, pos, escort, side);
			if (corpse != null) {
				members.add(corpse.getUUID());
				if (escort) {
					escorts.add(corpse.getUUID());
				}
			}
		}
		if (members.isEmpty()) {
			return false;
		}
		active = new Procession(centre, end, hunters, members, escorts, level.getServer().getTickCount());
		level.playSound(null, centre.x, centre.y, centre.z, SoundEvents.BELL_RESONATE, SoundSource.AMBIENT, 3.2F, 0.42F);
		for (ServerPlayer player : nearbyHunters(level, centre, REWARD_RANGE)) {
			player.sendSystemMessage(Component.translatable("message.mistinn.corpse_road.appear").withStyle(ChatFormatting.GRAY));
		}
		return true;
	}

	private static @Nullable BlockPos findGround(final ServerLevel level, final int x, final int z, final double refY) {
		if (!level.hasChunk(x >> 4, z >> 4)) {
			return null;
		}
		int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
		if (Math.abs(y - refY) > 16.0) {
			return null;
		}
		BlockPos at = new BlockPos(x, y, z);
		if (!level.getFluidState(at).isEmpty() || !level.getFluidState(at.below()).isEmpty()) {
			return null;
		}
		return at;
	}

	private static @Nullable SaltCorpse spawnMember(final ServerLevel level, final BlockPos pos, final boolean escort, final Vec3 dir) {
		SaltCorpse corpse = MistinnEntities.SALT_CORPSE.spawn(level, pos, EntitySpawnReason.EVENT);
		if (corpse == null) {
			return null;
		}
		corpse.setPersistenceRequired();
		corpse.addTag(escort ? ESCORT_TAG : WALKER_TAG);
		float yaw = (float) (Mth.atan2(dir.z, dir.x) * (180.0 / Math.PI)) - 90.0F;
		corpse.setYRot(yaw);
		corpse.setYBodyRot(yaw);
		// suppress target acquisition until the march is disturbed
		AttributeInstance follow = corpse.getAttribute(Attributes.FOLLOW_RANGE);
		if (follow != null && !follow.hasModifier(MARCH_RANGE_ID)) {
			follow.addPermanentModifier(new AttributeModifier(MARCH_RANGE_ID, -32.0, AttributeModifier.Operation.ADD_VALUE));
		}
		if (escort) {
			corpse.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
			corpse.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
			corpse.setDropChance(EquipmentSlot.HEAD, 0.0F);
			corpse.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
			AttributeInstance hp = corpse.getAttribute(Attributes.MAX_HEALTH);
			if (hp != null && !hp.hasModifier(ESCORT_HP_ID)) {
				hp.addPermanentModifier(new AttributeModifier(ESCORT_HP_ID, 0.25, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
				corpse.setHealth(corpse.getMaxHealth());
			}
		}
		level.sendParticles(ParticleTypes.ASH, corpse.getX(), corpse.getY() + 1.0, corpse.getZ(), 10, 0.4, 0.6, 0.4, 0.01);
		return corpse;
	}

	private static void tickActive(final ServerLevel level, final Procession proc, final int now) {
		List<SaltCorpse> living = collectLiving(level, proc);
		if (living.isEmpty()) {
			// gone without a blow (peace, a command): those killed have been paid for as they fell
			active = null;
			return;
		}
		proc.centre = averagePos(living);
		if (nearbyHunters(level, proc.centre, ABANDON_RANGE).isEmpty()) {
			dissipate(level, living);
			active = null;
			return;
		}
		if (!proc.alerted) {
			boolean dawn = !TideService.night(level);
			boolean timedOut = now - proc.startedAt >= MARCH_TICKS;
			boolean arrived = allNear(living, proc.end, 6.0);
			if (dawn || timedOut || arrived) {
				dissipate(level, living);
				rewardPassed(level, proc);
				active = null;
				return;
			}
			ServerPlayer intruder = detectIntruder(level, living);
			if (intruder != null) {
				alert(level, proc, intruder);
				return;
			}
			watched(level, proc, living);
			steerColumn(level, living, proc.end, now);
		} else if (!TideService.night(level) && now - proc.startedAt >= MARCH_TICKS + 600) {
			dissipate(level, living);
			active = null;
		}
	}

	private static List<SaltCorpse> collectLiving(final ServerLevel level, final Procession proc) {
		List<SaltCorpse> living = new ArrayList<>();
		Iterator<UUID> it = proc.members.iterator();
		while (it.hasNext()) {
			Entity entity = level.getEntity(it.next());
			if (entity instanceof SaltCorpse corpse && corpse.isAlive()) {
				living.add(corpse);
			} else {
				it.remove();
			}
		}
		return living;
	}

	private static Vec3 averagePos(final List<SaltCorpse> living) {
		double x = 0.0;
		double y = 0.0;
		double z = 0.0;
		for (SaltCorpse corpse : living) {
			x += corpse.getX();
			y += corpse.getY();
			z += corpse.getZ();
		}
		double inv = 1.0 / living.size();
		return new Vec3(x * inv, y * inv, z * inv);
	}

	private static boolean allNear(final List<SaltCorpse> living, final Vec3 target, final double radius) {
		double radiusSq = radius * radius;
		for (SaltCorpse corpse : living) {
			double dx = corpse.getX() - target.x;
			double dz = corpse.getZ() - target.z;
			if (dx * dx + dz * dz > radiusSq) {
				return false;
			}
		}
		return true;
	}

	private static @Nullable ServerPlayer detectIntruder(final ServerLevel level, final List<SaltCorpse> living) {
		double uprightSq = ALERT_UPRIGHT * ALERT_UPRIGHT;
		double crouchSq = ALERT_CROUCH * ALERT_CROUCH;
		for (ServerPlayer player : level.players()) {
			if (!eligibleHunter(player)) {
				continue;
			}
			double limitSq = player.isShiftKeyDown() ? crouchSq : uprightSq;
			for (SaltCorpse corpse : living) {
				if (corpse.distanceToSqr(player) <= limitSq) {
					return player;
				}
			}
		}
		return null;
	}

	/** Hunters near enough to the column now to see it go by are remembered for it. */
	private static void watched(final ServerLevel level, final Procession proc, final List<SaltCorpse> living) {
		double nearSq = WITNESS_RANGE * WITNESS_RANGE;
		for (ServerPlayer player : level.players()) {
			if (!eligibleHunter(player) || proc.witnesses.contains(player.getUUID())) {
				continue;
			}
			for (SaltCorpse corpse : living) {
				if (corpse.distanceToSqr(player) <= nearSq) {
					proc.witnesses.add(player.getUUID());
					break;
				}
			}
		}
	}

	private static void steerColumn(final ServerLevel level, final List<SaltCorpse> living, final Vec3 end, final int now) {
		int endY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(end.x), Mth.floor(end.z));
		for (SaltCorpse corpse : living) {
			corpse.setTarget(null);
			corpse.getNavigation().moveTo(end.x, endY, end.z, 0.85);
			if (now % 20 == 0) {
				level.sendParticles(ParticleTypes.ASH, corpse.getX(), corpse.getY() + 0.9, corpse.getZ(), 2, 0.25, 0.35, 0.25, 0.005);
				if (corpse.entityTags().contains(ESCORT_TAG)) {
					level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, corpse.getX(), corpse.getY() + 1.6, corpse.getZ(), 1, 0.15, 0.15, 0.15, 0.005);
				}
			}
		}
	}

	private static void alert(final ServerLevel level, final Procession proc, final @Nullable ServerPlayer trigger) {
		if (proc.alerted) {
			return;
		}
		proc.alerted = true;
		List<SaltCorpse> living = collectLiving(level, proc);
		for (SaltCorpse corpse : living) {
			AttributeInstance follow = corpse.getAttribute(Attributes.FOLLOW_RANGE);
			if (follow != null) {
				follow.removeModifier(MARCH_RANGE_ID);
			}
			if (trigger != null && eligibleHunter(trigger)) {
				corpse.setTarget(trigger);
			}
		}
		level.playSound(null, proc.centre.x, proc.centre.y, proc.centre.z, SoundEvents.BELL_RESONATE, SoundSource.HOSTILE, 2.5F, 0.65F);
		for (ServerPlayer player : nearbyHunters(level, proc.centre, REWARD_RANGE)) {
			player.sendSystemMessage(Component.translatable("message.mistinn.corpse_road.alert").withStyle(ChatFormatting.YELLOW));
		}
	}

	private static void onMemberDeath(final ServerLevel level, final Procession proc, final Entity dead) {
		proc.members.remove(dead.getUUID());
		boolean wasEscort = proc.escorts.remove(dead.getUUID());
		List<SaltCorpse> living = collectLiving(level, proc);
		if (wasEscort && !living.isEmpty()) {
			for (SaltCorpse corpse : living) {
				if (corpse.entityTags().contains(WALKER_TAG)) {
					corpse.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 80, 1));
					level.sendParticles(ParticleTypes.ASH, corpse.getX(), corpse.getY() + 1.0, corpse.getZ(), 8, 0.4, 0.4, 0.4, 0.02);
				}
			}
			for (ServerPlayer player : nearbyHunters(level, proc.centre, REWARD_RANGE)) {
				player.sendSystemMessage(Component.translatable("message.mistinn.corpse_road.escort_down").withStyle(ChatFormatting.AQUA));
			}
		}
		if (living.isEmpty() && proc.alerted) {
			rewardCleared(level, proc);
			active = null;
		}
	}

	private static void dissipate(final ServerLevel level, final List<SaltCorpse> living) {
		for (SaltCorpse corpse : living) {
			level.sendParticles(ParticleTypes.CLOUD, corpse.getX(), corpse.getY() + 1.0, corpse.getZ(), 10, 0.4, 0.5, 0.4, 0.01);
			level.sendParticles(ParticleTypes.ASH, corpse.getX(), corpse.getY() + 1.0, corpse.getZ(), 12, 0.5, 0.5, 0.5, 0.02);
			corpse.discard();
		}
	}

	private static void rewardCleared(final ServerLevel level, final Procession proc) {
		int salt = CLEAR_SALT_BASE + CLEAR_SALT_EXTRA * Math.max(0, proc.hunters - 1);
		RandomSource random = level.getRandom();
		for (ServerPlayer player : nearbyHunters(level, proc.centre, REWARD_RANGE)) {
			SaltService.add(player, salt);
			giveSupply(player, pickClearSupply(random));
			level.playSound(null, player.getX(), player.getY(), player.getZ(), MistinnSounds.SALT_GAIN, SoundSource.PLAYERS, 0.8F, 0.9F);
			player.sendSystemMessage(Component.translatable("message.mistinn.corpse_road.cleared", salt).withStyle(ChatFormatting.GOLD));
		}
	}

	private static void rewardPassed(final ServerLevel level, final Procession proc) {
		RandomSource random = level.getRandom();
		for (ServerPlayer player : nearbyHunters(level, proc.centre, REWARD_RANGE)) {
			if (!proc.witnesses.contains(player.getUUID())) {
				// kept away from it altogether: it went by unseen, and left them nothing
				continue;
			}
			SaltService.add(player, PASS_SALT);
			giveSupply(player, pickQuietSupply(random));
			player.addEffect(new MobEffectInstance(MobEffects.SPEED, PASS_SPEED_TICKS, 0));
			level.playSound(null, player.getX(), player.getY(), player.getZ(), MistinnSounds.SALT_GAIN, SoundSource.PLAYERS, 0.6F, 1.1F);
			player.sendSystemMessage(Component.translatable("message.mistinn.corpse_road.passed", PASS_SALT).withStyle(ChatFormatting.GRAY));
		}
	}

	private static Item pickClearSupply(final RandomSource random) {
		if (random.nextFloat() < 0.25F) {
			return MistinnItems.POTENT_INJECTOR;
		}
		Item[] pool = new Item[] {
			MistinnItems.TOURNIQUET, MistinnItems.PAINKILLERS, MistinnItems.SPLINT, MistinnItems.SALT_BOMB, MistinnItems.RING_SMOKE
		};
		return pool[random.nextInt(pool.length)];
	}

	private static Item pickQuietSupply(final RandomSource random) {
		Item[] pool = new Item[] {MistinnItems.TOURNIQUET, MistinnItems.PAINKILLERS, MistinnItems.SPLINT};
		return pool[random.nextInt(pool.length)];
	}

	private static void giveSupply(final ServerPlayer player, final Item item) {
		ItemStack stack = new ItemStack(item);
		if (!player.getInventory().add(stack)) {
			player.drop(stack, false, Prediction.SERVER_ONLY);
		}
	}

	private static List<ServerPlayer> nearbyHunters(final ServerLevel level, final Vec3 at, final double range) {
		double rangeSq = range * range;
		List<ServerPlayer> out = new ArrayList<>();
		for (ServerPlayer player : level.players()) {
			if (eligibleHunter(player) && player.position().distanceToSqr(at) <= rangeSq) {
				out.add(player);
			}
		}
		return out;
	}

	private static final class Procession {
		private Vec3 centre;
		private final Vec3 end;
		private final int hunters;
		private final Set<UUID> members;
		private final Set<UUID> escorts;
		/** Hunters who came near enough to watch the march, unnoticed. */
		private final Set<UUID> witnesses = new HashSet<>();
		private int startedAt;
		private boolean alerted;

		private Procession(final Vec3 centre, final Vec3 end, final int hunters, final Set<UUID> members, final Set<UUID> escorts, final int startedAt) {
			this.centre = centre;
			this.end = end;
			this.hunters = hunters;
			this.members = members;
			this.escorts = escorts;
			this.startedAt = startedAt;
		}
	}
}
