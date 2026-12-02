package life.shizune.mistinn.shore;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * 霜殼寄居蟹: a shore crab of the frostsilver coast, only ever met round a hunter of the frostsilver edition, that wears
 * a cracked old bell furred with frost as its shell. It lies dug into the ground with only the frosted bell showing,
 * and comes up when a hunter walks too close. Its great claw's grip is cold: the hunter it catches is slowed and
 * starts to freeze. Struck from the front it takes the blow on its bell, which rings and turns most of it; struck from
 * behind, where the bell is open to its soft body, it takes it all. Left alone a while, it digs itself in again.
 */
public class RimeHermit extends Monster {
	/** How close a hunter must come to a dug-in hermit before it comes up. */
	public static final double WAKES = 3.5;
	/** How far the ring of its bell carries when a blow lands on it. */
	public static final double RUNG = 20.0;
	/** How much of a blow its bell turns, struck from in front. */
	public static final float GUARD = 0.65F;
	/** How wide its front is, in degrees either side of where it faces. */
	public static final float FRONT = 70.0F;
	/** How long its grip slows, and how much frost it leaves. */
	public static final int GRIP_TICKS = 60;
	public static final int FROST = 90;
	/** How long it waits with no one to fight before it digs in again. */
	private static final int DIGS_IN = 200;
	/** How long its coming up takes, for the model. */
	public static final int EMERGE_TICKS = 12;
	/** How long a strike of its great claw takes, for the model. */
	private static final int STRIKE_TICKS = 8;
	private static final byte STRIKE_EVENT = 4;

	private static final EntityDataAccessor<Boolean> DATA_BURIED = SynchedEntityData.defineId(RimeHermit.class, EntityDataSerializers.BOOLEAN);

	private int idle;
	private int struckAt = -100;
	/** When it last came up, by its own count on each side, for the model; long since, for one first seen already up. */
	private int upAt = -EMERGE_TICKS;

	public RimeHermit(final EntityType<? extends RimeHermit> type, final Level level) {
		super(type, level);
		this.xpReward = 6;
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Monster.createMonsterAttributes()
			.add(Attributes.MAX_HEALTH, 16.0)
			.add(Attributes.ARMOR, 4.0)
			.add(Attributes.ATTACK_DAMAGE, 3.0)
			.add(Attributes.MOVEMENT_SPEED, 0.22)
			.add(Attributes.KNOCKBACK_RESISTANCE, 0.6)
			.add(Attributes.FOLLOW_RANGE, 16.0);
	}

