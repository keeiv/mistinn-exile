package life.shizune.mistinn.client.board;

import life.shizune.mistinn.board.Board;
import life.shizune.mistinn.board.BoardGround;
import life.shizune.mistinn.board.BoardService;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The board is looked at from above: the view hangs over a point on the ground, tilted towards the far side, and
 * follows the hunter's own place unless they let it go and push it about with the pointer at the screen's edges.
 * Everything else that needs to know where a pointer lands on the board, or where something on the board lands on
 * the screen, asks here, so the two always agree with what is drawn.
 */
public final class BoardView {
	/** How far down the view looks, and how wide its lens is whatever the hunter's own is set to. */
	public static final float TILT = 56.0F;
	public static final float LENS = 50.0F;
	private static final double NEAR = 16.0;
	private static final double FAR = 38.0;
	/** How near the screen's edge the pointer pushes the view, in screen pixels, and how fast, in blocks a tick. */
	private static final int EDGE = 6;
	private static final double PUSH = 1.5;
	private static final double GROUND = BoardGround.FLOOR + 1.0;

	private static boolean active;
	private static boolean locked = true;
	private static double x;
	private static double z;
	private static double oldX;
	private static double oldZ;
	private static double back = 27.0;
	private static double oldBack = 27.0;
	private static float turn;
	/** How far the view has been pushed about by hand since the game began: the lesson watches for it. */
	static double pushed;

	private BoardView() {
	}

	/** Whether the hunter is at a game on the board just now, and so sees it from above. */
	public static boolean active() {
		return active;
	}

	/**
	 * Whether the eye is to be put over the board now. Not while the board is still being brought in: that waits
	 * for the ground under the eye to be drawn, and over the board the eye hangs in empty air.
	 */
	public static boolean hung() {
		return active && !(Minecraft.getInstance().gui.screen() instanceof net.minecraft.client.gui.screens.LevelLoadingScreen);
	}

	static boolean locked() {
		return locked;
	}

	static void lock(final boolean on) {
		locked = on;
	}

	/** Works out whether the view is the board's; gives whether that has just changed. */
	static boolean watch(final Minecraft mc) {
		boolean now = false;
		if (mc.player != null && mc.level != null && Board.is(mc.level)) {
			BoardService.View view = mc.player.getAttachedOrElse(BoardService.VIEW, BoardService.View.NONE);
			now = view.stage() == BoardService.PLAY || view.stage() == BoardService.DONE;
			if (now && !active) {
				// one's own heart at the bottom of the screen, the other side's at the top
				turn = view.side() == Board.Side.LAMP.ordinal() ? 180.0F : 0.0F;
				x = mc.player.getX();
				z = mc.player.getZ();
				oldX = x;
				oldZ = z;
				locked = true;
				pushed = 0.0;
			}
		}
		boolean changed = now != active;
		active = now;
		return changed;
	}

	/** One tick of the view: after the hunter while it is held to them, or pushed by a pointer at the screen's edge. */
	static void tick(final Minecraft mc, final double pointerX, final double pointerY, final int width, final int height, final boolean hold) {
		oldX = x;
		oldZ = z;
		oldBack = back;
		if (mc.player == null) {
			return;
		}
		if (locked || hold) {
			x = mc.player.getX();
			z = mc.player.getZ();
			return;
		}
		// a pointer left at the edge of a window nobody is looking at pushes nothing
		if (!mc.getWindow().isFocused() && !BoardFieldScreen.driven) {
			return;
		}
		double right = pointerX <= EDGE ? -1.0 : pointerX >= width - EDGE ? 1.0 : 0.0;
		double up = pointerY <= EDGE ? 1.0 : pointerY >= height - EDGE ? -1.0 : 0.0;
		if (right != 0.0 || up != 0.0) {
			Vec3 ahead = flatAhead();
			Vec3 side = flatRight();
			x += (ahead.x * up + side.x * right) * PUSH;
			z += (ahead.z * up + side.z * right) * PUSH;
			pushed += PUSH;
		}
		x = Mth.clamp(x, -BoardGround.HALF_X, BoardGround.HALF_X);
		z = Mth.clamp(z, -BoardGround.HALF_Z, BoardGround.HALF_Z);
	}

