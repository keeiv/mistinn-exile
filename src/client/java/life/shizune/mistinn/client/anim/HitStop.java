package life.shizune.mistinn.client.anim;

/**
 * 頓挫: when the local hunter's blow meets the target, the weapon catches in it for a moment. The first-person swing (and
 * the view's sway with it) holds still at the point of contact, a little longer for a strong blow, then runs on to catch
 * up with the real swing. Nothing waits on it but the picture: the blow is already dealt, and the next swing is never
 * held back.
 */
public final class HitStop {
	/** How long the weapon catches, in seconds: a quick blow, a full one, and how long it takes to run on again. */
	public static final float QUICK = 0.045F;
	public static final float FULL = 0.09F;
	private static final float RUN_ON = 0.07F;

	/** When the weapon meets the target (nanos), how long it holds, and the swing progress it holds at (-1 until then). */
	private static long at = Long.MIN_VALUE;
	private static float hold;
	private static float held = -1.0F;

	private HitStop() {
	}

	/**
	 * The local hunter's blow lands, meeting the target {@code delay} nanos from now; a blow at full strength catches
	 * longer.
	 */
	public static void land(final long delay, final float strength) {
		at = System.nanoTime() + delay;
		hold = strength >= 0.9F ? FULL : QUICK * Math.max(0.0F, strength);
		held = -1.0F;
	}

	/** The swing progress to draw for the local hunter's first-person swing, held at contact while the weapon catches. */
	public static float progress(final float real) {
		if (hold <= 0.0F || real <= 0.0F || at == Long.MIN_VALUE) {
			return real;
		}
		float since = (System.nanoTime() - at) / 1.0E9F;
		if (since < 0.0F) {
			return real;
		}
		if (since < hold) {
			if (held < 0.0F) {
				held = real;
			}
			return held;
		}
		if (held < 0.0F || since >= hold + RUN_ON) {
			return real;
		}
		// runs on to catch up with the real swing, never ahead of it
		float k = (since - hold) / RUN_ON;
		return Math.min(real, held + (real - held) * k * (2.0F - k));
	}

	/** The swing progress the last blow held at, or -1 if no frame was drawn while it held (for tests). */
	public static float held() {
		return held;
	}

	/** How long the last blow holds, in seconds (for tests). */
	public static float hold() {
		return hold;
	}

	/** Whether the weapon is caught in a blow now (for tests). */
	public static boolean caught() {
		float since = (System.nanoTime() - at) / 1.0E9F;
		return hold > 0.0F && since >= 0.0F && since < hold;
	}
}
