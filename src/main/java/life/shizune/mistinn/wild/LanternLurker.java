package life.shizune.mistinn.wild;

import java.util.EnumSet;
import life.shizune.mistinn.registry.MistinnBlocks;
import life.shizune.mistinn.registry.MistinnSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.AmphibiousPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 燈誘鯢, the lantern lurker: a giant salamander of the lantern fens that lies in the black pools with only its back awash and
 * a glowing pod hung on a stalk in front of its mouth, one more of the low teal lights the toads carry over the fen. It does not
 * hunt far. It waits. A hunter who comes within a few blocks of the light is met by the jaws under it: it surges out of the
 * water, bites, and drags its prey toward the pool. On land it is slow, and soon goes back to the water to wait again.
 * Its light does not hop or sway as a toad's does, and bubbles rise where it lies.
 */
public class LanternLurker extends Monster {
	/** How near a hunter comes to the light before it strikes. */
	public static final double AMBUSH = 4.5;
	/** On a night of lights, when its lamp is lost among the others, it dares further. */
	public static final double AMBUSH_WISPS = 6.5;
	/** How long it holds still, jaws parting, before it lunges: the moment a hunter has to step back. */
	public static final int WIND_UP = 12;
	/** How long a lunge lasts, and how long between two. */
	public static final int LUNGE = 14;
	public static final int LUNGE_EVERY = 50;
	/** How long it keeps after a hunter on land before it goes back to the water. */
	public static final int PATIENCE = 160;
	private static final EntityDataAccessor<Integer> DATA_LUNGE = SynchedEntityData.defineId(LanternLurker.class, EntityDataSerializers.INT);

	private int lungeWait;
	private boolean bit;
	private int ashore;
	private float jawO;
	private float jaw;

	public LanternLurker(final EntityType<? extends LanternLurker> type, final Level level) {
		super(type, level);
		this.xpReward = 8;
		this.setPathfindingMalus(PathType.WATER, 0.0F);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Monster.createMonsterAttributes()
			.add(Attributes.MAX_HEALTH, 30.0)
			.add(Attributes.ARMOR, 2.0)
			.add(Attributes.MOVEMENT_SPEED, 0.17)
			.add(Attributes.ATTACK_DAMAGE, 6.0)
			.add(Attributes.KNOCKBACK_RESISTANCE, 0.4)
			.add(Attributes.FOLLOW_RANGE, 16.0);
	}

	@Override
	protected PathNavigation createNavigation(final Level level) {
		return new AmphibiousPathNavigation(this, level);
	}

