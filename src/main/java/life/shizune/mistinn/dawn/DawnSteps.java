package life.shizune.mistinn.dawn;

import java.util.List;
import life.shizune.mistinn.hunt.Headway;
import life.shizune.mistinn.wits.Lie;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * What it does with its feet while it makes up its mind, and it does not stand still to do that. It goes round them, on the
 * side where its ring of prints is widest open, and leaves one there as it goes by; and comes round to face them only once it
 * means to do something.
 */
final class DawnSteps {
	/** How much further than it likes they may be before it does anything about it, in blocks. */
	private static final double SLACK = 3.0;
	private static final float SLOWEST = 3.0F;
	private static final float FASTEST = 14.0F;
	/** How far it leans in or out of the round it goes for every block it is off it, in degrees, and the most it does. */
	private static final double LEANS = 7.0;
	private static final double LEANS_OUT = 45.0;
	private static final double LEANS_IN = 60.0;
	/** How long it goes one way round before it thinks of the other, in ticks. */
	private static final int TURNS = 46;
	/** From how fast on it leaves prints as it runs, and how far it goes between two of them, in blocks. */
	private static final float TREADS = 7.5F;
	private static final double BETWEEN = 9.0;
	/** How far to either side of the way it wants it looks for one it can go, in degrees. */
	private static final float[] ROUND = {0.0F, 24.0F, -24.0F, 48.0F, -48.0F, 78.0F, -78.0F};
	/** How far it goes from somebody it cannot get at from where it is, how long it takes over that at most, and how fast it does. */
	private static final double DRAWS_OFF = 19.0;
	private static final int GOES_FOR = 90;
	private static final float OFF = 11.0F;
	/** How long something may lie between them before it goes up over it, in ticks, and how far over it somebody is who is not on its level at all. */
	private static final int KEPT_OFF = 40;
	private static final double LEVEL = 6.0;

	private final Dawnmane dawn;
	private final Lie lie;
	private boolean left;
	private int kept;
	private int keptOff;
	private double ran;
	private @Nullable Vec3 was;
	/** Where it is making for to have room, and for how long still. */
	private @Nullable Vec3 room;
	private int goesFor;

	DawnSteps(final Dawnmane dawn, final Lie lie) {
		this.dawn = dawn;
		this.lie = lie;
	}

	/** One tick of going about them; {@code faces} once it has made up its mind to do something, and wants them before it. */
	void goes(final DawnSight sight, final DawnIntent intent, final boolean faces) {
		Vec3 them = sight.foe().at();
		boolean between = them.y - sight.feet().y < LEVEL && !this.lie.bears(sight.feet(), them);
		// a roof is still a roof: whoever is under one it waits for
		this.keptOff = between && Headway.inTheOpen(sight.foe().who) ? this.keptOff + 1 : 0;
		if (this.makesRoom(sight)) {
			return;
		}
		double[] ahead = sight.ahead();
		float toward = yaw(sight.feet(), sight.world(ahead[0], ahead[1]));
		double far = sight.far();
		if (!faces && intent.prowls() > 0.0F) {
			this.about(sight, intent.keeps(), intent.prowls(), toward);
			return;
		}
		if (Math.abs(sight.leads()) > 48.0) {
			// with somebody close in at its side it walks on out from beside them as it turns
			this.treads(sight.near() < 5.0 ? 4.6F : 2.0F, toward, true);
			return;
		}
		if (far > intent.keeps() + SLACK) {
			this.treads((float) Math.clamp((far - intent.keeps()) * 1.1, SLOWEST, FASTEST), toward, true);
			return;
		}
		this.dawn.walks(0.0F, toward, true);
	}

	/** Round them, this far off and this fast. */
	void about(final DawnSight sight, final double keeps, final float fast, final float toward) {
		Vec3 them = sight.foe().at();
		float from = yaw(them, sight.feet());
		if (++this.kept > TURNS) {
			List<Vec3> round = this.dawn.prints().round(them);
			float gap = DawnPrints.gap(them, round, from);
			float off = Mth.wrapDegrees(gap - from);
			// it goes the short way to where nothing of its stands yet
			if (Math.abs(off) > 25.0F && Math.abs(off) < 160.0F && this.left != off > 0.0F) {
				this.left = off > 0.0F;
				this.kept = 0;
			}
		}
		float in = (float) Math.clamp((sight.far() - keeps) * LEANS, -LEANS_OUT, LEANS_IN);
		float way = toward + (this.left ? in - 90.0F : 90.0F - in);
		if (!this.clear(way, 8.0) && this.kept > 10) {
			this.left = !this.left;
			this.kept = 0;
			way = toward + (this.left ? in - 90.0F : 90.0F - in);
		}
		this.treads(fast, way, true);
		this.leaves(fast, them);
	}

	/** Leaves a print every so often as it runs, where it would stand them up against somebody. */
	private void leaves(final float fast, final Vec3 them) {
		Vec3 at = this.dawn.position();
		if (this.was != null) {
			this.ran += at.subtract(this.was).horizontalDistance();
		}
		this.was = at;
		if (fast >= TREADS && this.ran >= BETWEEN && this.dawn.embers().has(1.0F) && DawnPrints.stands(at, them) && this.dawn.will().treads(at)) {
			this.ran = 0.0;
		}
	}

	/** Somebody is up over its head: it goes off as far as it needs to come at them, and only then turns round. */
	private boolean makesRoom(final DawnSight sight) {
		if (!sight.up()) {
			this.room = null;
			return false;
		}
		Vec3 feet = sight.feet();
		if (this.room == null && sight.far() < 13.0) {
			Vec3 them = sight.foe().at();
			float on = yaw(them, feet);
			for (int i = 0; i < 9 && this.room == null; i++) {
				Vec3 there = them.add(Vec3.directionFromRotation(0.0F, on + (i + 1) / 2 * (i % 2 == 0 ? -40.0F : 40.0F)).scale(DRAWS_OFF)).with(Direction.Axis.Y, feet.y);
				if (this.lie.bears(feet, there) && this.lie.lands(there)) {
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
		return this.keptOff > KEPT_OFF;
	}

	/** Whether it is on its way off to have room. */
	boolean draws() {
		return this.room != null;
	}

	/** Makes for a place, however far, this fast. */
	void makes(final Vec3 there, final float fast, final boolean hurry) {
		this.treads(fast, yaw(this.dawn.position(), there), hurry);
	}

	/** Goes this way this fast, or as near to that as the ground lets it; where it lets it nowhere it only turns. */
	private void treads(final float fast, final float toward, final boolean hurry) {
		for (float by : ROUND) {
			if (this.clear(toward + by, 5.0 + fast * 0.4)) {
				this.dawn.walks(by == 0.0F ? fast : Math.min(fast, 6.0F), toward + by, hurry);
				return;
			}
		}
		this.dawn.walks(0.0F, toward, hurry);
	}

	private boolean clear(final float way, final double far) {
		Vec3 feet = this.dawn.position();
		return this.lie.bears(feet, feet.add(Vec3.directionFromRotation(0.0F, way).scale(far)));
	}

	static float yaw(final Vec3 from, final Vec3 to) {
		return (float) (Mth.atan2(from.x - to.x, to.z - from.z) * Mth.RAD_TO_DEG);
	}
}
