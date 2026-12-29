package life.shizune.mistinn.living;

/** What a creature stands on, as its feet feel for it. */
public interface Ground {
	/** How far below the height it was asked from the ground is said to be where there is none within reach. */
	double NOWHERE = 8.0;

	/** The top of whatever would bear a foot set down here, feeling downward from this height; {@link #NOWHERE} below it if nothing would. */
	double top(double x, double z, double from);

	/** Whether an answer to that was no ground at all. */
	static boolean none(final double top, final double from) {
		return top < from - NOWHERE + 0.5;
	}

	/** How deep the water stands over that, in blocks. */
	default float water(final double x, final double y, final double z) {
		return 0.0F;
	}

	/** How little a foot holds here: 0 for firm ground, 1 for wet mud. */
	default float slick(final double x, final double y, final double z) {
		return 0.0F;
	}
}
