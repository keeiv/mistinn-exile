package life.shizune.mistinn.client.mixin;

import life.shizune.mistinn.client.anim.Blow;
import life.shizune.mistinn.client.combat.ParryClient;
import life.shizune.mistinn.client.enemy.ExecutionView;
import life.shizune.mistinn.client.medical.TreatmentClient;
import life.shizune.mistinn.client.move.RollClient;
import life.shizune.mistinn.client.view.OwnBody;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.entity.HumanoidArm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Poses the arms of a hunter with their guard up, in their own view; seen from outside a guard has the whole body ({@link Blow}). */
@Mixin(HumanoidModel.class)
public abstract class HumanoidParryMixin {
	@Inject(method = "setupAnim", at = @At("TAIL"))
	private void mistinn$guard(final HumanoidRenderState state, final CallbackInfo ci) {
		ParryClient.Pose pose = Blow.guard(state);
		if (pose == null || state.getData(RollClient.KEY) != null || state.getData(ExecutionView.KEY) != null
			|| state.getData(TreatmentClient.KEY) != null || !Boolean.TRUE.equals(state.getData(OwnBody.KEY))) {
			return;
		}
		HumanoidModel<?> model = (HumanoidModel<?>) (Object) this;
		HumanoidArm arm = state.mainArm;
		boolean free = (arm == HumanoidArm.RIGHT ? state.leftHandItemStack : state.rightHandItemStack).isEmpty();
		ParryClient.ownArms(pose, model.getArm(arm), free ? model.getArm(arm.getOpposite()) : null, arm == HumanoidArm.RIGHT ? 1 : -1);
	}
}
