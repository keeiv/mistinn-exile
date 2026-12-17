package life.shizune.mistinn.terra;

import java.util.EnumSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Its fight: walk at its quarry, slam close in, charge from afar. */
final class GateSentryFight extends Goal {
	private final GateSentry self;

	GateSentryFight(final GateSentry self) {
		this.self = self;
		this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK, Goal.Flag.JUMP));
	}

	@Override
	public boolean canUse() {
		if (this.self.dormant() || this.self.move() == GateSentry.Move.WAKING) {
			return false;
		}
		LivingEntity quarry = this.self.getTarget();
		return this.self.move() != GateSentry.Move.NONE || quarry != null && quarry.isAlive() && this.self.fair(quarry);
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void stop() {
		this.self.getNavigation().stop();
	}

	@Override
	public void tick() {
		if (!(this.self.level() instanceof ServerLevel level)) {
			return;
		}
		LivingEntity quarry = this.self.getTarget();
		switch (this.self.move()) {
			case NONE -> this.close(level, quarry);
			case SLAM_WINDUP -> {
				this.self.hold();
				if (quarry != null) {
					this.self.face(quarry.position(), GateSentry.TURN_WINDUP);
				}
				if (--this.self.moveTimer <= 0) {
					this.self.slam(level);
				}
			}
			case SLAM -> {
				this.self.hold();
				if (--this.self.moveTimer <= 0) {
					this.self.begin(GateSentry.Move.RECOVER, GateSentry.RECOVER);
					level.playSound(null, this.self.getX(), this.self.getY(), this.self.getZ(), SoundEvents.FIRE_EXTINGUISH, SoundSource.HOSTILE, 0.8F, 0.6F);
				}
			}
			case RECOVER, STUCK -> {
				this.self.hold();
				if (--this.self.moveTimer <= 0) {
					this.self.begin(GateSentry.Move.NONE, 0);
					this.self.slamWait = 10;
				}
			}
			case RUSH_WINDUP -> {
				this.self.hold();
				this.self.turn((float) (Mth.atan2(this.self.rush.z, this.self.rush.x) * Mth.RAD_TO_DEG) - 90.0F, 30.0F);
				if (--this.self.moveTimer <= 0) {
					this.self.begin(GateSentry.Move.RUSH, GateSentry.RUSH);
					level.playSound(null, this.self.getX(), this.self.getY(), this.self.getZ(), SoundEvents.PISTON_EXTEND, SoundSource.HOSTILE, 1.4F, 0.4F);
				}
			}
			case RUSH -> this.run(level);
			default -> this.self.begin(GateSentry.Move.NONE, 0);
		}
	}

	/** Walking at its quarry, until it is near enough to slam or far enough to charge. */
	private void close(final ServerLevel level, final @Nullable LivingEntity quarry) {
		if (quarry == null || !quarry.isAlive()) {
			return;
		}
		this.self.getLookControl().setLookAt(quarry, 25.0F, 25.0F);
		double gap = this.self.gap(quarry);
		Vec3 toward = GateSentry.flat(quarry.position().subtract(this.self.position()));
		double ahead = this.self.facing().dot(toward);
		if (gap <= GateSentry.SLAM_REACH && ahead > 0.5 && this.self.slamWait <= 0) {
			this.self.hold();
			this.self.begin(GateSentry.Move.SLAM_WINDUP, GateSentry.SLAM_WINDUP);
			level.playSound(null, this.self.getX(), this.self.getY(), this.self.getZ(), SoundEvents.PISTON_CONTRACT, SoundSource.HOSTILE, 1.3F, 0.5F);
			level.playSound(null, this.self.getX(), this.self.getY(), this.self.getZ(), SoundEvents.BEACON_POWER_SELECT, SoundSource.HOSTILE, 1.0F, 1.6F);
			return;
		}
		if (this.self.rushWait <= 0 && gap >= GateSentry.RUSH_MIN && gap <= GateSentry.RUSH_MAX && Math.abs(quarry.getY() - this.self.getY()) < 2.0 && this.self.hasLineOfSight(quarry)) {
			this.self.hold();
			this.self.rush = toward;
			this.self.begin(GateSentry.Move.RUSH_WINDUP, GateSentry.RUSH_WINDUP);
			this.self.rushWait = GateSentry.RUSH_EVERY + this.self.getRandom().nextInt(GateSentry.RUSH_EVERY / 2);
			level.playSound(null, this.self.getX(), this.self.getY(), this.self.getZ(), SoundEvents.FIRE_EXTINGUISH, SoundSource.HOSTILE, 1.2F, 0.5F);
			level.playSound(null, this.self.getX(), this.self.getY(), this.self.getZ(), SoundEvents.BEACON_POWER_SELECT, SoundSource.HOSTILE, 1.0F, 1.2F);
			this.self.steam(level, 10);
			return;
		}
		if (gap > GateSentry.SLAM_REACH - 0.8) {
			if (this.self.tickCount % 8 == 0 || this.self.getNavigation().isDone()) {
				this.self.getNavigation().moveTo(quarry, 1.0);
			}
		} else {
			this.self.hold();
			this.self.face(quarry.position(), GateSentry.TURN);
		}
	}

	/** The charge, straight on: whatever it meets is struck and thrown; a wall stops it. */
	private void run(final ServerLevel level) {
		this.self.getNavigation().stop();
		this.self.setDeltaMovement(this.self.rush.x * GateSentry.RUSH_SPEED, this.self.getDeltaMovement().y, this.self.rush.z * GateSentry.RUSH_SPEED);
		for (LivingEntity hit : level.getEntitiesOfClass(LivingEntity.class, this.self.getBoundingBox().inflate(0.4), this.self::fair)) {
			this.self.strike(level, hit, this.self.blow() * GateSentry.RUSH_SHARE, this.self.rush.scale(1.1).add(0.0, 0.5, 0.0), false);
		}
		if (this.self.tickCount % 3 == 0) {
			level.playSound(null, this.self.getX(), this.self.getY(), this.self.getZ(), SoundEvents.IRON_GOLEM_STEP, SoundSource.HOSTILE, 1.2F, 0.5F);
		}
		if (this.self.horizontalCollision && this.self.moveTimer < GateSentry.RUSH - 2) {
			this.self.stuck(level);
			return;
		}
		if (--this.self.moveTimer <= 0) {
			this.self.begin(GateSentry.Move.RECOVER, GateSentry.RUSH_RECOVER);
		}
	}
}
