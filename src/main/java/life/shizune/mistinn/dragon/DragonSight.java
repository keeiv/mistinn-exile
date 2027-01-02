package life.shizune.mistinn.dragon;

import life.shizune.mistinn.boss.PlayerAction;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * How things stand as it makes up its mind: where it is and which way it faces, and in that frame where the one it is minding
 * stands and goes, how near its body that is, and how much room there is behind them. Taken once, so that all it weighs is
 * weighed against the same moment.
 */
record DragonSight(DragonQuarry foe, long time, Vec3 feet, float yaw, DragonGuess.Stand stand, double near, double wall, double room, Vec3 middle, double reach) {
	/** Its spine, from the root of its tail to its breast, and how thick it is about that. */
	private static final double BACK = -7.0;
	private static final double FRONT = 10.0;
	private static final double THICK = 2.4;

	static DragonSight of(final WhiteDragon dragon, final DragonQuarry foe, final DragonField field, final long time) {
		Vec3 feet = dragon.position();
		float yaw = dragon.getYRot();
		Vec3 now = foe.at(time, 0);
		double[] at = local(feet, yaw, now);
		Vec3 going = foe.going().scale(20.0);
		// a line or a roll is over before anything it does now can fall
		double carries = foe.does(PlayerAction.TOW) || foe.does(PlayerAction.ROLL) ? 0.25 : 1.0;
		double[] way = local(Vec3.ZERO, yaw, going);
		double[] off = off(at[0], at[1]);
		return new DragonSight(foe, time, feet, yaw, new DragonGuess.Stand(at[0], at[1], way[0] * carries, way[1] * carries, off[0], off[1], foe.busy()), off[2], field.wall(now), field.room(feet),
			field.middle(), field.reach());
	}

	/** The way straight off its body from somebody who stands here, and how far they are from it. */
	static double[] off(final double x, final double z) {
		double along = Math.clamp(z, BACK, FRONT);
		double dz = z - along;
		double far = Math.sqrt(x * x + dz * dz);
		return far < 0.05 ? new double[] {0.0, 1.0, 0.0} : new double[] {x / far, dz / far, Math.max(0.0, far - THICK)};
	}

	/** A place in the world, to its left and ahead of it, for something that stands here and faces this way. */
	static double[] local(final Vec3 feet, final float yaw, final Vec3 at) {
		double sin = Math.sin(yaw * Mth.DEG_TO_RAD);
		double cos = Math.cos(yaw * Mth.DEG_TO_RAD);
		double dx = at.x - feet.x;
		double dz = at.z - feet.z;
		return new double[] {dx * cos + dz * sin, dz * cos - dx * sin};
	}

	/** A place of this frame, in the world. */
	Vec3 world(final double x, final double z) {
		return SaltFire.from(this.feet, this.yaw, x, z);
	}

	/** Whether somebody could stand here: it is on this side of the wall. */
	boolean inside(final double x, final double z) {
		return this.world(x, z).subtract(this.middle).horizontalDistance() < this.reach - 0.8;
	}

	/** Straight off its body from where they stand, in the world. */
	Vec3 away() {
		return SaltFire.from(Vec3.ZERO, this.yaw, this.stand.awayX(), this.stand.awayZ());
	}

	double far() {
		return Math.hypot(this.stand.x(), this.stand.z());
	}

	/** How far round to its left they are, in degrees; less than nothing to its right. */
	double round() {
		return Math.toDegrees(Math.atan2(this.stand.x(), this.stand.z()));
	}

	/** Where it turns to face them: where they will be by the time anything it did could come to them, the further off the further on. */
	double[] ahead() {
		double soon = Math.clamp((this.far() - 9.0) / 11.0, 0.0, 1.6);
		return new double[] {this.stand.x() + this.stand.vx() * soon, this.stand.z() + this.stand.vz() * soon};
	}

	/** How far round to its left that is, in degrees. */
	double leads() {
		double[] at = this.ahead();
		return Math.toDegrees(Math.atan2(at[0], at[1]));
	}

	boolean pressed() {
		return this.foe.pressed(this.time);
	}
}
