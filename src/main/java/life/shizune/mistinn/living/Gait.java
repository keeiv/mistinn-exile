package life.shizune.mistinn.living;

/**
 * Where the feet go. A foot that is down stays exactly where it is in the world until it is lifted, whatever the body does
 * above it. Going, the feet are lifted by the beat of the creature's walk, each to where it will be under the hip halfway
 * through its next time down; standing, a foot is only moved once the body has shifted too far from over it, one at a time
 * and only when the others can bear the weight.
 */
public final class Gait {
	/** Standing, a foot this far out of its place is moved, in lengths of its leg. */
	private static final float STRAY = 0.1F;
	/** Two feet no further apart than this are as far back as each other. */
	private static final double EVEN = 0.03;
	/** How long before it is lifted a foot begins to give up its weight, as a share of the cycle. */
	private static final float GIVES = 0.16F;
	/** A foot that has been hanging has this for how far through its swing it is. */
	private static final float HUNG = 0.5001F;
	/** How much further behind than its step would leave it a foot may fall, in lengths of its leg, before it is moved out of its turn. */
	private static final float LAGS = 0.082F;

	private final Build build;
	private final Ground ground;
	/** Left hind, left fore, right hind, right fore: the order they come down in. */
	public final Leg[] legs = {new Leg(false, 1), new Leg(true, 1), new Leg(false, -1), new Leg(true, -1)};
	/** Where in the cycle of the walk it is. */
	public float beat;
	public float cadence;
	/** Whether it is walking by the beat, or standing and shifting a foot at a time. */
	public boolean going;
	private float rested;
	/** Rounds of its walk since it set off. */
	private float since;
	/** How near the midline its feet are set against standing: going, it brings them in under its weight. */
	private float near = 1.0F;
	/** How steep the ground is that its feet stand on, up or down, as a rise over its length. */
	private float steep;
	/** How far it has gone over from walking to running: 0 to 1. */
	public float run;
	/** The share of the round each foot is down, as it is going now. */
	public float down = 0.79F;

	/** How the body is moving, as its feet have to answer to it. */
	public record Way(double x, double z, float yaw, float ahead, float left, float turning, float gathering, boolean detail) {
	}

	public Gait(final Build build, final Ground ground) {
		this.build = build;
		this.ground = ground;
	}

	/** Stands it squarely at a place. */
	public void stand(final double x, final double y, final double z, final float yaw) {
		for (Leg leg : this.legs) {
			double[] home = this.home(leg, x, z, yaw);
			double top = this.ground.top(home[0], home[1], y);
			leg.put(home[0], Ground.none(top, y) ? y : top, home[1]);
			leg.facing = yaw;
			leg.compression.put(0.0F);
			leg.load = (leg.fore ? this.build.foreShare() : 1.0F - this.build.foreShare()) * 0.5F;
		}
	}

	/** Where a foot belongs with the body at this place and turned this way. */
	private double[] home(final Leg leg, final double x, final double z, final float yaw) {
		float side = leg.side * (leg.fore ? this.build.foreWide() : this.build.hindWide()) * this.near;
		float ahead = leg.fore ? this.build.foreAhead() : -this.build.hindBehind();
		double cos = Math.cos(yaw);
		double sin = Math.sin(yaw);
		return new double[] {x + side * cos - ahead * sin, z + side * sin + ahead * cos};
	}

