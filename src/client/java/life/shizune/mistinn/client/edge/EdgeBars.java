package life.shizune.mistinn.client.edge;

import life.shizune.mistinn.edge.Edge;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

/**
 * 銳利條與耐久條: a weapon's edge as a yellow strip lying on the game's own green one, drawn the same way: a black strip two
 * pixels high, and in its upper row as much colour as is left. The two always come together, the edge on top, so that a
 * weapon's durability going yellow in its turn is never taken for its edge. A weapon that is whole and sharp shows neither.
 */
public final class EdgeBars {
	/** The game's own strip, in pixels. */
	private static final int LENGTH = 13;
	private static final int BLACK = 0xFF000000;
	private static final int YELLOW = 0xFFFFD83A;
	/** The black of a strip with nothing left to show: a weapon with no edge at all is seen at a glance. */
	private static final int NONE = 0xFF7A1C14;

	private EdgeBars() {
	}

	/** Whether this weapon has either of the two to show. */
	public static boolean shown(final ItemStack stack) {
		return Edge.has(stack) && (stack.isDamaged() || Edge.lost(stack) > 0);
	}

	/** The colour of an edge strip's backing. */
	public static int back(final ItemStack stack) {
		return Edge.left(stack) <= 0 ? NONE : BLACK;
	}

	/** Over an item in a slot, on top of the game's strip; the game leaves its own out for a weapon that is whole, so it is put in here. */
	public static void slot(final GuiGraphicsExtractor g, final ItemStack stack, final int x, final int y) {
		if (!shown(stack)) {
			return;
		}
		strip(g, x + 2, y + 11, LENGTH, Edge.share(stack), YELLOW, back(stack));
		if (!stack.isBarVisible()) {
			strip(g, x + 2, y + 13, LENGTH, 1.0F, ARGB.opaque(stack.getBarColor()), BLACK);
		}
	}

	/** Along the foot of an item in the pack, however large it lies there; the pack shows how worn everything is, weapon or not. */
	public static void placed(final GuiGraphicsExtractor g, final ItemStack stack, final int x, final int y, final int width, final int height) {
		boolean both = shown(stack);
		if (!both && !stack.isBarVisible()) {
			return;
		}
		int length = width - 3;
		int foot = y + height - 3;
		strip(g, x + 2, foot, length, stack.isBarVisible() ? stack.getBarWidth() / (float) LENGTH : 1.0F, ARGB.opaque(stack.getBarColor()), BLACK);
		if (both) {
			strip(g, x + 2, foot - 2, length, Edge.share(stack), YELLOW, back(stack));
		}
	}

	private static void strip(final GuiGraphicsExtractor g, final int x, final int y, final int length, final float share, final int colour, final int back) {
		g.fill(x, y, x + length, y + 2, back);
		// something left is never drawn as nothing
		int lit = share <= 0.0F ? 0 : Mth.clamp(Math.round(share * length), 1, length);
		if (lit > 0) {
			g.fill(x, y, x + lit, y + 1, colour);
		}
	}
}
