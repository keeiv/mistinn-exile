package life.shizune.mistinn.client.hunt;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.Map;
import java.util.WeakHashMap;
import life.shizune.mistinn.hunt.BeastTraps;
import life.shizune.mistinn.hunt.GreatBeast;
import life.shizune.mistinn.hunt.Trap;
import net.minecraft.util.Mth;

/**
 * A great beast in the ground ({@link Trap#SINKSTAKE}): it drops in all at once, past where it comes to rest and back, and
 * then heaves at it, its whole weight thrown to one side and the other, a little out of the hole each time and down again.
 * Let go, it climbs out.
 */
final class SunkenPose {
	/** Ticks it takes to drop in, to come back up to where it rests, and to climb out again. */
	private static final float DROP = 6.0F;
	private static final float SETTLE = 7.0F;
	private static final float OUT = 11.0F;
	/** How far past its rest it drops, against how deep that is. */
	private static final float PAST = 0.16F;
	/** Ticks from one heave to the next, how much of the depth one gains, and how far over it throws itself, in degrees. */
	private static final float HEAVE = 26.0F;
	private static final float GAINS = 0.34F;
	private static final float ROLLS = 9.0F;
	private static final float REARS = 11.0F;
	/** How far its front is held up out of it all the while, in degrees. */
	private static final float RAISED = 5.0F;

	/** Since when each beast has been in, or out, and how deep it was then. */
	private record Turn(boolean in, float since, float from) {
	}

	private static final Map<GreatBeast, Turn> TURNS = new WeakHashMap<>();

	private SunkenPose() {
	}

	/** Takes down how deep a beast is now, and how far into its struggle. */
	static void extract(final GreatBeast beast, final GreatBeastRenderState state, final float now) {
		boolean in = Trap.holding(beast) == Trap.SINKSTAKE;
		Turn turn = TURNS.get(beast);
		if (turn == null && !in) {
			state.sunk = 0.0F;
			return;
		}
		if (turn == null || turn.in() != in) {
			turn = new Turn(in, now, turn == null ? 0.0F : at(turn, now));
			TURNS.put(beast, turn);
		}
		state.sunk = at(turn, now);
		state.struggle = in ? Math.max(0.0F, now - turn.since() - DROP - SETTLE) : 0.0F;
		if (state.sunk > 0.0F && in) {
			// its head stays up: the way it stands dazed would have it under the ground
			state.move = 0;
			state.moveAge = now;
		}
		if (!in && state.sunk <= 0.0F) {
			TURNS.remove(beast);
		}
	}

	private static float at(final Turn turn, final float now) {
		float t = now - turn.since();
		if (!turn.in()) {
			return turn.from() * (1.0F - ease(t / OUT));
		}
		if (t < DROP) {
			// it falls, faster to the end
			float p = t / DROP;
			return Mth.lerp(p * p, turn.from(), 1.0F + PAST);
		}
		return Mth.lerp(ease((t - DROP) / SETTLE), 1.0F + PAST, 1.0F);
	}

	private static float ease(final float p) {
		return Mth.smoothstep(Mth.clamp(p, 0.0F, 1.0F));
	}

	/** Lets the whole body down into the ground, thrown about by its struggle; {@code scale} is what the pose is already drawn at. */
	static void lower(final GreatBeastRenderState state, final PoseStack poseStack, final float scale) {
		if (state.sunk <= 0.0F) {
			return;
		}
		float beat = state.struggle / HEAVE;
		int which = Mth.floor(beat);
		// a slow gathering, a throw, and the ground taking it back
		float p = beat - which;
		float heave = p < 0.45F ? 0.0F : Mth.sin(Mth.PI * (p - 0.45F) / 0.55F);
		float gather = p < 0.45F ? Mth.sin(Mth.PI * p / 0.45F) : 0.0F;
		float side = (which & 1) == 0 ? 1.0F : -1.0F;
		float deep = state.sunk * (1.0F + 0.05F * gather - GAINS * heave);
		poseStack.translate(0.0F, -deep * state.boundingBoxHeight * BeastTraps.DEEP / scale, 0.0F);
		poseStack.rotateDegrees(Axis.YP, side * 3.0F * heave * state.sunk);
	}

	/** Throws it over to one side and rears it, about where it stands; its front is towards -z here. */
	static void heave(final GreatBeastRenderState state, final PoseStack poseStack) {
		if (state.sunk <= 0.0F) {
			return;
		}
		float beat = state.struggle / HEAVE;
		int which = Mth.floor(beat);
		float p = beat - which;
		float heave = p < 0.45F ? -0.25F * Mth.sin(Mth.PI * p / 0.45F) : Mth.sin(Mth.PI * (p - 0.45F) / 0.55F);
		float side = (which & 1) == 0 ? 1.0F : -1.0F;
		poseStack.rotateDegrees(Axis.XP, (RAISED + REARS * heave) * state.sunk);
		poseStack.rotateDegrees(Axis.ZP, side * ROLLS * heave * state.sunk);
	}
}
