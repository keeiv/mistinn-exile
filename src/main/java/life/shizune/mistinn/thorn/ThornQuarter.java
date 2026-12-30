package life.shizune.mistinn.thorn;

/** The places its thorns grow, each of them by itself: struck short, let grow again, and gone hard one at a time. */
public enum ThornQuarter {
	LEFT_ARM, RIGHT_ARM, LEFT_CROWN, RIGHT_CROWN, BACK, TAIL;

	/** How many of them there are. */
	public static final int COUNT = values().length;

	/** The same place on its other side. */
	public ThornQuarter other() {
		return switch (this) {
			case LEFT_ARM -> RIGHT_ARM;
			case RIGHT_ARM -> LEFT_ARM;
			case LEFT_CROWN -> RIGHT_CROWN;
			case RIGHT_CROWN -> LEFT_CROWN;
			default -> this;
		};
	}
}