	/** Moves the feet on. {@code rest} is how high the creature's own feet are thought to be, for feeling downward from. */
	public void step(final Way way, final double rest, final float time) {
		float speed = (float) Math.hypot(way.ahead, way.left);
		// coming round on the spot works the feet as walking does, as far from the middle as they are
		float worked = speed + Math.abs(way.turning) * this.build.about();
		this.run += (smooth(speed, this.build.runs() * 0.75F, this.build.runs() * 1.15F) - this.run) * Math.min(1.0F, time * 3.0F);
		float down = this.build.down(worked);
		this.down = down;
		// coming round, no foot is let fall further behind than about a quarter of a right angle either way
		float wants = Math.max(this.build.cadence(worked), Math.abs(way.turning) * down / 0.44F);
		// uphill or down it takes shorter steps, and more of them
		float rise = (float) Math.abs((this.legs[1].y + this.legs[3].y - this.legs[0].y - this.legs[2].y) * 0.5) / (this.build.foreAhead() + this.build.hindBehind());
		this.steep += (rise - this.steep) * Math.min(1.0F, time * 1.5F);
		wants *= 1.0F + 1.9F * Math.min(this.steep, 0.6F);
		float narrow = 1.0F - 0.30F * Math.clamp(speed / (0.6F * (float) Math.sqrt(this.build.leg())), 0.0F, 1.0F) * Math.clamp(1.0F - Math.abs(way.turning) * 4.0F, 0.0F, 1.0F);
		this.near += (narrow - this.near) * Math.min(1.0F, time * 0.8F);
		// shedding way, it keeps up its steps and shortens them
		this.cadence += (wants - this.cadence) * (1.0F - (float) Math.exp(-time * (wants > this.cadence ? 6.0F : 0.9F)));
		boolean goes = worked > (this.going ? 0.07F : 0.14F);
		if (goes && !this.going) {
			this.setOff(way);
		}
		this.going = goes;
		if (this.going) {
			this.beat = (this.beat + this.cadence * time) % 1.0F;
			this.since += this.cadence * time;
		}
		for (int i = 0; i < this.legs.length; i++) {
			Leg leg = this.legs[i];
			leg.struck = 0.0F;
			if (leg.loose > 0.004F) {
				this.hang(leg, way, rest, time);
				continue;
			}
			if (leg.held > 0.0F || leg.swing == HUNG) {
				this.hold(leg, way, rest, time);
				continue;
			}
			float at = this.at(i);
			if (leg.down) {
				leg.borne += time;
				leg.stance = this.going ? Math.min(1.0F, at / down) : 0.5F;
				// a foot held past its time by the others is still owed its step: it does not wait out another round
				// and one that came down late in its round keeps its turn, but only once it has borne for a while
				leg.owed |= this.going && leg.was < down && at >= down;
				leg.due |= leg.owed && leg.borne > 0.4F * down / Math.max(this.cadence, 0.2F);
				// setting off, the last foot of the round does not wait for its beat while the body leaves it behind: it is brought up early
				leg.due |= this.going && this.since < 1.0F && speed > 0.25F && this.behind(leg, way) > 0.5F * down * speed / Math.max(this.cadence, 0.2F) + LAGS * this.build.leg();
				// drawn out too far it goes early, but not so early that it leaves with the foot before it
				boolean strained = leg.strain > (this.going && at < down * 0.8F ? 1.13F : 1.07F) && leg.borne > 0.25F;
				if ((this.going && leg.due || strained) && (this.bears(i) || this.leaps(i, speed))) {
					leg.lift(Math.clamp((1.0F - down) / Math.max(this.cadence, 0.05F), 0.34F, 1.3F));
				}
				// the heel is peeled up before the foot leaves, as the leg falls behind
				leg.peel(leg.down && this.going && at < 0.95F ? 0.26F * smooth(at, down * 0.8F, down) : 0.0F, time);
			}
			if (!leg.down) {
				this.swing(leg, way, down, at, rest, time);
			}
			leg.was = at;
		}
		if (!this.going) {
			this.settle(way, rest, time);
		}
		this.share(time, down, way);
	}

	/** Where a foot is in its own round, which is not the same running as walking. */
	private float at(final int leg) {
		float walks = this.build.beat()[leg];
		float runs = this.build.bounds()[leg];
		float off = runs - walks;
		off -= Math.round(off);
		return ((this.beat - walks - off * this.run) % 1.0F + 1.0F) % 1.0F;
	}

	/** Setting off, the beat is taken up just before the hind foot that has been left furthest behind has to move. */
	private void setOff(final Way way) {
		double left = this.behind(this.legs[0], way);
		double right = this.behind(this.legs[2], way);
		float down = this.build.down(0.3F);
		this.since = 0.0F;
		// standing square it always leads with the same foot, or a hair's breadth would settle how the whole of it swings
		this.beat = (left > right - EVEN ? down - 0.09F : down + 0.41F) % 1.0F;
		for (int i = 0; i < this.legs.length; i++) {
			this.legs[i].was = this.at(i);
			this.legs[i].due = false;
		}
	}

	/** How steep the ground under its feet is. */
	public float steep() {
		return this.steep;
	}

	/** How near the midline its feet are set. */
	float near() {
		return this.near;
	}

