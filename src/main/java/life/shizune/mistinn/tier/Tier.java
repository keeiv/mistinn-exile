package life.shizune.mistinn.tier;

/**
 * The eight tiers, lowest first. I to VI use the colours the owner set (grey, green, blue,
 * purple, gold, red); N is rust brown, for unrated scrap from the border world. VII is above red and is
 * no one colour: gold runs through rose and violet into ice.
 */
public enum Tier {
	N("N", 0xFF8A6448),
	I("I", 0xFF9AA0A6),
	II("II", 0xFF4CAF50),
	III("III", 0xFF3D8BFF),
	IV("IV", 0xFFA35BE8),
	V("V", 0xFFE8B33A),
	VI("VI", 0xFFE5484D),
	VII("VII", 0xFFFF9BD2, 0xFFFFDC8C, 0xFFFF8FC4, 0xFFB9A0FF, 0xFF86EBFF);

	public final String label;
	/** Opaque ARGB colour of the tier's diamond and name, and what stands for it where only one colour will do. */
	public final int color;
	/** The colours it runs through, from first to last; the one colour alone for a tier that has no more. */
	private final int[] run;

	Tier(final String label, final int color, final int... run) {
		this.label = label;
		this.color = color;
		this.run = run.length == 0 ? new int[] {color} : run;
	}

	/** RGB without alpha, for text styles. */
	public int rgb() {
		return this.color & 0xFFFFFF;
	}

	/** The tier's colour at the given alpha (0-255), for slot backgrounds. */
	public int withAlpha(final int alpha) {
		return (alpha << 24) | this.rgb();
	}

	/** How many colours the tier runs through: one for all but the highest. */
	public int shades() {
		return this.run.length;
	}

	/** One of the colours it runs through, without alpha. */
	public int shade(final int index) {
		return this.run[index] & 0xFFFFFF;
	}

	/** The colour a share of the way along its run, from 0 to 1, without alpha. */
	public int along(final float share) {
		float at = Math.clamp(share, 0.0F, 1.0F) * (this.run.length - 1);
		int from = Math.min((int) at, Math.max(0, this.run.length - 2));
		int to = Math.min(from + 1, this.run.length - 1);
		int mixed = 0;
		for (int shift = 16; shift >= 0; shift -= 8) {
			int a = this.run[from] >> shift & 0xFF;
			int b = this.run[to] >> shift & 0xFF;
			mixed |= Math.round(a + (b - a) * (at - from)) << shift;
		}
		return mixed;
	}

	/** Lower-case id used in item names: n, 1 ... 7. */
	public String id() {
		return this == N ? "n" : Integer.toString(this.ordinal());
	}
}
