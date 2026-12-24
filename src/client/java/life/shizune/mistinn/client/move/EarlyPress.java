package life.shizune.mistinn.client.move;

/**
 * 預先輸入: a key pressed a moment too early. In a fight the dodge is pressed as the last one ends, or a step before the
 * feet touch down; such a press is kept for a quarter of a second and answered as soon as it can be, rather than lost.
 */
public final class EarlyPress {
	/** How long a press is kept unless its key says otherwise, in milliseconds. */
	private static final int KEPT = 250;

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

	private final long kept;
	private long at;
	private boolean waiting;

	public EarlyPress() {
		this(KEPT);
	}

	/** One whose presses are kept this many milliseconds. */
	public EarlyPress(final int kept) {
		this.kept = kept * 1_000_000L;
	}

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
		this.waiting = System.nanoTime() - this.at <= this.kept && what.go() == Answer.LATER;
	}

	public void forget() {
		this.waiting = false;
	}
}
