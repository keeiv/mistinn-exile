package life.shizune.mistinn.client.tier;

import life.shizune.mistinn.client.grid.GridPanel;
import life.shizune.mistinn.tier.Tier;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.jspecify.annotations.Nullable;

/** A tier's colour laid behind a piece and drawn around it: one colour, or for the highest its whole run from top to bottom. */
public final class TierPaint {
	private TierPaint() {
	}

	/** Fills from one corner to the other with the tier, at the given alpha (0-255). */
	public static void fill(final GuiGraphicsExtractor g, final int x0, final int y0, final int x1, final int y1, final Tier tier, final int alpha) {
		int last = tier.shades() - 1;
		if (last == 0) {
			g.fill(x0, y0, x1, y1, tier.withAlpha(alpha));
			return;
		}
		for (int i = 0; i < last; i++) {
			g.fillGradient(x0, y0 + (y1 - y0) * i / last, x1, y0 + (y1 - y0) * (i + 1) / last, alpha << 24 | tier.shade(i), alpha << 24 | tier.shade(i + 1));
		}
	}

	/** A cell of the pack, on its tier inside a line of the same; null is a cell with nothing in it. */
	public static void cell(final GuiGraphicsExtractor g, final int x, final int y, final int width, final int height, final @Nullable Tier tier, final int alpha) {
		if (tier == null) {
			g.fill(x, y, x + width, y + height, GridPanel.EMPTY_CELL);
			g.outline(x, y, width, height, GridPanel.CELL_LINE);
			return;
		}
		fill(g, x + 1, y + 1, x + width - 1, y + height - 1, tier, alpha);
		outline(g, x, y, width, height, tier);
	}

	/** A line one pixel wide around a piece. */
	private static void outline(final GuiGraphicsExtractor g, final int x, final int y, final int width, final int height, final Tier tier) {
		if (tier.shades() == 1) {
			g.outline(x, y, width, height, tier.color);
			return;
		}
		fill(g, x, y, x + 1, y + height, tier, 0xFF);
		fill(g, x + width - 1, y, x + width, y + height, tier, 0xFF);
		g.fill(x + 1, y, x + width - 1, y + 1, 0xFF000000 | tier.shade(0));
		g.fill(x + 1, y + height - 1, x + width - 1, y + height, 0xFF000000 | tier.shade(tier.shades() - 1));
	}
}
