package life.shizune.mistinn.client.worldmap;

import static life.shizune.mistinn.client.worldmap.WorldMapScreen.ACCENT;
import static life.shizune.mistinn.client.worldmap.WorldMapScreen.DIM;
import static life.shizune.mistinn.client.worldmap.WorldMapScreen.GOLD;
import static life.shizune.mistinn.client.worldmap.WorldMapScreen.GREY;
import static life.shizune.mistinn.client.worldmap.WorldMapScreen.TEXT;

import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.Mistinn;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

/** What lies on the world map: the veil over a place still in the fog, each place's marker, and its name wherever there is room for it. */
final class WorldMapMarks {
	private static final Identifier VEIL = Mistinn.id("textures/gui/worldmap/veil.png");
	private static final int VEIL_W = 48;
	private static final int VEIL_H = 32;
	private static final int SALT = 0xE8E2D2;

	private final WorldMapScreen map;
	/** Shapes on the screen that a place's name must not cover, gathered each frame as things are drawn. */
	private final List<int[]> taken = new ArrayList<>();

	WorldMapMarks(final WorldMapScreen map) {
		this.map = map;
	}

	/** A new frame: nothing is covered yet. */
	void clear() {
		this.taken.clear();
	}

	private boolean free(final int x0, final int y0, final int x1, final int y1) {
		if (x0 < 2 || y0 < 2 || x1 > this.map.width - 2 || y1 > this.map.height - 2) {
			return false;
		}
		for (int[] r : this.taken) {
			if (x0 < r[2] && x1 > r[0] && y0 < r[3] && y1 > r[1]) {
				return false;
			}
		}
		return true;
	}

	void take(final int x0, final int y0, final int x1, final int y1) {
		this.taken.add(new int[] {x0, y0, x1, y1});
	}

	/** In the fog: a veil over what is drawn there. */
	void drawVeil(final GuiGraphicsExtractor g, final WorldMap.Place place, final float time) {
		float scale = this.map.scale();
		int w = Math.round((place.x1() - place.x0() + 14) * scale);
		int h = Math.round((place.y1() - place.y0() + 10) * scale);
		int vx = Math.round(this.map.sx((place.x0() + place.x1()) / 2.0F)) - w / 2;
		int vy = Math.round(this.map.sy((place.y0() + place.y1()) / 2.0F)) - h / 2;
		if (vy > this.map.height || vy + h < 0) {
			return;
		}
		float drift = Mth.sin(time * 0.7F + place.x()) * 1.5F;
		g.blit(RenderPipelines.GUI_TEXTURED, VEIL, vx + Math.round(drift), vy, 0.0F, 0.0F, w, h, VEIL_W, VEIL_H, VEIL_W, VEIL_H, 0xF0FFFFFF);
	}

	void drawMarker(final GuiGraphicsExtractor g, final WorldMap.Place place, final boolean hot, final float time) {
		int x = Math.round(this.map.sx(place.x()));
		int y = Math.round(this.map.sy(place.y()));
		if (y < -10 || y > this.map.height + 10) {
			return;
		}
		boolean open = this.open(place);
		this.take(x - 5, y - 5, x + 6, y + 6);
		if (!WorldMapScreen.shown(place)) {
			if (place.kind() == WorldMap.Kind.STOP && place.label()) {
				diamond(g, x, y, 3, 0xFF4A4741);
				g.text(this.map.getFont(), "?", x - 2, y - 13, hot ? GREY : DIM, true);
				this.take(x - 3, y - 14, x + 4, y - 4);
			}
			return;
		}
		if (place.kind() == WorldMap.Kind.LANDMARK) {
			g.fill(x - 2, y - 2, x + 2, y + 2, 0xFF141418);
			g.fill(x - 1, y - 1, x + 1, y + 1, hot ? GOLD : 0xFF8A857C);
			return;
		}
		if (open) {
			float pulse = 0.5F + 0.5F * Mth.sin(time * 4.0F);
			ring(g, x, y, 8 + Math.round(pulse), (int) (160 + 80 * pulse) << 24 | ACCENT);
		}
		int r = hot || open ? 4 : 3;
		diamond(g, x, y, r + 1, 0xFF141418);
		diamond(g, x, y, r, hot || open ? GOLD : 0xFF000000 | SALT);
	}

