package life.shizune.mistinn.thorn;

import life.shizune.mistinn.hunt.Headway;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * What it does with its feet while it makes up its mind: comes round to face them, closes to where its head can get at them
 * or keeps off, and goes about them with its head low and turned their way. It does not walk off a cliff to do it.
 */
final class ThornSteps {
	/** How much further than it likes they may be before it does anything about it, in blocks. */
	private static final double SLACK = 2.5;
	/** How far from straight at them it goes as it prowls, in degrees, and how fast. */
	private static final float ASIDE = 64.0F;
	private static final float PROWLS = 3.0F;
	/** How long it prowls one way before it goes the other, in ticks. */
	private static final int TURNS = 90;
	private static final float SLOWEST = 2.6F;
	private static final float FASTEST = 11.0F;
	/** How far to either side of the way it wants it looks for one it can go, in degrees. */
	private static final float[] ROUND = {0.0F, 26.0F, -26.0F, 52.0F, -52.0F, 80.0F, -80.0F};

	private final Thorncrown crown;
	private final ThornLie lie;
	/** How far it goes from somebody it cannot get at from where it is, how long it takes over that at most, and how fast it does. */
	private static final double DRAWS_OFF = 18.0;
	private static final int GOES_FOR = 110;
	private static final float OFF = 7.0F;

	/** How long something may lie between them before it goes up over it, in ticks, and how far over it somebody is who is not on its level at all. */
	private static final int KEPT_OFF = 50;
	private static final double LEVEL = 6.0;

	private int kept;
	private int prowled;
	private boolean left;
	/** Where it is making for to have room, and for how long still. */
	private @Nullable Vec3 room;
	private int goesFor;

	ThornSteps(final Thorncrown crown, final ThornLie lie) {
		this.crown = crown;
		this.lie = lie;
	}

	/** One tick of going about on the ground. */
	void goes(final ThornSight sight, final ThornIntent intent) {
		double far = sight.far();
		Vec3 them = sight.foe().at();
		boolean between = !this.crown.swims() && them.y - sight.feet().y < LEVEL && !this.lie.bears(sight.feet(), them);
		// a roof is still a roof: whoever is under one it waits for
		this.kept = between && Headway.inTheOpen(sight.foe().who) ? this.kept + 1 : 0;
		if (this.makesRoom(sight)) {
			return;
		}
		double[] ahead = sight.ahead();
		float toward = yaw(sight.feet(), sight.world(ahead[0], ahead[1]));
		if (Math.abs(sight.leads()) > 48.0) {
			// first of all it has them before it; with somebody close in at its side it walks on out from beside them as it turns
			this.treads(sight.near() < 5.0 ? 3.6F : 1.4F, toward, true);
			return;
		}
		double keeps = intent.keeps();
		if (far > keeps + SLACK) {
			this.treads((float) Math.clamp((far - keeps) * 0.95, SLOWEST, FASTEST), toward, far > 22.0);
			return;
		}
		if (!intent.prowls() || far < 8.0) {
			this.crown.walks(0.0F, toward, true);
			return;
		}
		if (++this.prowled > TURNS) {
			this.prowled = 0;
			this.left = !this.left;
		}
		float way = toward + (this.left ? -ASIDE : ASIDE);
		if (!this.clear(way, 7.0)) {
			this.left = !this.left;
			this.prowled = 0;
			way = toward + (this.left ? -ASIDE : ASIDE);
		}
		this.treads(PROWLS, way, false);
	}

	/** Somebody is up over its head or under its breast in the water: it goes off as far as it needs to come at them, and only then turns round. */
	private boolean makesRoom(final ThornSight sight) {
		boolean swims = this.crown.swims();
		if (!swims && !sight.up()) {
			this.room = null;
			return false;
		}
		Vec3 feet = sight.feet();
		if (this.room == null && sight.far() < (swims ? 9.0 : 11.0)) {
			Vec3 them = sight.foe().at();
			// on the way it is going already, if there is anywhere there
			float on = swims ? sight.yaw() : yaw(them, feet);
			for (int i = 0; i < 9 && this.room == null; i++) {
				float way = on + (i + 1) / 2 * (i % 2 == 0 ? -40.0F : 40.0F);
				Vec3 there = them.add(Vec3.directionFromRotation(0.0F, way).scale(DRAWS_OFF)).with(Direction.Axis.Y, feet.y);
				if (swims ? this.lie.deep(there) : this.lie.bears(feet, there) && this.lie.lands(there)) {
					this.room = there;
					this.goesFor = GOES_FOR;
				}
			}
		}
		if (this.room == null) {
			return false;
		}
		if (--this.goesFor <= 0 || this.room.subtract(feet).horizontalDistance() < 3.0) {
			this.room = null;
			return false;
		}
		this.treads(OFF, yaw(feet, this.room), true);
		return true;
	}

	/** Whether there has been ground between them for some time that it cannot cross: a ledge, a ditch, a wall. */
	boolean barred() {
		return this.kept > KEPT_OFF;
	}

	/** Whether it is on its way off to have room. */
	boolean draws() {
		return this.room != null;
	}

	/** Makes for a place, however far, this fast. */
	void makes(final Vec3 there, final float fast, final boolean hurry) {
		this.treads(fast, yaw(this.crown.position(), there), hurry);
	}

	/** Goes this way this fast, or as near to that as the ground lets it; where it lets it nowhere it only turns. */
	private void treads(final float fast, final float toward, final boolean hurry) {
		if (fast > 0.0F && !this.crown.swims()) {
			for (float by : ROUND) {
				if (this.clear(toward + by, 5.0 + fast * 0.4)) {
					this.crown.walks(by == 0.0F ? fast : Math.min(fast, 4.5F), toward + by, hurry);
					return;
				}
			}
			this.crown.walks(0.0F, toward, hurry);
			return;
		}
		this.crown.walks(fast, toward, hurry);
	}

	private boolean clear(final float way, final double far) {
		Vec3 feet = this.crown.position();
		return this.lie.bears(feet, feet.add(Vec3.directionFromRotation(0.0F, way).scale(far)));
	}

	static float yaw(final Vec3 from, final Vec3 to) {
		return (float) (Mth.atan2(from.x - to.x, to.z - from.z) * Mth.RAD_TO_DEG);
	}
}