	private double behind(final Leg leg, final Way way) {
		double[] home = this.home(leg, way.x, way.z, way.yaw);
		return (home[0] - leg.x) * -Math.sin(way.yaw) + (home[1] - leg.z) * Math.cos(way.yaw);
	}

	/** Whether the others can bear the body without this one: never both forefeet, or both hind, off the ground at a walk. */
	private boolean bears(final int without) {
		Leg pair = this.legs[(without + 2) % 4];
		if (this.run > 0.5F) {
			return true;
		}
		return pair.down && pair.borne > (this.going ? 0.0F : 0.1F) && pair.held <= 0.0F;
	}

	/** Going fast, a leg drawn out as far as it goes does not wait for the other to be quite down. */
	private boolean leaps(final int leg, final float speed) {
		Leg pair = this.legs[(leg + 2) % 4];
		return this.legs[leg].strain > 1.1F && speed > 0.45F * this.build.runs() && !pair.down && pair.swing > 0.6F && pair.swing != HUNG && pair.held <= 0.0F;
	}

	/** Carries a foot through the air to where the body will want it. */
	private void swing(final Leg leg, final Way way, final float down, final float at, final double rest, final float time) {
		if (this.going) {
			// kept to the beat as the beat changes under it: lifted late, it is carried the quicker to come down in time
			float even = Math.clamp((1.0F - down) / Math.max(this.cadence, 0.05F), 0.34F, 1.3F);
			float until = at > 0.3F ? (1.0F - at) / Math.max(this.cadence, 0.05F) : 0.0F;
			float wants = Math.clamp(until / Math.max(1.0F - leg.swing, 0.05F), even * 0.68F, even * 1.3F);
			leg.swingTime += (wants - leg.swingTime) * Math.min(1.0F, time * 9.0F);
		}
		leg.swing = Math.min(1.0F, leg.swing + time / leg.swingTime);
		float left = (1.0F - leg.swing) * leg.swingTime;
		if (leg.swing < 0.86F) {
			// where the body will be by then, and half its time down further on
			float lead = left + (this.going ? 0.5F * down / Math.max(this.cadence, 0.15F) : 0.0F);
			lead = Math.min(lead, 2.2F);
			float yaw = way.yaw + way.turning * lead;
			float middle = way.yaw + way.turning * lead * 0.5F;
			double x = way.x + (way.left * Math.cos(middle) - way.ahead * Math.sin(middle)) * lead;
			double z = way.z + (way.left * Math.sin(middle) + way.ahead * Math.cos(middle)) * lead;
			double[] home = this.home(leg, x, z, yaw);
			double reach = Math.hypot(home[0] - leg.fromX, home[1] - leg.fromZ);
			double most = this.build.leg() * 1.7 + Math.hypot(way.ahead, way.left) * leg.swingTime;
			if (reach > most) {
				home[0] = leg.fromX + (home[0] - leg.fromX) * most / reach;
				home[1] = leg.fromZ + (home[1] - leg.fromZ) * most / reach;
			}
			leg.turn(yaw);
			leg.toX = home[0];
			leg.toZ = home[1];
			leg.toY = this.feel(leg.toX, leg.toZ, Math.max(rest, leg.fromY) + 1.3);
			double mid = this.feel((leg.fromX + leg.toX) * 0.5, (leg.fromZ + leg.toZ) * 0.5, Math.max(rest, leg.fromY) + 1.3);
			leg.over = Math.max(leg.over, Math.max(mid, Math.max(leg.fromY, leg.toY)));
		}
		float along = Leg.ease(leg.swing);
		leg.x = leg.fromX + (leg.toX - leg.fromX) * along;
		leg.z = leg.fromZ + (leg.toZ - leg.fromZ) * along;
		// up quickly, over, and set down with care: highest a little before halfway
		float rise = (float) Math.pow(Math.max(0.0, Math.sin(Math.PI * Math.pow(leg.swing, 0.86))), 1.75);
		double clear = this.build.clear() * (0.55 + 0.45 * Math.min(1.0, this.cadence / 0.5)) + Math.max(0.0, leg.over - Math.max(leg.fromY, leg.toY));
		double bridge = leg.fromY + (leg.toY - leg.fromY) * climb(leg.swing, leg.toY > leg.fromY);
		leg.y = Math.max(bridge + clear * rise, leg.swing > 0.9F ? leg.toY : -1.0E9);
		leg.peel(0.62F * (1.0F - smooth(leg.swing, 0.22F, 0.8F)) - 0.10F * smooth(leg.swing, 0.62F, 0.85F) * (1.0F - smooth(leg.swing, 0.9F, 1.0F)), time);
		if (leg.swing >= 1.0F) {
			double fell = clear * 2.0 / leg.swingTime;
			leg.put(leg.toX, leg.toY, leg.toZ);
			leg.borne = 0.0F;
			leg.owed = this.going && at > down && at < 0.5F * (1.0F + down);
			leg.struck = (float) Math.min(1.0, 0.25 + 0.35 * fell);
		}
	}

