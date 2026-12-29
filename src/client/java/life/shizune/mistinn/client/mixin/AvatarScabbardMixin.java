package life.shizune.mistinn.client.mixin;

import life.shizune.mistinn.client.anim.HeavyClient;
import life.shizune.mistinn.client.edge.SharpenPose;
import life.shizune.mistinn.client.flow.FlowClient;
import life.shizune.mistinn.client.flow.ScabbardLayer;
import life.shizune.mistinn.client.flow.ScabbardShape;
import life.shizune.mistinn.client.gear.HungLayer;
import life.shizune.mistinn.client.trap.SetPose;
import life.shizune.mistinn.gear.Hung;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.HumanoidArm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Hangs the scabbard at the hip and the rest of the hotbar on the body, and takes the blade out of the hand while it is home: after everything else
 * that has a say in how the body is drawn.
 */
@Mixin(AvatarRenderer.class)
public abstract class AvatarScabbardMixin {
	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V", at = @At("TAIL"), order = 2000)
	private void mistinn$scabbard(final Avatar entity, final AvatarRenderState state, final float partialTicks, final CallbackInfo ci) {
		SharpenPose.extract(entity, state);
		SetPose.extract(entity, state);
		Hung hung = HungLayer.hung(entity);
		ScabbardShape.Worn worn = ScabbardLayer.worn(entity, state, hung);
		state.setData(ScabbardLayer.KEY, worn);
		boolean home = ScabbardLayer.home(state);
		HungLayer.extract(entity, state, hung, home, worn != null);
		HeavyClient.Pose heavy = state.getData(HeavyClient.KEY);
		if (heavy != null && FlowClient.sheathed(heavy.flow())) {
			(state.mainArm == HumanoidArm.RIGHT ? state.rightHandItemState : state.leftHandItemState).clear();
		}
	}
}
