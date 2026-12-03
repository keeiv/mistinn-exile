package life.shizune.mistinn.client.title;

import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.client.title.portrait.Portrait;
import life.shizune.mistinn.client.title.portrait.PortraitLayer;
import life.shizune.mistinn.client.title.portrait.Portraits;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/**
 * The scene behind the title screen's terminal: Rust Anchor Station's deck, a hunter standing on it with a lantern, and
 * past them the sea and the anchor, at dusk in the gilded edition and on a frosty night in the frostsilver one. It is
 * layered pixel art (480 by 270) drawn to cover the screen, a little larger than it, so each layer can move with the
 * pointer: the sky least, the deck more, the hunter more again and the railing nearest the eye most, which gives the
 * scene its depth. The deck, the hunter and the railing take the edition's light, warm or cold. Fog drifts across the
 * sea, and the air moves: motes rising off the gilded shore, snow coming down on the frostsilver one.
 *
 * <p>The hunter may be the player's own picture ({@link Portrait}), standing in the painted hunter's place between the
 * deck and the railing; how much everything moves with the pointer, and whether the hunter breathes, are the player's
 * to set ({@link Portraits}).
 */
public final class TerminalBackdrop {
	/** The art's own size. */
	public static final int ART_W = 480;
	public static final int ART_H = 270;
	private static final Identifier FAR_GILDED = tex("far_gilded");
	private static final Identifier FAR_FROSTSILVER = tex("far_frostsilver");
	private static final Identifier MID = tex("mid");
	private static final Identifier HUNTER = tex("hunter");
	private static final Identifier FRONT = tex("front");
	private static final Identifier FOG = Mistinn.id("textures/gui/title/fog_near.png");
	private static final int FOG_W = 960;
	private static final int FOG_H = 120;
	/** How much larger than the screen the scene is drawn, so its layers have room to move. */
	private static final float OVERSCAN = 1.06F;
	/** How far each layer moves with the pointer, in screen units, from the sky to the railing. */
	private static final float[] DEPTH = {2.0F, 5.0F, 9.0F, 15.0F};
	/** How far the hunter moves with the pointer, for a screen that has to know where the hunter stands. */
	public static final float HUNTER_DEPTH = 9.0F;
	/** The light the near layers take in each edition. */
	private static final int WARM = 0xFFFFE8CC;
	private static final int COLD = 0xFFD2E4F4;
	/** Where the painted hunter's feet are in the art. */
	private static final float HUNTER_FEET_X = 150.0F;
	private static final float HUNTER_FEET_Y = 259.0F;

	private final List<float[]> motes = new ArrayList<>();
	private final RandomSource random = RandomSource.create();
	private long last = System.nanoTime();

	private static Identifier tex(final String name) {
		return Mistinn.id("textures/gui/title/terminal/" + name + ".png");
	}

	/** The far layer of an edition: the sky and the sea. */
	public static Identifier far(final boolean silver) {
		return silver ? FAR_FROSTSILVER : FAR_GILDED;
	}

