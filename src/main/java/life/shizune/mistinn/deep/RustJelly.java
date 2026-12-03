package life.shizune.mistinn.deep;

import life.shizune.mistinn.achievement.Achievement;
import life.shizune.mistinn.achievement.AchievementService;
import life.shizune.mistinn.bestiary.BestiaryService;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 鏽潮水母: a jellyfish of the Rust Reef that drifts slowly out over the void between the islands, as if the reef still
 * remembered the sea. Its bell is rust and copper with a dim lamp burning inside, and from its rim hang tendrils jointed
 * like chain. It means no harm and seeks no one, but a hunter who drifts or climbs into its tendrils is wound in them and
 * dragged down like an anchor: slowed, and pulled toward whatever lies below. Struck, it draws its tendrils up and rises
 * away. Brought down while its tendrils still hold a hunter, it lets go at once.
 */
public class RustJelly extends PathfinderMob {
	/** How far its tendrils hang below the bell, and how wide they reach. */
	public static final double REACH_DOWN = 1.6;
	public static final double REACH_WIDE = 0.7;
	/** How hard its tendrils pull a held hunter down each tick, and how long they keep a hunter slowed. */
	public static final double DRAG = 0.06;
	public static final int SLOW_TICKS = 40;
	/** How far it wanders from where it first drifted in, and how fast it drifts. */
	public static final double ROAM = 10.0;
	private static final double DRIFT = 0.007;
	/** How long it rises away after being struck. */
	private static final int FLEE_TICKS = 60;

	private static final EntityDataAccessor<Integer> DATA_HOLDING = SynchedEntityData.defineId(RustJelly.class, EntityDataSerializers.INT);

	private @Nullable Vec3 home;
	private @Nullable Vec3 toward;
	private int flee;

	public RustJelly(final EntityType<? extends RustJelly> type, final Level level) {
		super(type, level);
		this.xpReward = 4;
		this.setNoGravity(true);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return PathfinderMob.createMobAttributes()
			.add(Attributes.MAX_HEALTH, 12.0)
			.add(Attributes.MOVEMENT_SPEED, 0.1)
			.add(Attributes.KNOCKBACK_RESISTANCE, 0.3);
	}

	@Override
	protected void defineSynchedData(final SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(DATA_HOLDING, 0);
	}

	/** How many hunters its tendrils hold now. */
	public int holding() {
		return this.entityData.get(DATA_HOLDING);
	}

	/** Whether it is rising away after being struck, its tendrils drawn up. */
	public boolean fleeing() {
		return this.flee > 0;
	}

	/** The space its tendrils hang through, under the bell. */
	public AABB reach() {
		AABB bell = this.getBoundingBox();
		return new AABB(bell.minX - REACH_WIDE, bell.minY - REACH_DOWN, bell.minZ - REACH_WIDE, bell.maxX + REACH_WIDE, bell.minY + 0.4, bell.maxZ + REACH_WIDE);
	}

	@Override
	public void aiStep() {
		super.aiStep();
		// one held still (a photo, a display) neither drifts nor grasps
		if (this.level() instanceof ServerLevel level && !this.isNoAi()) {
			this.drift(level);
			this.grasp(level);
		}
		// it moves by its own drift, never by walking
		this.move(MoverType.SELF, this.getDeltaMovement());
		this.setDeltaMovement(this.getDeltaMovement().scale(0.9));
	}

	@Override
	public void travel(final Vec3 input) {
	}

