package life.shizune.mistinn.client.worldmap;

import java.util.List;
import life.shizune.mistinn.client.look.StationLook;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

/**
 * The station's frame round the hunter's map: the terminal's top bar and a strip under it naming the map and where the
 * hunter stands, a grid of the world's coordinates with the major lines numbered, a fog with faint scan lines where
 * nothing has been seen, the edition's light in the corners, a compass, a scale bar, a legend and a footer. Only
 * drawing lives here; what the map shows and how it moves stay with the screen.
 */
final class MapChrome {
	/** How tall the bar and the strip under it are together, and the footer. */
	static final int TOP = 38;
	static final int BOTTOM = 20;
	private static final int BAR = 22;
	private static final int FOG = 0xFF0B0D10;
	private static final int INK = 0xFF07090C;
	private static final int STRIP = 0xD00A0C10;
	private static final int TEXT = 0xFFE4DED0;
	private static final int DIM = 0xFF9AA4AA;
	private static final int FAINT = 0x90C8C4BA;
	private static final int RULE = 0x30FFFFFF;
	/** The grid's spacings and the scale bar's lengths, in blocks; the first that is wide enough on screen is used. */
	private static final int[] GRID = {16, 32, 64, 128, 256, 512, 1024, 2048, 4096};
	private static final int[] SCALES = {8, 16, 32, 64, 128, 256, 512, 1024, 2048, 4096};
	private static final int GRID_MIN = 40;
	private static final int SCALE_MIN = 36;
	/** The fewest lines a legend is worth opening for. */
	private static final int LEGEND_LEAST = 6;

	/** One line of the legend: its mark, drawn about a point, and what it means. */
	interface Mark {
		void draw(GuiGraphicsExtractor g, int x, int y);
	}

	/** A line of the legend: a mark and its name. */
	record Entry(Mark mark, Component name) {
	}

	private MapChrome() {
	}

	/** The fog where nothing has been seen, with faint scan lines as on the station's screens. */
	static void fog(final GuiGraphicsExtractor g, final int width, final int height) {
		g.fill(0, 0, width, height, FOG);
		for (int y = TOP; y < height - BOTTOM; y += 3) {
			g.fill(0, y, width, y + 1, 0x07FFFFFF);
		}
	}

	/** The world's grid over the land, every major line numbered along the top and the left. */
	static void grid(final GuiGraphicsExtractor g, final Font font, final ExploredMapScreen map, final float scale) {
		int step = GRID[GRID.length - 1];
		for (int candidate : GRID) {
			if (candidate * scale >= GRID_MIN) {
				step = candidate;
				break;
			}
		}
		int top = TOP;
		int bottom = map.height - BOTTOM;
		double[] from = map.toWorld(0, top);
		double[] to = map.toWorld(map.width, bottom);
		for (long i = Mth.floor(from[0] / step); i <= Mth.floor(to[0] / step); i++) {
			int x = (int) Math.round(map.toScreen(i * step, 0)[0]);
			boolean major = Math.floorMod(i, 4L) == 0;
			g.fill(x, top, x + 1, bottom, major ? 0x22FFFFFF : 0x0EFFFFFF);
			if (major) {
				g.text(font, String.valueOf(i * step), x + 3, top + 4, FAINT, false);
			}
		}
		for (long i = Mth.floor(from[1] / step); i <= Mth.floor(to[1] / step); i++) {
			int y = (int) Math.round(map.toScreen(0, i * step)[1]);
			boolean major = Math.floorMod(i, 4L) == 0;
			g.fill(0, y, map.width, y + 1, major ? 0x22FFFFFF : 0x0EFFFFFF);
			if (major && y > top + 14) {
				g.text(font, String.valueOf(i * step), 4, y + 3, FAINT, false);
			}
		}
	}

	/** Shade along the top and foot of the map, and the edition's light in its four corners. */
	static void edges(final GuiGraphicsExtractor g, final int width, final int height) {
		int bottom = height - BOTTOM;
		g.fillGradient(0, TOP, width, TOP + 28, 0xA0050608, 0x00050608);
		g.fillGradient(0, bottom - 28, width, bottom, 0x00050608, 0xA0050608);
		int accent = 0xFF000000 | StationLook.accent();
		int inset = 6;
		int arm = 12;
		int[][] corners = {{inset, TOP + inset, 1, 1}, {width - inset - 1, TOP + inset, -1, 1}, {inset, bottom - inset - 1, 1, -1},
			{width - inset - 1, bottom - inset - 1, -1, -1}};
		for (int[] c : corners) {
			int x = c[0];
			int y = c[1];
			g.fill(Math.min(x, x + c[2] * arm), y, Math.max(x, x + c[2] * arm) + 1, y + 1, accent);
			g.fill(x, Math.min(y, y + c[3] * arm), x + 1, Math.max(y, y + c[3] * arm) + 1, accent);
		}
	}

