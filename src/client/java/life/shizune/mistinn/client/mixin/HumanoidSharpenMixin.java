package life.shizune.mistinn.client.mixin;

import life.shizune.mistinn.client.edge.SharpenPose;
import life.shizune.mistinn.client.trap.SetPose;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Sits a hunter down with a whetstone, or puts them on one knee over a trap, after everything else that has a say in their limbs. */
@Mixin(HumanoidModel.class)
public abstract class HumanoidSharpenMixin {
	@Inject(method = "setupAnim", at = @At("TAIL"), order = 1500)
	private void mistinn$sit(final HumanoidRenderState state, final CallbackInfo ci) {
		SharpenPose.limbs(state, (HumanoidModel<?>) (Object) this);
		SetPose.limbs(state, (HumanoidModel<?>) (Object) this);
	}
}