	/** It drifts toward a point near where it first came, now and then choosing another; struck, it rises away. */
	private void drift(final ServerLevel level) {
		if (this.home == null) {
			this.home = this.position();
		}
		if (this.flee > 0) {
			this.flee--;
			this.setDeltaMovement(this.getDeltaMovement().add(0.0, 0.015, 0.0));
			return;
		}
		if (this.toward == null || this.position().distanceToSqr(this.toward) < 1.0 || this.random.nextInt(400) == 0) {
			float angle = this.random.nextFloat() * Mth.TWO_PI;
			double far = this.random.nextDouble() * ROAM;
			double y = this.home.y + (this.random.nextDouble() - 0.5) * 4.0;
			this.toward = new Vec3(this.home.x + Mth.cos(angle) * far, y, this.home.z + Mth.sin(angle) * far);
		}
		Vec3 to = this.toward.subtract(this.position());
		if (to.lengthSqr() > 1.0E-4) {
			// a slow pulse: it moves as its bell closes, then hangs
			double pulse = Math.max(0.0, Mth.sin(this.tickCount * 0.12F));
			Vec3 step = to.normalize().scale(DRIFT * pulse);
			if (!level.noCollision(this, this.getBoundingBox().move(step.scale(10.0)))) {
				this.toward = null;
				return;
			}
			this.setDeltaMovement(this.getDeltaMovement().add(step));
			float yaw = (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90.0F;
			this.setYRot(Mth.rotLerp(0.02F, this.getYRot(), yaw));
			this.yBodyRot = this.getYRot();
		}
	}

	/** Its tendrils wind round whoever is in them and drag them down. */
	private void grasp(final ServerLevel level) {
		if (this.fleeing()) {
			this.entityData.set(DATA_HOLDING, 0);
			return;
		}
		int held = 0;
		for (Player hunter : level.getEntitiesOfClass(Player.class, this.reach(), p -> p.isAlive() && !p.isSpectator() && !p.isCreative())) {
			held++;
			hunter.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, SLOW_TICKS, 2, false, true), this);
			hunter.removeEffect(MobEffects.SLOW_FALLING);
			hunter.removeEffect(MobEffects.LEVITATION);
			Vec3 motion = hunter.getDeltaMovement();
			hunter.setDeltaMovement(motion.x * 0.6, Math.min(motion.y, 0.0) - DRAG, motion.z * 0.6);
			hunter.syncVelocity = true;
			if (hunter instanceof ServerPlayer player && this.holding() == 0) {
				BestiaryService.met(player, this);
				level.playSound(null, hunter.blockPosition(), SoundEvents.CHAIN_PLACE, this.getSoundSource(), 1.0F, 0.6F);
			}
		}
		if (held > 0 && this.tickCount % 10 == 0) {
			level.playSound(null, this.blockPosition(), SoundEvents.CHAIN_STEP, this.getSoundSource(), 0.7F, 0.5F);
		}
		this.entityData.set(DATA_HOLDING, held);
	}

	/** Struck, it lets go, draws its tendrils up and rises away; brought down while it held the hunter, that is marked. */
	@Override
	public boolean hurtServer(final ServerLevel level, final DamageSource source, final float amount) {
		boolean holdingThem = source.getEntity() instanceof Player by && by.getBoundingBox().intersects(this.reach()) && !this.fleeing();
		boolean hurt = super.hurtServer(level, source, amount);
		if (!hurt) {
			return false;
		}
		if (!this.isAlive() && holdingThem && source.getEntity() instanceof ServerPlayer hunter) {
			BestiaryService.met(hunter, this);
			AchievementService.grant(hunter, Achievement.CHAIN_CUT);
		}
		this.flee = FLEE_TICKS;
		this.toward = null;
		level.sendParticles(ParticleTypes.WAX_OFF, this.getX(), this.getY() + 0.5, this.getZ(), 8, 0.3, 0.3, 0.3, 0.02);
		return true;
	}

	@Override
	public boolean isPushable() {
		return false;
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
		return distance > 72.0 * 72.0;
	}

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return SoundEvents.CONDUIT_AMBIENT_SHORT;
	}

	@Override
	public int getAmbientSoundInterval() {
		return 200;
	}

	@Override
	protected SoundEvent getHurtSound(final DamageSource source) {
		return SoundEvents.CHAIN_HIT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.CHAIN_BREAK;
	}

	@Override
	public float getVoicePitch() {
		return 0.5F + this.random.nextFloat() * 0.1F;
	}
}