	@Override
	protected void defineSynchedData(final SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(DATA_LUNGE, 0);
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(1, new HuntGoal());
		this.goalSelector.addGoal(2, new BackToWaterGoal());
		this.goalSelector.addGoal(3, new WaitGoal());
		this.targetSelector.addGoal(1, new HurtByTargetGoal(this) {
			@Override
			public boolean canContinueToUse() {
				// once it has given the chase up, the old blow does not call it back
				return LanternLurker.this.getTarget() != null && super.canContinueToUse();
			}
		});
		// only one who comes close to the light
		this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false,
			(target, level) -> target.distanceToSqr(this) < this.ambush() * this.ambush()));
	}

	/** How near a hunter must come to the light now. */
	public double ambush() {
		return this.level() instanceof ServerLevel level && WispNight.raging(level, this.getX(), this.getZ()) ? AMBUSH_WISPS : AMBUSH;
	}

	// ── The lunge ─────────────────────────────────────────────────

	/** Whether it is surging at its prey now. */
	public boolean lunging() {
		return this.entityData.get(DATA_LUNGE) > 0;
	}

	/** Whether it is gathering itself to lunge: still, its light dead still, its jaws parting. */
	public boolean windingUp() {
		return this.entityData.get(DATA_LUNGE) < 0;
	}

	/** How wide its jaws are open, 0 shut to 1 gaping, between ticks. */
	public float jaw(final float partial) {
		return Mth.lerp(partial, this.jawO, this.jaw);
	}

	/** It surges out at a place, jaws first. */
	public void lunge(final Vec3 toward) {
		Vec3 flat = toward.subtract(this.position()).multiply(1.0, 0.0, 1.0);
		Vec3 go = flat.lengthSqr() < 1.0E-4 ? Vec3.ZERO : flat.normalize().scale(Math.min(1.1, 0.35 + flat.length() * 0.15));
		this.setDeltaMovement(go.x, this.isInWater() ? 0.45 : 0.3, go.z);
		this.setYRot((float) (Mth.atan2(go.z, go.x) * Mth.RAD_TO_DEG) - 90.0F);
		this.yBodyRot = this.getYRot();
		this.yHeadRot = this.getYRot();
		this.entityData.set(DATA_LUNGE, LUNGE);
		this.bit = false;
		if (this.level() instanceof ServerLevel level) {
			if (this.isInWater()) {
				level.sendParticles(ParticleTypes.SPLASH, this.getX(), this.getY() + 0.5, this.getZ(), 40, 0.7, 0.2, 0.7, 0.3);
			}
			level.playSound(null, this, MistinnSounds.LANTERN_LURKER_LUNGE, SoundSource.HOSTILE, 1.4F, 0.9F + this.random.nextFloat() * 0.2F);
		}
	}

	@Override
	public boolean doHurtTarget(final ServerLevel level, final net.minecraft.world.entity.Entity target) {
		boolean hit = super.doHurtTarget(level, target);
		if (hit && target instanceof LivingEntity prey) {
			// it drags its prey toward the water it came from
			Vec3 pull = this.position().subtract(prey.position()).multiply(1.0, 0.0, 1.0);
			if (pull.lengthSqr() > 1.0E-4) {
				pull = pull.normalize().scale(0.55);
				prey.push(pull.x, 0.1, pull.z);
				prey.syncVelocity = true;
			}
			prey.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 1), this);
			level.playSound(null, this, SoundEvents.FOX_BITE, SoundSource.HOSTILE, 1.3F, 0.55F);
		}
		return hit;
	}

	@Override
	protected void customServerAiStep(final ServerLevel level) {
		super.customServerAiStep(level);
		int lunge = this.entityData.get(DATA_LUNGE);
		if (lunge < 0) {
			// gathering itself: once the wind-up runs out, it goes for wherever its prey stands now
			LivingEntity prey = this.getTarget();
			if (prey == null) {
				this.entityData.set(DATA_LUNGE, 0);
			} else if (lunge <= -WIND_UP) {
				this.lunge(prey.position());
				this.lungeWait = LUNGE_EVERY;
			} else {
				this.entityData.set(DATA_LUNGE, lunge - 1);
			}
		} else if (lunge > 0) {
			this.entityData.set(DATA_LUNGE, lunge - 1);
			LivingEntity prey = this.getTarget();
			if (!this.bit && prey != null && this.getBoundingBox().inflate(0.5).intersects(prey.getBoundingBox())) {
				this.bit = true;
				this.doHurtTarget(level, prey);
			}
		}
		if (this.lungeWait > 0) {
			this.lungeWait--;
		}
		this.ashore = this.isInWater() ? 0 : this.ashore + 1;
		// it gives up a chase on land soon, and one that has gone far
		LivingEntity prey = this.getTarget();
		if (prey != null && (this.ashore > PATIENCE || this.distanceToSqr(prey) > 16.0 * 16.0)) {
			this.setTarget(null);
		}
	}

	@Override
	public void tick() {
		super.tick();
		// it lies with only its back awash: deeper than that, it rises
		if (!this.level().isClientSide() && !this.lunging() && this.getFluidHeight(FluidTags.WATER) > 0.55) {
			Vec3 motion = this.getDeltaMovement();
			this.setDeltaMovement(motion.x, Math.min(0.06, motion.y + 0.03), motion.z);
		}
		this.jawO = this.jaw;
		boolean open = this.lunging() || this.windingUp();
		this.jaw = Mth.approach(this.jaw, open ? 1.0F : 0.0F, open ? 0.35F : 0.1F);
		// bubbles rise where it lies: the tell a toad's light never has
		if (this.level().isClientSide() && this.isInWater() && this.random.nextInt(12) == 0) {
			this.level().addParticle(ParticleTypes.BUBBLE, this.getX() + (this.random.nextFloat() - 0.5) * 0.8, this.getY() + 0.3,
				this.getZ() + (this.random.nextFloat() - 0.5) * 0.8, 0.0, 0.08, 0.0);
		}
	}

	@Override
	public boolean checkSpawnObstruction(final LevelReader level) {
		// it is meant to come in water: only solid blocks and other bodies stand in its way
		return level.isUnobstructed(this);
	}

	@Override
	public boolean canBreatheUnderwater() {
		return true;
	}

	@Override
	public boolean isPushedByFluid() {
		return false;
	}

	@Override
	public boolean causeFallDamage(final double distance, final float multiplier, final DamageSource source) {
		return false;
	}

	/** It surges at a hunter who came near, and keeps after them a little way on land. */
	private final class HuntGoal extends Goal {
		HuntGoal() {
			this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK, Goal.Flag.JUMP));
		}

		@Override
		public boolean canUse() {
			LivingEntity prey = LanternLurker.this.getTarget();
			return prey != null && prey.isAlive() && !(prey instanceof Player player && (player.isCreative() || player.isSpectator()));
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}

		@Override
		public void tick() {
			LanternLurker self = LanternLurker.this;
			LivingEntity prey = self.getTarget();
			if (prey == null || self.lunging()) {
				return;
			}
			self.getLookControl().setLookAt(prey, 30.0F, 30.0F);
			if (self.windingUp()) {
				self.getNavigation().stop();
				return;
			}
			if (self.distanceTo(prey) < self.ambush() && self.lungeWait <= 0 && (self.onGround() || self.isInWater())) {
				self.getNavigation().stop();
				self.entityData.set(DATA_LUNGE, -1);
				return;
			}
			if (self.tickCount % 5 == 0 || self.getNavigation().isDone()) {
				self.getNavigation().moveTo(prey, 1.2);
			}
		}
	}

	/** Out of the water with nothing to hunt, it crawls back to the nearest pool. */
	private final class BackToWaterGoal extends Goal {
		private @Nullable BlockPos pool;
		private int left;

		BackToWaterGoal() {
			this.setFlags(EnumSet.of(Goal.Flag.MOVE));
		}

		@Override
		public boolean canUse() {
			LanternLurker self = LanternLurker.this;
			if (self.isInWater() || self.getTarget() != null) {
				return false;
			}
			this.pool = nearestWater(self.level(), self.blockPosition(), 10);
			return this.pool != null;
		}

		@Override
		public boolean canContinueToUse() {
			return !LanternLurker.this.isInWater() && LanternLurker.this.getTarget() == null && this.pool != null && this.left > 0;
		}

		@Override
		public void start() {
			BlockPos to = this.pool;
			this.left = 200;
			if (to != null) {
				LanternLurker.this.getNavigation().moveTo(to.getX() + 0.5, to.getY(), to.getZ() + 0.5, 1.0);
			}
		}

		@Override
		public void tick() {
			this.left--;
			BlockPos to = this.pool;
			if (to == null) {
				return;
			}
			LanternLurker self = LanternLurker.this;
			Vec3 into = new Vec3(to.getX() + 0.5 - self.getX(), 0.0, to.getZ() + 0.5 - self.getZ());
			// paths end at the edge of the water: the last steps it slides straight in
			if (self.getNavigation().isDone() || into.lengthSqr() < 2.5 * 2.5) {
				self.getNavigation().stop();
				if (into.lengthSqr() > 1.0E-4) {
					Vec3 push = into.normalize().scale(0.06);
					self.setDeltaMovement(self.getDeltaMovement().add(push.x, 0.0, push.z));
				}
				self.getLookControl().setLookAt(to.getX() + 0.5, to.getY(), to.getZ() + 0.5);
			}
		}
	}

	/** In the water with nothing to hunt, it lies still under its light. */
	private final class WaitGoal extends Goal {
		WaitGoal() {
			this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.JUMP));
		}

		@Override
		public boolean canUse() {
			return LanternLurker.this.isInWater() && LanternLurker.this.getTarget() == null;
		}

		@Override
		public void start() {
			LanternLurker.this.getNavigation().stop();
		}
	}

	/**
	 * The nearest open water within a reach. Water with water all round it comes first: it is wider than one block, and a
	 * single block at the edge would leave it lying across the bank above the water.
	 */
	static @Nullable BlockPos nearestWater(final Level level, final BlockPos from, final int reach) {
		BlockPos best = null;
		double bestDistance = Double.MAX_VALUE;
		for (BlockPos at : BlockPos.betweenClosed(from.offset(-reach, -2, -reach), from.offset(reach, 2, reach))) {
			if (level.getFluidState(at).is(FluidTags.WATER) && level.getBlockState(at.above()).isAir()) {
				boolean open = level.getFluidState(at.north()).is(FluidTags.WATER) && level.getFluidState(at.south()).is(FluidTags.WATER)
					&& level.getFluidState(at.east()).is(FluidTags.WATER) && level.getFluidState(at.west()).is(FluidTags.WATER);
				double distance = at.distSqr(from) + (open ? 0.0 : 1000.0);
				if (distance < bestDistance) {
					bestDistance = distance;
					best = at.immutable();
				}
			}
		}
		return best;
	}

	/** Where one may come of itself: in the fen's still pools, over peat or more water. */
	public static boolean checkSpawnRules(final EntityType<LanternLurker> type, final ServerLevelAccessor level, final EntitySpawnReason reason,
		final BlockPos pos, final RandomSource random) {
		if (level.getDifficulty() == Difficulty.PEACEFUL || !level.getFluidState(pos).is(FluidTags.WATER)) {
			return false;
		}
		BlockPos below = pos.below();
		return level.getBlockState(below).is(MistinnBlocks.FEN_PEAT) || level.getFluidState(below).is(FluidTags.WATER)
			|| reason == EntitySpawnReason.SPAWNER || reason == EntitySpawnReason.SPAWN_ITEM_USE;
	}

	// ── The voice ─────────────────────────────────────────────────

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		// it waits in silence
		return null;
	}

	@Override
	protected SoundEvent getHurtSound(final DamageSource source) {
		return MistinnSounds.LANTERN_LURKER_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return MistinnSounds.LANTERN_LURKER_DEATH;
	}

	@Override
	public float getVoicePitch() {
		return 0.9F + this.random.nextFloat() * 0.2F;
	}
}