	/** The terminal's bar, then the strip naming the map and where the hunter stands, and where the pointer is. */
	static void header(final GuiGraphicsExtractor g, final Font font, final int width, final Component title, final Component here,
		final @Nullable Component pointer) {
		StationLook.bar(g, font, width, "RUST ANCHOR STATION // HUNTER'S MAP");
		g.fill(0, BAR, width, TOP - 1, STRIP);
		g.fill(0, TOP - 1, width, TOP, RULE);
		g.fill(12, BAR + 5, 14, BAR + 11, 0xFF000000 | StationLook.accent());
		g.text(font, title, 20, BAR + 4, TEXT, true);
		int after = 20 + font.width(title) + 14;
		g.text(font, here, after, BAR + 4, DIM, false);
		if (pointer != null) {
			int px = width - 12 - font.width(pointer);
			if (px > after + font.width(here) + 12) {
				g.text(font, pointer, px, BAR + 4, DIM, false);
			}
		}
	}

	/** The footer: how the way home stands on the left, and how the map is used on the right when there is room. */
	static void footer(final GuiGraphicsExtractor g, final Font font, final int width, final int height, final Component status,
		final Component help) {
		int top = height - BOTTOM;
		g.fill(0, top, width, height, STRIP);
		g.fill(0, top, width, top + 1, RULE);
		g.text(font, status, 12, top + 6, DIM, false);
		int hx = width - 12 - font.width(help);
		if (hx > 12 + font.width(status) + 20) {
			g.text(font, help, hx, top + 6, 0xFF6E767C, false);
		}
	}

	/** A compass in the upper right: north up, as the map is always drawn. */
	static void compass(final GuiGraphicsExtractor g, final Font font, final int width) {
		int cx = width - 30;
		int cy = TOP + 30;
		int r = 13;
		g.fill(cx - r - 3, cy - r - 3, cx + r + 4, cy + r + 4, 0x900A0C10);
		for (int i = 0; i < 48; i++) {
			double a = i * Math.PI * 2.0 / 48;
			int x = (int) Math.round(cx + Math.cos(a) * r);
			int y = (int) Math.round(cy + Math.sin(a) * r);
			g.fill(x, y, x + 1, y + 1, i % 12 == 0 ? 0xC0E4DED0 : 0x50E4DED0);
		}
		int accent = 0xFF000000 | StationLook.accent();
		// the needle: north in the accent, south dark
		for (int i = 0; i <= 8; i++) {
			int half = Math.max(0, (8 - i) / 3);
			g.fill(cx - half, cy - i, cx + half + 1, cy - i + 1, accent);
			g.fill(cx - half, cy + i, cx + half + 1, cy + i + 1, 0xFF3A3E46);
		}
		g.text(font, "N", cx - font.width("N") / 2 + 1, cy - r - 12, accent, true);
	}

	/** A scale bar in the lower left: four bands, its length in blocks beside it. */
	static void scaleBar(final GuiGraphicsExtractor g, final Font font, final int height, final float scale) {
		int blocks = SCALES[SCALES.length - 1];
		for (int candidate : SCALES) {
			if (candidate * scale >= SCALE_MIN) {
				blocks = candidate;
				break;
			}
		}
		int length = Math.round(blocks * scale);
		int x = 14;
		int y = height - BOTTOM - 16;
		g.fill(x - 4, y - 5, x + length + 50, y + 9, 0x900A0C10);
		g.fill(x - 1, y - 1, x + length + 1, y + 4, INK);
		int accent = 0xFF000000 | StationLook.accent();
		for (int i = 0; i < 4; i++) {
			int a = x + i * length / 4;
			int b = x + (i + 1) * length / 4;
			g.fill(a, y, b, y + 3, i % 2 == 0 ? accent : 0xFFE4DED0);
		}
		g.text(font, Component.translatable("gui.mistinn.map.blocks", blocks), x + length + 6, y - 2, TEXT, true);
	}

