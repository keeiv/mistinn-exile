package life.shizune.mistinn.client.move;

/**
 * 預先輸入: a key pressed a moment too early. In a fight the dodge is pressed as the last one ends, or a step before the
 * feet touch down; such a press is kept for a quarter of a second and answered as soon as it can be, rather than lost.
 */
public final class EarlyPress {
	/** How long a press is kept, in nanoseconds. */
	private static final long KEPT = 250_000_000L;

	/** What came of trying a press. */
	public enum Answer {
		/** Done, or turned down for good: the press is spent. */
		SPENT,
		/** Not yet: try again while it is kept. */
		LATER
	}

	/** One thing a key does. */
	public interface Try {
		Answer go();
	}

	private long at;
	private boolean waiting;

	/** The key went down. */
	public void press() {
		this.at = System.nanoTime();
		this.waiting = true;
	}

	/** Once a tick: tries a press that is waiting. */
	public void tick(final Try what) {
		if (!this.waiting) {
			return;
		}
		this.waiting = System.nanoTime() - this.at <= KEPT && what.go() == Answer.LATER;
	}

	public void forget() {
		this.waiting = false;
	}
}
