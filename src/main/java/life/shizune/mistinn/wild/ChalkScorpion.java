package life.shizune.mistinn.wild;

import java.util.EnumSet;
import life.shizune.mistinn.registry.MistinnBlocks;
import life.shizune.mistinn.registry.MistinnSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 堊蠍, the chalk scorpion: a scorpion the size of a large dog that clings flat against the side of a chalk spire, two to
 * eight blocks up, its plates banded pale chalk and ochre so that, still, it is one more stripe of the pillar. It does not
 * hunt. It waits for a hunter to walk under it. Then grit trickles down the pillar for about a second, and it drops: beside
 * the hunter, not on them, and it takes a moment to gather itself on landing. On the ground it fights with its pincers and
 * now and then its sting, which poisons for a few seconds; on the ochre grit its white body is plain to see. When it has
 * lost its prey it goes back to a pillar and climbs. By night it does not wait: the scorpions come down off the pillars
 * and roam the grit, noticing a hunter from much further off; but under the moon their pale plates glow faintly, and
 * they can be seen coming.
 */
public class ChalkScorpion extends Monster {
	/** How near, along the ground, a hunter passes under it before it notices them. */
	public static final double REACH = 3.5;
	/** How long the grit trickles before it lets go: the moment a hunter has to look up or step away. */
	public static final int WARNING = 22;
	/** How long it gathers itself on landing before it can strike. */
	public static final int LANDING = 10;
	/** How high up a spire it waits, at least and at most. */
	public static final int LOWEST = 2;
	public static final int HIGHEST = 8;
	/** How long it keeps after prey that has not touched it, nor been touched, before it gives up. */
	public static final int PATIENCE = 300;
	/** Every so many blows the sting comes over instead of a pincer. */
	public static final int STING_EVERY = 3;
	/** How far off it notices a hunter by night, roaming the grit. */
	public static final double PROWL = 18.0;
	private static final double CLIMB = 0.1;
	private static final EntityDataAccessor<Integer> DATA_CLING = SynchedEntityData.defineId(ChalkScorpion.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> DATA_DROP = SynchedEntityData.defineId(ChalkScorpion.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> DATA_STRIKE = SynchedEntityData.defineId(ChalkScorpion.class, EntityDataSerializers.INT);

	private double climbTo;
	private boolean falling;
	private int landing;
	private int blows;
	private int lastContact;
	private int idle;
	/** Whether a dust storm blows over it (looked at once a second, server side). */
	private boolean storm;
	private @Nullable Player prey;

	public ChalkScorpion(final EntityType<? extends ChalkScorpion> type, final Level level) {
		super(type, level);
		this.xpReward = 7;
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Monster.createMonsterAttributes()
			.add(Attributes.MAX_HEALTH, 22.0)
			.add(Attributes.ARMOR, 4.0)
			.add(Attributes.MOVEMENT_SPEED, 0.3)
			.add(Attributes.ATTACK_DAMAGE, 4.0)
			.add(Attributes.FOLLOW_RANGE, 20.0);
	}

	@Override
	protected void defineSynchedData(final SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(DATA_CLING, -1);
		builder.define(DATA_DROP, 0);
		builder.define(DATA_STRIKE, 0);
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(1, new FightGoal());
		this.goalSelector.addGoal(2, new ClimbGoal());
		// by night it is down off its pillar and roams the grit
		this.goalSelector.addGoal(3, new WaterAvoidingRandomStrollGoal(this, 0.9) {
			@Override
			public boolean canUse() {
				return ChalkScorpion.this.prowling() && super.canUse();
			}
		});
		this.targetSelector.addGoal(1, new HurtByTargetGoal(this) {
			@Override
			public boolean canContinueToUse() {
				return ChalkScorpion.this.getTarget() != null && super.canContinueToUse();
			}
		});
		// on the ground, out in the open, it goes for whoever is near (further by night); on a pillar it only waits
		this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false,
			(target, level) -> !this.clinging() && target.distanceToSqr(this) < this.notices() * this.notices()));
	}

	// ── On the pillar ─────────────────────────────────────────────

	/** Which way the wall it clings to lies from it, or null when it is off the wall. */
	public @Nullable Direction wall() {
		int side = this.entityData.get(DATA_CLING);
		return side < 0 ? null : Direction.from2DDataValue(side);
	}

	/** Whether it is on a pillar's side, waiting or climbing. */
	public boolean clinging() {
		return this.entityData.get(DATA_CLING) >= 0;
	}

