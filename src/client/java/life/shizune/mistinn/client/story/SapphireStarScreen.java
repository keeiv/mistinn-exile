package life.shizune.mistinn.client.story;

import java.util.Set;
import life.shizune.mistinn.client.anim.Motion;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/**
 * What the story leaves its hunter with, after its very last page: a blue star over a dark shore, and a wish. The
 * wish is in English whatever the language. With its first line the star is there; with its second, lamps are lit
 * along the shore, one from another. A click shows it all, the next closes it, and Esc closes it at once.
 */
public class SapphireStarScreen extends Screen {
	/** The cards that are the last of a story: chapter 7's, and the epic's. */
	private static final Set<String> AFTER = Set.of("chain_end", "epic_home");
	private static final int LINE = 0xEAF1FF;
	private static final int STAR = 0x4F8DFF;
	private static final int CORE = 0xE4F0FF;
	private static final int LAMP = 0xFFB454;
	private static final int HINT = 0x5E6B86;
	/** When each thing comes, in seconds, and how long it takes to be all there. */
	private static final float RISES = 0.4F;
	private static final float LIGHT = 2.4F;
	private static final float OTHERS = 5.2F;
	private static final float LAMPS = 5.8F;
	private static final float EACH = 0.28F;
	private static final float WHOLE = 9.0F;
	private static final float FADE = 1.6F;
	private static final int LAMP_COUNT = 11;

	private float ticks;

	public SapphireStarScreen() {
		super(Component.translatable("story.mistinn.star.0"));
	}

	/** Whether this card is the last of its story. */
	static boolean follows(final String card) {
		return AFTER.contains(card);
	}

	@Override
	public void tick() {
		this.ticks++;
	}

	/** How much of what begins at {@code start} is there, 0 to 1. */
	private static float in(final float t, final float start) {
		return Motion.outCubic(Motion.progress(t, start, FADE));
	}

	/** Shows everything at once, or, everything shown, closes. */
	public void advance() {
		if (this.ticks < WHOLE * 20.0F) {
			this.ticks = WHOLE * 20.0F;
			return;
		}
		this.onClose();
	}

	@Override
	public boolean mouseClicked(final MouseButtonEvent event, final boolean doubleClick) {
		this.advance();
		return true;
	}