	/**
	 * The legend in the lower right, above the footer: what each mark means, then how the map is used. Closed, or when
	 * the window is too short for it, a small tab says how to open it.
	 */
	static void legend(final GuiGraphicsExtractor g, final Font font, final int width, final int height, final List<Entry> lines,
		final boolean open) {
		List<Entry> entries = lines;
		List<Component> keys = List.of(Component.translatable("gui.mistinn.map.keys.zoom"), Component.translatable("gui.mistinn.map.keys.move"),
			Component.translatable("gui.mistinn.map.keys.home"), Component.translatable("gui.mistinn.map.keys.go"),
			Component.translatable("gui.mistinn.map.keys.hide"));
		int h = entries.size() * 11 + keys.size() * 10 + 15;
		if (height - BOTTOM - h - 10 < TOP + 52) {
			// too short to sit under the compass with every key: the marks stay, the keys fold to the one that hides it
			keys = keys.subList(keys.size() - 1, keys.size());
			h = entries.size() * 11 + keys.size() * 10 + 15;
		}
		int shown = entries.size();
		while (shown > LEGEND_LEAST && height - BOTTOM - h - 10 < TOP + 52) {
			// still too short: the last lines matter least
			shown--;
			h -= 11;
		}
		entries = entries.subList(0, shown);
		int textW = 0;
		for (Entry entry : entries) {
			textW = Math.max(textW, font.width(entry.name()) + 22);
		}
		for (Component key : keys) {
			textW = Math.max(textW, font.width(key));
		}
		int w = textW + 16;
		int accent = StationLook.accent();
		if (!open || height - BOTTOM - h - 10 < TOP + 52) {
			Component tab = Component.translatable("gui.mistinn.map.keys.show");
			int tw = font.width(tab) + 14;
			int tx = width - tw - 10;
			int ty = height - BOTTOM - 22;
			g.fill(tx, ty, tx + tw, ty + 14, 0xB00A0C10);
			g.fill(tx, ty, tx + 2, ty + 14, 0xFF000000 | accent);
			g.text(font, tab, tx + 8, ty + 3, DIM, false);
			return;
		}
		int x = width - w - 10;
		int y = height - BOTTOM - h - 10;
		g.fill(x, y, x + w, y + h, 0xC00A0C10);
		g.fill(x, y, x + w, y + 1, 0xA0000000 | accent);
		int row = y + 5;
		for (Entry entry : entries) {
			entry.mark().draw(g, x + 13, row + 4);
			g.text(font, entry.name(), x + 24, row, DIM, false);
			row += 11;
		}
		g.fill(x + 8, row + 2, x + w - 8, row + 3, RULE);
		row += 7;
		for (Component key : keys) {
			g.text(font, key, x + 8, row, 0xFF7E868C, false);
			row += 10;
		}
	}

	/** The hunter: an arrow in the edition's light pointing the way they face, with a slow ring round it. */
	static void hunter(final GuiGraphicsExtractor g, final int x, final int y, final float yaw) {
		double a = Math.toRadians(yaw);
		double fx = -Math.sin(a);
		double fy = Math.cos(a);
		float beat = (System.currentTimeMillis() % 2000L) / 2000.0F;
		int ring = 5 + Math.round(beat * 7);
		int alpha = Math.round((1.0F - beat) * 150) << 24;
		int accent = StationLook.accent();
		for (int i = 0; i < 32; i++) {
			double t = i * Math.PI * 2.0 / 32;
			int px = (int) Math.round(x + Math.cos(t) * ring);
			int py = (int) Math.round(y + Math.sin(t) * ring);
			g.fill(px, py, px + 1, py + 1, alpha | accent);
		}
		arrow(g, x, y, fx, fy, 1.5, 0xFF07090C);
		arrow(g, x, y, fx, fy, 1.0, 0xFF000000 | accent);
		g.fill(x, y, x + 1, y + 1, 0xFFFFF4DC);
	}

	/** A filled arrowhead pointing along (fx, fy), grown by k, drawn pixel by pixel. */
	private static void arrow(final GuiGraphicsExtractor g, final int x, final int y, final double fx, final double fy, final double k,
		final int colour) {
		// the tip ahead, the two barbs behind and to the sides, and the notch between them
		double[][] shape = {{0.0, 6.0}, {-4.5, -4.0}, {0.0, -1.5}, {4.5, -4.0}};
		double[] px = new double[4];
		double[] py = new double[4];
		for (int i = 0; i < 4; i++) {
			double side = shape[i][0] * k;
			double ahead = shape[i][1] * k;
			px[i] = x + 0.5 + fx * ahead - fy * side;
			py[i] = y + 0.5 + fy * ahead + fx * side;
		}
		int r = (int) Math.ceil(7 * k);
		for (int dy = -r; dy <= r; dy++) {
			for (int dx = -r; dx <= r; dx++) {
				double cx = x + dx + 0.5;
				double cy = y + dy + 0.5;
				if (inside(cx, cy, px[0], py[0], px[1], py[1], px[2], py[2]) || inside(cx, cy, px[0], py[0], px[2], py[2], px[3], py[3])) {
					g.fill(x + dx, y + dy, x + dx + 1, y + dy + 1, colour);
				}
			}
		}
	}

	private static boolean inside(final double x, final double y, final double ax, final double ay, final double bx, final double by,
		final double cx, final double cy) {
		double d1 = (x - bx) * (ay - by) - (ax - bx) * (y - by);
		double d2 = (x - cx) * (by - cy) - (bx - cx) * (y - cy);
		double d3 = (x - ax) * (cy - ay) - (cx - ax) * (y - ay);
		boolean negative = d1 < 0 || d2 < 0 || d3 < 0;
		boolean positive = d1 > 0 || d2 > 0 || d3 > 0;
		return !(negative && positive);
	}
}