	/** Whether grit is trickling down from it: it is about to let go. */
	public boolean warning() {
		return this.entityData.get(DATA_DROP) < 0;
	}

	/** How far along its warning is, 0 to 1. */
	public float warned() {
		return Math.min(1.0F, -this.entityData.get(DATA_DROP) / (float) WARNING);
	}

	/** The blow it is striking now: positive a pincer, negative the sting, counting down to 0. */
	public int strike() {
		return this.entityData.get(DATA_STRIKE);
	}

	/** Whether a block is the chalk of a spire, that it hides against. */
	public static boolean chalk(final BlockState state) {
		return state.is(MistinnBlocks.CHALK_STONE) || state.is(MistinnBlocks.BANDED_CHALK);
	}

	/** Sets it flat against the wall that lies {@code toWall} of {@code foot}, at height {@code y}, to climb to {@code to}. */
	public void clingTo(final BlockPos foot, final Direction toWall, final double y, final double to) {
		double off = 0.5 - this.getBbWidth() / 2.0 - 0.02;
		this.snapTo(foot.getX() + 0.5 + toWall.getStepX() * off, y, foot.getZ() + 0.5 + toWall.getStepZ() * off, toWall.toYRot(), 0.0F);
		this.setYHeadRot(toWall.toYRot());
		this.yBodyRot = toWall.toYRot();
		this.entityData.set(DATA_CLING, toWall.get2DDataValue());
		this.entityData.set(DATA_DROP, 0);
		this.climbTo = to;
		this.setNoGravity(true);
		this.setDeltaMovement(Vec3.ZERO);
		this.getNavigation().stop();
		this.falling = false;
	}

	/** Lets go of the wall: toward prey if it has some, straight down if not. */
	public void letGo(final @Nullable LivingEntity toward) {
		this.entityData.set(DATA_CLING, -1);
		this.entityData.set(DATA_DROP, 0);
		this.setNoGravity(false);
		this.falling = true;
		Vec3 go = Vec3.ZERO;
		if (toward != null) {
			// beside the hunter, not on them: aim for a spot a little short of where they stand
			Vec3 flat = toward.position().subtract(this.position()).multiply(1.0, 0.0, 1.0);
			double distance = Math.max(0.0, flat.length() - 0.9);
			double fall = Math.max(1.0, this.getY() - toward.getY());
			double ticks = Math.sqrt(2.0 * fall / 0.08);
			// horizontal speed in the air falls off by 0.91 a tick
			double speed = Math.min(0.6, distance * 0.09 / (1.0 - Math.pow(0.91, ticks)));
			go = flat.lengthSqr() < 1.0E-4 ? Vec3.ZERO : flat.normalize().scale(speed);
			this.setTarget(toward);
			this.lastContact = this.tickCount;
		}
		this.setDeltaMovement(go.x, 0.0, go.z);
	}

	/** Finds a spire near it and sets it straight on its side, as if it had climbed there long ago; false if none is near. */
	public boolean settle() {
		Spot spot = this.findSpot(12);
		if (spot == null) {
			return false;
		}
		this.clingTo(spot.foot(), spot.toWall(), spot.foot().getY() + spot.height(), spot.foot().getY() + spot.height());
		return true;
	}

	/** A place at a pillar's foot to climb from: the spot, the way to the wall, and how high to go. */
	record Spot(BlockPos foot, Direction toWall, int height) {
	}

	/** The nearest pillar side within reach, tall enough and clear in front, to climb; or null. */
	@Nullable Spot findSpot(final int reach) {
		Level level = this.level();
		BlockPos from = this.blockPosition();
		Spot best = null;
		double bestDistance = Double.MAX_VALUE;
		for (BlockPos foot : BlockPos.betweenClosed(from.offset(-reach, -3, -reach), from.offset(reach, 3, reach))) {
			// never reach into land not loaded: stocking a new chunk must not pull its neighbours in
			if (!level.isLoaded(foot) || !level.getBlockState(foot).isAir() || !level.getBlockState(foot.above()).isAir()
				|| level.getBlockState(foot.below()).isAir()) {
				continue;
			}
			for (Direction side : Direction.Plane.HORIZONTAL) {
				if (!level.isLoaded(foot.relative(side))) {
					continue;
				}
				int tall = 0;
				BlockPos.MutableBlockPos at = foot.relative(side).mutable();
				while (tall < HIGHEST + 2 && chalk(level.getBlockState(at))) {
					tall++;
					at.move(Direction.UP);
				}
				if (tall < LOWEST + 2) {
					continue;
				}
				int clear = 0;
				at.set(foot);
				while (clear < tall + 1 && level.getBlockState(at).getCollisionShape(level, at).isEmpty()) {
					clear++;
					at.move(Direction.UP);
				}
				int height = Math.min(Math.min(tall, clear) - 2, LOWEST + this.random.nextInt(HIGHEST - LOWEST + 1));
				if (height < LOWEST) {
					continue;
				}
				double distance = foot.distSqr(from) + this.random.nextDouble() * 4.0;
				if (distance < bestDistance) {
					bestDistance = distance;
					best = new Spot(foot.immutable(), side, height);
				}
			}
		}
		return best;
	}