	/** Going up a step the foot is raised before it is carried over; going down, carried over before it is lowered. */
	private static float climb(final float swing, final boolean up) {
		return up ? Leg.ease(Math.min(1.0F, swing * 1.7F)) : Leg.ease(Math.clamp(swing * 1.7F - 0.7F, 0.0F, 1.0F));
	}

	static float wrap(final float turn) {
		float round = (float) Math.PI * 2.0F;
		float left = turn % round;
		return left > Math.PI ? left - round : left < -Math.PI ? left + round : left;
	}

	static float smooth(final float at, final float from, final float to) {
		float t = Math.clamp((at - from) / (to - from), 0.0F, 1.0F);
		return t * t * (3.0F - 2.0F * t);
	}

	/** The ground under a whole foot: the highest of what is under the middle of it and its edges, short of a wall. Over nothing it hangs where it is. */
	private double feel(final double x, final double z, final double from) {
		double sole = this.build.sole();
		double best = this.ground.top(x, z, from);
		best = Math.max(best, this.ground.top(x + sole, z, from));
		best = Math.max(best, this.ground.top(x - sole, z, from));
		best = Math.max(best, this.ground.top(x, z + sole, from));
		best = Math.max(best, this.ground.top(x, z - sole, from));
		return Ground.none(best, from) ? from - 1.3 : best;
	}

	/** Standing: the foot furthest out of its place is moved, if it is out far enough and the rest are down. */
	private void settle(final Way way, final double rest, final float time) {
		this.rested += time;
		Leg worst = null;
		double most = STRAY * this.build.leg();
		for (int i = 0; i < this.legs.length; i++) {
			Leg leg = this.legs[i];
			if (!leg.down || leg.held > 0.0F) {
				return;
			}
			double[] home = this.home(leg, way.x, way.z, way.yaw);
			double stray = Math.hypot(home[0] - leg.x, home[1] - leg.z);
			if (stray > most && this.bears(i)) {
				most = stray;
				worst = leg;
			}
		}
		if (worst == null || this.rested < 0.25F) {
			return;
		}
		// it is lifted only once the others have taken its weight
		worst.giving += time;
		if (worst.load < 0.05F || worst.giving > 0.8F) {
			worst.lift(Math.clamp(0.6F + (float) most * 0.35F, 0.7F, 1.2F));
			this.rested = 0.0F;
		}
	}

	/** Lets a foot hang from the trunk, or brings it down out of the air again, by how far it is loose. */
	private void hang(final Leg leg, final Way way, final double rest, final float time) {
		double[] home = this.home(leg, way.x, way.z, way.yaw);
		double cos = Math.cos(way.yaw);
		double sin = Math.sin(way.yaw);
		double x = home[0] + leg.heldX * cos - leg.heldZ * sin;
		double z = home[1] + leg.heldX * sin + leg.heldZ * cos;
		double floor = this.feel(x, z, rest + 1.6);
		if (leg.swing != HUNG) {
			leg.offX = leg.x - x;
			leg.offZ = leg.z - z;
			leg.lift(0.6F);
			leg.swing = HUNG;
		}
		// what it stood out of its place by is made up in the first half of the way
		double keeps = 1.0 - smooth(leg.loose, 0.0F, 0.6F);
		leg.offX *= Math.min(1.0, keeps + 0.92);
		leg.offZ *= Math.min(1.0, keeps + 0.92);
		double share = leg.loose;
		leg.x = x + leg.offX + (leg.hangX - x - leg.offX) * share;
		leg.z = z + leg.offZ + (leg.hangZ - z - leg.offZ) * share;
		double y = floor + Math.max(0.0, leg.heldY) * (1.0 - share);
		double was = leg.y;
		leg.y = Math.max(floor + leg.lying * share, y + (leg.hangY - y) * share);
		leg.toX = leg.x;
		leg.toY = floor;
		leg.toZ = leg.z;
		leg.falls = was - leg.y;
		leg.facing += wrap(way.yaw - leg.facing) * 0.15F;
		// the paw hangs from its wrist, and is brought level for the ground
		leg.peel(0.9F * smooth((float) (leg.y - floor), 0.3F, 2.2F), time);
		leg.borne = 0.0F;
	}

