package life.shizune.mistinn.rouge;

/**
 * 花: how many of its nine tails are open. One opens when somebody has gone by what it showed them and been struck by what it
 * did, and two go shut when somebody has not. With all of them open everything else opens as well, and for as long as that lasts
 * it does not stop to think; and then there is nothing left of it. What it has of it is there for anybody to count.
 */
final class RougeTails {
	static final int ALL = 9;
	private static final int BEGINS = 2;
	/** How long it stays open, in ticks. */
	private static final int LASTS = 620;

	private final Rougeveil rouge;
	private int lit = BEGINS;
	private int until;
	/** In which stretches of the fight it has been open already: once in each. */
	private int opened;

	RougeTails(final Rougeveil rouge) {
		this.rouge = rouge;
	}

	int lit() {
		return this.lit;
	}

	/** How many it can have open: fewer once some have been cut off it. */
	int most() {
		return this.rouge.broken(RougePart.TAIL) ? ALL - 2 : ALL;
	}

	/** Whether all of it stands open. */
	boolean open() {
		return this.rouge.tickCount < this.until;
	}

	/** Whether that is nearly over. */
	boolean closes() {
		return this.open() && this.until - this.rouge.tickCount < 170;
	}

	/** Whether they are all open, and it has not been that in this stretch of the fight yet. */
	boolean full(final int stage) {
		return !this.open() && this.lit >= this.most() && (this.opened & 1 << stage) == 0;
	}

	/** Somebody has been taken in. */
	void fooled() {
		this.lit = Math.min(this.most(), this.lit + 1);
	}

	/** Somebody has not. */
	void seen() {
		this.lit = Math.max(0, this.lit - 2);
	}

	/** The fight goes on to its next stretch, and it with that. */
	void goesOn() {
		this.lit = Math.min(this.most(), this.lit + 3);
	}

	void opens(final int stage) {
		this.opened |= 1 << stage;
		this.until = this.rouge.tickCount + LASTS;
	}

	/** There is nothing left of it. */
	void falls() {
		this.until = 0;
		this.lit = 0;
	}
}
