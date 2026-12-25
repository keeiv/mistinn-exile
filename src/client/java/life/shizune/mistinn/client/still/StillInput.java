package life.shizune.mistinn.client.still;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.PauseScreen;

/**
 * The hunter's own hand on the mouse and the keys while the scene has them. Nothing they do reaches the game, but it is
 * not lost: how far the mouse has gone is kept for the scene to answer. Esc held down leaves at any time; pressed once,
 * it opens the menu where there is one to open. Taking a picture and filling the screen go on working.
 */
public final class StillInput {
	/** How long Esc is held to leave, in nanoseconds. */
	private static final long LEAVES = 1_500_000_000L;
	/** How long it is told that holding Esc leaves, after a press. */
	private static final long TOLD = 3_000_000_000L;
	private static final int PRESS = 1;
	private static final int RELEASE = 0;

	private static double dx;
	private static double dy;
	private static long escape = -1L;
	private static long told = -1L;

	private StillInput() {
	}

	/** The mouse has moved; returns true when the game is not to hear of it. */
	public static boolean moved(final double x, final double y) {
		if (!StillClient.holds()) {
			StillClient.stirred();
			return false;
		}
		dx += x;
		dy += y;
		return true;
	}

	/** A button or the wheel; returns true when the game is not to hear of it. */
	public static boolean pressed() {
		if (!StillClient.holds()) {
			StillClient.stirred();
			return false;
		}
		return true;
	}

	/** A key; returns true when the game is not to hear of it. */
	public static boolean key(final int action, final int key) {
		if (!StillClient.holds()) {
			StillClient.stirred();
			return false;
		}
		if (key == InputConstants.KEY_F2 || key == InputConstants.KEY_F11) {
			return false;
		}
		if (key == InputConstants.KEY_ESCAPE) {
			if (action == PRESS) {
				escape = System.nanoTime();
				told = escape;
			} else if (action == RELEASE) {
				boolean brief = escape >= 0L;
				escape = -1L;
				if (brief && StillClient.pauses()) {
					told = -1L;
					Minecraft.getInstance().gui.setScreen(new PauseScreen(true));
				}
			}
		}
		return true;
	}

	/** Whether Esc has been held long enough to leave. */
	static boolean leaving() {
		return escape >= 0L && System.nanoTime() - escape > LEAVES;
	}

	/** Whether it is to be told now that holding Esc leaves. */
	static boolean telling() {
		return told >= 0L && System.nanoTime() - told < TOLD;
	}

	/** How far the mouse has gone since this was last asked, in the window's own dots. */
	static double[] taken() {
		double[] moved = {dx, dy};
		dx = 0.0;
		dy = 0.0;
		return moved;
	}

	static void forget() {
		dx = 0.0;
		dy = 0.0;
		escape = -1L;
		told = -1L;
	}
}
