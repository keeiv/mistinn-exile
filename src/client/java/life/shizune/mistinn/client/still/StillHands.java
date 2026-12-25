package life.shizune.mistinn.client.still;

import life.shizune.mistinn.Mistinn;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2fStack;

/**
 * The hand that reaches into the picture from its right edge, drawn flat over the interface. Each of its gestures is a
 * drawing with one point that matters, which is laid on whatever it reaches for; the arm behind it runs on to the edge
 * however far that is.
 */
enum StillHands {
	/** Raised, and swung: the middle of the palm. */
	OPEN("hand_open", 90, 80),
	SLAP("hand_slap", 90, 80),
	/** Curled open round something, and shut on it. */
	GRAB("hand_grab", 56, 80),
	FIST("hand_fist", 56, 80),
	/** Two fingers about to pick something up, and holding it. */
	PINCH_OPEN("hand_pinch_open", 24, 80),
	PINCH("hand_pinch", 24, 80);

	private static final int WIDTH = 224;
	private static final int HEIGHT = 160;
	/** The end of the drawing that is gone on with to the edge: there and back again, so it has no seam. */
	private static final int ARM = 128;

	private final Identifier picture;
	private final Identifier arm;
	final int x;
	final int y;

	StillHands(final String name, final int x, final int y) {
		this.picture = Mistinn.id("textures/gui/still/" + name + ".png");
		this.arm = Mistinn.id("textures/gui/still/" + name + "_arm.png");
		this.x = x;
		this.y = y;
	}

	/** Draws it with its point at (x, y). */
	void draw(final GuiGraphicsExtractor g, final float x, final float y, final float scale) {
		float size = crisp(scale);
		if (x - this.x * size > g.guiWidth()) {
			return;
		}
		Matrix3x2fStack pose = g.pose();
		pose.pushMatrix();
		pose.translate(crispAt(x), crispAt(y));
		pose.scale(size, size);
		g.blit(RenderPipelines.GUI_TEXTURED, this.picture, -this.x, -this.y, 0.0F, 0.0F, WIDTH, HEIGHT, WIDTH, HEIGHT);
		float edge = (g.guiWidth() - x) / size;
		for (int at = WIDTH - this.x; at < edge; at += ARM) {
			g.blit(RenderPipelines.GUI_TEXTURED, this.arm, at, -this.y, 0.0F, 0.0F, ARM, HEIGHT, ARM, HEIGHT);
		}
		pose.popMatrix();
	}

	/** The nearest size at which a drawing's dots are each a whole number of the screen's. */
	static float crisp(final float scale) {
		int gui = Math.max(1, Minecraft.getInstance().getWindow().getGuiScale());
		return Math.max(1, Math.round(scale * gui)) / (float) gui;
	}

	private static float crispAt(final float at) {
		int gui = Math.max(1, Minecraft.getInstance().getWindow().getGuiScale());
		return Math.round(at * gui) / (float) gui;
	}
}
