package life.shizune.mistinn.rouge;

import life.shizune.mistinn.hunt.Headway;
import life.shizune.mistinn.wits.Lie;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * What it does with its feet while it makes up its mind: it goes to and fro before them rather than round them, never quite
 * toward them, as something does that would like to be looked at; and comes to face them only once it means to do something.
 */
final class RougeSteps {
	private static final double SLACK = 3.0;
	private static final float SLOWEST = 2.4F;
	private static final float FASTEST = 9.0F;
	/** How far off straight at them it goes as it goes to and fro, in degrees, how fast, and for how long one way. */
	private static final float ASIDE = 74.0F;
	private static final float SWAYS = 4.6F;
	private static final int TURNS = 44;
	/** How far to either side of the way it wants it looks for one it can go, in degrees. */
	private static final float[] ROUND = {0.0F, 24.0F, -24.0F, 48.0F, -48.0F, 78.0F, -78.0F};
	/** How long something may lie between them before it goes by another way than on its feet, in ticks, and how far over it somebody is who is not on its level at all. */
	private static final int KEPT_OFF = 30;
	private static final double LEVEL = 5.5;

	private final Rougeveil rouge;
	private final Lie lie;
	private boolean left;
	private int kept;
	private int keptOff;

	RougeSteps(final Rougeveil rouge, final Lie lie) {
		this.rouge = rouge;
		this.lie = lie;
	}

	/** One tick of going about them, this far off; {@code faces} once it means to do something, and wants them before it. */
	void goes(final RougeSight sight, final double keeps, final boolean faces) {
		Vec3 them = sight.foe().at();
		boolean between = them.y - sight.feet().y < LEVEL && !this.lie.bears(sight.feet(), them);
		// a roof is still a roof: whoever is under one it waits for
		this.keptOff = between && Headway.inTheOpen(sight.foe().who) ? this.keptOff + 1 : 0;
		double[] ahead = sight.ahead();
		float toward = yaw(sight.feet(), sight.world(ahead[0], ahead[1]));
		double far = sight.far();
		if (Math.abs(sight.leads()) > 50.0) {
			// with somebody close in at its side it walks on out from beside them as it turns
			this.treads(sight.near() < 5.0 ? 4.0F : 1.6F, toward, true);
			return;
		}
		if (far > keeps + SLACK) {
			this.treads((float) Math.clamp((far - keeps) * 1.0, SLOWEST, FASTEST), toward, true);
			return;
		}
		if (faces) {
			this.rouge.walks(0.0F, toward, true);
			return;
		}
		if (++this.kept > TURNS) {
			this.kept = 0;
			this.left = !this.left;
		}
		float off = ASIDE + (float) Math.clamp((keeps - far) * 6.0, 0.0, 50.0);
		float way = toward + (this.left ? -off : off);
		if (!this.clear(way, 6.0)) {
			this.left = !this.left;
			this.kept = 0;
			way = toward + (this.left ? -off : off);
		}
		this.treads(SWAYS, way, false);
	}

	/** Whether there has been ground between them for some time that it cannot cross: a ledge, a ditch, a wall. */
	boolean barred() {
		return this.keptOff > KEPT_OFF;
	}

	/** Makes for a place, however far, this fast. */
	void makes(final Vec3 there, final float fast, final boolean hurry) {
		this.treads(fast, yaw(this.rouge.position(), there), hurry);
	}

	/** Goes this way this fast, or as near to that as the ground lets it; where it lets it nowhere it only turns. */
	private void treads(final float fast, final float toward, final boolean hurry) {
		for (float by : ROUND) {
			if (this.clear(toward + by, 5.0 + fast * 0.4)) {
				this.rouge.walks(by == 0.0F ? fast : Math.min(fast, 5.0F), toward + by, hurry);
				return;
			}
		}
		this.rouge.walks(0.0F, toward, hurry);
	}

	private boolean clear(final float way, final double far) {
		Vec3 feet = this.rouge.position();
		return this.lie.bears(feet, feet.add(Vec3.directionFromRotation(0.0F, way).scale(far)));
	}

	static float yaw(final Vec3 from, final Vec3 to) {
		return (float) (Mth.atan2(from.x - to.x, to.z - from.z) * Mth.RAD_TO_DEG);
	}
}
