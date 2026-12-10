package life.shizune.mistinn.client.mixin;

import life.shizune.mistinn.client.anim.HeavyClient;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.HumanoidArm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Carries a hunter's heavy blow (the charge stance or the strike) to the renderer, and turns them on their feet with it. */
@Mixin(AvatarRenderer.class)
public abstract class AvatarHeavyMixin {
	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V", at = @At("TAIL"))
	private void mistinn$heavyState(final Avatar entity, final AvatarRenderState state, final float partialTicks, final CallbackInfo ci) {
		HeavyClient.Pose pose = HeavyClient.sample(entity, partialTicks);
		state.setData(HeavyClient.KEY, pose);
		if (pose != null) {
			// the blow is turned from the hips: the whole body goes round on its feet, the head kept on what it looks at
			float hips = HeavyClient.hips(pose, state.mainArm == HumanoidArm.RIGHT ? 1 : -1);
			state.bodyRot += hips;
			state.yRot -= hips;
		}
	}
}
