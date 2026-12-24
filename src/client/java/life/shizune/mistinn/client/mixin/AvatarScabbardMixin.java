package life.shizune.mistinn.client.mixin;

import life.shizune.mistinn.client.anim.HeavyClient;
import life.shizune.mistinn.client.duel.SheathLayer;
import life.shizune.mistinn.client.flow.FlowClient;
import life.shizune.mistinn.client.flow.ScabbardLayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.HumanoidArm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Hangs the long sword's scabbard at the hip and takes the blade out of the hand while it is home in it: after everything else that has a say in how the body is drawn. */
@Mixin(AvatarRenderer.class)
public abstract class AvatarScabbardMixin {
	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V", at = @At("TAIL"), order = 2000)
	private void mistinn$scabbard(final Avatar entity, final AvatarRenderState state, final float partialTicks, final CallbackInfo ci) {
		ScabbardLayer.Worn worn = ScabbardLayer.worn(entity, state);
		state.setData(ScabbardLayer.KEY, worn);
		if (worn == null) {
			return;
		}
		// an opening has any other weapon on the back until it is drawn; this one is where it always is
		state.setData(SheathLayer.KEY, null);
		HeavyClient.Pose heavy = state.getData(HeavyClient.KEY);
		if (heavy != null && FlowClient.sheathed(heavy.flow())) {
			(state.mainArm == HumanoidArm.RIGHT ? state.rightHandItemState : state.leftHandItemState).clear();
		}
	}
}
