package life.shizune.mistinn.living;

/** What a creature stands on, as its feet feel for it. */
public interface Ground {
	/** The top of whatever would bear a foot set down here, feeling downward from this height; the height given if nothing would within reach. */
	double top(double x, double z, double from);

	/** How deep the water stands over that, in blocks. */
	default float water(final double x, final double y, final double z) {
		return 0.0F;
	}

	/** How little a foot holds here: 0 for firm ground, 1 for wet mud. */
	default float slick(final double x, final double y, final double z) {
		return 0.0F;
	}
}
