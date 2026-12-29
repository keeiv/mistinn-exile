package life.shizune.mistinn.client.comrade;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import life.shizune.mistinn.comrade.ComradeArrow;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.object.projectile.ArrowModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.ArrowRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;

/** An arrow of theirs, in the game's own arrow's shape. */
public final class ComradeArrowRenderer extends EntityRenderer<ComradeArrow, ArrowRenderState> {
	private final ArrowModel model;

	public ComradeArrowRenderer(final EntityRendererProvider.Context context) {
		super(context);
		this.model = new ArrowModel(context.bakeLayer(ModelLayers.ARROW));
	}

	@Override
	public ArrowRenderState createRenderState() {
		return new ArrowRenderState();
	}

	@Override
	public void extractRenderState(final ComradeArrow entity, final ArrowRenderState state, final float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		state.xRot = -entity.getXRot(partialTicks);
		state.yRot = -entity.getYRot(partialTicks);
	}

	@Override
	public void submit(final ArrowRenderState state, final PoseStack pose, final SubmitNodeCollector collector, final CameraRenderState camera) {
		pose.pushPose();
		pose.rotateDegrees(Axis.YP, state.yRot - 90.0F);
		pose.rotateDegrees(Axis.ZP, state.xRot);
		collector.submitModel(this.model, state, pose, ComradeGear.ARROW, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
		pose.popPose();
		super.submit(state, pose, collector, camera);
	}
}