	/** A tick of the view with something other than the field on the screen: no pointer pushes it, but it keeps after the hunter. */
	static void follow(final Minecraft mc) {
		oldX = x;
		oldZ = z;
		oldBack = back;
		if (mc.player != null && locked) {
			x = mc.player.getX();
			z = mc.player.getZ();
		}
	}

	/** Puts the view over a point on the board, and lets go of the hunter. */
	static void look(final double atX, final double atZ) {
		locked = false;
		x = Mth.clamp(atX, -BoardGround.HALF_X, BoardGround.HALF_X);
		z = Mth.clamp(atZ, -BoardGround.HALF_Z, BoardGround.HALF_Z);
		pushed += 4.0;
	}

	static void nearer(final double by) {
		back = Mth.clamp(back - by * 2.0, NEAR, FAR);
	}

	public static float turn() {
		return turn;
	}

	/** The point on the ground the view hangs over. */
	public static Vec3 over(final float partial) {
		return new Vec3(Mth.lerp(partial, oldX, x), GROUND, Mth.lerp(partial, oldZ, z));
	}

	private static Vec3 ahead() {
		double yaw = Math.toRadians(turn);
		double pitch = Math.toRadians(TILT);
		return new Vec3(-Math.sin(yaw) * Math.cos(pitch), -Math.sin(pitch), Math.cos(yaw) * Math.cos(pitch));
	}

	private static Vec3 up() {
		double yaw = Math.toRadians(turn);
		double pitch = Math.toRadians(TILT);
		return new Vec3(-Math.sin(yaw) * Math.sin(pitch), Math.cos(pitch), Math.cos(yaw) * Math.sin(pitch));
	}

	/** Towards the right of the screen. */
	private static Vec3 flatRight() {
		double yaw = Math.toRadians(turn);
		return new Vec3(-Math.cos(yaw), 0.0, -Math.sin(yaw));
	}

	/** Towards the top of the screen, along the ground. */
	private static Vec3 flatAhead() {
		double yaw = Math.toRadians(turn);
		return new Vec3(-Math.sin(yaw), 0.0, Math.cos(yaw));
	}

	/** Where the eye is. */
	public static Vec3 eye(final float partial) {
		return over(partial).subtract(ahead().scale(Mth.lerp(partial, oldBack, back)));
	}

	/** Which way a pointer on the screen looks into the world. */
	static Vec3 ray(final double pointerX, final double pointerY, final int width, final int height) {
		double half = Math.tan(Math.toRadians(LENS) * 0.5);
		double across = (pointerX / width * 2.0 - 1.0) * half * width / height;
		double upward = (1.0 - pointerY / height * 2.0) * half;
		return ahead().add(flatRight().scale(across)).add(up().scale(upward)).normalize();
	}

	/** Where a pointer on the screen lands on the board's ground, or null if it points at the sky. */
	public static @Nullable Vec3 ground(final double pointerX, final double pointerY, final int width, final int height, final float partial) {
		Vec3 eye = eye(partial);
		Vec3 ray = ray(pointerX, pointerY, width, height);
		if (ray.y > -0.02) {
			return null;
		}
		return eye.add(ray.scale((GROUND - eye.y) / ray.y));
	}

	/** Where a point in the world lands on the screen, or null if it is behind the eye. */
	public static float @Nullable [] screen(final Vec3 at, final int width, final int height, final float partial) {
		Vec3 rel = at.subtract(eye(partial));
		double deep = rel.dot(ahead());
		if (deep < 0.5) {
			return null;
		}
		double half = Math.tan(Math.toRadians(LENS) * 0.5);
		double across = rel.dot(flatRight()) / (deep * half * width / height);
		double upward = rel.dot(up()) / (deep * half);
		return new float[] {(float) ((across + 1.0) * 0.5 * width), (float) ((1.0 - upward) * 0.5 * height), (float) deep};
	}
}
