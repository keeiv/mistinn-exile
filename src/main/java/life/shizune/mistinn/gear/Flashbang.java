package life.shizune.mistinn.gear;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import java.util.EnumSet;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.enemy.NoiseService;
import life.shizune.mistinn.enemy.StaggerService;
import life.shizune.mistinn.enemy.WindupService;
import life.shizune.mistinn.path.RustApostle;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.registry.MistinnSounds;
import life.shizune.mistinn.terra.CrystalLizard;
import life.shizune.mistinn.tool.ThrownTool;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 閃光彈: a canister of powder that goes off where it lands in a white flash and a crack. Whoever has it in sight is
 * dazzled, the more the nearer and the more squarely they look at it: a hunter's view goes white and comes back over a
 * few seconds, ears ringing. A hunter whose night-vision goggles are on is spared most of it ({@link #SUPPRESSED}): the
 * tube clamps down on the glare (強光抑制). Thrown by a hunter, it also rocks back the creatures that see it and makes
 * them lose who they were after. 3412 is a hunter and sees as one: a flash in their sight blinds them as it would
 * a hunter, whoever threw it but themself ({@link life.shizune.mistinn.path.ApostleEyes}).
 *
 * <p>Some of the walking dead carry one (it shows in the off hand). Close enough, with the hunter in sight, one lifts it,
 * strikes it with a hiss and throws it: a hunter who hears the hiss has a moment to look away.
 */
public final class Flashbang {
	/** How far the flash reaches a hunter, and a creature. */
	public static final double REACH = 16.0;
	public static final double MOB_REACH = 8.0;
	/** How close a clear flash from 3412 must be to take the whole view. */
	private static final double APOSTLE_FULL_REACH = 4.0;
	/** The longest a hunter's view stays white, looking straight at it from close by. */
	public static final int LONGEST = 110;
	/** What is left of the flash, in strength and in length, through goggles switched on. */
	public static final float SUPPRESSED = 0.3F;
	/** How long a creature thrown at by a hunter is rocked back. */
	public static final int DAZE = 40;
	/** What reaches the eyes of a creature behind its shield or its arm. */
	public static final float GUARDED = 0.25F;
	/** How likely one of the walking dead that has learnt the hunters' ways is to cover its eyes in time, least and most. */
	public static final float COVER_LEAST = 0.2F;
	public static final float COVER_MOST = 0.6F;
	/** Ticks it keeps its arm over its eyes. */
	public static final int COVERED = 20;
	/** What is left of a flash through a wall of smoke ({@link SmokeRing}). */
	public static final float THROUGH_SMOKE = 0.4F;
	/** How likely one of the walking dead is to carry one (for tests, changeable). */
	public static float carryChance = 0.12F;
	/** Throwing: nearer than this it does not bother, further than {@link #FAR} it cannot reach. */
	public static final double NEAR = 4.0;
	public static final double FAR = 14.0;
	/** Ticks from the hiss to the throw. */
	public static final int WINDUP = 16;

	/** Whether this creature has had its chance to carry one decided (saved, so it is decided once). */
	public static final AttachmentType<Boolean> ROLLED = AttachmentRegistry.<Boolean>builder()
		.persistent(Codec.BOOL)
		.buildAndRegister(Mistinn.id("flashbang_rolled"));

	private Flashbang() {
	}

	/** A flash harder than this scorches a detector's eye, and gives a stalking hunter away. */
	public static final float SCORCH = 0.3F;

	public static void register() {
		java.util.Objects.requireNonNull(ROLLED);
		PayloadTypeRegistry.clientboundPlay().register(FlashPayload.TYPE, FlashPayload.CODEC);
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity instanceof Zombie zombie && NoiseService.listens(zombie)) {
				if (!zombie.hasAttached(ROLLED)) {
					zombie.setAttached(ROLLED, true);
					if (zombie.getOffhandItem().isEmpty() && zombie.getRandom().nextFloat() < carryChance) {
						arm(zombie);
					}
				}
				if (zombie.getGoalSelector().getAvailableGoals().stream().noneMatch(g -> g.getGoal() instanceof ThrowGoal)) {
					zombie.getGoalSelector().addGoal(1, new ThrowGoal(zombie));
				}
			}
		});
	}

	/** Puts one in this creature's off hand, to throw (and half the time to drop when it falls). */
	public static void arm(final Mob mob) {
		mob.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(MistinnItems.FLASHBANG));
		mob.setDropChance(EquipmentSlot.OFFHAND, 0.5F);
	}

	public static boolean carries(final Mob mob) {
		return mob.getOffhandItem().is(MistinnItems.FLASHBANG);
	}

	/** It goes off at {@code at}: the crack, the flash, and everyone who sees it dazzled. */
	public static void burst(final ServerLevel level, final Vec3 at, final @Nullable Entity thrown, final @Nullable Entity thrower) {
		level.sendParticles(ParticleTypes.END_ROD, at.x, at.y + 0.3, at.z, 30, 0.2, 0.2, 0.2, 0.25);
		level.sendParticles(ParticleTypes.POOF, at.x, at.y + 0.2, at.z, 12, 0.4, 0.2, 0.4, 0.02);
		level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y + 0.3, at.z, 20, 0.3, 0.3, 0.3, 0.4);
		level.playSound(null, at.x, at.y, at.z, MistinnSounds.FLASHBANG_BANG, SoundSource.PLAYERS, 2.0F, 0.95F + level.getRandom().nextFloat() * 0.1F);
		Vec3 light = at.add(0.0, 0.3, 0.0);
		RustApostle apostle = thrower instanceof RustApostle hunter ? hunter : null;
		for (ServerPlayer player : level.players()) {
			if (!player.isAlive() || player.isSpectator()) {
				continue;
			}
			float strength = strength(level, player, light, REACH, apostle != null);
			if (strength <= 0.0F) {
				continue;
			}
			if (strength > SCORCH && Detector.worn(player)) {
				Detector.scorch(player);
			}
			if (strength > SCORCH && NightVision.stalking(player) && !(thrower instanceof ServerPlayer)) {
				// the white light shows the hunter crouched in the dark to the dead who threw it
				NightVision.endStalk(player);
				player.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("message.mistinn.night_vision.lit").withStyle(net.minecraft.ChatFormatting.GRAY));
			}
			boolean suppressed = NightVision.on(player) || NightVision.stalking(player);
			if (suppressed) {
				strength *= SUPPRESSED;
			}
			int ticks = Math.max(10, Math.round(LONGEST * strength));
			ServerPlayNetworking.send(player, new FlashPayload(strength, ticks, suppressed));
			if (apostle != null && !suppressed && strength > SCORCH) {
				apostle.eyes.threw(player, ticks);
			}
		}
		// 3412 covers their eyes for their own throw, but anyone else's flash can still take them
		for (RustApostle hunter : level.getEntitiesOfClass(RustApostle.class, new AABB(at, at).inflate(REACH), Entity::isAlive)) {
			if (hunter != thrower) {
				hunter.eyes.flashed(level, strength(level, hunter, light, REACH));
			}
		}
		if (thrower instanceof ServerPlayer) {
			for (Mob mob : level.getEntitiesOfClass(Mob.class, new AABB(at, at).inflate(MOB_REACH),
				m -> m.isAlive() && m instanceof Enemy && !CrystalLizard.companion(m))) {
				float seen = strength(level, mob, light, MOB_REACH);
				if (life.shizune.mistinn.cunning.Guard.guarding(mob)) {
					// a raised shield is between its eyes and the flash
					seen *= GUARDED;
				} else if (life.shizune.mistinn.cunning.Moves.knows(mob)
					&& mob.getRandom().nextFloat() < Mth.lerp(life.shizune.mistinn.cunning.Cunning.level(level), COVER_LEAST, COVER_MOST)) {
					// it saw the throw and turned its face away behind its arm: shown, so the hunter learns it
					seen *= GUARDED;
					life.shizune.mistinn.cunning.Tell.show(mob, life.shizune.mistinn.cunning.Tell.COVER, COVERED, 0.0F);
				}
				if (seen <= 0.2F) {
					continue;
				}
				WindupService.interrupt(mob);
				Vec3 away = mob.position().subtract(at).multiply(1.0, 0.0, 1.0);
				StaggerService.stagger(mob, DAZE, away.lengthSqr() < 1.0E-4 ? new Vec3(0.0, 0.0, 1.0) : away.normalize());
				mob.setTarget(null);
				mob.getNavigation().stop();
			}
		}
		NoiseService.hear(level, at, 24.0);
	}

	/** A little glare in this hunter's eyes, as the goggles let it through: a flare in sight, the flash of their own shot. */
	public static void glare(final ServerPlayer player, final float strength, final int ticks) {
		ServerPlayNetworking.send(player, new FlashPayload(strength, ticks, true));
	}

	/**
	 * How hard the flash strikes someone: nothing if it is out of reach or out of their sight; then more the nearer it
	 * is, and the more squarely they face it (looking away still leaves a little).
	 */
	public static float strength(final ServerLevel level, final LivingEntity who, final Vec3 light, final double reach) {
		return strength(level, who, light, reach, false);
	}

	private static float strength(final ServerLevel level, final LivingEntity who, final Vec3 light, final double reach, final boolean fromApostle) {
		Vec3 eye = who.getEyePosition();
		double distance = eye.distanceTo(light);
		if (distance > reach) {
			return 0.0F;
		}
		HitResult wall = level.clip(new ClipContext(eye, light, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, who));
		if (wall.getType() != HitResult.Type.MISS && wall.getLocation().distanceToSqr(light) > 0.6 * 0.6) {
			return 0.0F;
		}
		double near = Math.sqrt(1.0 - distance / reach);
		// smoke between takes its share off what reaches the eye, whatever the distance
		double smoke = Math.min(1.0, SmokeRing.between(level, eye, light) / SmokeRing.BLINDS);
		double through = 1.0 - (1.0 - THROUGH_SMOKE) * smoke;
		Vec3 offset = light.subtract(eye);
		Vec3 aim = who.getLookAngle();
		double facing = distance < 0.5 ? 1.0 : aim.dot(offset.normalize());
		double look = facing > 0.5 ? 1.0 : facing > 0.0 ? 0.55 + 0.9 * facing : 0.2 + 0.35 * (1.0 + facing);
		double seen = near * look;
		if (fromApostle) {
			// a canister at the hunter's feet also fills their view while they are looking at 3412 beyond it
			double flat = offset.horizontalDistance();
			if (offset.y < 0.0 && offset.y >= -2.0 && flat > 0.0) {
				facing = Math.max(facing, (aim.x * offset.x + aim.z * offset.z) / flat);
			}
			double centred = Mth.clamp((facing - 0.5) / 0.4, 0.0, 1.0);
			double direct = Math.sqrt(Math.min(1.0, (reach - distance) / (reach - APOSTLE_FULL_REACH)));
			seen = Mth.lerp(centred, seen, direct);
		}
		return (float) Math.min(1.0, seen * through);
	}

	/** Thrown by a creature, at its target. */
	static void throwAt(final Mob mob, final LivingEntity target) {
		ServerLevel level = (ServerLevel) mob.level();
		ItemStack one = mob.getOffhandItem().split(1);
		ThrownTool thrown = new ThrownTool(level, mob, one);
		Vec3 from = mob.getEyePosition();
		Vec3 to = target.position().add(0.0, 0.4, 0.0);
		double flat = Math.hypot(to.x - from.x, to.z - from.z);
		// the more cunning, the more it throws where the hunter is going rather than where they stand
		float lead = life.shizune.mistinn.cunning.Cunning.level(level);
		if (lead > 0.0F) {
			Vec3 going = target.getKnownMovement().multiply(1.0, 0.0, 1.0);
			to = to.add(going.scale(flat / 0.9 * lead));
		}
		double dx = to.x - from.x;
		double dz = to.z - from.z;
		flat = Math.sqrt(dx * dx + dz * dz);
		thrown.setPos(from.x, from.y - 0.1, from.z);
		thrown.shoot(dx, to.y - from.y + flat * 0.22, dz, 0.85F + (float) flat * 0.02F, 6.0F);
		level.addFreshEntity(thrown);
		mob.swingForAttack(InteractionHand.OFF_HAND);
		level.playSound(null, mob.getX(), mob.getY(), mob.getZ(), SoundEvents.SNOWBALL_THROW, SoundSource.HOSTILE, 0.7F, 0.6F);
	}

	/**
	 * One of the walking dead carrying a flashbang, its hunter in sight and in throwing range: it stops, lifts it, strikes
	 * it (a hiss the hunter can hear) and, {@link #WINDUP} ticks on, throws.
	 */
	public static final class ThrowGoal extends Goal {
		private final PathfinderMob mob;
		private int windup;

		public ThrowGoal(final PathfinderMob mob) {
			this.mob = mob;
			this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
		}

		@Override
		public boolean canUse() {
			LivingEntity target = this.mob.getTarget();
			if (!carries(this.mob) || target == null || !target.isAlive() || this.mob.getRandom().nextInt(20) != 0) {
				return false;
			}
			double distance = this.mob.distanceTo(target);
			if (distance < NEAR || distance > FAR || !this.mob.hasLineOfSight(target)) {
				return false;
			}
			// a throw at a hunter waits its turn among the pack's tricks, and never comes at one already down
			return !(target instanceof ServerPlayer hunter) || life.shizune.mistinn.cunning.Budget.take(hunter, WINDUP + 20);
		}

		@Override
		public boolean canContinueToUse() {
			LivingEntity target = this.mob.getTarget();
			return this.windup > 0 && carries(this.mob) && target != null && target.isAlive();
		}

		@Override
		public void start() {
			this.windup = WINDUP;
			this.mob.getNavigation().stop();
			// struck: a fuse's hiss, the warning
			this.mob.level().playSound(null, this.mob.getX(), this.mob.getEyeY(), this.mob.getZ(), SoundEvents.TNT_PRIMED, SoundSource.HOSTILE,
				0.6F, 1.7F);
		}

		@Override
		public void tick() {
			LivingEntity target = this.mob.getTarget();
			if (target == null) {
				return;
			}
			this.mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
			this.mob.getNavigation().stop();
			if (--this.windup == 0) {
				throwAt(this.mob, target);
			}
		}

		@Override
		public void stop() {
			this.windup = 0;
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}
	}

	/** The flash reached this hunter: how strong (0 to 1), for how many ticks, and whether the goggles clamped it. */
	public record FlashPayload(float strength, int ticks, boolean suppressed) implements CustomPacketPayload {
		public static final Type<FlashPayload> TYPE = new Type<>(Mistinn.id("flashbang"));
		public static final StreamCodec<ByteBuf, FlashPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.FLOAT, FlashPayload::strength,
			ByteBufCodecs.VAR_INT, FlashPayload::ticks,
			ByteBufCodecs.BOOL, FlashPayload::suppressed,
			FlashPayload::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}
}
