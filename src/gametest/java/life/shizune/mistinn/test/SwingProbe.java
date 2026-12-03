package life.shizune.mistinn.test;

import java.util.Locale;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

/**
 * What the hunter's own body did with the main hand in the last frame drawn, as {@link MistinnSwingRecordTest} reads it:
 * whether the body's arm found the hand pass's work to reach for, how the arm was turned, and where the held thing
 * was drawn, all in the view's space (the eye at the origin looking down -z). Written by the test's own mixins on the
 * render thread, read on it too.
 */
public final class SwingProbe {
	/** Hand passes run since the test last read this: once a frame without shaders, twice with them. */
	public static int handPasses;
	/** Hands the hand passes found at work since the test last read this. */
	public static int holds;
	/** Bodies posed since the test last read this. */
	public static int poses;
	/** How far through its swing the body was in the last pose, 0 to 1. */
	public static float attack;
	/** Whether the last pose found the hand pass's work for the main hand. */
	public static boolean held;
	/** What the hand pass found the main hand holding, from the item's model to the view; null without it. */
	public static @Nullable Matrix4f target;
	/** The main arm's turn after the last pose, in degrees, and whether it was drawn. */
	public static float armX;
	public static float armY;
	public static float armZ;
	public static boolean armVisible;
	/** Where the body drew what its main hand holds, from the item's model to the view; null when nothing was drawn. */
	public static @Nullable Matrix4f drawn;
	/** The held thing's own corners, in its model's space. */
	public static @Nullable Vector3fc lo;
	public static @Nullable Vector3fc hi;

	private SwingProbe() {
	}

	/** Forgets the last frame, so a frame with nothing in hand reads as such. */
	public static void clear() {
		handPasses = 0;
		holds = 0;
		poses = 0;
		attack = 0.0F;
		held = false;
		target = null;
		drawn = null;
	}

	/**
	 * The held thing's middle, its far top corner (a blade's tip, a tool's head) and its near bottom one (the end of a
	 * handle) seen through {@code toView}, each as where it lands on the screen (-1 to 1 across and up) for a view
	 * {@code fov} degrees high and {@code aspect} wide, then how far ahead the middle is in blocks.
	 */
	public static String seen(final @Nullable Matrix4fc toView, final float fov, final float aspect) {
		Vector3fc low = lo;
		Vector3fc high = hi;
		if (toView == null || low == null || high == null) {
			return ",,,,,,";
		}
		float midZ = (low.z() + high.z()) / 2.0F;
		Vector3f middle = toView.transformPosition(new Vector3f(low).add(high).mul(0.5F));
		Vector3f tip = toView.transformPosition(new Vector3f(high.x(), high.y(), midZ));
		Vector3f butt = toView.transformPosition(new Vector3f(low.x(), low.y(), midZ));
		float t = (float) Math.tan(Math.toRadians(fov) / 2.0);
		return String.format(Locale.ROOT, "%s,%s,%s,%.3f", screen(middle, t, aspect), screen(tip, t, aspect), screen(butt, t, aspect), -middle.z);
	}

	private static String screen(final Vector3f at, final float t, final float aspect) {
		if (at.z > -0.01F) {
			return "behind,behind";
		}
		return String.format(Locale.ROOT, "%.3f,%.3f", at.x / (-at.z * t * aspect), at.y / (-at.z * t));
	}
}