	/** Holds a foot where a move of the body wants it, from its place under the body. */
	private void hold(final Leg leg, final Way way, final double rest, final float time) {
		double[] home = this.home(leg, way.x, way.z, way.yaw);
		double cos = Math.cos(way.yaw);
		double sin = Math.sin(way.yaw);
		double x = home[0] + leg.heldX * cos - leg.heldZ * sin;
		double z = home[1] + leg.heldX * sin + leg.heldZ * cos;
		if (leg.aim > 0.0F) {
			x += (leg.aimX - x) * leg.aim;
			z += (leg.aimZ - z) * leg.aim;
		}
		double floor = this.feel(x, z, rest + 1.3);
		double y = floor + Math.max(0.0F, leg.heldY);
		boolean was = leg.down;
		if (leg.heldY > 0.02F) {
			if (was) {
				leg.lift(0.6F);
				leg.offX = leg.x - x;
				leg.offZ = leg.z - z;
			}
			// it leaves from where it stood and is brought to the move's own way by degrees
			double keeps = Math.exp(-time * 11.0);
			leg.offX *= keeps;
			leg.offZ *= keeps;
			float share = Math.min(1.0F, leg.held);
			leg.x += (x + leg.offX - leg.x) * share;
			leg.y += (y - leg.y) * share;
			leg.z += (z + leg.offZ - leg.z) * share;
			leg.facing += wrap(way.yaw - leg.facing) * 0.18F * share;
			leg.toX = leg.x;
			leg.toZ = leg.z;
			leg.toY = floor;
			leg.swing = 0.5F;
		} else if (!was) {
			double fell = Math.max(leg.y - floor, leg.falls) / Math.max(time, 1.0E-3F);
			double under = this.feel(leg.x, leg.z, rest + 1.3);
			leg.put(leg.x, under, leg.z);
			leg.falls = 0.0;
			leg.borne = 0.0F;
			leg.struck = (float) Math.min(3.0, 0.4 + 0.3 * fell);
		} else {
			leg.borne += time;
		}
	}

	/** Shares the weight out: a foot takes it up as it comes down and gives it up before it goes, and never at once. */
	private void share(final float time, final float down, final Way way) {
		// the hind feet drive it forward and the forefeet catch it as it slows
		float transfer = way.detail() ? Math.clamp(way.gathering() * 0.025F, -0.18F, 0.18F) : 0.0F;
		float fore = this.build.foreShare() - transfer;
		float[] wants = new float[4];
		float all = 0.0F;
		for (int i = 0; i < 4; i++) {
			Leg leg = this.legs[i];
			float share = leg.fore ? fore : 1.0F - fore;
			float bearing = 0.0F;
			if (leg.down && !(leg.held > 0.0F && leg.heldY > 0.02F)) {
				bearing = 1.0F;
				if (this.going) {
					float at = this.at(i);
					bearing = smooth(at, -0.02F, 0.12F) * (1.0F - 0.92F * smooth(at, down - GIVES, down));
				}
			}
			if (leg.giving > 0.0F) {
				bearing *= 0.02F;
			}
			wants[i] = share * bearing * leg.sound + 1.0E-4F;
			all += wants[i];
		}
		for (int i = 0; i < 4; i++) {
			Leg leg = this.legs[i];
			if (way.detail()) {
				leg.compression.knock(3.2F * leg.struck);
			}
			leg.compression.toward(0.0F, time);
			float want = leg.down ? wants[i] / all : 0.0F;
			// about a tenth of a second to take up or give up its share
			leg.load += (want - leg.load) * (1.0F - (float) Math.exp(-time * (leg.down ? 11.0F : 30.0F)));
		}
	}
}