	boolean open(final WorldMap.Place place) {
		return this.map.selected() != null && this.map.selected().id().equals(place.of());
	}

	/**
	 * A place's name beside its marker, after its chapter's mark: to the right if there is room, else to the left,
	 * below or above; where none is free, the chapter's mark alone, or nothing.
	 */
	void drawLabel(final GuiGraphicsExtractor g, final WorldMap.Place place, final boolean hot) {
		int x = Math.round(this.map.sx(place.x()));
		int y = Math.round(this.map.sy(place.y()));
		if (y < -10 || y > this.map.height + 10) {
			return;
		}
		boolean shown = WorldMapScreen.shown(place);
		if (!shown && !hot || !place.label()) {
			return;
		}
		boolean open = this.open(place);
		Component name = Component.translatable(shown ? place.key() : "worldmap.mistinn.hidden");
		Component chip = shown && place.kind() == WorldMap.Kind.STOP ? chip(place.chapter()) : null;
		int chipW = chip == null ? 0 : this.map.getFont().width(chip) + 5;
		int w = chipW + this.map.getFont().width(name);
		// beside the marker first; then beside the middle of the drawing, for a marker under the title
		int cy = Math.round(this.map.sy((place.y0() + place.y1()) / 2.0F));
		int right = Math.round(this.map.sx(place.x1()));
		int left = Math.round(this.map.sx(place.x0()));
		int[][] spots = {{x + 8, y - 4}, {x - 8 - w, y - 4}, {x - w / 2, y + 8}, {x - w / 2, y - 17}, {right + 4, cy - 4}, {left - 4 - w, cy - 4}};
		int[] chosen = null;
		for (int[] at : spots) {
			if (this.free(at[0] - 1, at[1] - 1, at[0] + w + 1, at[1] + 10)) {
				chosen = at;
				break;
			}
		}
		// the name under the pointer or of the open stop is always shown, over others if it must
		if (chosen == null && (hot || open)) {
			chosen = spots[4][0] + w < this.map.width - 2 ? spots[4] : spots[5];
		}
		if (chosen != null) {
			int lx = chosen[0];
			int ly = chosen[1];
			this.take(lx - 1, ly - 1, lx + w + 1, ly + 10);
			if (chip != null) {
				g.fill(lx - 1, ly - 1, lx + chipW - 2, ly + 9, 0xD20E1216);
				g.text(this.map.getFont(), chip, lx + 1, ly, 0xFF000000 | ACCENT, false);
			}
			int colour = hot || open ? GOLD : shown && place.kind() == WorldMap.Kind.STOP ? TEXT : GREY;
			if (hot && !open) {
				g.fill(lx + chipW - 2, ly - 1, lx + w + 1, ly + 9, 0xA00E1216);
			}
			g.text(this.map.getFont(), name, lx + chipW, ly, colour, true);
			return;
		}
		if (chip != null && this.free(x + 7, y - 5, x + 8 + chipW, y + 9)) {
			this.take(x + 7, y - 5, x + 8 + chipW, y + 9);
			g.fill(x + 7, y - 5, x + 6 + chipW, y + 5, 0xD20E1216);
			g.text(this.map.getFont(), chip, x + 9, y - 4, 0xFF000000 | ACCENT, false);
		}
	}

	private static @Nullable Component chip(final int chapter) {
		return chapter < -1 ? null : Component.translatable("worldmap.mistinn.chip." + (chapter < 0 ? "training" : chapter));
	}

	static void diamond(final GuiGraphicsExtractor g, final int x, final int y, final int r, final int colour) {
		for (int i = -r; i <= r; i++) {
			int half = r - Math.abs(i);
			g.fill(x - half, y + i, x + half + 1, y + i + 1, colour);
		}
	}

	private static void ring(final GuiGraphicsExtractor g, final int x, final int y, final int r, final int colour) {
		for (int i = 0; i < 48; i++) {
			double angle = i / 48.0 * Math.PI * 2.0;
			int px = x + (int) Math.round(Math.cos(angle) * r);
			int py = y + (int) Math.round(Math.sin(angle) * r);
			g.fill(px, py, px + 1, py + 1, colour);
		}
	}
}
