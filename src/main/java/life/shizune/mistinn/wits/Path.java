package life.shizune.mistinn.wits;

/** Somebody's way through a move: where they are at a moment of it, in the frame of where it was begun, and whether they can be hurt there. */
public interface Path {
	/** Sets where they stand: to its left, up, and ahead of it, in its own metres. */
	void at(float time, double[] into);

	default boolean spared(final float time) {
		return false;
	}
}
