package life.shizune.mistinn.thorn;

/** 水性: when the thorncrown is in the water and when it is out of it, how it gets up a bank, and how long it is wet. */
final class ThornWaters {
	/** How far under the water its feet are as it swims. */
	private static final double DRAWS = 3.4;
	/** How high over the water a bank may be for it to get up that. */
	private static final double CLEARS = 1.3;
	/** How long it is wet once it is out of the water, and how long it takes to be well away from the edge. */
	private static final int DRIPS = 260;
	private static final int ASHORE = 44;

	private final Thorncrown crown;
	private final ThornLie lie;
	private boolean swims;
	private int soaked = -DRIPS;
	/** Where the top of the water it is in was, when it was last in it. */
	private double brim;

	ThornWaters(final Thorncrown crown, final ThornLie lie) {
		this.crown = crown;
		this.lie = lie;
	}

	/** Whether it is in water too deep to stand in. */
	boolean swims() {
		return this.swims;
	}

	/** One tick of it, {@code free} if it is at liberty to take to the water or leave it; whether it has just done either. */
	boolean tick(final boolean free) {
		boolean deep = this.lie.deep(this.crown.position());
		if (this.crown.isInWater()) {
			this.brim = this.lie.surface(this.crown.position());
		}
		// up against a bank it is in the water until it is over it, or it would hang there letting go again and again
		boolean climbs = this.swims && !deep && !this.crown.onGround() && (this.crown.isInWater() || this.crown.horizontalCollision && this.crown.getY() < this.brim + CLEARS);
		if (deep == this.swims || climbs || !free) {
			return false;
		}
		this.swims = deep;
		this.soaked = this.crown.tickCount;
		return true;
	}

	/** How far up it has yet to go to have its back out of the water, or to be over the bank that it is up against. */
	float rises() {
		return (float) (this.brim + (this.crown.horizontalCollision ? CLEARS + 0.3 : -DRAWS) - this.crown.getY());
	}

	/** Whether it has just come up out of the water and has all of that still on it, asked once; it goes a little way from the edge first, unless it {@code stays}. */
	boolean drips(final boolean stays) {
		int since = this.crown.tickCount - this.soaked;
		boolean wet = !this.swims && since > (stays ? 0 : ASHORE) && since < DRIPS && this.crown.onGround() && !this.crown.isInWater();
		if (wet) {
			this.soaked = -DRIPS;
		}
		return wet;
	}
}
