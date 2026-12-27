package life.shizune.mistinn.client.wendrake;

import life.shizune.mistinn.wendrake.Whereabouts;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** The mark of a hunter's own wendrake on their maps: its head and crest, pale; gold while it is on its way to them, red where it lies beaten. */
public final class WendrakeSign {
	private static final int EDGE = 0xFF10161A;
	private static final int PALE = 0xFFDCE6E8;
	private static final int COMING = 0xFFF0C060;
	private static final int RESTS = 0xFFB08840;
	private static final int BEATEN = 0xFFE0402A;
	private static final String[] ROWS = {"##  ##   ", "  #####  ", "###.#####", " ########", " ###     ", " ###     ", "####     "};

	private WendrakeSign() {
	}

	/** Draws it centred on a point; one on its way goes light and dark as {@code bright} does. */
	public static void draw(final GuiGraphicsExtractor g, final int x, final int y, final Whereabouts where, final boolean bright) {
		int colour = where.downed() ? BEATEN : !where.coming() ? PALE : bright ? COMING : RESTS;
		int left = x - ROWS[0].length() / 2;
		int top = y - ROWS.length / 2;
		for (int pass = 0; pass < 2; pass++) {
			for (int row = 0; row < ROWS.length; row++) {
				for (int column = 0; column < ROWS[row].length(); column++) {
					char mark = ROWS[row].charAt(column);
					if (mark != ' ') {
						int out = pass == 0 ? 1 : 0;
						g.fill(left + column - out, top + row - out, left + column + 1 + out, top + row + 1 + out, pass == 0 || mark == '.' ? EDGE : colour);
					}
				}
			}
		}
	}
}
