package life.shizune.mistinn.client.look;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.server.level.progress.ChunkLoadStatusView;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import org.jspecify.annotations.Nullable;

/**
 * The map of chunks drawn while a world loads, as the station's survey plate shows it rather than the base game's
 * coloured squares: an iron-rimmed plate, each chunk a cell that rises out of the mist as it is made (grey survey, then
 * the moor's olive, then the edition's light as it is lit) and ends salt-white once it is whole, a slow sweep passing
 * over it, and the drop point marked in the middle. It keeps the base game's place and size, so the words above it and
 * the gauge below stay where they were.
 */
public final class LoadingMap {
	private static final int PLATE = 0xE00C0E12;
	private static final int RIM = 0xFF3A3E46;
	private static final int RIM_DARK = 0xFF08090B;
	private static final int UNMADE = 0xFF161A20;
	private static final int SURVEYED = 0xFF2C333C;
	private static final int SHAPED = 0xFF3E4752;
	private static final int GROUND = 0xFF4E5040;
	private static final int GROWN = 0xFF465A4C;
	private static final int WHOLE = 0xFFE8E2D2;
	/** How long the sweep takes to cross the plate, in milliseconds. */
	private static final long SWEEP = 2400L;

	private LoadingMap() {
	}

	/** Draws the plate centred on (x, y): cells {@code size} wide, {@code margin} apart, as the base game lays them. */
	public static void draw(final GuiGraphicsExtractor g, final int x, final int y, final int size, final int margin, final ChunkLoadStatusView view) {
		int step = size + margin;
		int cells = view.radius() * 2 + 1;
		int span = cells * step - margin;
		int left = x - span / 2;
		int top = y - span / 2;
		int accent = StationLook.accent();
		// the plate, its iron rim and corner brackets in the accent
		g.fill(left - 4, top - 4, left + span + 4, top + span + 4, RIM_DARK);
		g.fill(left - 3, top - 3, left + span + 3, top + span + 3, RIM);
		g.fill(left - 2, top - 2, left + span + 2, top + span + 2, PLATE);
		brackets(g, left - 4, top - 4, span + 8, 0xFF000000 | accent);
		for (int cx = 0; cx < cells; cx++) {
			int px = left + cx * step;
			for (int cz = 0, end; cz < cells; cz = end) {
				int colour = colour(view.get(cx, cz), accent);
				// cells of one colour that touch are drawn as one: each thing drawn is held against all those before it, and
				// there are a thousand cells on the plate of a wide view
				for (end = cz + 1; margin == 0 && end < cells && colour(view.get(cx, end), accent) == colour;) {
					end++;
				}
				g.fill(px, top + cz * step, px + size, top + end * step - margin, colour);
			}
		}
		// the sweep: a faint band of light passing down the plate
		float t = (Util.getMillis() % SWEEP) / (float) SWEEP;
		int sweepY = top + Mth.floor(t * (span + 6)) - 3;
		for (int i = 0; i < 3; i++) {
			int row = sweepY + i;
			if (row >= top && row < top + span) {
				g.fill(left, row, left + span, row + 1, (0x18 + i * 0x10) << 24 | accent);
			}
		}
		// the drop point: a small cross in the accent over the middle cell
		int mx = left + view.radius() * step + size / 2;
		int my = top + view.radius() * step + size / 2;
		g.fill(mx - 3, my, mx + 4, my + 1, 0xFF000000 | accent);
		g.fill(mx, my - 3, mx + 1, my + 4, 0xFF000000 | accent);
	}

	/** The colour of a chunk made this far: mist while it is planned, the moor as its ground is laid, light as it is lit. */
	static int colour(final @Nullable ChunkStatus status, final int accent) {
		if (status == null || status == ChunkStatus.EMPTY) {
			return UNMADE;
		}
		if (status == ChunkStatus.FULL) {
			return WHOLE;
		}
		if (status == ChunkStatus.SPAWN) {
			return 0xFF000000 | accent;
		}
		if (status == ChunkStatus.LIGHT || status == ChunkStatus.INITIALIZE_LIGHT) {
			return 0xFF000000 | dim(accent);
		}
		if (status == ChunkStatus.FEATURES) {
			return GROWN;
		}
		if (status == ChunkStatus.TERRAIN) {
			return GROUND;
		}
		return status == ChunkStatus.BIOMES ? SHAPED : SURVEYED;
	}

	private static int dim(final int rgb) {
		int r = (rgb >> 16 & 0xFF) / 2;
		int gr = (rgb >> 8 & 0xFF) / 2;
		int b = (rgb & 0xFF) / 2;
		return r << 16 | gr << 8 | b;
	}

	/** Four corner brackets round a square {@code side} wide, as the station's frames have. */
	private static void brackets(final GuiGraphicsExtractor g, final int x, final int y, final int side, final int colour) {
		int arm = Math.max(4, side / 8);
		int r = x + side;
		int b = y + side;
		g.fill(x, y, x + arm, y + 1, colour);
		g.fill(x, y, x + 1, y + arm, colour);
		g.fill(r - arm, y, r, y + 1, colour);
		g.fill(r - 1, y, r, y + arm, colour);
		g.fill(x, b - 1, x + arm, b, colour);
		g.fill(x, b - arm, x + 1, b, colour);
		g.fill(r - arm, b - 1, r, b, colour);
		g.fill(r - 1, b - arm, r, b, colour);
	}
}
