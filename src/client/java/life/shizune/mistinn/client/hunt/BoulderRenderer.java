package life.shizune.mistinn.client.hunt;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import life.shizune.mistinn.hunt.Boulder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/** Draws a thrown boulder as the block it is made of, as big as it is, tumbling as it flies. */
public class BoulderRenderer extends EntityRenderer<Boulder, BoulderRenderer.State> {
	private static final BlockDisplayContext CONTEXT = BlockDisplayContext.create();
	/** How fast it tumbles, degrees a tick. */
	private static final float TUMBLE = 14.0F;
	private static @Nullable BlockModelResolver resolver;

	/** What is needed to draw it: its block, its size, and how far it has turned. */
	public static class State extends EntityRenderState {
		public final BlockModelRenderState block = new BlockModelRenderState();
		public float scale = 1.0F;
		public float turn;
	}

	public BoulderRenderer(final EntityRendererProvider.Context context) {
		super(context);
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(final Boulder entity, final State state, final float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		if (resolver == null) {
			resolver = new BlockModelResolver(Minecraft.getInstance().getModelManager());
		}
		BlockState block = entity.block();
		resolver.update(state.block, block, CONTEXT);
		state.scale = entity.scale();
		state.turn = (entity.tickCount + partialTicks) * TUMBLE;
	}

	@Override
	protected AABB getBoundingBoxForCulling(final Boulder entity, final float partialTicks) {
		return super.getBoundingBoxForCulling(entity, partialTicks).inflate(entity.scale());
	}

	@Override
	public void submit(final State state, final PoseStack poseStack, final SubmitNodeCollector collector, final CameraRenderState camera) {
		if (!state.block.isEmpty()) {
			poseStack.pushPose();
			poseStack.translate(0.0F, state.scale * 0.5F, 0.0F);
			poseStack.rotate(Axis.XP.rotationDegrees(state.turn));
			poseStack.rotate(Axis.ZP.rotationDegrees(state.turn * 0.6F));
			poseStack.scale(state.scale, state.scale, state.scale);
			poseStack.translate(-0.5F, -0.5F, -0.5F);
			state.block.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
			poseStack.popPose();
		}
		super.submit(state, poseStack, collector, camera);
	}
}
