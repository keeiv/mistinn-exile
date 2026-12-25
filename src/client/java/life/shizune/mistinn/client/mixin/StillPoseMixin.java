package life.shizune.mistinn.client.mixin;

import life.shizune.mistinn.client.still.StillActor;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** What the scene does to the one it moves, laid on after all their own poses. */
@Mixin(value = HumanoidModel.class, priority = 1800)
public abstract class StillPoseMixin {
	@Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V", at = @At("TAIL"))
	private void mistinn$done(final HumanoidRenderState state, final CallbackInfo ci) {
		StillActor.Acting acting = state.getData(StillActor.KEY);
		if (acting != null) {
			StillActor.apply((HumanoidModel<?>) (Object) this, acting);
		}
	}
}