	/**
	 * Draws the scene over a screen of a size, the pointer's offset from the screen's middle given from -1 to 1 on each
	 * axis (already smoothed), the time in seconds since the screen opened, the edition and the hunter standing there.
	 */
	public void draw(final GuiGraphicsExtractor g, final int width, final int height, final float pointerX, final float pointerY, final float time,
		final boolean silver, final Portrait hunter) {
		float parallax = Portraits.parallax();
		float px = pointerX * parallax;
		float py = pointerY * parallax;
		float scale = Math.max(width / (float) ART_W, height / (float) ART_H) * OVERSCAN;
		int w = Math.round(ART_W * scale);
		int h = Math.round(ART_H * scale);
		int x = (width - w) / 2;
		int y = (height - h) / 2;
		int light = silver ? COLD : WARM;
		layer(g, far(silver), x, y, w, h, px, py, DEPTH[0], 0xFFFFFFFF);
		// fog over the sea, drifting slowly to the left
		int drift = Math.round((time * 6.0F) % w);
		int fogY = y + Math.round(h * 0.48F);
		int fogH = Math.round(h * 0.26F);
		int fogTint = silver ? 0x58D8E8F4 : 0x58F4E4CC;
		g.blit(RenderPipelines.GUI_TEXTURED, FOG, x - drift, fogY, 0.0F, 0.0F, w, fogH, FOG_W, FOG_H, FOG_W, FOG_H, fogTint);
		g.blit(RenderPipelines.GUI_TEXTURED, FOG, x - drift + w, fogY, 0.0F, 0.0F, w, fogH, FOG_W, FOG_H, FOG_W, FOG_H, fogTint);
		layer(g, MID, x, y, w, h, px, py, DEPTH[1], light);
		if (hunter.isStation() || !PortraitLayer.draw(g, hunter, width, height, -px * HUNTER_DEPTH, -py * HUNTER_DEPTH * 0.5F, light, time)) {
			g.pose().pushMatrix();
			PortraitLayer.breathe(g, x + Math.round(-px * HUNTER_DEPTH) + HUNTER_FEET_X * w / ART_W, y + Math.round(-py * HUNTER_DEPTH * 0.5F) + HUNTER_FEET_Y * h / ART_H,
				time);
			layer(g, HUNTER, x, y, w, h, px, py, HUNTER_DEPTH, light);
			g.pose().popMatrix();
		}
		this.air(g, width, height, silver, px, py);
		layer(g, FRONT, x, y, w, h, px, py, DEPTH[3], light);
	}

	private static void layer(final GuiGraphicsExtractor g, final Identifier texture, final int x, final int y, final int w, final int h, final float px,
		final float py, final float depth, final int tint) {
		int dx = Math.round(-px * depth);
		int dy = Math.round(-py * depth * 0.5F);
		g.blit(RenderPipelines.GUI_TEXTURED, texture, x + dx, y + dy, 0.0F, 0.0F, w, h, ART_W, ART_H, ART_W, ART_H, tint);
	}

	/** Motes rising, or snow falling, a few at a time, drifting with the pointer a little. */
	private void air(final GuiGraphicsExtractor g, final int width, final int height, final boolean silver, final float px, final float py) {
		long now = System.nanoTime();
		float dt = Math.min(0.1F, (now - this.last) / 1.0E9F);
		this.last = now;
		int count = silver ? 70 : 45;
		while (this.motes.size() < count) {
			this.motes.add(new float[] {this.random.nextFloat() * width, this.random.nextFloat() * height, 0.4F + this.random.nextFloat(),
				this.random.nextFloat() * Mth.TWO_PI});
		}
		while (this.motes.size() > count) {
			this.motes.removeLast();
		}
		for (float[] m : this.motes) {
			m[3] += dt * 1.3F;
			if (silver) {
				m[1] += dt * (10.0F + 14.0F * m[2]);
				m[0] += dt * (Mth.sin(m[3]) * 4.0F - 5.0F);
			} else {
				m[1] -= dt * (4.0F + 6.0F * m[2]);
				m[0] += dt * Mth.sin(m[3]) * 5.0F;
			}
			if (m[1] < -4 || m[1] > height + 4 || m[0] < -4 || m[0] > width + 4) {
				m[0] = this.random.nextFloat() * (width + 40);
				m[1] = silver ? -2 : height + 2;
			}
			int mx = Math.round(m[0] - px * 11.0F * m[2]);
			int my = Math.round(m[1] - py * 5.0F * m[2]);
			int size = m[2] > 1.1F ? 2 : 1;
			int alpha = Math.round((silver ? 150 : 110) + 80 * Mth.abs(Mth.sin(m[3] * 1.7F)));
			int colour = silver ? 0xEAF4FF : 0xF2D48A;
			g.fill(mx, my, mx + size, my + size, alpha << 24 | colour);
		}
	}
}
