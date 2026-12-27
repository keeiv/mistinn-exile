package life.shizune.mistinn.shore;

import life.shizune.mistinn.achievement.Achievement;
import life.shizune.mistinn.achievement.AchievementService;
import life.shizune.mistinn.bestiary.BestiaryService;
import life.shizune.mistinn.enemy.NoiseService;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 霧鷺: a tall grey heron of the misted shore, the one thing there still alive and wary. It stands in the shallows and
 * on the salt flats and watches. A hunter who walks up on it is seen well off, one who runs further still; only one who
 * creeps up crouching comes close. Seen, it takes off with a harsh cry that carries into the fog, and whatever there
 * hunts by ear comes to look; any heron near it goes up crying too. It startles at the mist's creatures the same way,
 * so a heron going up where nobody walked tells a hunter something is coming. It lives on salt crabs ({@link HeronStrikeGoal}),
 * and while it is after one it minds a hunter less. Brought down by one blow before it cries,
 * it makes no sound at all.
 */
public class MistHeron extends PathfinderMob {
	/** How far off it sees a hunter walking, running, and creeping up crouched. */
	public static final double WALK_REACH = 9.0;
	public static final double RUN_REACH = 14.0;
	public static final double CREEP_REACH = 3.5;
	/** How close one of the mist's creatures comes before it goes up. */
	public static final double FOE_REACH = 7.0;
	/** How far its cry carries into the fog, and how far it sets other herons off. */
	public static final double CRY = 24.0;
	public static final double FLOCK = 16.0;
	/** How long it flies before it is gone into the mist. */
	public static final int FLIGHT_TICKS = 160;

	/** How much of its watch on hunters is left while it is after a crab. */
	public static final double INTENT = 0.6;

	/** What it is at while it hunts: nothing, creeping up with its neck low, the neck drawn back, the stab, and getting one down. */
	public enum Posture {
		NONE, STALK, DRAWN, STAB, SWALLOW
	}

