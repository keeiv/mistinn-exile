package life.shizune.mistinn.client.title;

import life.shizune.mistinn.Mistinn;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import org.joml.Matrix3x2fStack;

/**
 * The opening's second card: NULL MERIDIAN, the MoriTeahouse studio that makes the Mistinn series. Its mark is a null
 * ring split by a leaning blade, the meridian, with antlers grown from its left half and an ember at the zero; beside it
 * the name in the studio's own cut letters, and under the name its han title. The blade strikes down; the ring and
 * its antlers settle round it; the ember lights; a thin cut runs left to right and leaves the name behind it, the ember
 * in its first I with it; the han title follows; then all of it fades. Laid out as the lockup is drawn, in its own
 * units: the mark's sheets 320 square, the name 1038 by 120 at (330, 58), the title 313.6 by 67.2 at (1050, 192.4).
 */
public class NullMeridianIntroScreen extends IntroScreen {
	private static final Identifier RING = Mistinn.id("textures/gui/intro/null_meridian_ring.png");
	private static final Identifier MERIDIAN = Mistinn.id("textures/gui/intro/null_meridian_meridian.png");
	private static final Identifier SIGNAL = Mistinn.id("textures/gui/intro/null_meridian_signal.png");
	private static final Identifier WORDMARK = Mistinn.id("textures/gui/intro/null_meridian_wordmark.png");
	private static final Identifier HAN = Mistinn.id("textures/gui/intro/null_meridian_han.png");
	private static final int ICON_TEX = 448;
	private static final int WORD_TEX_W = 1661;
	private static final int HAN_TEX_W = 896;
	private static final int TEX_H = 192;
	// the lockup, in its own units
	private static final float ICON = 320.0F;
	private static final float WORD_X = 330.0F;
	private static final float WORD_Y = 58.0F;
	private static final float WORD_W = 1038.0F;
	private static final float WORD_H = 120.0F;
	private static final float HAN_X = 1050.0F;
	private static final float HAN_Y = 192.4F;
	private static final float HAN_W = 313.6F;
	private static final float HAN_H = 67.2F;
	private static final float LOCKUP_W = 1368.0F;
	private static final float LOCKUP_H = 300.0F;
	/** The middle of the zero, where the ember sits. */
	private static final float ZERO = 160.0F;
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
		float unit = Math.min(this.width * 0.64F / LOCKUP_W, this.height * 0.42F / LOCKUP_H);
		float x0 = this.width / 2.0F - LOCKUP_W * unit / 2.0F;
		float y0 = this.height / 2.0F - LOCKUP_H * unit / 2.0F;
		int icon = Math.round(ICON * unit);
		int top = Math.round(y0);
		float cx = x0 + ZERO * unit;
		float cy = y0 + ZERO * unit;
		Matrix3x2fStack pose = g.pose();

		// the blade, struck down from above
		float blade = ease(t, 0.2F, 0.45F);
		if (blade > 0.0F) {
			g.enableScissor(0, top, this.width, top + Math.round(icon * blade));
			TeahouseIntroScreen.image(g, MERIDIAN, x0, y0, icon, icon, ICON_TEX, ICON_TEX, fade);
			g.disableScissor();
		}
		// the ring and its antlers, settling in round it from a little larger
		float ring = ease(t, 0.6F, 0.6F);
		if (ring > 0.0F) {
			float grow = 1.0F + 0.08F * (1.0F - ring);
			pose.pushMatrix();
			pose.translate(cx, cy);
			pose.scale(grow, grow);
			pose.translate(-cx, -cy);
			TeahouseIntroScreen.image(g, RING, x0, y0, icon, icon, ICON_TEX, ICON_TEX, ring * fade);
			pose.popMatrix();
		}
		// the ember at the zero lights, a touch past its size and settling
		float signal = ease(t, 1.1F, 0.4F);
		if (signal > 0.0F) {
			float grow = signal < 1.0F ? 0.4F + 0.75F * signal : 1.0F;
			grow = Math.min(grow, 1.0F + 0.15F * (1.0F - ease(t, 1.4F, 0.3F)));
			pose.pushMatrix();
			pose.translate(cx, cy);
			pose.scale(grow, grow);
			pose.translate(-cx, -cy);
			TeahouseIntroScreen.image(g, SIGNAL, x0, y0, icon, icon, ICON_TEX, ICON_TEX, signal * fade);
			pose.popMatrix();
		}
		// the name, left behind a thin cut running left to right
		float wordX = x0 + WORD_X * unit;
		float wordY = y0 + WORD_Y * unit;
		int wordW = Math.round(WORD_W * unit);
		int wordH = Math.round(WORD_H * unit);
		float wipe = Mth.clamp((t - 1.3F) / 0.95F, 0.0F, 1.0F);
		wipe = wipe * wipe * (3.0F - 2.0F * wipe);
		if (wipe > 0.0F) {
			int edge = Math.round(wordX + (wordW + 4) * wipe);
			g.enableScissor(Math.round(wordX) - 2, 0, edge, this.height);
			TeahouseIntroScreen.image(g, WORDMARK, wordX, wordY, wordW, wordH, WORD_TEX_W, TEX_H, fade);
			g.disableScissor();
			float cut = (1.0F - ease(t, 2.25F, 0.35F)) * fade;
			if (cut > 0.0F) {
				int reach = Math.round(wordH * 0.12F);
				g.fill(edge, Math.round(wordY) - reach, edge + Math.max(1, Math.round(3.0F * unit)), Math.round(wordY) + wordH + reach,
					Math.round(255 * cut) << 24 | CUT);
			}
		}
		// the han title, drawn out after the name
		float han = ease(t, 2.2F, 0.6F);
		if (han > 0.0F) {
			float hanX = x0 + HAN_X * unit;
			int hanW = Math.round(HAN_W * unit);
			g.enableScissor(Math.round(hanX) - 2, 0, Math.round(hanX + (hanW + 4) * han), this.height);
			TeahouseIntroScreen.image(g, HAN, hanX, y0 + HAN_Y * unit, hanW, Math.round(HAN_H * unit), HAN_TEX_W, TEX_H, han * fade);
			g.disableScissor();
		}
	}
}
