package life.shizune.mistinn.client.hunt;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.forge.FacingBlock;
import life.shizune.mistinn.hunt.HuntPlaqueBlockEntity;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The beast's likeness on a plaque, and its name along the plate below. */
public final class HuntPlaqueRenderer implements BlockEntityRenderer<HuntPlaqueBlockEntity, HuntPlaqueRenderer.State> {
	/** How far before the middle of its block the wood's face is, and a hair more. */
	private static final float FACE = -6.0F / 16.0F + 0.002F;
	private static final float HALF = 4.5F / 16.0F;
	/** The middle of the likeness and of the plate, up from the middle of the block. */
	private static final float LIKENESS = -0.5F / 16.0F;
	private static final float PLATE = -5.0F / 16.0F;
	/** The room on the plate. */
	private static final float WIDE = 9.0F / 16.0F;
	private static final float TALL = 1.7F / 16.0F;
	private static final int INK = 0xFF2A1608;

	private final Font font;

	/** What there is to draw of one. */
	public static final class State extends BlockEntityRenderState {
		private Direction facing = Direction.NORTH;
		private @Nullable Identifier likeness;
		private FormattedCharSequence name = FormattedCharSequence.EMPTY;
	}

	public HuntPlaqueRenderer(final BlockEntityRendererProvider.Context context) {
		this.font = context.font();
	}

	/** The picture of this kind of beast. */
	public static Identifier likeness(final String kind) {
		return Mistinn.id("textures/gui/duel/icon_" + kind + ".png");
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(final HuntPlaqueBlockEntity there, final State state, final float partialTicks, final Vec3 cameraPosition,
		final ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
		BlockEntityRenderer.super.extractRenderState(there, state, partialTicks, cameraPosition, breakProgress);
		state.facing = there.getBlockState().getValue(FacingBlock.FACING);
		state.likeness = there.plaque() == null ? null : likeness(there.plaque().kind());
		state.name = there.plaque() == null ? FormattedCharSequence.EMPTY : there.plaque().beast().getVisualOrderText();
	}

	@Override
	public void submit(final State state, final PoseStack pose, final SubmitNodeCollector collector, final CameraRenderState camera) {
		if (state.likeness == null) {
			return;
		}
		pose.pushPose();
		pose.translate(0.5F, 0.5F, 0.5F);
		pose.rotateDegrees(Axis.YP, -state.facing.toYRot());
		pose.translate(0.0F, 0.0F, FACE);
		int light = state.lightCoords;
		collector.submitCustomGeometry(pose, RenderTypes.entityCutout(state.likeness), (at, buffer) -> {
			corner(buffer, at, light, -HALF, LIKENESS - HALF, 0.0F, 1.0F);
			corner(buffer, at, light, HALF, LIKENESS - HALF, 1.0F, 1.0F);
			corner(buffer, at, light, HALF, LIKENESS + HALF, 1.0F, 0.0F);
			corner(buffer, at, light, -HALF, LIKENESS + HALF, 0.0F, 0.0F);
		});
		int width = Math.max(1, this.font.width(state.name));
		float scale = Math.min(TALL / this.font.lineHeight, WIDE / width);
		pose.translate(0.0F, PLATE, 0.0F);
		pose.scale(scale, -scale, scale);
		collector.submitText(pose, -width / 2.0F, -this.font.lineHeight / 2.0F + 0.5F, state.name, false, Font.DisplayMode.POLYGON_OFFSET, light, INK, 0, 0);
		pose.popPose();
	}

	private static void corner(final VertexConsumer buffer, final PoseStack.Pose pose, final int light, final float x, final float y, final float u, final float v) {
		buffer.addVertex(pose, x, y, 0.0F).setColor(-1).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0.0F, 0.0F, 1.0F);
	}

	@Override
	public int getViewDistance() {
		return 32;
	}
}