	private static final EntityDataAccessor<Boolean> FLYING = SynchedEntityData.defineId(MistHeron.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Byte> POSTURE = SynchedEntityData.defineId(MistHeron.class, EntityDataSerializers.BYTE);

	private int flight;
	private Vec3 away = Vec3.ZERO;

	public MistHeron(final EntityType<? extends MistHeron> type, final Level level) {
		super(type, level);
		this.xpReward = 1;
	}

	public static AttributeSupplier.Builder createAttributes() {
		return PathfinderMob.createMobAttributes()
			.add(Attributes.MAX_HEALTH, 6.0)
			.add(Attributes.MOVEMENT_SPEED, 0.18)
			.add(Attributes.FOLLOW_RANGE, RUN_REACH);
	}

	@Override
	protected void defineSynchedData(final SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(FLYING, false);
		builder.define(POSTURE, (byte) 0);
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(0, new FloatGoal(this));
		this.goalSelector.addGoal(3, new HeronStrikeGoal(this));
		this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.6, 0.0F) {
			@Override
			public boolean canUse() {
				// a heron mostly stands still; it takes a few slow steps now and then
				return !MistHeron.this.flying() && MistHeron.this.getRandom().nextInt(6) == 0 && super.canUse();
			}
		});
		this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, (float) RUN_REACH));
		this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
	}

	/** Whether it has gone up and is flying off. */
	public boolean flying() {
		return this.entityData.get(FLYING);
	}

	public Posture posture() {
		return Posture.values()[this.entityData.get(POSTURE)];
	}

	void pose(final Posture posture) {
		this.entityData.set(POSTURE, (byte) posture.ordinal());
	}

	/** How far off it would see this hunter come, as they move now; 0 for one it does not watch. */
	public static double reach(final Player hunter) {
		if (hunter.isSpectator() || hunter.isCreative()) {
			return 0.0;
		}
		if (hunter.isCrouching()) {
			return CREEP_REACH;
		}
		return hunter.isSprinting() ? RUN_REACH : WALK_REACH;
	}

	@Override
	protected void customServerAiStep(final ServerLevel level) {
		super.customServerAiStep(level);
		if (this.flying()) {
			return;
		}
		if (this.tickCount % 4 != 0) {
			return;
		}
		for (Player hunter : level.players()) {
			double reach = reach(hunter) * (this.posture() == Posture.NONE ? 1.0 : INTENT);
			if (reach > 0.0 && hunter.distanceToSqr(this) < reach * reach && this.hasLineOfSight(hunter)) {
				this.startle(level, hunter.position());
				return;
			}
		}
		for (LivingEntity foe : level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(FOE_REACH),
			e -> e instanceof Enemy && e.isAlive() && !(e instanceof MistHeron))) {
			this.startle(level, foe.position());
			return;
		}
	}

	/** It goes up with a cry, away from what startled it: the fog hears, and the herons near it go up too. */
	public void startle(final ServerLevel level, final Vec3 from) {
		if (this.flying()) {
			return;
		}
		this.entityData.set(FLYING, true);
		this.pose(Posture.NONE);
		this.setNoGravity(true);
		this.getNavigation().stop();
		this.flight = 0;
		Vec3 off = this.position().subtract(from);
		off = new Vec3(off.x, 0.0, off.z);
		if (off.lengthSqr() < 1.0E-4) {
			float angle = this.random.nextFloat() * Mth.TWO_PI;
			off = new Vec3(Mth.cos(angle), 0.0, Mth.sin(angle));
		}
		this.away = off.normalize();
		this.cry(level);
		for (MistHeron other : level.getEntitiesOfClass(MistHeron.class, this.getBoundingBox().inflate(FLOCK), h -> h != this && !h.flying())) {
			other.startle(level, from);
		}
	}

	private void cry(final ServerLevel level) {
		level.playSound(null, this.getX(), this.getEyeY(), this.getZ(), SoundEvents.FOX_SCREECH, this.getSoundSource(), 2.0F, 0.55F + this.random.nextFloat() * 0.1F);
		NoiseService.hear(level, this.position(), CRY);
		for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, this.getBoundingBox().inflate(CRY))) {
			BestiaryService.met(player, this);
		}
	}

	@Override
	public void aiStep() {
		super.aiStep();
		if (!this.flying()) {
			return;
		}
		this.flight++;
		// a few heavy beats to clear the ground, then a long low glide away into the mist
		double rise = this.flight < 30 ? 0.12 : this.flight < 80 ? 0.03 : 0.0;
		Vec3 want = this.away.scale(Math.min(0.42, 0.1 + this.flight * 0.01)).add(0.0, rise, 0.0);
		this.setDeltaMovement(this.getDeltaMovement().scale(0.7).add(want.scale(0.3)));
		Vec3 move = this.getDeltaMovement();
		if (move.horizontalDistanceSqr() > 1.0E-4) {
			float yaw = (float) (Mth.atan2(move.z, move.x) * Mth.RAD_TO_DEG) - 90.0F;
			this.setYRot(yaw);
			this.yBodyRot = yaw;
			this.yHeadRot = yaw;
		}
		if (!this.level().isClientSide() && this.flight > FLIGHT_TICKS) {
			this.discard();
		}
	}

	@Override
	public void travel(final Vec3 input) {
		if (this.flying()) {
			this.move(MoverType.SELF, this.getDeltaMovement());
			return;
		}
		super.travel(input);
	}

	/** Struck and still alive, it goes up crying; brought down at once before it cried, it makes no sound. */
	@Override
	public boolean hurtServer(final ServerLevel level, final DamageSource source, final float amount) {
		boolean wasFlying = this.flying();
		boolean hurt = super.hurtServer(level, source, amount);
		if (!hurt) {
			return false;
		}
		if (this.isAlive()) {
			Entity by = source.getEntity();
			this.startle(level, by != null ? by.position() : this.position());
		} else if (!wasFlying && source.getEntity() instanceof ServerPlayer hunter) {
			BestiaryService.met(hunter, this);
			AchievementService.grant(hunter, Achievement.SILENT_HERON);
		}
		return true;
	}

	@Override
	public boolean causeFallDamage(final double distance, final float multiplier, final DamageSource source) {
		return false;
	}

	@Override
	protected void checkFallDamage(final double y, final boolean onGround, final BlockState state, final BlockPos pos) {
	}

	@Override
	public boolean removeWhenFarAway(final double distance) {
		return distance > 64.0 * 64.0;
	}

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return null;
	}

	@Override
	protected SoundEvent getHurtSound(final DamageSource source) {
		return SoundEvents.PARROT_HURT;
	}

	@Override
	protected @Nullable SoundEvent getDeathSound() {
		// brought down before it cried, it falls without a sound
		return this.flying() ? SoundEvents.PARROT_DEATH : null;
	}

	@Override
	public float getVoicePitch() {
		return 0.6F + this.random.nextFloat() * 0.1F;
	}

	@Override
	protected void readAdditionalSaveData(final net.minecraft.world.level.storage.ValueInput input) {
		super.readAdditionalSaveData(input);
		// one put away in the middle of its flight comes down again
		this.setNoGravity(false);
	}

	/** How far through its wingbeat it is, for the model. */
	public int flightTicks() {
		return this.flight;
	}
}