	@Override
	public boolean keyPressed(final KeyEvent event) {
		int key = event.key();
		if (key == com.mojang.blaze3d.platform.InputConstants.KEY_SPACE || key == com.mojang.blaze3d.platform.InputConstants.KEY_RETURN) {
			this.advance();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public void extractBackground(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
		int w = this.width;
		int h = this.height;
		float t = (this.ticks + a) / 20.0F;
		g.fill(0, 0, w, h, 0xFF000000);
		// the night is a little blue where the star is
		int night = Math.round(0x48 * in(t, RISES));
		if (night > 0) {
			g.fillGradient(0, 0, w, this.shore(), night << 24 | 0x0B1C44, night / 3 << 24 | 0x0B1C44);
		}
		int px = Math.max(1, Math.round(h / 180.0F));
		this.far(g, t, px);
		this.star(g, t, px);
		this.lamps(g, t, px);
	}

	private int shore() {
		return Math.round(this.height * 0.8F);
	}

	/** Small stars, far off and faint, that take nothing from the one. */
	private void far(final GuiGraphicsExtractor g, final float t, final int px) {
		float there = in(t, RISES);
		for (int i = 0; i < 46; i++) {
			float x = Mth.frac(i * 0.6180340F + 0.13F) * this.width;
			float y = Mth.frac(i * 0.4142136F + 0.29F) * this.shore() * 0.92F;
			int alpha = Math.round((34 + 22 * Mth.sin(t * 0.8F + i * 2.1F)) * there);
			if (alpha > 0) {
				g.fill((int) x, (int) y, (int) x + px, (int) y + px, alpha << 24 | 0xB9C8E8);
			}
		}
	}

	/** The star: four long points and a white heart, breathing slowly. */
	private void star(final GuiGraphicsExtractor g, final float t, final int px) {
		float there = in(t, RISES);
		if (there <= 0.0F) {
			return;
		}
		int cx = this.width / 2;
		int cy = Math.round(this.height * 0.27F);
		float breath = 0.5F + 0.5F * Mth.sin(t * 1.3F);
		// its glow, in rings
		for (int ring = 16; ring > 0; ring--) {
			int alpha = Math.round((5 + 3 * breath) * there);
			this.row(g, cx, cy, ring * 2, px, alpha << 24 | STAR);
		}
		int points = Math.round((17 + 2 * breath) * there);
		for (int y = -points; y <= points; y++) {
			for (int x = -points; x <= points; x++) {
				int ax = Math.abs(x);
				int ay = Math.abs(y);
				if (ax * ay > 5 || ax + ay > points) {
					continue;
				}
				float out = (ax + ay) / (float) Math.max(1, points);
				int alpha = Math.round(255 * there * (1.0F - 0.75F * out * out));
				int colour = ax + ay <= 2 ? CORE : ax + ay <= 7 ? 0x9CC2FF : STAR;
				g.fill(cx + x * px, cy + y * px, cx + (x + 1) * px, cy + (y + 1) * px, alpha << 24 | colour);
			}
		}
	}

	/** A round of light about a point, {@code r} pixels out. */
	private void row(final GuiGraphicsExtractor g, final int cx, final int cy, final int r, final int px, final int colour) {
		for (int y = -r; y <= r; y += 2) {
			int half = Math.round(Mth.sqrt(r * r - y * y) / 2.0F) * 2;
			g.fill(cx - half * px, cy + y * px, cx + (half + 1) * px, cy + (y + 2) * px, colour);
		}
	}

	/** The shore, and the lamps along it: the middle one first, and the light handed on to either side. */
	private void lamps(final GuiGraphicsExtractor g, final float t, final int px) {
		int shore = this.shore();
		float land = in(t, RISES + 0.6F);
		if (land > 0.0F) {
			g.fillGradient(0, shore, this.width, this.height, Math.round(70 * land) << 24 | 0x0A1226, 0xFF000000);
		}
		for (int i = 0; i < LAMP_COUNT; i++) {
			int side = i - LAMP_COUNT / 2;
			float lit = Motion.outCubic(Motion.progress(t, LAMPS + Math.abs(side) * EACH * 1.6F + (side > 0 ? EACH * 0.6F : 0.0F), 0.9F));
			if (lit <= 0.0F) {
				continue;
			}
			float flicker = 0.88F + 0.12F * Mth.sin(t * 3.1F + i * 1.7F);
			int x = Math.round(this.width * (0.5F + side * 0.078F + 0.012F * Mth.sin(i * 2.6F)));
			int y = shore - px * (1 + (i * 5) % 3);
			this.row(g, x, y, 8, px, Math.round(26 * lit * flicker) << 24 | LAMP);
			this.row(g, x, y, 4, px, Math.round(64 * lit * flicker) << 24 | LAMP);
			g.fill(x, y - px, x + px * 2, y + px * 2, Math.round(255 * lit * flicker) << 24 | 0xFFE2A8);
			// and in the water under it
			g.fillGradient(x, shore + px * 3, x + px * 2, shore + px * 16, Math.round(110 * lit * flicker) << 24 | LAMP, LAMP);
		}
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
		this.extractBackground(g, mouseX, mouseY, a);
		float t = (this.ticks + a) / 20.0F;
		int y = Math.round(this.height * 0.5F);
		this.line(g, "story.mistinn.star.0", y, in(t, LIGHT), LINE);
		this.line(g, "story.mistinn.star.1", y + 16, in(t, OTHERS), LINE);
		int hint = Math.round(255 * in(t, WHOLE));
		if (hint > 3) {
			Component words = Component.translatable("story.mistinn.card.continue");
			g.text(this.font, words, this.width - this.font.width(words) - 8, this.height - 14, hint << 24 | HINT, false);
		}
	}

	/** A line of the wish, in the middle, settling as it comes. */
	private void line(final GuiGraphicsExtractor g, final String key, final int y, final float there, final int colour) {
		int alpha = Math.round(255 * there);
		if (alpha <= 3) {
			return;
		}
		Font font = this.font;
		String words = Component.translatable(key).getString();
		g.text(font, words, (this.width - font.width(words)) / 2, y + Math.round(3.0F * (1.0F - there)), alpha << 24 | colour, true);
	}

	@Override
	public boolean isPauseScreen() {
		return true;
	}
}
