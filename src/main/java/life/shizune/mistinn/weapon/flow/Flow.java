package life.shizune.mistinn.weapon.flow;

/** The one move a hunter is in the middle of, as the server or their own game has it: which, since when, and what has come of it. */
public final class Flow {
	/** Back, or to the hunter's left or right: the way a step goes. */
	public static final int BACK = 0;
	public static final int LEFT = 1;
	public static final int RIGHT = 2;

	public final FlowMove move;
	/** The game time it began at. */
	public final long start;
	public final int way;
	/** Whether the blade has been let go. */
	public boolean loosed;
	/** Whether it has struck, and whether it met anyone when it did. */
	public boolean landed;
	public boolean hit;
	/** The game time a blow went past the hunter in it, or -1. */
	public long met = -1L;

	/** The last tick of it a hunter's own game has played. */
	public int seen = -1;

	public Flow(final FlowMove move, final long start, final int way) {
		this.move = move;
		this.start = start;
		this.way = way;
	}

	public int age(final long now) {
		return (int) (now - this.start);
	}

	/** Whether tick {@code at} of it is reached now, at {@code age}, and was not before. */
	public boolean passes(final int at, final int age) {
		return this.seen < at && age >= at;
	}

	/** Whether it has turned a blow into an opening: read, and answered. */
	public boolean answered() {
		return this.met >= 0L && this.hit;
	}

	/** Whether the hunter waits over a sheathed blade, or may as well be: ready to draw. */
	public boolean ready(final long now) {
		return this.move.sheathes() && this.age(now) >= this.move.beat.next();
	}
}
