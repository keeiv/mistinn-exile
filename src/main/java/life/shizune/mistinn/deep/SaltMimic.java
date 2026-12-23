package life.shizune.mistinn.deep;

import life.shizune.mistinn.achievement.Achievement;
import life.shizune.mistinn.achievement.AchievementService;
import life.shizune.mistinn.bestiary.BestiaryService;
import life.shizune.mistinn.registry.MistinnBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 鹽偽蜥: a long low lizard of the Salt Embers whose back grows salt like the floor round it. It lies flat and still
 * among the salt stalks, and all a careless hunter sees of it is a little cluster of white spikes. Walk up on it and it
 * rises and bites; creep by crouching and it lets you pass close. Its bite crusts the wound with salt, stiffening the
 * hunter. It does not stand and fight: after a bite it scurries off across the salt and lies down again somewhere else,
 * one more cluster of spikes among many. Struck before it stirs, it takes the blow on its soft flank, not its crest.
 */
public class SaltMimic extends Monster {
	/** How close a hunter walking, or creeping up crouched, comes before it rises. */
	public static final double WAKES = 4.5;
	public static final double CREEP_WAKES = 1.8;
	/** How much more a blow does that lands before it stirs. */
	public static final float UNAWARE = 2.0F;
	/** How long its bite stiffens a hunter. */
	public static final int STIFF_TICKS = 80;
	/** How far it runs off after a bite before it lies down again. */
	public static final int RUN_NEAR = 6;
	public static final int RUN_FAR = 11;
	/** How long it waits with no one to bite before it lies down where it stands. */
	private static final int SETTLES = 160;
	/** How long its rising takes, for the model. */
	public static final int RISE_TICKS = 8;
	private static final byte BITE_EVENT = 4;
	private static final int BITE_TICKS = 6;

	private static final EntityDataAccessor<Boolean> DATA_HIDDEN = SynchedEntityData.defineId(SaltMimic.class, EntityDataSerializers.BOOLEAN);

	private int idle;
	private @Nullable Vec3 runTo;
	private int running;
	private int bitAt = -100;
	/** When it last rose, by its own count on each side, for the model. */
	private int roseAt = -RISE_TICKS;

	public SaltMimic(final EntityType<? extends SaltMimic> type, final Level level) {
		super(type, level);
		this.xpReward = 7;
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Monster.createMonsterAttributes()
			.add(Attributes.MAX_HEALTH, 18.0)
			.add(Attributes.ARMOR, 2.0)
			.add(Attributes.ATTACK_DAMAGE, 5.0)
			.add(Attributes.MOVEMENT_SPEED, 0.3)
			.add(Attributes.FOLLOW_RANGE, 14.0);
	}

