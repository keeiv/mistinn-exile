package life.shizune.mistinn.client.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import life.shizune.mistinn.client.gear.LanternArm;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A lantern in a hunter's off hand is drawn as the thing itself, hanging from the fist ({@link LanternArm}), not as the flat picture of one. */
@Mixin(ItemInHandLayer.class)
public abstract class LanternInHandMixin {
	@WrapWithCondition(
		method = "submitArmWithItem",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/item/ItemStackRenderState;submit(Lcom/mojang/blaze3d/vertex/PoseStack;"
			+ "Lnet/minecraft/client/renderer/SubmitNodeCollector;III)V")
	)
	private boolean mistinn$hang(
		final ItemStackRenderState item,
		final PoseStack poseStack,
		final SubmitNodeCollector collector,
		final int light,
		final int overlay,
		final int outline,
		@Local(argsOnly = true) final ArmedEntityRenderState state,
		@Local(argsOnly = true) final ItemStack itemStack,
		@Local(argsOnly = true) final HumanoidArm arm
	) {
		return !(((RenderLayer<?, ?>) (Object) this).getParentModel() instanceof HumanoidModel<?> model)
			|| !LanternArm.hang(model, state, arm, itemStack, poseStack, collector, light);
	}
}
