package life.shizune.mistinn.dawn;

import java.util.List;
import life.shizune.mistinn.boss.PlayerAction;
import life.shizune.mistinn.wits.Guess;
import life.shizune.mistinn.wits.Lie;
import life.shizune.mistinn.wits.Quarry;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * How things stand as it makes up its mind: where it is and which way it faces, in that frame where the hunter it is minding
 * stands and goes, how near its body that is, how much room there is behind them, and where its prints lie. Taken once, so
 * that all it weighs is weighed against the same moment.
 */
record DawnSight(Quarry foe, long time, Vec3 feet, float yaw, Guess.Stand stand, double near, double wall, Lie lie, List<Mark> marks, float light, boolean burning,
	int paws, boolean barred) {
	/** One of its prints, in its own frame, and how long that still has, in ticks. */
	record Mark(DawnPrint print, double x, double z, int left) {
		double far() {
			return Math.hypot(this.x, this.z);
		}

		/** How far round to its left it lies, in radians. */
		double round() {
			return Math.atan2(this.x, this.z);
		}
	}

	/** Its spine, from the root of its tail to its breast, and how thick it is about that. */
	private static final double BACK = -6.5;
	private static final double FRONT = 9.0;
	private static final double THICK = 2.9;
	/** How far behind somebody it looks for a wall, in blocks. */
	static final double LOOKS = 12.0;
	/** How far above its feet somebody is who has gone up something, and who is out of reach there. */
	private static final double PERCHED = 3.0;
	private static final double OUT_OF_REACH = 6.0;
	/** How far under its feet somebody is who has gone down into the water, where it goes about on top of that. */
	private static final double UNDER = -4.0;

	static DawnSight of(final Dawnmane dawn, final Quarry foe, final Lie lie, final long time) {
		return of(dawn, foe, lie, time, dawn.position(), dawn.getYRot(), 0);
	}

	/** The same, as it will be so many ticks from now, when it will stand there and face that way. */
	static DawnSight of(final Dawnmane dawn, final Quarry foe, final Lie lie, final long time, final Vec3 feet, final float yaw, final int soon) {
		Vec3 now = foe.at(time, soon);
		double[] at = local(feet, yaw, now);
		Vec3 going = foe.going().scale(20.0);
		// a line or a roll is over before anything it does now can fall
		double carries = foe.does(PlayerAction.TOW) || foe.does(PlayerAction.ROLL) ? 0.25 : 1.0;
		double[] way = local(Vec3.ZERO, yaw, going);
		double[] off = off(at[0], at[1]);
		Vec3 away = world(Vec3.ZERO, yaw, off[0], off[1]);
		List<Mark> marks = dawn.prints().all().stream().filter(each -> !each.isRemoved()).map(each -> {
			double[] lies = local(feet, yaw, each.position());
			return new Mark(each, lies[0], lies[1], each.left());
		}).toList();
		return new DawnSight(foe, time, feet, yaw, new Guess.Stand(at[0], now.y - feet.y, at[1], way[0] * carries, way[1] * carries, off[0], off[1], foe.busy()), off[2],
			lie.room(now, away.x, away.z, LOOKS), lie, marks, dawn.embers().held(), dawn.embers().burning(), dawn.paws(), dawn.will().mind().steps().barred());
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
		if (this.stand.y() > PERCHED) {
			// whoever has gone up something can always let themselves off it
			return true;
		}
		Vec3 from = this.world(this.stand.x(), this.stand.z());
		double y = this.foe.at().y;
		float top = this.lie.top(from.x, from.z, y);
		return this.lie.walks(from.with(Direction.Axis.Y, Math.abs(top - y) < 3.0 ? top : y), this.world(x, z));
	}

	/** Whether they are where nothing that it does from the ground can come to them. */
	boolean up() {
		return this.foe.aloft() || this.stand.y() > OUT_OF_REACH || this.barred || this.stand.y() < UNDER && DawnDeep.sunk(this.lie, this.foe.at());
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

	/** How far round them its prints have come, with itself as one more of them. */
	double closed() {
		Vec3 about = this.foe.at();
		List<Vec3> at = new java.util.ArrayList<>(this.marks.stream().map(each -> each.print().position()).filter(each -> DawnPrints.stands(each, about)).toList());
		at.add(this.feet);
		return DawnPrints.closed(about, at);
	}
}
