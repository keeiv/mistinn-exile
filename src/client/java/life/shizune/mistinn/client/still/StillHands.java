package life.shizune.mistinn.client.still;

import life.shizune.mistinn.Mistinn;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2fStack;

/**
 * The hand that reaches into the picture from its right edge, drawn flat over the interface. Each of its gestures is a
 * strip of drawings, one below the other, with one point that matters, which is laid on whatever it reaches for; the arm
 * behind it runs on to the edge however far that is.
 */
enum StillHands {
	/** Raised: the middle of the palm. Eight of its fingers never being still, then four of it drawn wide. */
	OPEN("hand_open", 90, 80, 12),
	/** Swung: the fingers behind the palm, and then on past it. */
	SLAP("hand_slap", 90, 80, 4),
	/** Curled open round something, from thrown wide to all but shut; and shut on it, tighter and tighter. */
	GRAB("hand_grab", 56, 80, 6),
	FIST("hand_fist", 56, 80, 4),
	/** Two fingers about to pick something up, from wide to nearly there; and holding it, harder and harder. */
	PINCH_OPEN("hand_pinch_open", 24, 80, 5),
	PINCH("hand_pinch", 24, 80, 4);

	/** The first of {@link #OPEN} that is drawn wide. */
	static final int WIDE = 8;

	private static final int WIDTH = 224;
	private static final int HEIGHT = 160;
	/** So much more to a drawing of the hand on its left, above it and below it, for what opens further. */
	private static final int ROOM = 24;
	/** What the arm goes on with to the edge of the picture: longer than any picture is wide, so it is not seen twice. */
	private static final int ARM = 384;

	private final Identifier picture;
	private final Identifier arm;
	final int x;
	final int y;
	private final int many;

	StillHands(final String name, final int x, final int y, final int many) {
		this.picture = Mistinn.id("textures/gui/still/" + name + ".png");
		this.arm = Mistinn.id("textures/gui/still/" + name + "_arm.png");
		this.x = x;
		this.y = y;
		this.many = many;
	}

	/** Draws one of its strip, or the nearest there is, with its point at (x, y). */
	void draw(final GuiGraphicsExtractor g, final float which, final float x, final float y, final float scale) {
		float size = crisp(scale);
		if (x - this.x * size > g.guiWidth()) {
			return;
		}
		Matrix3x2fStack pose = g.pose();
		pose.pushMatrix();
		pose.translate(crispAt(x), crispAt(y));
		pose.scale(size, size);
		int wide = WIDTH + ROOM;
		int tall = HEIGHT + 2 * ROOM;
		g.blit(RenderPipelines.GUI_TEXTURED, this.picture, -this.x - ROOM, -this.y - ROOM, 0.0F, (float) Math.clamp((int) which, 0, this.many - 1) * tall, wide, tall, wide, tall * this.many);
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