	@Override
	public void tick() {
		super.tick();
		if (this.level().isClientSide()) {
			if (this.warning() && this.random.nextInt(2) == 0) {
				this.level().addParticle(new BlockParticleOption(ParticleTypes.FALLING_DUST, MistinnBlocks.CHALK_STONE.defaultBlockState()),
					this.getX() + (this.random.nextDouble() - 0.5) * 0.8, this.getY() + 0.2, this.getZ() + (this.random.nextDouble() - 0.5) * 0.8,
					0.0, 0.0, 0.0);
			}
			return;
		}
		Direction wall = this.wall();
		if (wall == null) {
			if (this.isNoGravity()) {
				this.setNoGravity(false);
			}
			return;
		}
		// it holds where it is; the wall gone from under it, it falls
		BlockPos behind = BlockPos.containing(this.getX() + wall.getStepX(), this.getY() + 0.3, this.getZ() + wall.getStepZ());
		if (!chalk(this.level().getBlockState(behind))) {
			this.letGo(null);
			return;
		}
		double y = this.getY();
		if (y < this.climbTo) {
			BlockPos head = BlockPos.containing(this.getX(), y + this.getBbHeight() + CLIMB, this.getZ());
			if (this.level().getBlockState(head).getCollisionShape(this.level(), head).isEmpty()) {
				y = Math.min(this.climbTo, y + CLIMB);
			} else {
				this.climbTo = y;
			}
		}
		this.setPos(this.getX(), y, this.getZ());
		this.setDeltaMovement(Vec3.ZERO);
		this.setYRot(wall.toYRot());
		this.yBodyRot = wall.toYRot();
		this.setYHeadRot(wall.toYRot());
	}

