package life.shizune.mistinn.client.cunning;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import life.shizune.mistinn.cunning.RodHook;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.FishingHookRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/**
 * Draws a creature's rod hook as the game draws an angler's: the little bobber facing the camera, and the black line
 * sagging back to the rod in the creature's other hand.
 */
public class RodHookRenderer extends EntityRenderer<RodHook, FishingHookRenderState> {
	private static final Identifier TEXTURE = Identifier.withDefaultNamespace("textures/entity/fishing/fishing_hook.png");
	private static final RenderType RENDER_TYPE = RenderTypes.entityCutoutCull(TEXTURE);
	private static final int STEPS = 16;

	public RodHookRenderer(final EntityRendererProvider.Context context) {
		super(context);
	}

	@Override
	public void submit(final FishingHookRenderState state, final PoseStack poseStack, final SubmitNodeCollector collector, final CameraRenderState camera) {
		poseStack.pushPose();
		poseStack.pushPose();
		poseStack.scale(0.5F, 0.5F, 0.5F);
		poseStack.rotate(camera.orientation);
		collector.submitCustomGeometry(poseStack, RENDER_TYPE, (pose, buffer) -> {
			vertex(buffer, pose, state.lightCoords, 0.0F, 0, 0, 1);
			vertex(buffer, pose, state.lightCoords, 1.0F, 0, 1, 1);
			vertex(buffer, pose, state.lightCoords, 1.0F, 1, 1, 0);
			vertex(buffer, pose, state.lightCoords, 0.0F, 1, 0, 0);
		});
		poseStack.popPose();
		float xa = (float) state.lineOriginOffset.x;
		float ya = (float) state.lineOriginOffset.y;
		float za = (float) state.lineOriginOffset.z;
		float width = Minecraft.getInstance().gameRenderer.gameRenderState().windowRenderState.appropriateLineWidth;
		collector.submitCustomGeometry(poseStack, RenderTypes.lines(), (pose, buffer) -> {
			for (int i = 0; i < STEPS; i++) {
				float a0 = (float) i / STEPS;
				float a1 = (float) (i + 1) / STEPS;
				line(xa, ya, za, buffer, pose, a0, a1, width);
				line(xa, ya, za, buffer, pose, a1, a0, width);
			}
		});
		poseStack.popPose();
		super.submit(state, poseStack, collector, camera);
	}

	/** Where the rod's tip is: out in front of the creature's other hand. */
	private static Vec3 handPos(final Mob mob, final float partialTicks) {
		int invert = mob.getMainArm().getOpposite() == HumanoidArm.RIGHT ? 1 : -1;
		float yaw = Mth.lerp(partialTicks, mob.yBodyRotO, mob.yBodyRot) * Mth.DEG_TO_RAD;
		double sin = Mth.sin(yaw);
		double cos = Mth.cos(yaw);
		float scale = mob.getScale();
		double right = invert * 0.35 * scale;
		double forward = 0.8 * scale;
		return mob.getEyePosition(partialTicks).add(-cos * right - sin * forward, -0.45 * scale, -sin * right + cos * forward);
	}

	private static void vertex(final VertexConsumer builder, final PoseStack.Pose pose, final int light, final float x, final int y, final int u, final int v) {
		builder.addVertex(pose, x - 0.5F, y - 0.5F, 0.0F)
			.setColor(-1)
			.setUv(u, v)
			.setOverlay(OverlayTexture.NO_OVERLAY)
			.setLight(light)
			.setNormal(pose, 0.0F, 1.0F, 0.0F);
	}

	private static void line(final float xa, final float ya, final float za, final VertexConsumer buffer, final PoseStack.Pose pose, final float a,
		final float next, final float width) {
		float x = xa * a;
		float y = ya * (a * a + a) * 0.5F + 0.25F;
		float z = za * a;
		float nx = xa * next - x;
		float ny = ya * (next * next + next) * 0.5F + 0.25F - y;
		float nz = za * next - z;
		float length = Mth.sqrt(nx * nx + ny * ny + nz * nz);
		// every vertex is kept, so the segments stay paired; a line with no length points straight up
		if (length < 1.0E-6F) {
			nx = 0.0F;
			ny = 1.0F;
			nz = 0.0F;
			length = 1.0F;
		}
		buffer.addVertex(pose, x, y, z).setColor(-16777216).setNormal(pose, nx / length, ny / length, nz / length).setLineWidth(width);
	}

	@Override
	public FishingHookRenderState createRenderState() {
		return new FishingHookRenderState();
	}

	@Override
	public void extractRenderState(final RodHook entity, final FishingHookRenderState state, final float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		Mob caster = entity.caster();
		if (caster == null) {
			state.lineOriginOffset = Vec3.ZERO;
		} else {
			Vec3 hook = entity.getPosition(partialTicks).add(0.0, 0.25, 0.0);
			state.lineOriginOffset = handPos(caster, partialTicks).subtract(hook);
		}
	}

	@Override
	protected boolean affectedByCulling(final RodHook entity) {
		return false;
	}
}
