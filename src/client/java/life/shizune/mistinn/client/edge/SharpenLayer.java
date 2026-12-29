package life.shizune.mistinn.client.edge;

import com.mojang.blaze3d.vertex.PoseStack;
import life.shizune.mistinn.client.gear.HungLayer;
import life.shizune.mistinn.client.trap.SetPose;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.joml.Matrix4f;

/** The weapon across a sitting hunter's lap and the stone on it, where {@link SharpenPose} has them; and what a kneeling one sets into the ground ({@link SetPose}). */
public final class SharpenLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
	public SharpenLayer(final RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
		super(parent);
	}

	@Override
	public void submit(final PoseStack pose, final SubmitNodeCollector collector, final int light, final AvatarRenderState state, final float yRot, final float xRot) {
		SetPose.State set = SetPose.of(state);
		if (set != null && set.out() && !state.isInvisible) {
			draw(pose, collector, light, state, set.item(), set.at());
		}
		SharpenPose.State work = SharpenPose.of(state);
		if (work == null || state.isInvisible) {
			return;
		}
		if (work.bladeOut()) {
			draw(pose, collector, light, state, SharpenPose.bladeItem(work), SharpenPose.bladeAt(work));
		}
		if (work.stoneOut()) {
			draw(pose, collector, light, state, SharpenPose.stoneItem(work), SharpenPose.stoneAt(work));
		}
	}

	private static void draw(final PoseStack pose, final SubmitNodeCollector collector, final int light, final AvatarRenderState state, final ItemStackRenderState item, final Matrix4f at) {
		Matrix4f held = HungLayer.model(item);
		if (held == null) {
			return;
		}
		pose.pushPose();
		// the item sets itself as a hand would have it: that is taken back first
		pose.mulPose(new Matrix4f(at).mul(held.invert()));
		item.submit(pose, collector, light, OverlayTexture.NO_OVERLAY, state.outlineColor);
		pose.popPose();
	}
}
