package life.shizune.mistinn.client.path;

import java.util.HashMap;
import java.util.Map;
import life.shizune.mistinn.body.BodyPart;
import net.minecraft.util.Mth;

/**
 * 傷の構え: how 3412 carries their wounds, laid over whatever stance or move they are in. A leg that is felt is
 * stood off and limped on; a sword arm hangs and lets the point drop; the other arm is held in against the ribs; a
 * struck head hangs and wanders; a struck chest is hunched over and breathes hard. Numbed, none of it shows, as none
 * of it is felt. What is felt comes on and goes off over a few ticks: a wound is sudden, but a body gives way to it.
 */
public final class ApostleWounds {
	/** How fast a wound comes into the way they stand, a tick. */
	private static final float EASE = 0.12F;
	/** How much of it shows through a move that has the body: the move is theirs to make, the wound is still there. */
	private static final float IN_A_MOVE = 0.35F;
	/** How much a part that is badly hurt shows beside one that has given out. */
	private static final float BAD = 0.55F;
	/** The walk animation's turn of the stride for each step of its position, as the game's own legs swing. */
	private static final float CYCLE = 0.6662F;
	/** How far the stride is hurried through the time on a leg that has given out, in radians: under one, or it turns back. */
	private static final float HURRY = 0.7F;

	/** For the pictures in the tests only: when not negative, every one of them is drawn feeling this. */
	public static int preview = -1;

	private record Eased(float[] weights, float age) {
	}

	private static final Map<Integer, Eased> SEEN = new HashMap<>();

	private ApostleWounds() {
	}

	/**
	 * How much of each part is felt, eased toward what the server says ({@code felt}: a bit for each part that is
	 * badly hurt, and six bits up a bit for each that has given out).
	 */
	public static void feel(final int id, final int felt, final float age, final float[] into) {
		int told = preview >= 0 ? preview : felt;
		Eased before = SEEN.get(id);
		if (SEEN.size() > 64) {
			SEEN.clear();
		}
		float step = before == null || preview >= 0 ? 1.0F : Mth.clamp((age - before.age()) * EASE, 0.0F, 1.0F);
		for (BodyPart part : BodyPart.values()) {
			int i = part.ordinal();
			float want = (told >> i + 6 & 1) != 0 ? 1.0F : (told >> i & 1) != 0 ? BAD : 0.0F;
			into[i] = before == null ? want : Mth.lerp(step, before.weights()[i], want);
		}
		SEEN.put(id, new Eased(into.clone(), age));
	}

	/**
	 * Where in the stride a body on these legs is: the walk animation's position bent so that the time stood on a leg
	 * that is felt is cut short and the time on the other drawn out, as a limp is. The left leg is stood on while the
	 * stride's sine is above nought, the right while it is below; the bend keeps every stride the same length.
	 */
	public static float stride(final float pos, final float[] w) {
		float bend = HURRY * (w[BodyPart.LEFT_LEG.ordinal()] - w[BodyPart.RIGHT_LEG.ordinal()]);
		if (bend == 0.0F) {
			return pos;
		}
		float p = pos * CYCLE;
		return (p + bend * (1.0F - Mth.cos(p))) / CYCLE;
	}

	/** Lays the wounds over a pose already worked out. */
	public static void lay(final ApostleRenderState s) {
		float[] w = s.wounds;
		float m = s.move == null ? 1.0F : s.move.treats() ? 0.0F : IN_A_MOVE;
		if (m <= 0.0F) {
			return;
		}
		float t = s.ageInTicks;
		float head = w[BodyPart.HEAD.ordinal()] * m;
		float chest = w[BodyPart.TORSO.ordinal()] * m;
		float off = w[BodyPart.LEFT_ARM.ordinal()] * m;
		float sword = w[BodyPart.RIGHT_ARM.ordinal()] * m;
		float left = w[BodyPart.LEFT_LEG.ordinal()] * m;
		float right = w[BodyPart.RIGHT_LEG.ordinal()] * m;
		// the sword arm: it hangs, the elbow in, and the point is let down
		s.arms[0] += 26.0F * sword;
		s.arms[2] += 5.0F * sword;
		s.arms[ApostleRenderState.ITEM] += 30.0F * sword;
		s.limbs[2] += 7.0F * sword;
		// the other arm: held in against the ribs, unless it is wanted on the weapon
		if (!s.twoHanded) {
			s.arms[3] = Mth.lerp(off, s.arms[3], -26.0F);
			s.arms[4] = Mth.lerp(off, s.arms[4], 36.0F);
			s.arms[5] = Mth.lerp(off, s.arms[5], -3.0F);
		}
		s.limbs[2] -= 6.0F * off;
		// the chest: hunched round it, and every breath seen
		s.arms[7] += (12.0F + 3.0F * Mth.sin(t * 0.34F)) * chest;
		s.root[1] -= 0.012F * (1.0F + Mth.sin(t * 0.34F)) * chest;
		// the head: it hangs, and wanders
		s.limbs[0] += 14.0F * head + 6.0F * chest;
		s.limbs[5] += 5.0F * Mth.sin(t * 0.09F) * head;
		s.limbs[1] += 4.0F * Mth.sin(t * 0.053F + 1.3F) * head;
		// the legs: stood off the one that is felt, the hips let down onto the other
		s.root[4] += 6.0F * (right - left);
		s.root[1] -= 0.04F * (left + right);
		s.limbs[3] += 7.0F * right;
		s.limbs[4] -= 7.0F * left;
		// and walked on, it gives: the body drops onto it and off it again at every step that leg takes, hurried off it
		// ({@link #stride}) onto the other
		float pace = Math.min(1.0F, s.walkAnimationSpeed * 1.5F);
		float phase = s.walkAnimationPos * CYCLE;
		float hitch = (left * Math.max(0.0F, Mth.sin(phase)) + right * Math.max(0.0F, -Mth.sin(phase))) * pace;
		s.root[1] -= 0.085F * hitch;
		// it gives toward that side, against the way the body is held off it the rest of the time
		s.root[4] -= 8.0F * hitch * (right >= left ? 1.0F : -1.0F);
		s.arms[7] += 8.0F * hitch;
		s.limbs[0] += 4.0F * hitch;
	}
}
