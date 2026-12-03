package life.shizune.mistinn.client.look;

/** The colours the base game's pale-card toasts take on the station's ink card. */
public final class ToastInk {
	/** The lamp's amber, for titles and progress. */
	public static final int TITLE = 0xFFE0A848;
	/** Salt white, for the lines under a title. */
	public static final int BODY = 0xFFC8C4BA;
	/** Worn iron, for a progress track. */
	public static final int TRACK = 0xFF3A3E46;
	/** Rust, for progress that is falling back. */
	public static final int RUST = 0xFFA0532C;

	private ToastInk() {
	}

	/** The base game's dark purple becomes amber and its black becomes salt white; any other colour is kept. */
	public static int recolour(final int colour) {
		int rgb = colour & 0xFFFFFF;
		if (rgb == 0x500050) {
			return colour & 0xFF000000 | TITLE & 0xFFFFFF;
		}
		if (rgb == 0) {
			return colour & 0xFF000000 | BODY & 0xFFFFFF;
		}
		return colour;
	}
}
