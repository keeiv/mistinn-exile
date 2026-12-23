package life.shizune.mistinn.terra;

import life.shizune.mistinn.registry.MistinnBlocks;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 晶龍: a wyvern of living crystal, with no flesh and no blood, that keeps the skies of a Terra
 * highland. It circles high, and when it has a quarry it wheels over it and stoops: down in a
 * swept-wing dive, a bite in passing, and up again to circle for the next. Left alone a while it
 * comes down to rest near where it first took the air, and rises again when someone comes.
 * <p>
 * Lifeless: poison and withering do nothing to it, nor does a fall. Shot and stab glance off its
 * facets; a greatsword or a hammer cracks them. It dies in a burst of crystal.
 */
public class CrystalDrake extends Monster {
	private static final EntityDataAccessor<Boolean> DATA_ALOFT = SynchedEntityData.defineId(CrystalDrake.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Boolean> DATA_SWOOP = SynchedEntityData.defineId(CrystalDrake.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Integer> DATA_BITE = SynchedEntityData.defineId(CrystalDrake.class, EntityDataSerializers.INT);

	/** How it moves at a circle and in a dive, in blocks a tick. */
	public static final double CIRCLE_SPEED = 0.55;
	public static final double SWOOP_SPEED = 0.95;
	/** How long between dives, at the least and the most. */
	public static final int DIVE_MIN = 60;
	public static final int DIVE_MAX = 110;
	/** How long it circles alone before coming down to rest, and how long it rests. */
	public static final int RESTLESS = 400;
	/** For tests: how long it circles alone before coming down. */
	public static int restless = RESTLESS;
	public static final int REST = 400;
	/** Damage it takes from shots and stabs, and from heavy blows. */
	public static final float GLANCE = 0.7F;
	public static final float CRACK = 1.3F;
	private static final int BITE_SHOWN = 10;
	/** After a dive, bitten or missed, how long it hangs low beating its wings before it climbs again: a blade's chance. */
	public static final int STALL = 24;
	/** No more than one comes of itself within this far of another, and only one try in this many. */
	public static final double ALONE = 80.0;
	public static final int SPAWN_ODDS = 12;
	private static final DustParticleOptions SHADOW = new DustParticleOptions(0x15141C, 1.8F);

	/** What it is doing. */
	public enum Mode {
		CIRCLE, SWOOP, LAND, REST
	}

	private Mode mode = Mode.CIRCLE;
	private @Nullable BlockPos home;
	private double angle;
	private double radius = 14.0;
	private boolean clockwise;
	private int timer = 40;
	private int alone;
	private Vec3 aim = Vec3.ZERO;
	private int shadows;
	private int bites;
	private int stall;
	private Vec3 stallAt = Vec3.ZERO;

	private float aloftO;
	private float aloft;
	private float swoopO;
	private float swoop;
	private float biteO;
	private float bite;

	public CrystalDrake(final EntityType<? extends CrystalDrake> type, final Level level) {
		super(type, level);
		this.xpReward = 14;
		this.setNoGravity(true);
		this.clockwise = this.random.nextBoolean();
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Monster.createMonsterAttributes()
			.add(Attributes.MAX_HEALTH, 40.0)
			.add(Attributes.ARMOR, 6.0)
			.add(Attributes.ATTACK_DAMAGE, 3.5)
			.add(Attributes.MOVEMENT_SPEED, 0.3)
			.add(Attributes.FLYING_SPEED, 0.6)
			.add(Attributes.FOLLOW_RANGE, 48.0)
			.add(Attributes.KNOCKBACK_RESISTANCE, 0.4);
	}

	@Override
	protected void defineSynchedData(final SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(DATA_ALOFT, true);
		builder.define(DATA_SWOOP, false);
		builder.define(DATA_BITE, 0);
	}

	@Override
	protected void registerGoals() {
		this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
		this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false));
	}

	// ── Flight ────────────────────────────────────────────────────

	public boolean isAloft() {
		return this.entityData.get(DATA_ALOFT);
	}

