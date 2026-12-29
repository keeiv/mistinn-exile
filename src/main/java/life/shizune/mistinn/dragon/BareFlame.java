package life.shizune.mistinn.dragon;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** A flame that is counted among the living only so that a blade can find it: nothing else that is done to a creature is done to it. */
abstract class BareFlame extends LivingEntity {
	/** Who last swung where it was about to be, which way, and when. */
	@Nullable LivingEntity struckBy;
	Vec3 struckWay = Vec3.ZERO;
	int struckAt = -100;

	BareFlame(final EntityType<? extends BareFlame> type, final Level level) {
		super(type, level);
		this.setNoGravity(true);
	}

	/** Someone swings where it is about to be: kept for a moment. */
	final void meant(final LivingEntity by, final Vec3 look) {
		this.struckBy = by;
		this.struckWay = look;
		this.struckAt = this.tickCount;
	}

	/** Goes on by this much, facing the way it goes. */
	final void go(final Vec3 step) {
		this.setDeltaMovement(step);
		this.setPos(this.position().add(step));
		this.setYRot((float) (Mth.atan2(-step.x, step.z) * Mth.RAD_TO_DEG));
	}

	/** Where the way from here to there runs into something solid. */
	final @Nullable Vec3 wall(final ServerLevel level, final Vec3 from, final Vec3 to) {
		HitResult hit = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
		return hit.getType() == HitResult.Type.MISS ? null : hit.getLocation();
	}

	/** Whoever it runs into on this stretch of its way, but for the dragon and its other lamps. */
	final @Nullable LivingEntity met(final ServerLevel level, final Vec3 from, final Vec3 to) {
		LivingEntity first = null;
		double nearest = Double.MAX_VALUE;
		for (LivingEntity each : level.getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(1.0), DragonBlows::harms)) {
			if (each instanceof DragonAlly ally && !ally.shields() && this instanceof GhostFire fire && fire.huntersOwn()) {
				continue;
			}
			AABB box = each.getBoundingBox().inflate(0.35);
			Vec3 at = box.contains(from) ? from : box.clip(from, to).orElse(null);
			if (at != null && at.distanceToSqr(from) < nearest) {
				nearest = at.distanceToSqr(from);
				first = each;
			}
		}
		return first;
	}

	final void say(final SoundEvent sound) {
		this.level().playSound(null, this.getX(), this.getY(), this.getZ(), sound, SoundSource.HOSTILE, 1.0F, 1.0F);
	}

	/** Nothing pushes it, draws it, poisons it or hurts it but a hand. */
	@Override
	public boolean isPushable() {
		return false;
	}

	@Override
	protected void doPush(final Entity entity) {
	}

	@Override
	public boolean isAffectedByPotions() {
		return false;
	}

	@Override
	public boolean canBeSeenAsEnemy() {
		return false;
	}

	@Override
	public boolean causeFallDamage(final double distance, final float multiplier, final DamageSource source) {
		return false;
	}

	@Override
	public boolean fireImmune() {
		return true;
	}

	@Override
	public HumanoidArm getMainArm() {
		return HumanoidArm.RIGHT;
	}

	@Override
	protected void addAdditionalSaveData(final ValueOutput output) {
	}

	@Override
	protected void readAdditionalSaveData(final ValueInput input) {
	}
}
