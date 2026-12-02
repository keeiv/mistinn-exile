package life.shizune.mistinn.client.title;

import life.shizune.mistinn.Mistinn;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import org.joml.Matrix3x2fStack;

/**
 * The opening's second card: NULL MERIDIAN, the MoriTeahouse studio that makes the Mistinn series. Its mark is a ring
 * split by one line of longitude with an empty zero at its middle, and the name beside it in its own drawn letters.
 * The meridian drops in; the two arcs close round it; a thin cut runs left to right and leaves the name behind it;
 * last, the rust mark at the zero lights; then all of it fades. Laid out as the lockup is drawn: the mark's sheets,
 * 394 by 448, then a gap of 128, then the name at 224 tall, all on a lockup 448 tall.
 */
public class NullMeridianIntroScreen extends IntroScreen {
	private static final Identifier RING = Mistinn.id("textures/gui/intro/null_meridian_ring.png");
	private static final Identifier MERIDIAN = Mistinn.id("textures/gui/intro/null_meridian_meridian.png");
	private static final Identifier SIGNAL = Mistinn.id("textures/gui/intro/null_meridian_signal.png");
	private static final Identifier WORDMARK = Mistinn.id("textures/gui/intro/null_meridian_wordmark.png");
	private static final int ICON_W = 394;
	private static final int ICON_H = 448;
	private static final int WORD_TEX_W = 1117;
	private static final int WORD_TEX_H = 192;
	// the lockup, in its own pixels
	private static final float GAP = 128.0F;
	private static final float WORD_H = 224.0F;
	private static final float WORD_W = WORD_TEX_W * WORD_H / WORD_TEX_H;
	private static final float LOCKUP_W = ICON_W + GAP + WORD_W;
	private static final float LOCKUP_H = ICON_H;
	/** The middle of the zero, where the rust mark sits, in the mark's sheet. */
	private static final float ZERO_X = 197.0F;
	private static final float ZERO_Y = 224.0F;
	/** The cut that leaves the name behind it: a little paler than the letters, a little taller. */
	private static final int CUT = 0xF2F2F0;

	public NullMeridianIntroScreen(final Runnable next) {
		super(Component.literal("NULL MERIDIAN"), next);
	}

	@Override
	protected float length() {
		return 4.4F;
	}

	@Override
	protected void draw(final GuiGraphicsExtractor g, final float t, final float fade) {
		// most of the width, smaller if the window is short
		float unit = Math.min(this.width * 0.6F / LOCKUP_W, this.height * 0.42F / LOCKUP_H);
		float x0 = this.width / 2.0F - LOCKUP_W * unit / 2.0F;
		float y0 = this.height / 2.0F - LOCKUP_H * unit / 2.0F;
		int iconW = Math.round(ICON_W * unit);
		int iconH = Math.round(ICON_H * unit);
		int top = Math.round(y0);

		// the meridian, dropped in from above
		float meridian = ease(t, 0.2F, 0.6F);
		if (meridian > 0.0F) {
			g.enableScissor(0, top, this.width, top + Math.round(iconH * meridian));
			TeahouseIntroScreen.image(g, MERIDIAN, x0, y0, iconW, iconH, ICON_W, ICON_H, fade);
			g.disableScissor();
		}
		// the two arcs, closing down round it from the top
		float ring = ease(t, 0.7F, 0.75F);
		if (ring > 0.0F) {
			g.enableScissor(0, top, this.width, top + Math.round(iconH * ring));
			TeahouseIntroScreen.image(g, RING, x0, y0, iconW, iconH, ICON_W, ICON_H, Math.min(1.0F, ring * 1.6F) * fade);
			g.disableScissor();
		}
		// the name, left behind a thin cut running left to right
		float wordX = x0 + (ICON_W + GAP) * unit;
		float wordY = y0 + (LOCKUP_H - WORD_H) / 2.0F * unit;
		int wordW = Math.round(WORD_W * unit);
		int wordH = Math.round(WORD_H * unit);
		float wipe = Mth.clamp((t - 1.35F) / 0.95F, 0.0F, 1.0F);
		wipe = wipe * wipe * (3.0F - 2.0F * wipe);
		if (wipe > 0.0F) {
			int edge = Math.round(wordX + (wordW + 4) * wipe);
			g.enableScissor(Math.round(wordX) - 2, 0, edge, this.height);
			TeahouseIntroScreen.image(g, WORDMARK, wordX, wordY, wordW, wordH, WORD_TEX_W, WORD_TEX_H, fade);
			g.disableScissor();
			float cut = (1.0F - ease(t, 2.3F, 0.35F)) * fade;
			if (cut > 0.0F) {
				int reach = Math.round(wordH * 0.18F);
				g.fill(edge, Math.round(wordY) - reach, edge + Math.max(1, Math.round(3.0F * unit)), Math.round(wordY) + wordH + reach,
					Math.round(255 * cut) << 24 | CUT);
			}
		}
		// last, the rust mark at the zero lights, a touch past its size and settling
		float signal = ease(t, 2.45F, 0.4F);
		if (signal > 0.0F) {
			float grow = signal < 1.0F ? 0.4F + 0.75F * signal : 1.0F;
			grow = Math.min(grow, 1.0F + 0.15F * (1.0F - ease(t, 2.75F, 0.3F)));
			Matrix3x2fStack pose = g.pose();
			pose.pushMatrix();
			float cx = x0 + ZERO_X * unit;
			float cy = y0 + ZERO_Y * unit;
			pose.translate(cx, cy);
			pose.scale(grow, grow);
			pose.translate(-cx, -cy);
			TeahouseIntroScreen.image(g, SIGNAL, x0, y0, iconW, iconH, ICON_W, ICON_H, signal * fade);
			pose.popMatrix();
		}
	}
}
