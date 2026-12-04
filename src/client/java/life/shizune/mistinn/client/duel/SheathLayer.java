package life.shizune.mistinn.client.duel;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;

/**
 * 背上的刃: through a fight's opening, until the hunter draws, the blade they will fight with is seen where it is
 * drawn from: across the back, its hilt over the right shoulder. It goes with the torso, so the hand that reaches
 * back for it finds it there.
 */
public final class SheathLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
	/** The blade on the back this frame, or nothing. */
	public static final RenderStateDataKey<ItemStackRenderState> KEY = RenderStateDataKey.create(() -> "mistinn:duel_sheathed");

	public SheathLayer(final RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
		super(parent);
	}

	@Override
	public void submit(final PoseStack poseStack, final SubmitNodeCollector collector, final int light, final AvatarRenderState state, final float yRot, final float xRot) {
		ItemStackRenderState blade = state.getData(KEY);
		if (blade == null || blade.isEmpty()) {
			return;
		}
		poseStack.pushPose();
		this.getParentModel().body.translateAndRotate(poseStack);
		// over the pack, flat against it; the item's own picture runs hilt low left to point high right
		poseStack.translate(0.02F, 0.34F, 0.33F);
		poseStack.rotateDegrees(Axis.YP, TURN);
		poseStack.scale(0.95F, 0.95F, 0.95F);
		blade.submit(poseStack, collector, light, OverlayTexture.NO_OVERLAY, state.outlineColor);
		poseStack.popPose();
	}

	/** Turns the item's picture about the spine so its hilt stands over the right shoulder. */
	private static final float TURN = 180.0F;
}
