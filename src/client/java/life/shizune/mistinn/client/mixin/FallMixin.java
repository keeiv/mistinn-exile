package life.shizune.mistinn.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import life.shizune.mistinn.client.enemy.FallPose;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A body goes down along the blow that killed it, in place of vanilla's tip to one side (the second turn in the method, after the one to its facing). */
@Mixin(LivingEntityRenderer.class)
public abstract class FallMixin {
	@WrapOperation(method = "setupRotations(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;FF)V",
		at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;rotateDegrees(Lcom/mojang/math/Axis;F)V", ordinal = 1))
	private void mistinn$fall(final PoseStack stack, final Axis axis, final float angle, final Operation<Void> original, @Local(argsOnly = true) final LivingEntityRenderState state,
		@Local(argsOnly = true, ordinal = 0) final float bodyRot) {
		FallPose.Fall fall = state.getData(FallPose.KEY);
		if (fall == null) {
			original.call(stack, axis, angle);
		} else {
			FallPose.tip(stack, fall, bodyRot);
		}
	}
}