	@Override
	protected void defineSynchedData(final SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(DATA_BURIED, true);
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15, false) {
			@Override
			public boolean canUse() {
				return !RimeHermit.this.buried() && super.canUse();
			}

			@Override
			public boolean canContinueToUse() {
				return !RimeHermit.this.buried() && super.canContinueToUse();
			}
		});
		this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8) {
			@Override
			public boolean canUse() {
				return !RimeHermit.this.buried() && super.canUse();
			}
		});
		this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F) {
			@Override
			public boolean canUse() {
				return !RimeHermit.this.buried() && super.canUse();
			}
		});
		this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
		this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true) {
			@Override
			public boolean canUse() {
				return !RimeHermit.this.buried() && super.canUse();
			}
		});
	}

	/** Whether it lies dug in, only its bell showing. */
	public boolean buried() {
		return this.entityData.get(DATA_BURIED);
	}

	/** How far it has come up out of the ground, 0 dug in to 1 up, for the model. */
	public float up(final float partialTicks) {
		if (this.buried()) {
			return 0.0F;
		}
		return Mth.clamp((this.tickCount + partialTicks - this.upAt) / EMERGE_TICKS, 0.0F, 1.0F);
	}

	/** It comes up out of the ground, throwing up what it lay in. */
	public void emerge() {
		if (!this.buried()) {
			return;
		}
		this.entityData.set(DATA_BURIED, false);
		this.idle = 0;
		if (this.level() instanceof ServerLevel level) {
			BlockState under = level.getBlockState(this.blockPosition().below());
			level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, under), this.getX(), this.getY() + 0.2, this.getZ(), 24, 0.4, 0.1, 0.4, 0.1);
			level.sendParticles(ParticleTypes.SNOWFLAKE, this.getX(), this.getY() + 0.5, this.getZ(), 10, 0.4, 0.3, 0.4, 0.02);
			level.playSound(null, this.blockPosition(), SoundEvents.BELL_BLOCK, this.getSoundSource(), 0.5F, 0.6F);
		}
	}

	/** It digs itself in again where it stands. */
	public void digIn() {
		this.entityData.set(DATA_BURIED, true);
		this.setTarget(null);
		this.getNavigation().stop();
		if (this.level() instanceof ServerLevel level) {
			BlockState under = level.getBlockState(this.blockPosition().below());
			level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, under), this.getX(), this.getY() + 0.2, this.getZ(), 16, 0.4, 0.1, 0.4, 0.05);
		}
	}

	@Override
	protected void customServerAiStep(final ServerLevel level) {
		super.customServerAiStep(level);
		if (this.buried()) {
			this.setDeltaMovement(0.0, this.getDeltaMovement().y, 0.0);
			Player near = level.getNearestPlayer(this, WAKES);
			if (near != null && !near.isSpectator() && !near.isCreative()) {
				this.emerge();
				this.setTarget(near);
			}
			return;
		}
		if (this.getTarget() == null) {
			if (++this.idle > DIGS_IN && this.onGround()) {
				this.digIn();
			}
		} else {
			this.idle = 0;
		}
	}

	/** Whether a blow from where its source stands comes at its front, where the bell turns it. */
	public boolean fromFront(final DamageSource source) {
		Vec3 from = source.getSourcePosition();
		if (from == null) {
			return false;
		}
		Vec3 to = from.subtract(this.position());
		if (to.horizontalDistanceSqr() < 1.0E-4) {
			return false;
		}
		float towards = (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90.0F;
		return Math.abs(Mth.wrapDegrees(towards - this.yBodyRot)) <= FRONT;
	}

	@Override
	public boolean hurtServer(final ServerLevel level, final DamageSource source, final float amount) {
		boolean wasBuried = this.buried();
		if (wasBuried) {
			this.emerge();
		}
		float taken = amount;
		if (!wasBuried && this.fromFront(source)) {
			taken = amount * (1.0F - GUARD);
			level.playSound(null, this.blockPosition(), SoundEvents.BELL_BLOCK, this.getSoundSource(), 0.8F, 1.3F + this.random.nextFloat() * 0.2F);
			level.sendParticles(ParticleTypes.SNOWFLAKE, this.getX(), this.getY() + 0.6, this.getZ(), 6, 0.3, 0.3, 0.3, 0.05);
			// and the ring carries: what hunts by ear in the fog comes to see what was struck
			life.shizune.mistinn.enemy.NoiseService.hear(level, this.position(), RUNG);
		} else if (!wasBuried && source.getEntity() instanceof net.minecraft.server.level.ServerPlayer hunter) {
			// round the back, where the bell leaves it bare
			life.shizune.mistinn.achievement.AchievementService.grant(hunter, life.shizune.mistinn.achievement.Achievement.BELL_BEHIND);
		}
		return super.hurtServer(level, source, taken);
	}

	/** Its grip is cold: the hunter is slowed and starts to freeze. */
	@Override
	public boolean doHurtTarget(final ServerLevel level, final Entity target) {
		boolean hit = super.doHurtTarget(level, target);
		if (hit) {
			level.broadcastEntityEvent(this, STRIKE_EVENT);
		}
		if (hit && target instanceof LivingEntity living) {
			living.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, GRIP_TICKS, 1, false, true), this);
			living.setTicksFrozen(Math.min(living.getTicksRequiredToFreeze() + 40, living.getTicksFrozen() + FROST));
		}
		return hit;
	}

	@Override
	public void onSyncedDataUpdated(final EntityDataAccessor<?> accessor) {
		super.onSyncedDataUpdated(accessor);
		// each side marks the moment by its own count; a hermit first seen already up is drawn up
		if (DATA_BURIED.equals(accessor) && !this.buried() && this.tickCount > 0) {
			this.upAt = this.tickCount;
		}
	}

	@Override
	public void handleEntityEvent(final byte id) {
		if (id == STRIKE_EVENT) {
			this.struckAt = this.tickCount;
		} else {
			super.handleEntityEvent(id);
		}
	}

	/** How far through a strike its great claw is, 0 at rest, for the model. */
	public float strike(final float partialTicks) {
		float t = (this.tickCount + partialTicks - this.struckAt) / STRIKE_TICKS;
		return t >= 0.0F && t <= 1.0F ? t : 0.0F;
	}

	@Override
	public boolean isPushable() {
		return !this.buried() && super.isPushable();
	}

	@Override
	public boolean canFreeze() {
		return false;
	}

	@Override
	protected void addAdditionalSaveData(final ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putBoolean("buried", this.buried());
	}

	@Override
	protected void readAdditionalSaveData(final ValueInput input) {
		super.readAdditionalSaveData(input);
		this.entityData.set(DATA_BURIED, input.getBooleanOr("buried", true));
	}

	@Override
	protected SoundEvent getAmbientSound() {
		return this.buried() ? null : SoundEvents.SILVERFISH_AMBIENT;
	}

	@Override
	protected SoundEvent getHurtSound(final DamageSource source) {
		return SoundEvents.SILVERFISH_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.SILVERFISH_DEATH;
	}

	@Override
	protected void playStepSound(final BlockPos pos, final BlockState state) {
		this.playSound(SoundEvents.SILVERFISH_STEP, 0.15F, 0.7F);
	}

	@Override
	public float getVoicePitch() {
		return 0.7F + this.random.nextFloat() * 0.1F;
	}

	@Override
	public boolean removeWhenFarAway(final double distance) {
		return distance > 64.0 * 64.0;
	}
}
