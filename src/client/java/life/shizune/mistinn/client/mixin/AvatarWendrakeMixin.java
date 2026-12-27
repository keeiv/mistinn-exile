package life.shizune.mistinn.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import life.shizune.mistinn.client.view.OwnBody;
import life.shizune.mistinn.client.wendrake.WendrakeBack;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Whoever rides a wendrake goes with its back as it is drawn: every step of it, and laid along it as it climbs. */
@Mixin(AvatarRenderer.class)
public abstract class AvatarWendrakeMixin {
	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V", at = @At("TAIL"))
	private void mistinn$sway(final Avatar entity, final AvatarRenderState state, final float partialTicks, final CallbackInfo ci) {
		WendrakeBack.Sway sway = WendrakeBack.sample(entity, state, partialTicks);
		state.setData(WendrakeBack.KEY, sway);
		if (sway != null) {
			state.x += sway.x();
			state.y += sway.y();
			state.z += sway.z();
		}
	}

	@Inject(method = "setupRotations(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;FF)V", at = @At("TAIL"))
	private void mistinn$lean(final AvatarRenderState state, final PoseStack pose, final float bodyRot, final float entityScale, final CallbackInfo ci) {
		WendrakeBack.Sway sway = state.getData(WendrakeBack.KEY);
		if (sway != null && !Boolean.TRUE.equals(state.getData(OwnBody.KEY))) {
			float seat = WendrakeBack.SEAT * entityScale;
			pose.translate(0.0F, seat, 0.0F);
			pose.rotateDegrees(Axis.ZP, sway.roll());
			pose.rotateDegrees(Axis.XP, -sway.pitch());
			pose.translate(0.0F, -seat, 0.0F);
		}
	}
}
