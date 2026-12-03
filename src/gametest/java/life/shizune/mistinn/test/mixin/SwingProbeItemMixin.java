package life.shizune.mistinn.test.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import life.shizune.mistinn.client.mixin.ItemLayerAccessor;
import life.shizune.mistinn.client.mixin.ItemLayersAccessor;
import life.shizune.mistinn.client.view.OwnArms;
import life.shizune.mistinn.client.view.OwnBody;
import life.shizune.mistinn.test.SwingProbe;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Reads where the own body draws what its main hand holds, once the mod has placed it, for {@link SwingProbe}. Applied
 * after the mod's own placing, so this sees the pose the item is really drawn with.
 */
@Mixin(value = ItemInHandLayer.class, priority = 1200)
public abstract class SwingProbeItemMixin {
	@Inject(
		method = "submitArmWithItem",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/item/ItemStackRenderState;submit(Lcom/mojang/blaze3d/vertex/PoseStack;"
			+ "Lnet/minecraft/client/renderer/SubmitNodeCollector;III)V")
	)
	private void mistinn$drawn(
		final ArmedEntityRenderState state,
		final ItemStackRenderState item,
		final ItemStack itemStack,
		final HumanoidArm arm,
		final PoseStack poseStack,
		final SubmitNodeCollector submitNodeCollector,
		final int lightCoords,
		final CallbackInfo ci
	) {
		Matrix4f fromView = state.getData(OwnArms.FROM_VIEW);
		if (!Boolean.TRUE.equals(state.getData(OwnBody.KEY)) || arm != state.mainArm || fromView == null) {
			return;
		}
		ItemLayersAccessor layers = (ItemLayersAccessor) item;
		if (layers.mistinn$layerCount() == 0) {
			return;
		}
		ItemLayerAccessor layer = (ItemLayerAccessor) layers.mistinn$layers()[0];
		PoseStack.Pose display = new PoseStack.Pose();
		layer.mistinn$applyTransform(display);
		SwingProbe.drawn = new Matrix4f(fromView).invert().mul(poseStack.last().pose()).mul(display.pose());
		Vector3f lo = new Vector3f(Float.MAX_VALUE);
		Vector3f hi = new Vector3f(-Float.MAX_VALUE);
		for (Vector3fc corner : layer.mistinn$corners().get()) {
			lo.min(corner);
			hi.max(corner);
		}
		SwingProbe.lo = lo;
		SwingProbe.hi = hi;
	}
}
