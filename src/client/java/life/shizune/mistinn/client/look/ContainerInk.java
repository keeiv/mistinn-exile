package life.shizune.mistinn.client.look;

/** The colours the base game's container screens write in, taken over for the station's ink panels. */
public final class ContainerInk {
	/** Salt white, for a screen's title and the pack's label. */
	public static final int LABEL = 0xFFC8C4BA;
	/** The ink the station's container panels are painted in, between and around their slots. */
	public static final int PANEL = 0xFF161A20;
	/** Dimmed salt, for the enchanting table's runes; the base game halves it for an option out of reach. */
	public static final int RUNE = 0xFF8F8A7E;
	/** Pale verdigris, the same as the experience level, for an enchantment's cost in levels. */
	public static final int COST = 0xFFA6D9BE;
	/** Dark verdigris, for a cost the hunter cannot pay yet. */
	public static final int COST_SHORT = 0xFF4F6A5E;
	/** The base game's dark grey label, meant for its pale stone panels. */
	private static final int STONE_GREY = 0x404040;

	private ContainerInk() {
	}

	/** The base game's dark grey becomes salt white, keeping its alpha; any other colour is kept. */
	public static int recolour(final int colour) {
		if ((colour & 0xFFFFFF) == STONE_GREY) {
			return colour & 0xFF000000 | LABEL & 0xFFFFFF;
		}
		return colour;
	}
}
