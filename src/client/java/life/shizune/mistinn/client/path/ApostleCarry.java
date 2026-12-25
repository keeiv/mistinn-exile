package life.shizune.mistinn.client.path;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import life.shizune.mistinn.path.ApostleMove;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

/**
 * 3412 letting go of a move half done. A move played to its end hands back to the stance by itself; one cut off (a feint,
 * a lunge thought better of, a blow turned into a guard) would leave the body in one place in one frame and another in
 * the next. Where each of them was last seen is kept, and from there the arms come down and the weight comes back
 * over the ticks that takes.
 */
public final class ApostleCarry {
	/** Ticks to come back to the stance, and to go over into another move. */
	static final float BACK = 7.0F;
	static final float OVER = 3.0F;
	/** A move this near its end (ticks) was as good as done. */
	private static final float DONE = 3.0F;

	/** How one of them was last drawn. */
	private record Seen(@Nullable ApostleMove move, float ticks, float age, float[] arms, float[] limbs, float[] root, float[] sheath, float pivot, @Nullable Cut cut) {
	}

	/** The pose a move was cut off in, and when; the arms may take longer to come back than the rest. */
	private record Cut(float[] arms, float[] limbs, float[] root, float[] sheath, float pivot, float at, float lasts, float armsLast) {
	}

	private static final Map<Integer, Seen> SEEN = new HashMap<>();

	private ApostleCarry() {
	}

	/** Brings a pose just worked out on from where the body was, if the move it was in was cut off. */
	public static void over(final int id, final ApostleRenderState s) {
		Seen last = SEEN.get(id);
		if (SEEN.size() > 64) {
			SEEN.clear();
		}
		s.carrying = false;
		float age = s.ageInTicks;
		Cut cut = last == null ? null : last.cut;
		if (last != null && (age < last.age - 2.0F || age - last.age > 10.0F)) {
			// not watched for a while: wherever they are now is where they are
			last = null;
			cut = null;
		}
		boolean held = s.over || s.move != null && (s.move.binds() || s.move.floors());
		if (last != null && last.move != null && (last.move != s.move || s.moveTicks < last.ticks - 1.5F)) {
			boolean whole = last.ticks >= last.move.length - DONE || last.move.binds() || last.move.floors();
			// a move stopped with the feet (踏み止め) takes the body at once, and the arms come down as they would to the stance
			float lasts = s.move == null ? BACK : OVER;
			cut = whole ? null : new Cut(last.arms, last.limbs, last.root, last.sheath, last.pivot, last.age, lasts, s.move == ApostleMove.LET_GO ? BACK : lasts);
		}
		if (held || cut != null && age - cut.at >= Math.max(cut.lasts, cut.armsLast)) {
			cut = null;
		}
		if (cut != null) {
			float now = smooth(Math.max(0.0F, age - cut.at) / cut.lasts);
			float arms = smooth(Math.max(0.0F, age - cut.at) / cut.armsLast);
			if (s.move == null) {
				// between moves the body's root is let be
				Arrays.fill(s.root, 0.0F);
				s.pivot = cut.pivot;
			}
			ease(cut.arms, s.arms, arms);
			ease(cut.limbs, s.limbs, now);
			for (int i = 0; i < ApostleRenderState.HOME; i++) {
				// the blade itself is home or it is not; only the scabbard is brought back
				s.sheath[i] = Mth.lerp(now, cut.sheath[i], s.sheath[i]);
			}
			for (int i = 0; i < s.root.length; i++) {
				// the first three are where the body is, the rest how it is turned
				float off = s.root[i] - cut.root[i];
				s.root[i] -= (i < 3 ? off : Mth.wrapDegrees(off)) * (1.0F - now);
			}
			s.pivot = Mth.lerp(now, cut.pivot, s.pivot);
			s.carrying = true;
		}
		float[] root = s.move != null || s.carrying ? s.root.clone() : new float[s.root.length];
		SEEN.put(id, new Seen(s.move, s.moveTicks, age, s.arms.clone(), s.limbs.clone(), root, s.sheath.clone(), s.pivot, cut));
	}

	private static float smooth(final float t) {
		float clamped = Math.min(1.0F, t);
		return clamped * clamped * (3.0F - 2.0F * clamped);
	}

	/** Each angle goes the short way round; how far the hand is on the grip is no angle, and small enough not to mind. */
	private static void ease(final float[] from, final float[] to, final float now) {
		for (int i = 0; i < to.length; i++) {
			to[i] -= Mth.wrapDegrees(to[i] - from[i]) * (1.0F - now);
		}
	}
}
