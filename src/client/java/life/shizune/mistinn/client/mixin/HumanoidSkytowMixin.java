package life.shizune.mistinn.client.mixin;

import life.shizune.mistinn.client.skytow.SkytowPose;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Poses a hunter on the line, seen from outside ({@link SkytowPose}). */
@Mixin(HumanoidModel.class)
public abstract class HumanoidSkytowMixin {
	@Inject(method = "setupAnim", at = @At("TAIL"))
	private void mistinn$skytow(final HumanoidRenderState state, final CallbackInfo ci) {
		SkytowPose.State pose = state.getData(SkytowPose.KEY);
		if (pose != null) {
			SkytowPose.limbs((HumanoidModel<?>) (Object) this, state, pose);
		}
	}
}
