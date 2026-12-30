package life.shizune.mistinn.living;

/** What a kind of creature has about it that no other has: laid on at every step, once all that they have in common lies where it does. */
@FunctionalInterface
public interface Dress {
	/** Turns, moves and swells joints of its own, {@code time} seconds on from the last. What they hang from has been laid already. */
	void lay(Body body, float time);
}
