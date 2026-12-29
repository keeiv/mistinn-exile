package life.shizune.mistinn.client.anim;

import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import org.jspecify.annotations.Nullable;

/**
 * 跨坐: one who turns in the saddle turns at the waist. Their legs stay to either side of the animal, which goes on the way
 * it went, however far round they aim or look.
 */
public final class Astride {
	/** How far the hips lie off the body above them, in radians. */
	public static final RenderStateDataKey<Float> KEY = RenderStateDataKey.create(() -> "mistinn:astride");
	/** Less than this is not worth moving a leg for. */
	private static final float LEAST = 0.01F;

	private Astride() {
	}

	public static @Nullable Float sample(final Avatar entity, final HumanoidRenderState state, final float partial) {
		if (!(entity.getVehicle() instanceof AbstractHorse mount)) {
			return null;
		}
		float off = Mth.wrapDegrees(mount.getPreciseBodyRotation(partial) - state.bodyRot) * Mth.DEG_TO_RAD;
		return Math.abs(off) < LEAST ? null : off;
	}

	public static void limbs(final HumanoidRenderState state, final HumanoidModel<?> model) {
		Float off = state.getData(KEY);
		if (off != null && state.isPassenger) {
			about(model.rightLeg, off);
			about(model.leftLeg, off);
		}
	}

	/** Turns a leg, and the hip it hangs from, about the middle of the body. */
	private static void about(final ModelPart leg, final float off) {
		float x = leg.x;
		float z = leg.z;
		leg.x = x * Mth.cos(off) + z * Mth.sin(off);
		leg.z = z * Mth.cos(off) - x * Mth.sin(off);
		leg.yRot += off;
	}
}