	@Override
	protected void customServerAiStep(final ServerLevel level) {
		super.customServerAiStep(level);
		if (this.tickCount % 20 == 0) {
			this.storm = DustStorm.raging(level, this.getX(), this.getZ());
		}
		int strike = this.entityData.get(DATA_STRIKE);
		if (strike != 0) {
			this.entityData.set(DATA_STRIKE, strike - Integer.signum(strike));
		}
		if (this.clinging()) {
			this.watch(level);
			return;
		}
		if (this.falling && this.onGround()) {
			this.falling = false;
			this.landing = LANDING;
			level.playSound(null, this, MistinnSounds.CHALK_SCORPION_DROP, SoundSource.HOSTILE, 1.2F, 0.9F + this.random.nextFloat() * 0.2F);
			level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, MistinnBlocks.OCHRE_GRIT.defaultBlockState()),
				this.getX(), this.getY() + 0.1, this.getZ(), 18, 0.4, 0.05, 0.4, 0.1);
		}
		if (this.landing > 0) {
			this.landing--;
		}
		LivingEntity target = this.getTarget();
		if (target == null) {
			this.idle++;
			return;
		}
		this.idle = 0;
		// prey that has gone far, or that it has not touched for a while, it lets be
		if (this.tickCount - this.lastContact > PATIENCE || this.distanceToSqr(target) > 14.0 * 14.0) {
			this.setTarget(null);
		}
	}

	@Override
	public void setTarget(final @Nullable LivingEntity target) {
		if (target != null && target != this.getTarget()) {
			this.lastContact = this.tickCount;
		}
		super.setTarget(target);
	}

	/** Whether it is night, or a dust storm hides it: down off the pillars, it roams the grit. */
	public boolean prowling() {
		return !this.level().isBrightOutside() || this.storm;
	}

	/** Whether it is night, when its shell catches the moon (a storm's dust dulls it). */
	public boolean glowing() {
		return !this.level().isBrightOutside();
	}

	/** How far off it notices a hunter on the ground: by night, out roaming, much further. */
	public double notices() {
		return this.prowling() ? PROWL : 10.0;
	}

	/** On the wall: waits for a hunter to pass under it, warns with grit, and lets go. */
	private void watch(final ServerLevel level) {
		int drop = this.entityData.get(DATA_DROP);
		if (drop < 0) {
			Player hunter = this.prey;
			if (hunter == null || !this.under(hunter, REACH + 2.5)) {
				// they stepped away: the grit stops
				this.entityData.set(DATA_DROP, 0);
				this.prey = null;
			} else if (drop <= -WARNING) {
				this.letGo(hunter);
				this.prey = null;
			} else {
				this.entityData.set(DATA_DROP, drop - 1);
			}
			return;
		}
		if (this.prowling() && this.tickCount % 20 == 0 && this.random.nextInt(6) == 0) {
			// night has come: it climbs down, one here and one there, to roam
			this.letGo(null);
			return;
		}
		if (this.getY() < this.climbTo - 0.01 || this.tickCount % 4 != 0) {
			return;
		}
		Player nearest = null;
		double best = Double.MAX_VALUE;
		for (Player hunter : level.getEntitiesOfClass(Player.class, new AABB(this.blockPosition()).inflate(REACH, HIGHEST + 3, REACH))) {
			double distance = this.distanceToSqr(hunter);
			if (this.under(hunter, REACH) && distance < best) {
				best = distance;
				nearest = hunter;
			}
		}
		if (nearest != null) {
			this.prey = nearest;
			this.entityData.set(DATA_DROP, -1);
			// in a dust storm the trickle of grit is lost in the wind's
			float loud = DustStorm.raging(level, this.getX(), this.getZ()) ? 0.35F : 1.0F;
			level.playSound(null, this.getX(), this.getY(), this.getZ(), MistinnSounds.CHALK_SCORPION_GRIT, SoundSource.HOSTILE, loud,
				0.9F + this.random.nextFloat() * 0.2F);
		}
	}

	/** Whether a hunter is under it: below it, within reach along the ground, and in its sight. */
	private boolean under(final Player hunter, final double reach) {
		if (!hunter.isAlive() || hunter.isCreative() || hunter.isSpectator()) {
			return false;
		}
		double below = this.getY() - hunter.getY();
		double dx = hunter.getX() - this.getX();
		double dz = hunter.getZ() - this.getZ();
		return below >= 1.0 && below <= HIGHEST + 3 && dx * dx + dz * dz <= reach * reach && this.hasLineOfSight(hunter);
	}

	@Override
	public boolean hurtServer(final ServerLevel level, final DamageSource source, final float amount) {
		boolean hurt = super.hurtServer(level, source, amount);
		if (hurt) {
			this.lastContact = this.tickCount;
			if (this.clinging()) {
				// struck on the wall, it drops at whoever struck it
				this.letGo(source.getEntity() instanceof LivingEntity attacker ? attacker : null);
			}
		}
		return hurt;
	}

	@Override
	public boolean doHurtTarget(final ServerLevel level, final Entity target) {
		boolean sting = ++this.blows % STING_EVERY == 0;
		boolean hit = super.doHurtTarget(level, target);
		if (hit) {
			this.lastContact = this.tickCount;
			if (sting && target instanceof LivingEntity prey) {
				prey.addEffect(new MobEffectInstance(MobEffects.POISON, 60, 0), this);
				level.playSound(null, this, MistinnSounds.CHALK_SCORPION_STING, SoundSource.HOSTILE, 1.0F, 0.9F + this.random.nextFloat() * 0.2F);
			}
		}
		this.entityData.set(DATA_STRIKE, sting ? -8 : 6);
		return hit;
	}

	@Override
	public boolean causeFallDamage(final double distance, final float multiplier, final DamageSource source) {
		return false;
	}

	@Override
	public boolean isPushable() {
		return !this.clinging() && super.isPushable();
	}

	@Override
	protected void addAdditionalSaveData(final ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putInt("wall", this.entityData.get(DATA_CLING));
		output.putDouble("climb_to", this.climbTo);
	}

	@Override
	protected void readAdditionalSaveData(final ValueInput input) {
		super.readAdditionalSaveData(input);
		this.entityData.set(DATA_CLING, input.getIntOr("wall", -1));
		this.climbTo = input.getDoubleOr("climb_to", this.getY());
	}

	@Override
	public float getWalkTargetValue(final net.minecraft.core.BlockPos pos, final net.minecraft.world.level.LevelReader level) {
		// day or night is the same to it, or it would never come by day
		return 0.0F;
	}

	/** Where one may come of itself: on the spires' grit and chalk, by day or night. */
	public static boolean checkSpawnRules(final EntityType<ChalkScorpion> type, final ServerLevelAccessor level, final EntitySpawnReason reason,
		final BlockPos pos, final RandomSource random) {
		BlockState ground = level.getBlockState(pos.below());
		return checkAnyLightMonsterSpawnRules(type, level, reason, pos, random)
			&& (ground.is(MistinnBlocks.OCHRE_GRIT) || chalk(ground) || reason == EntitySpawnReason.SPAWNER || reason == EntitySpawnReason.SPAWN_ITEM_USE);
	}

	/** It fights on the ground, once it has gathered itself from the drop. */
	private final class FightGoal extends MeleeAttackGoal {
		FightGoal() {
			super(ChalkScorpion.this, 1.2, false);
		}

		@Override
		public boolean canUse() {
			return !ChalkScorpion.this.clinging() && ChalkScorpion.this.landing <= 0 && super.canUse();
		}

		@Override
		public boolean canContinueToUse() {
			return !ChalkScorpion.this.clinging() && super.canContinueToUse();
		}
	}

	/** With nothing to fight, it walks to the nearest pillar and climbs it to wait again. */
	private final class ClimbGoal extends Goal {
		private @Nullable Spot spot;
		private int left;
		private int wait;

		ClimbGoal() {
			this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.JUMP));
		}

		@Override
		public boolean canUse() {
			ChalkScorpion self = ChalkScorpion.this;
			if (self.clinging() || self.prowling() || self.getTarget() != null || self.idle < 40 || !self.onGround()) {
				return false;
			}
			if (this.wait > 0) {
				this.wait--;
				return false;
			}
			this.spot = self.findSpot(10);
			if (this.spot == null) {
				this.wait = 100;
				return false;
			}
			return true;
		}

		@Override
		public boolean canContinueToUse() {
			ChalkScorpion self = ChalkScorpion.this;
			return this.spot != null && this.left > 0 && !self.clinging() && self.getTarget() == null;
		}

		@Override
		public void start() {
			this.left = 240;
			Spot to = this.spot;
			if (to != null) {
				ChalkScorpion.this.getNavigation().moveTo(to.foot().getX() + 0.5, to.foot().getY(), to.foot().getZ() + 0.5, 1.0);
			}
		}

		@Override
		public void stop() {
			if (this.left <= 0) {
				// could not reach it: try another later
				this.wait = 60;
			}
		}

		@Override
		public void tick() {
			this.left--;
			Spot to = this.spot;
			if (to == null) {
				return;
			}
			ChalkScorpion self = ChalkScorpion.this;
			double dx = to.foot().getX() + 0.5 - self.getX();
			double dz = to.foot().getZ() + 0.5 - self.getZ();
			double flat = dx * dx + dz * dz;
			if (flat < 0.7 * 0.7 || (self.getNavigation().isDone() && flat < 1.5 * 1.5)) {
				self.clingTo(to.foot(), to.toWall(), self.getY(), to.foot().getY() + to.height());
				self.level().playSound(null, self, SoundEvents.SPIDER_STEP, SoundSource.HOSTILE, 0.4F, 1.4F);
			} else if (self.getNavigation().isDone()) {
				self.getNavigation().moveTo(to.foot().getX() + 0.5, to.foot().getY(), to.foot().getZ() + 0.5, 1.0);
			}
		}
	}

	// ── The voice ─────────────────────────────────────────────────

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		// it waits in silence
		return null;
	}

	@Override
	protected SoundEvent getHurtSound(final DamageSource source) {
		return MistinnSounds.CHALK_SCORPION_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return MistinnSounds.CHALK_SCORPION_DEATH;
	}

	@Override
	protected void playStepSound(final BlockPos pos, final BlockState state) {
		this.playSound(SoundEvents.SPIDER_STEP, 0.3F, 1.3F);
	}

	@Override
	public float getVoicePitch() {
		return 0.9F + this.random.nextFloat() * 0.2F;
	}

	/** How far along a pincer blow (0 to 1) or the sting (0 to 1) is, for the model. */
	public float strikeProgress(final float partial) {
		int strike = this.strike();
		return strike == 0 ? 0.0F : Math.min(1.0F, 1.0F - (Math.abs(strike) - partial) / (strike > 0 ? 6.0F : 8.0F));
	}
}