	public Mode mode() {
		return this.mode;
	}

	protected void setMode(final Mode next) {
		this.mode = next;
		this.entityData.set(DATA_SWOOP, next == Mode.SWOOP);
		boolean up = next != Mode.REST;
		this.entityData.set(DATA_ALOFT, up);
		this.setNoGravity(up);
	}

	@Override
	protected void customServerAiStep(final ServerLevel level) {
		super.customServerAiStep(level);
		if (this.home == null) {
			this.home = this.blockPosition();
		}
		LivingEntity target = this.getTarget();
		if (target != null && (!target.isAlive() || target.isSpectator() || target instanceof Player player && player.isCreative())) {
			this.setTarget(null);
			target = null;
		}
		this.alone = target == null ? this.alone + 1 : 0;
		this.timer--;
		if (this.grounded(level, target)) {
			this.abilities(level, target);
			return;
		}
		if (this.stall > 0) {
			// hanging low after its dive, wings beating, before it climbs
			this.stall--;
			this.aim = this.stallAt;
			this.steer(0.12);
			if (this.stall == 0) {
				this.climb();
			}
			this.abilities(level, target);
			return;
		}
		switch (this.mode) {
			case CIRCLE -> {
				Vec3 anchor = target != null ? target.position().add(0.0, this.over(), 0.0) : Vec3.atCenterOf(this.home).add(0.0, this.over() + 5.0, 0.0);
				this.angle += (this.clockwise ? 1.0 : -1.0) * CIRCLE_SPEED / this.radius;
				this.aim = anchor.add(Math.cos(this.angle) * this.radius, Math.sin(this.tickCount * 0.05) * 2.0, Math.sin(this.angle) * this.radius);
				if (target != null && this.timer <= 0 && this.hasLineOfSight(target) && !submerged(target)) {
					this.setMode(Mode.SWOOP);
					this.timer = 100;
					this.playSound(SoundEvents.PHANTOM_SWOOP, 2.0F, 1.4F);
					// a shriek of crystal heard where it means to strike, whichever way its quarry looks
					level.playSound(null, target.getX(), target.getY() + 2.0, target.getZ(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.HOSTILE, 1.6F, 1.8F);
				} else if (target == null && this.alone > restless) {
					this.setMode(Mode.LAND);
					BlockPos ground = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, this.home);
					this.aim = Vec3.atBottomCenterOf(ground);
				}
			}
			case SWOOP -> {
				if (target == null || submerged(target) || this.isInWater()) {
					// a creature of the air: it will not follow its quarry under water, and it pulls up off the surface
					this.climb();
				} else if (this.timer <= 0) {
					this.recoil();
				} else {
					this.aim = target.getEyePosition();
					if (this.tickCount % 2 == 0) {
						this.shadow(level, target);
					}
					if (this.getBoundingBox().inflate(0.8).intersects(target.getBoundingBox())) {
						this.doHurtTarget(level, target);
						// a bite, not a throw: whoever it bit stays on the ground
						Vec3 thrown = target.getDeltaMovement();
						target.setDeltaMovement(thrown.x * 0.5, Math.min(thrown.y, 0.1), thrown.z * 0.5);
						target.syncVelocity = true;
						this.entityData.set(DATA_BITE, BITE_SHOWN);
						this.bites++;
						this.recoil();
					}
				}
			}
			case LAND -> {
				if (target != null) {
					this.setMode(Mode.CIRCLE);
				} else if (this.onGround() || this.position().distanceTo(this.aim) < 1.5) {
					this.setMode(Mode.REST);
					this.timer = REST + this.random.nextInt(REST);
				}
			}
			case REST -> {
				if (target != null || this.timer <= 0 || this.getLastHurtByMob() != null && this.tickCount - this.getLastHurtByMobTimestamp() < 20) {
					this.alone = 0;
					this.setMode(Mode.CIRCLE);
					this.setDeltaMovement(this.getDeltaMovement().add(0.0, 0.6, 0.0));
					this.playSound(SoundEvents.ENDER_DRAGON_FLAP, 1.2F, 1.6F);
				}
			}
		}
		this.abilities(level, target);
		if (this.mode != Mode.REST) {
			this.steer(this.mode == Mode.SWOOP ? SWOOP_SPEED : this.mode == Mode.LAND ? 0.3 : CIRCLE_SPEED);
		}
	}

