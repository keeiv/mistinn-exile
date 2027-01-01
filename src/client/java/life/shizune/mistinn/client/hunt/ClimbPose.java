package life.shizune.mistinn.client.hunt;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.Map;
import java.util.WeakHashMap;
import life.shizune.mistinn.hunt.GreatBeast;
import life.shizune.mistinn.hunt.Headway;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * A great beast hauling itself over something in its way: reared up against it on its hind legs, held so for as long as
 * it rises, and let down level again once it is over the top.
 */
final class ClimbPose {
	/** How far it rears, in degrees, and the ticks it takes to do so and to come level. */
	private static final float REARED = 34.0F;
	private static final float UP = 5.0F;
	private static final float LEVEL = 8.0F;
	/** It is taken for rising for this long after it began, before it has left the ground, and then for as long as it climbs this fast. */
	private static final float BEGINS = 8.0F;
	private static final double RISING = 0.05;
	/** With this much left to rise, in blocks, it begins to come level. */
	private static final double TOP = 1.5;
	/** How far back of its middle its hind legs are, against its length. */
	private static final float HIND = 0.2F;

	/** How far up each beast is, 0 to 1, and when that was last asked. */
	private static final class Rise {
		private float gone;
		private float drawn;
	}

	private static final Map<GreatBeast, Rise> RISES = new WeakHashMap<>();

	private ClimbPose() {
	}

	/** Takes down how far reared a beast is now. */
	static void extract(final GreatBeast beast, final GreatBeastRenderState state, final float now) {
		state.reared = 0.0F;
		boolean up = Headway.climbing(beast) && (state.moveAge < BEGINS || beast.getY() - beast.yo > RISING && !nearlyUp(beast));
		Rise rise = RISES.get(beast);
		if (rise == null) {
			if (!up) {
				return;
			}
			rise = new Rise();
			rise.drawn = now;
			RISES.put(beast, rise);
		}
		float past = Mth.clamp(now - rise.drawn, 0.0F, 4.0F);
		rise.drawn = now;
		rise.gone = Mth.approach(rise.gone, up ? 1.0F : 0.0F, past / (up ? UP : LEVEL));
		if (!up && rise.gone <= 0.0F) {
			RISES.remove(beast);
			return;
		}
		state.reared = REARED * Mth.smoothstep(rise.gone);
		state.hind = (float) beast.measured() * HIND;
	}

	/** Whether its front is all but over the top, and has only to come down on it. */
	private static boolean nearlyUp(final GreatBeast beast) {
		Vec3 forward = Vec3.directionFromRotation(0.0F, beast.yBodyRot);
		return beast.level().noCollision(beast, beast.getBoundingBox().move(forward.x, TOP, forward.z));
	}

	/** Rears it about its hind feet; its front is towards -z here. */
	static void rear(final GreatBeastRenderState state, final PoseStack poseStack) {
		if (state.reared <= 0.0F) {
			return;
		}
		poseStack.translate(0.0F, 0.0F, state.hind);
		poseStack.rotateDegrees(Axis.XP, state.reared);
		poseStack.translate(0.0F, 0.0F, -state.hind);
	}
}
