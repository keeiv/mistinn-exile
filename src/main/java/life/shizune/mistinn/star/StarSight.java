package life.shizune.mistinn.star;

import life.shizune.mistinn.boss.PlayerAction;
import life.shizune.mistinn.boss.Response;
import life.shizune.mistinn.wits.Coming;
import life.shizune.mistinn.wits.Guess;
import life.shizune.mistinn.wits.Lie;
import life.shizune.mistinn.wits.Quarry;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * How things stand as it makes up its mind: where it is and which way it faces, in that frame where the hunter it is minding
 * stands and goes, how near its body that is, and how much room there is behind them. Taken once, so that all it weighs is
 * weighed against the same moment.
 */
record StarSight(Quarry foe, long time, Vec3 feet, float yaw, Guess.Stand stand, double near, double wall, Lie lie, boolean barred) {
	/** Its spine, from the root of its tail to its breast, and how thick it is about that. */
	private static final double BACK = -7.5;
	private static final double FRONT = 12.0;
	private static final double THICK = 1.9;
	/** How far behind somebody it looks for a wall, in blocks. */
	static final double LOOKS = 12.0;
	/** How far above its feet somebody is who has gone up something, and who is out of reach there. */
	private static final double PERCHED = 3.0;
	private static final double OUT_OF_REACH = 5.5;
	/** How far under its feet somebody is who has gone down somewhere it does not go. */
	private static final double UNDER = -4.0;
	/** How near somebody is who is within its reach though it cannot get to where they stand. */
	private static final double AT_HAND = 5.0;

	static StarSight of(final Starwake star, final Quarry foe, final Lie lie, final long time, final boolean barred) {
		return of(foe, lie, time, star.position(), star.getYRot(), 0, barred);
	}

	/** The same, as it will be so many ticks from now, when it will stand there and face that way. */
	static StarSight of(final Quarry foe, final Lie lie, final long time, final Vec3 feet, final float yaw, final int soon, final boolean barred) {
		Vec3 now = foe.at(time, soon);
		double[] at = local(feet, yaw, now);
		Vec3 going = foe.going().scale(20.0);
		// a line or a roll is over before anything it does now can fall
		double carries = foe.does(PlayerAction.TOW) || foe.does(PlayerAction.ROLL) ? 0.25 : 1.0;
		double[] way = local(Vec3.ZERO, yaw, going);
		double[] off = off(at[0], at[1]);
		Vec3 away = world(Vec3.ZERO, yaw, off[0], off[1]);
		return new StarSight(foe, time, feet, yaw, new Guess.Stand(at[0], now.y - feet.y, at[1], way[0] * carries, way[1] * carries, off[0], off[1], foe.busy()), off[2],
			lie.room(now, away.x, away.z, LOOKS), lie, barred);
	}

	/** The same for somebody who will have come to rest there. */
	static StarSight of(final Quarry foe, final Lie lie, final long time, final Vec3 feet, final float yaw, final Vec3 there) {
		double[] at = local(feet, yaw, there);
		double[] off = off(at[0], at[1]);
		Vec3 away = world(Vec3.ZERO, yaw, off[0], off[1]);
		return new StarSight(foe, time, feet, yaw, new Guess.Stand(at[0], foe.at().y - feet.y, at[1], 0.0, 0.0, off[0], off[1], foe.busy()), off[2],
			lie.room(there, away.x, away.z, LOOKS), lie, false);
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

	static Vec3 world(final Vec3 feet, final float yaw, final double x, final double z) {
		double sin = Math.sin(yaw * Mth.DEG_TO_RAD);
		double cos = Math.cos(yaw * Mth.DEG_TO_RAD);
		return new Vec3(feet.x + x * cos - z * sin, feet.y, feet.z + x * sin + z * cos);
	}

	/** Where they were taken to be, in the world. */
	Vec3 them() {
		return this.world(this.stand.x(), this.stand.z());
	}

	/** A place of this frame, in the world. */
	Vec3 world(final double x, final double z) {
		return world(this.feet, this.yaw, x, z);
	}

	/** Whether they could get to a place from where they stand, on their own feet or by swimming. */
	boolean inside(final double x, final double z) {
		if (this.stand.y() > PERCHED || this.lie.deep(this.foe.at())) {
			// whoever has gone up something can always let themselves off it, and whoever swims is held by nothing
			return true;
		}
		Vec3 from = this.world(this.stand.x(), this.stand.z());
		double y = this.foe.at().y;
		float top = this.lie.top(from.x, from.z, y);
		Vec3 to = this.world(x, z);
		float there = this.lie.top(to.x, to.z, y);
		// whoever stands at the edge of something can step off it, whatever that costs them
		return !Float.isNaN(there) && there < y - PERCHED || this.lie.walks(from.with(Direction.Axis.Y, Math.abs(top - y) < 3.0 ? top : y), to);
	}

	/** What this does to them if they do nothing about it. */
	float harm(final Coming blow) {
		return this.up() ? 0.0F : blow.harm(Guess.way(Response.STAY, this.stand, blow.first(), true), 0.0);
	}

	/** Whether this does nothing to them, or there is a way out from under it. */
	boolean spares(final Coming blow) {
		return this.harm(blow) <= 0.0F || Guess.leaves(blow, this.stand, this::inside);
	}

	/** Whether they are where nothing of its body can come to them from here. Whoever is right before it is not, whatever ledge they stand on, as long as that is no higher than itself. */
	boolean up() {
		return this.foe.aloft() || this.stand.y() > OUT_OF_REACH || this.stand.y() < UNDER || this.barred && this.near > AT_HAND;
	}

	/** Straight off its body from where they stand, in the world. */
	Vec3 away() {
		return world(Vec3.ZERO, this.yaw, this.stand.awayX(), this.stand.awayZ());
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
		double soon = Math.clamp((this.far() - 8.0) / 14.0, 0.0, 1.3);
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