	/**
	 * Its shadow on the ground round its quarry as it comes down, darker and wider the nearer it
	 * is: the warning a hunter who is not looking up can still see.
	 */
	private void shadow(final ServerLevel level, final LivingEntity target) {
		BlockPos floor = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, target.blockPosition());
		double y = Math.abs(floor.getY() - target.getY()) < 3.0 ? floor.getY() + 0.1 : target.getY() + 0.1;
		float near = Mth.clamp(1.0F - this.distanceTo(target) / 24.0F, 0.0F, 1.0F);
		double reach = (0.6 + 1.4 * near) * Math.max(1.0, this.getBbWidth() / 1.6);
		int points = 10 + (int) (reach * 4);
		for (int i = 0; i < points; i++) {
			double angle = i * Math.PI * 2.0 / points;
			level.sendParticles(SHADOW, target.getX() + Math.cos(angle) * reach, y, target.getZ() + Math.sin(angle) * reach, 1, 0.0, 0.0, 0.0, 0.0);
		}
		level.sendParticles(SHADOW, target.getX(), y, target.getZ(), 2 + (int) (near * 6), reach * 0.4, 0.0, reach * 0.4, 0.0);
		this.shadows++;
	}

	/** How many times its shadow has fallen on a quarry, for tests. */
	public int shadows() {
		return this.shadows;
	}

	/** How many times it has bitten, for tests. */
	public int bites() {
		return this.bites;
	}

	/** Whether its quarry has gone under water, where a creature of the air does not dive. */
	public static boolean submerged(final LivingEntity target) {
		return target.isUnderWater();
	}

	/** How high over its quarry it circles. */
	protected double over() {
		return 9.0;
	}

	/** How wide it wheels, at the least. */
	protected double wheel() {
		return 10.0;
	}

	/**
	 * Whether it is about something of its own this moment instead of circling and diving (and
	 * has seen to its own moving): never, for a drake.
	 */
	protected boolean grounded(final ServerLevel level, final @Nullable LivingEntity target) {
		return false;
	}

	/** Whatever else it does each moment, beside flying and diving: nothing, for a drake. */
	protected void abilities(final ServerLevel level, final @Nullable LivingEntity target) {
	}

	/** The home it circles and comes back to rest at. */
	public void home(final BlockPos at) {
		this.home = at;
	}

	protected @Nullable BlockPos home() {
		return this.home;
	}

	/** Sets where it is flying to. */
	protected void aim(final Vec3 at) {
		this.aim = at;
	}

	/** Out of a dive it hangs low a moment, beating its wings, before it climbs (the elder climbs at once). */
	private void recoil() {
		if (this instanceof CrystalElder) {
			this.climb();
			return;
		}
		this.setMode(Mode.CIRCLE);
		this.stall = STALL;
		this.stallAt = this.position().add(this.getDeltaMovement().multiply(2.0, 0.0, 2.0)).add(0.0, 1.0, 0.0);
		this.setDeltaMovement(this.getDeltaMovement().scale(0.3));
		this.playSound(SoundEvents.ENDER_DRAGON_FLAP, 1.0F, 1.7F);
	}

	/** Whether it hangs low after a dive just now. */
	public boolean stalling() {
		return this.stall > 0;
	}

	/** Pulls up out of a dive and goes back to circling, a while before the next. */
	private void climb() {
		this.setMode(Mode.CIRCLE);
		this.timer = DIVE_MIN + this.random.nextInt(DIVE_MAX - DIVE_MIN);
		if (this.inSquall()) {
			// the squall stirs them: they come down again twice as soon
			this.timer /= 2;
		}
		this.radius = this.wheel() + this.random.nextDouble() * 8.0;
		this.angle = Math.atan2(this.getZ() - this.aim.z, this.getX() - this.aim.x);
		this.setDeltaMovement(this.getDeltaMovement().multiply(0.6, 0.0, 0.6).add(0.0, 0.5, 0.0));
	}

	/** Whether a crystal squall is blowing over the highland it keeps the sky of. */
	public boolean inSquall() {
		if (!(this.level() instanceof ServerLevel level)) {
			return false;
		}
		life.shizune.mistinn.domain.Domain domain = life.shizune.mistinn.domain.DomainService.at(level, this.getX(), this.getZ());
		if (domain == null || domain.kind() != life.shizune.mistinn.domain.Domain.Kind.TERRA) {
			return false;
		}
		Squall.Storm storm = Squall.storm(level.getServer(), domain.id());
		return storm != null && storm.stage(level.getGameTime()) == Squall.Stage.RAGING;
	}

	/** Turns its course towards where it is going, as a flyer does, not all at once. */
	protected void steer(final double speed) {
		Vec3 to = this.aim.subtract(this.position());
		if (to.lengthSqr() < 0.01) {
			return;
		}
		Vec3 want = to.normalize().scale(speed);
		Vec3 now = this.getDeltaMovement().scale(0.86).add(want.scale(0.14));
		this.setDeltaMovement(now);
		if (now.horizontalDistanceSqr() > 1.0E-4) {
			float yaw = (float) (Mth.atan2(now.z, now.x) * Mth.RAD_TO_DEG) - 90.0F;
			this.setYRot(Mth.approachDegrees(this.getYRot(), yaw, 12.0F));
			this.yBodyRot = this.getYRot();
			this.yHeadRot = this.getYRot();
		}
	}

	@Override
	public void tick() {
		super.tick();
		this.aloftO = this.aloft;
		this.swoopO = this.swoop;
		this.biteO = this.bite;
		this.aloft = Mth.approach(this.aloft, this.isAloft() ? 1.0F : 0.0F, 0.08F);
		this.swoop = Mth.approach(this.swoop, this.entityData.get(DATA_SWOOP) ? 1.0F : 0.0F, 0.12F);
		int biting = this.entityData.get(DATA_BITE);
		this.bite = biting > 0 ? Math.min(1.0F, this.bite + 0.35F) : Math.max(0.0F, this.bite - 0.15F);
		if (!this.level().isClientSide() && biting > 0) {
			this.entityData.set(DATA_BITE, biting - 1);
		}
		if (this.level().isClientSide() && this.isAloft() && this.tickCount % 19 == 0) {
			// a wingbeat, heard
			this.level().playLocalSound(this.getX(), this.getY(), this.getZ(), SoundEvents.ENDER_DRAGON_FLAP, SoundSource.HOSTILE, 0.5F,
				1.5F + this.random.nextFloat() * 0.2F, false);
		}
	}

	public float aloft(final float partial) {
		return Mth.lerp(partial, this.aloftO, this.aloft);
	}

	public float swoop(final float partial) {
		return Mth.lerp(partial, this.swoopO, this.swoop);
	}

	public float bite(final float partial) {
		return Mth.lerp(partial, this.biteO, this.bite);
	}

	// ── Lifeless ──────────────────────────────────────────────────

	@Override
	public boolean canBeAffected(final MobEffectInstance effect) {
		return !effect.is(MobEffects.POISON) && !effect.is(MobEffects.WITHER) && super.canBeAffected(effect);
	}

	@Override
	public boolean causeFallDamage(final double distance, final float multiplier, final DamageSource source) {
		return false;
	}

	@Override
	public boolean hurtServer(final ServerLevel level, final DamageSource source, final float amount) {
		return super.hurtServer(level, source, amount * facets(source));
	}

	/**
	 * How its facets take a blow: shots and spear thrusts glance off, greatswords and hammers crack
	 * them; a blade with an edge of crystal grit is not turned and bites deeper ({@link TillerTools#edge}).
	 */
	public static float facets(final DamageSource source) {
		return TillerTools.edge(source, bare(source));
	}

	/** How its facets take a blow from a bare blade, shot or fist. */
	private static float bare(final DamageSource source) {
		if (source.is(DamageTypeTags.IS_PROJECTILE)) {
			return GLANCE;
		}
		ItemStack weapon = source.getWeaponItem();
		WeaponStyle style = weapon == null ? null : WeaponStyle.of(weapon);
		if (style == WeaponStyle.CLEAVE || style == WeaponStyle.SMASH) {
			return CRACK;
		}
		return style == WeaponStyle.THRUST ? GLANCE : 1.0F;
	}

	@Override
	public void die(final DamageSource source) {
		super.die(source);
		if (source.getEntity() instanceof net.minecraft.server.level.ServerPlayer player) {
			life.shizune.mistinn.achievement.AchievementService.grant(player, life.shizune.mistinn.achievement.AchievementService.DRAKE_SHATTERED);
		}
		if (this.level() instanceof ServerLevel level) {
			level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, MistinnBlocks.LATTICE_CRYSTAL.defaultBlockState()),
				this.getX(), this.getY() + 1.0, this.getZ(), 80, 1.2, 0.8, 1.2, 0.2);
			level.sendParticles(ParticleTypes.END_ROD, this.getX(), this.getY() + 1.0, this.getZ(), 20, 0.8, 0.6, 0.8, 0.08);
			level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 2.0F, 0.6F);
		}
	}

	// ── Spawning ──────────────────────────────────────────────────

	/** How far from its crown an elder follows anyone: led further, it would leave the crown empty for good. */
	private static final double ELDER_KEEPS = 110.0;

	private boolean tooFar(final LivingEntity who) {
		return this instanceof CrystalElder && this.home != null && who.distanceToSqr(Vec3.atCenterOf(this.home)) > ELDER_KEEPS * ELDER_KEEPS;
	}

	@Override
	public void setTarget(final @Nullable LivingEntity target) {
		super.setTarget(target != null && this.tooFar(target) ? null : target);
	}

	@Override
	public @Nullable LivingEntity getTarget() {
		LivingEntity target = super.getTarget();
		return target != null && this.tooFar(target) ? null : target;
	}

	@Override
	public float getWalkTargetValue(final net.minecraft.core.BlockPos pos, final net.minecraft.world.level.LevelReader level) {
		// day or night is the same to it, or it would never come by day
		return 0.0F;
	}

	/** Where one may come of itself: under the open sky, now and then, and not where another already keeps the air. */
	public static boolean checkSpawnRules(final EntityType<CrystalDrake> type, final ServerLevelAccessor level, final EntitySpawnReason reason, final BlockPos pos,
		final RandomSource random) {
		if (reason != EntitySpawnReason.NATURAL && reason != EntitySpawnReason.CHUNK_GENERATION) {
			return true;
		}
		return level.canSeeSky(pos) && random.nextInt(SPAWN_ODDS) == 0 && level.getEntitiesOfClass(CrystalDrake.class, new AABB(pos).inflate(ALONE)).isEmpty();
	}

	// ── The voice ─────────────────────────────────────────────────

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return SoundEvents.AMETHYST_BLOCK_CHIME;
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
	public float getVoicePitch() {
		return 0.7F + this.random.nextFloat() * 0.2F;
	}

	@Override
	protected float getSoundVolume() {
		return 2.0F;
	}

	// ── Saving ────────────────────────────────────────────────────

	@Override
	protected void addAdditionalSaveData(final ValueOutput output) {
		super.addAdditionalSaveData(output);
		if (this.home != null) {
			output.putLong("home", this.home.asLong());
		}
		output.putBoolean("resting", this.mode == Mode.REST);
	}

	@Override
	protected void readAdditionalSaveData(final ValueInput input) {
		super.readAdditionalSaveData(input);
		long home = input.getLongOr("home", Long.MIN_VALUE);
		this.home = home == Long.MIN_VALUE ? null : BlockPos.of(home);
		this.setMode(input.getBooleanOr("resting", false) ? Mode.REST : Mode.CIRCLE);
	}
}