	@Override
	protected void defineSynchedData(final SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(DATA_HIDDEN, true);
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.3, false) {
			@Override
			public boolean canUse() {
				return SaltMimic.this.hunting() && super.canUse();
			}

			@Override
			public boolean canContinueToUse() {
				return SaltMimic.this.hunting() && super.canContinueToUse();
			}

			/** Letting go of a chase drops the path; the way it runs off after a bite is not to go with it. */
			@Override
			public void stop() {
				super.stop();
				Vec3 to = SaltMimic.this.runTo;
				if (to != null) {
					SaltMimic.this.getNavigation().moveTo(to.x, to.y, to.z, 1.6);
				}
			}
		});
		this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F) {
			@Override
			public boolean canUse() {
				return SaltMimic.this.hunting() && super.canUse();
			}
		});
		this.targetSelector.addGoal(1, new HurtByTargetGoal(this) {
			@Override
			public boolean canUse() {
				return SaltMimic.this.hunting() && super.canUse();
			}
		});
		this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true) {
			@Override
			public boolean canUse() {
				return SaltMimic.this.hunting() && super.canUse();
			}
		});
	}

	/** Whether it lies flat and still, looking like the salt round it. */
	public boolean hidden() {
		return this.entityData.get(DATA_HIDDEN);
	}

	/** Whether it is up and after someone: not hidden, and not running off to hide. */
	public boolean hunting() {
		return !this.hidden() && this.runTo == null;
	}

	/** How close this hunter, as they move now, comes before it rises; 0 for one it pays no mind. */
	public static double wakes(final Player hunter) {
		if (hunter.isSpectator() || hunter.isCreative()) {
			return 0.0;
		}
		return hunter.isCrouching() ? CREEP_WAKES : WAKES;
	}

	/** How far it has risen, 0 lying flat to 1 up, for the model. */
	public float risen(final float partialTicks) {
		if (this.hidden()) {
			return 0.0F;
		}
		return Mth.clamp((this.tickCount + partialTicks - this.roseAt) / RISE_TICKS, 0.0F, 1.0F);
	}

	/** It rises with a crack of salt, after whoever woke it. */
	public void rise(final @Nullable LivingEntity at) {
		if (!this.hidden()) {
			return;
		}
		this.entityData.set(DATA_HIDDEN, false);
		this.idle = 0;
		this.runTo = null;
		if (at != null) {
			this.setTarget(at);
		}
		if (this.level() instanceof ServerLevel level) {
			BlockState salt = MistinnBlocks.SALT_STALK.defaultBlockState();
			level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, salt), this.getX(), this.getY() + 0.4, this.getZ(), 20, 0.5, 0.2, 0.5, 0.1);
			level.playSound(null, this.blockPosition(), SoundEvents.AMETHYST_CLUSTER_BREAK, this.getSoundSource(), 1.0F, 0.6F);
			for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, this.getBoundingBox().inflate(16.0))) {
				BestiaryService.met(player, this);
			}
		}
	}

	/** It lies down flat where it stands. */
	public void hide() {
		this.entityData.set(DATA_HIDDEN, true);
		this.setTarget(null);
		this.runTo = null;
		this.getNavigation().stop();
		this.playSound(SoundEvents.AMETHYST_BLOCK_STEP, 0.6F, 0.5F);
	}

	@Override
	protected void customServerAiStep(final ServerLevel level) {
		super.customServerAiStep(level);
		if (this.hidden()) {
			this.setDeltaMovement(0.0, this.getDeltaMovement().y, 0.0);
			if (this.tickCount % 4 == 0) {
				for (Player hunter : level.players()) {
					double wakes = wakes(hunter);
					if (wakes > 0.0 && hunter.distanceToSqr(this) < wakes * wakes) {
						this.rise(hunter);
						return;
					}
				}
			}
			return;
		}
		if (this.runTo != null) {
			// off across the salt to lie down somewhere new
			if (++this.running > 100 || this.position().distanceToSqr(this.runTo) < 2.0 || this.getNavigation().isDone()) {
				if (this.onGround()) {
					this.hide();
				}
			}
			return;
		}
		if (this.getTarget() == null) {
			if (++this.idle > SETTLES && this.onGround()) {
				this.hide();
			}
		} else {
			this.idle = 0;
		}
	}

	/** After a bite it runs off, away from the one it bit, to hide again. */
	private void runOff(final Entity from) {
		Vec3 away = this.position().subtract(from.position());
		away = new Vec3(away.x, 0.0, away.z);
		if (away.lengthSqr() < 1.0E-4) {
			away = new Vec3(1.0, 0.0, 0.0);
		}
		float turn = (this.random.nextFloat() - 0.5F) * 1.6F;
		away = away.normalize().yRot(turn).scale(RUN_NEAR + this.random.nextInt(RUN_FAR - RUN_NEAR + 1));
		Vec3 to = this.position().add(away);
		this.setTarget(null);
		this.runTo = to;
		this.running = 0;
		this.getNavigation().moveTo(to.x, to.y, to.z, 1.6);
	}

	/** Its bite crusts the wound with salt: the hunter stiffens. Then it is off. */
	@Override
	public boolean doHurtTarget(final ServerLevel level, final Entity target) {
		boolean hit = super.doHurtTarget(level, target);
		if (hit) {
			level.broadcastEntityEvent(this, BITE_EVENT);
			if (target instanceof LivingEntity living) {
				living.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, STIFF_TICKS, 1, false, true), this);
				living.addEffect(new MobEffectInstance(MobEffects.MINING_FATIGUE, STIFF_TICKS, 0, false, true), this);
				level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, MistinnBlocks.SALT_CRUST.defaultBlockState()),
					target.getX(), target.getY() + 1.0, target.getZ(), 12, 0.3, 0.4, 0.3, 0.05);
			}
			this.runOff(target);
		}
		return hit;
	}

	/** Struck before it stirs, the blow lands on its soft flank; it rises, and the hunter who saw through it is marked. */
	@Override
	public boolean hurtServer(final ServerLevel level, final DamageSource source, final float amount) {
		boolean wasHidden = this.hidden();
		float taken = wasHidden ? amount * UNAWARE : amount;
		if (wasHidden && source.getEntity() instanceof ServerPlayer hunter) {
			BestiaryService.met(hunter, this);
			AchievementService.grant(hunter, Achievement.SEEN_THROUGH);
		}
		boolean hurt = super.hurtServer(level, source, taken);
		if (hurt && this.isAlive()) {
			this.rise(source.getEntity() instanceof LivingEntity by ? by : null);
		}
		return hurt;
	}

	@Override
	public void onSyncedDataUpdated(final EntityDataAccessor<?> accessor) {
		super.onSyncedDataUpdated(accessor);
		// each side marks the moment by its own count; one first seen already up is drawn up
		if (DATA_HIDDEN.equals(accessor) && !this.hidden() && this.tickCount > 0) {
			this.roseAt = this.tickCount;
		}
	}

	@Override
	public void handleEntityEvent(final byte id) {
		if (id == BITE_EVENT) {
			this.bitAt = this.tickCount;
		} else {
			super.handleEntityEvent(id);
		}
	}

	/** How far through a bite its jaw is, 0 at rest, for the model. */
	public float bite(final float partialTicks) {
		float t = (this.tickCount + partialTicks - this.bitAt) / BITE_TICKS;
		return t >= 0.0F && t <= 1.0F ? t : 0.0F;
	}

	@Override
	public boolean isPushable() {
		return !this.hidden() && super.isPushable();
	}

	@Override
	public boolean fireImmune() {
		return true;
	}

	@Override
	protected void addAdditionalSaveData(final ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putBoolean("hidden", this.hidden());
	}

	@Override
	protected void readAdditionalSaveData(final ValueInput input) {
		super.readAdditionalSaveData(input);
		this.entityData.set(DATA_HIDDEN, input.getBooleanOr("hidden", true));
	}

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return this.hidden() ? null : SoundEvents.AMETHYST_BLOCK_CHIME;
	}

	@Override
	protected SoundEvent getHurtSound(final DamageSource source) {
		return SoundEvents.AMETHYST_BLOCK_HIT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.AMETHYST_CLUSTER_BREAK;
	}

	@Override
	protected void playStepSound(final BlockPos pos, final BlockState state) {
		this.playSound(SoundEvents.AMETHYST_BLOCK_STEP, 0.2F, 0.6F);
	}

	@Override
	public float getVoicePitch() {
		return 0.5F + this.random.nextFloat() * 0.15F;
	}

	@Override
	public boolean removeWhenFarAway(final double distance) {
		return distance > 64.0 * 64.0;
	}
}
