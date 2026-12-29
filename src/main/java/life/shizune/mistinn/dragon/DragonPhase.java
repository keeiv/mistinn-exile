package life.shizune.mistinn.dragon;

/** How far the white dragon has been brought, by the health it has left; it never goes back. */
public enum DragonPhase {
	/** 白: whole, and on the ground. */
	WHITE(1.0F, 7),
	/** 燃: the salt has gone from the roots of its wings, and it flies. */
	LIT(0.7F, 10),
	/** 熄: its ribs stand open, and there is no light but its own. */
	DARK(0.4F, 8),
	/** 還: its ribs will not shut again; it has what lamps it has. */
	LAST(0.12F, 0);

	private static final DragonPhase[] ALL = values();
	/** The share of its health it begins at, and how many lamps are about it as it does (0 for whatever is left). */
	public final float from;
	public final int lamps;

	DragonPhase(final float from, final int lamps) {
		this.from = from;
		this.lamps = lamps;
	}

	public static DragonPhase of(final int number) {
		return ALL[Math.clamp(number, 0, ALL.length - 1)];
	}

	/** The one it is due to be in with this share of its health left. */
	public static DragonPhase at(final float left) {
		DragonPhase due = WHITE;
		for (DragonPhase phase : ALL) {
			if (left <= phase.from) {
				due = phase;
			}
		}
		return due;
	}
}
