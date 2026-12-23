package life.shizune.mistinn.client.anim;

import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import org.jspecify.annotations.Nullable;

/**
 * 韁繩: one who rides a saddled mount has a hand on its reins, the one that holds nothing, or both with nothing held; the
 * hands give a little with the animal's stride. Whatever else needs an arm has it.
 */
public final class Reins {
	/** Which hands are on the reins, and how far they give with the stride now, -1 to 1. */
	public record State(boolean right, boolean left, float give) {
	}

	public static final RenderStateDataKey<State> KEY = RenderStateDataKey.create(() -> "mistinn:reins");
	/** An arm on the reins: how far it is raised, how far turned in over the animal's neck, and how far it gives (radians). */
	private static final float RAISED = -0.9F;
	private static final float IN = 0.45F;
	private static final float GIVE = 0.14F;
	/** The game's own stride of a horse. */
	private static final float STRIDE = 0.6662F;

	private Reins() {
	}

	/** Which of this body's hands are on the reins of what it rides; null when it rides nothing with reins. */
	public static @Nullable State sample(final Avatar entity, final HumanoidRenderState state, final float partial) {
		if (!(entity.getVehicle() instanceof AbstractHorse horse) || !horse.isSaddled() || horse.getControllingPassenger() != entity || Carry.busy(entity, state)) {
			return null;
		}
		boolean main = entity.getMainHandItem().isEmpty();
		boolean off = entity.getOffhandItem().isEmpty();
		if (!main && !off) {
			return null;
		}
		boolean righty = state.mainArm == HumanoidArm.RIGHT;
		float give = Mth.cos(horse.walkAnimation.position(partial) * STRIDE * 2.0F) * Math.min(1.0F, horse.walkAnimation.speed(partial));
		return new State(righty ? main : off, righty ? off : main, give);
	}

	/** Lays the arms that hold the reins; one that strikes is left to its blow. */
	public static void limbs(final HumanoidRenderState state, final HumanoidModel<?> model) {
		State reins = state.getData(KEY);
		if (reins == null) {
			return;
		}
		boolean swinging = state.swingAnimation > 0.0F;
		if (reins.right() && !(swinging && state.mainArm == HumanoidArm.RIGHT)) {
			hold(model.rightArm, -1, reins.give());
		}
		if (reins.left() && !(swinging && state.mainArm == HumanoidArm.LEFT)) {
			hold(model.leftArm, 1, reins.give());
		}
	}

	private static void hold(final ModelPart arm, final int in, final float give) {
		arm.setRotation(RAISED + GIVE * give, in * IN, 0.0F);
	}
}
