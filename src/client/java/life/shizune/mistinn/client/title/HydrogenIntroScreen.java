package life.shizune.mistinn.client.title;

import life.shizune.mistinn.Mistinn;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/**
 * The opening's second card: Hydrogen, the MoriTeahouse studio that makes the Mistinn series. Its mark is hydrogen's
 * four visible lines, Hδ, Hγ, Hβ and Hα, set as far apart as their wavelengths and joined by a crossbar into an H;
 * beside it the name, drawn from plain geometry. A slit opens on black; the light leaves it as four lines that spread
 * from the violet end, the red last and furthest; the crossbar runs across them; Hα glows and settles; a thin rule
 * runs left to right and leaves the name behind it; then all of it fades. Laid out as the lockup is drawn, in its own
 * units: 1184.25 by 320, the mark's sheets 320 square at the origin, the name 804.375 by 112.5 at (329.375, 103.75)
 * with five units of clear margin round its letters. Every sheet is drawn where it ends up; only alpha, a sideways
 * slide and a scissor move it.
 */
public class HydrogenIntroScreen extends IntroScreen {
	private static final Identifier GLOW = sheet("h_alpha_glow");
	private static final Identifier SLIT = sheet("slit");
	private static final Identifier CROSSBAR = sheet("crossbar");
	private static final Identifier ALPHA = sheet("line_h_alpha");
	private static final Identifier BETA = sheet("line_h_beta");
	private static final Identifier GAMMA = sheet("line_h_gamma");
	private static final Identifier DELTA = sheet("line_h_delta");
	private static final Identifier WORDMARK = sheet("wordmark");
	private static final int SHEET_TEX = 1024;
	private static final int WORD_TEX_W = 2574;
	private static final int WORD_TEX_H = 360;
	// the lockup, in its own units
	private static final float LOCKUP_W = 1184.25F;
	private static final float LOCKUP_H = 320.0F;
	private static final float ICON = 320.0F;
	private static final float WORD_X = 329.375F;
	private static final float WORD_Y = 103.75F;
	private static final float WORD_W = 804.375F;
	private static final float WORD_H = 112.5F;
	/** Where the name's letters end: the rule stops here. */
	private static final float WORD_END = 1131.875F;
	/** The crossbar's ends. */
	private static final float BAR_LEFT = 55.5F;
	private static final float BAR_RIGHT = 264.5F;
	/** How far left of its place each line starts: as far as it lies from Hδ, the slit. */
	private static final float ALPHA_FROM = -190.0F;
	private static final float BETA_FROM = -58.642071F;
	private static final float GAMMA_FROM = -18.435659F;
	/** The rule that leaves the name behind it, a little taller than the letters. */
	private static final int RULE = 0xF4F0EC;
	private static final float RULE_W = 2.5F;
	private static final float RULE_TOP = 101.25F;
	private static final float RULE_BOTTOM = 218.75F;

	public HydrogenIntroScreen(final Runnable next) {
		super(Component.literal("Hydrogen"), next);
	}

	private static Identifier sheet(final String name) {
		return Mistinn.id("textures/gui/intro/hydrogen_" + name + ".png");
	}

	@Override
	protected float length() {
		return 4.4F;
	}

