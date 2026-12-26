package life.shizune.mistinn.client.map;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/** The mark of a hunter's nemesis on their maps: a small red skull. */
public final class NemesisSign {
	private static final int EDGE = 0xFF1A0806;
	private static final int BRIGHT = 0xFFE0402A;
	private static final int DIM = 0xFF8A2A20;
	/** The skull, row by row from the top: {@code #} bone, {@code .} the dark of it. */
	private static final String[] ROWS = {" ##### ", "#######", "#..#..#", "#..#..#", "###.###", " ##### ", " #.#.# "};

	private NemesisSign() {
	}

	/** Draws it centred on a point. */
	public static void draw(final GuiGraphicsExtractor g, final int x, final int y, final boolean bright) {
		int left = x - ROWS[0].length() / 2;
		int top = y - ROWS.length / 2;
		int bone = bright ? BRIGHT : DIM;
		each((column, row, mark) -> g.fill(left + column - 1, top + row - 1, left + column + 2, top + row + 2, EDGE));
		each((column, row, mark) -> g.fill(left + column, top + row, left + column + 1, top + row + 1, mark == '#' ? bone : EDGE));
	}

	private interface Pixel {
		void at(int column, int row, char mark);
	}

	private static void each(final Pixel pixel) {
		for (int row = 0; row < ROWS.length; row++) {
			for (int column = 0; column < ROWS[row].length(); column++) {
				if (ROWS[row].charAt(column) != ' ') {
					pixel.at(column, row, ROWS[row].charAt(column));
				}
			}
		}
	}
}