	@Override
	protected void draw(final GuiGraphicsExtractor g, final float t, final float fade) {
		float ms = t * 1000.0F;
		// most of the width, smaller if the window is short
		float unit = Math.min(this.width * 0.64F / LOCKUP_W, this.height * 0.42F / LOCKUP_H);
		float x0 = (this.width - LOCKUP_W * unit) / 2.0F;
		float y0 = (this.height - LOCKUP_H * unit) / 2.0F;
		Lockup at = new Lockup(g, x0, y0, unit);

		// Hα's glow, risen and settled once the crossbar has reached it
		float glow = ms < 2240.0F ? 0.68F * smooth(ms, 1850.0F, 2240.0F) : 0.68F - 0.53F * smooth(ms, 2240.0F, 2980.0F);
		at.sheet(GLOW, 0.0F, glow * fade);
		// the slit, opening up and down from the middle, gone as the lines leave it
		float slit = ms < 740.0F ? smooth(ms, 300.0F, 480.0F) : 1.0F - smooth(ms, 740.0F, 1000.0F);
		float open = 120.0F * smooth(ms, 300.0F, 740.0F);
		if (at.scissor(0.0F, 160.0F - open, ICON, 160.0F + open)) {
			at.sheet(SLIT, 0.0F, slit * fade);
			g.disableScissor();
		}
		// the crossbar, run across from Hδ to Hα
		if (at.scissor(BAR_LEFT, 0.0F, BAR_LEFT + (BAR_RIGHT - BAR_LEFT) * smooth(ms, 1640.0F, 2090.0F), ICON)) {
			at.sheet(CROSSBAR, 0.0F, fade);
			g.disableScissor();
		}
		// the four lines, spreading out of the slit: the longer the way, the later they land
		float lines = smooth(ms, 740.0F, 980.0F) * fade;
		at.sheet(ALPHA, ALPHA_FROM * (1.0F - out(ms, 740.0F, 1620.0F)), lines);
		at.sheet(BETA, BETA_FROM * (1.0F - out(ms, 740.0F, 1390.0F)), lines);
		at.sheet(GAMMA, GAMMA_FROM * (1.0F - out(ms, 740.0F, 1220.0F)), lines);
		at.sheet(DELTA, 0.0F, lines);
		// the name, left behind the rule
		float edge = WORD_X + (WORD_END - WORD_X) * smooth(ms, 2200.0F, 3150.0F);
		if (at.scissor(WORD_X, WORD_Y, edge, WORD_Y + WORD_H)) {
			TeahouseIntroScreen.image(g, WORDMARK, at.x(WORD_X), at.y(WORD_Y), Math.round(WORD_W * unit), Math.round(WORD_H * unit),
				WORD_TEX_W, WORD_TEX_H, fade);
			g.disableScissor();
		}
		float rule = (ms < 3150.0F ? 0.85F * smooth(ms, 2200.0F, 2320.0F) : 0.85F * (1.0F - out(ms, 3150.0F, 3340.0F))) * fade;
		if (rule > 0.0F) {
			int left = Math.round(at.x(edge));
			int right = Math.max(left + 1, Math.round(at.x(edge + RULE_W)));
			g.fill(left, Math.round(at.y(RULE_TOP)), right, Math.round(at.y(RULE_BOTTOM)), Math.round(255 * rule) << 24 | RULE);
		}
	}

	/** Smoothstep from {@code start} to {@code end} milliseconds: 0 before, 1 after. */
	private static float smooth(final float ms, final float start, final float end) {
		float u = Mth.clamp((ms - start) / (end - start), 0.0F, 1.0F);
		return u * u * (3.0F - 2.0F * u);
	}

	/** Eased out from {@code start} to {@code end} milliseconds: 0 before, 1 after. */
	private static float out(final float ms, final float start, final float end) {
		float u = Mth.clamp((ms - start) / (end - start), 0.0F, 1.0F);
		return 1.0F - (1.0F - u) * (1.0F - u) * (1.0F - u);
	}

	/** The lockup laid on the window: its units turned to screen places. */
	private record Lockup(GuiGraphicsExtractor g, float x0, float y0, float unit) {
		float x(final float x) {
			return this.x0 + x * this.unit;
		}

		float y(final float y) {
			return this.y0 + y * this.unit;
		}

		/** A whole mark sheet, slid {@code slide} units sideways. */
		void sheet(final Identifier id, final float slide, final float alpha) {
			if (alpha <= 0.0F) {
				return;
			}
			int size = Math.round(ICON * this.unit);
			TeahouseIntroScreen.image(this.g, id, this.x(slide), this.y0, size, size, SHEET_TEX, SHEET_TEX, alpha);
		}

		/** Cuts drawing to a rectangle of the lockup; false, cutting nothing, when it has no width or height. */
		boolean scissor(final float left, final float top, final float right, final float bottom) {
			int l = Math.round(this.x(left));
			int t = Math.round(this.y(top));
			int r = Math.round(this.x(right));
			int b = Math.round(this.y(bottom));
			if (r <= l || b <= t) {
				return false;
			}
			this.g.enableScissor(l, t, r, b);
			return true;
		}
	}
}
