package life.shizune.mistinn.client.comrade;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import life.shizune.mistinn.client.path.ApostleModel;
import life.shizune.mistinn.client.path.ApostleRenderState;
import life.shizune.mistinn.client.skytow.SkytowLine;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.object.projectile.ArrowModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.ArrowRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** What those who come along have about them besides what is in the hand: the arrow on the string, whatever is in the air, and the lines to it. */
final class ComradeGear {
	static final Identifier ARROW = Identifier.withDefaultNamespace("textures/entity/projectiles/arrow.png");
	/** How much larger a hunter is modelled than drawn, and what is in a hunter's hand with them. */
	private static final float SCALE = 0.9375F;
	/** From where an arrow's model is told, how far its middle is off, in blocks. */
	private static final float MIDDLE = 0.225F;
	private static final ArrowRenderState STILL = new ArrowRenderState();

	private ComradeGear() {
	}

	/** An arrow drawn about its middle, its point along the way {@code pose} has as up. */
	private static void arrow(final ArrowModel model, final PoseStack pose, final SubmitNodeCollector collector, final int light, final int outline) {
		pose.rotateDegrees(Axis.ZP, 90.0F);
		pose.translate(MIDDLE, 0.0F, 0.0F);
		collector.submitModel(model, STILL, pose, ARROW, light, OverlayTexture.NO_OVERLAY, outline);
	}

	/** Whatever is out of their hands, drawn where they stand. */
	static void loose(final ComradeRenderState state, final ArrowModel arrow, final PoseStack pose, final SubmitNodeCollector collector) {
		if (state.loose.isEmpty() || state.isInvisible) {
			return;
		}
		pose.pushPose();
		pose.rotateDegrees(Axis.YP, -state.bodyRot);
		for (ComradeRenderState.Loose one : state.loose) {
			pose.pushPose();
			pose.translate(one.at.x, one.at.y, one.at.z);
			pose.rotate(one.turned);
			if (one.what == ComradeRenderState.ARROW) {
				arrow(arrow, pose, collector, state.lightCoords, state.outlineColor);
			} else if (one.what != ComradeRenderState.BARE) {
				pose.scale(SCALE, SCALE, SCALE);
				one.item.submit(pose, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
			}
			pose.popPose();
		}
		pose.popPose();
	}

	/** The arrow on the string of the bow in their hand. */
	static final class Nocked extends RenderLayer<ApostleRenderState, ApostleModel> {
		/** The bow as it lies in the hand: the way its arrow goes, and where the hand has it. */
		private static final Vector3f WAY = new Vector3f(0.0151F, 0.0885F, -0.996F).normalize();
		private static final Vector3f GRIP = new Vector3f(-0.0573F, -0.0945F, -0.0746F);
		/** From there back to the string, slack and drawn all the way; and half an arrow. */
		private static final float SLACK = 0.40F;
		private static final float FULL = 0.86F;
		private static final float HALF = 0.45F;
		private final ArrowModel arrow;

		Nocked(final RenderLayerParent<ApostleRenderState, ApostleModel> parent, final ArrowModel arrow) {
			super(parent);
			this.arrow = arrow;
		}

		@Override
		public void submit(final PoseStack pose, final SubmitNodeCollector collector, final int light, final ApostleRenderState given, final float yRot, final float xRot) {
			if (!(given instanceof ComradeRenderState state) || !state.nocked || state.isInvisible) {
				return;
			}
			pose.pushPose();
			this.getParentModel().translateToHand(state, HumanoidArm.RIGHT, pose);
			pose.rotateDegrees(Axis.XP, -90.0F);
			pose.rotateDegrees(Axis.YP, 180.0F);
			pose.translate(1.0F / 16.0F, 2.0F / 16.0F, -10.0F / 16.0F);
			float back = SLACK + (FULL - SLACK) * state.drawn - HALF;
			pose.translate(GRIP.x - WAY.x * back, GRIP.y - WAY.y * back, GRIP.z - WAY.z * back);
			pose.rotate(new Quaternionf().rotationTo(new Vector3f(0.0F, 1.0F, 0.0F), WAY));
			arrow(this.arrow, pose, collector, light, state.outlineColor);
			pose.popPose();
		}
	}

	/** The lines from the free hand to whatever of theirs is on one. */
	static final class Lines extends RenderLayer<ApostleRenderState, ApostleModel> {
		private static final float PALM = 9.5F / 16.0F;
		/** Where a hand has a weapon, in the weapon's own space. */
		private static final Vector3f FIST = new Vector3f(0.0F, -2.0F / 16.0F, 1.0F / 16.0F);
		private static final double SAG = 0.05;

		Lines(final RenderLayerParent<ApostleRenderState, ApostleModel> parent) {
			super(parent);
		}

		@Override
		public void submit(final PoseStack pose, final SubmitNodeCollector collector, final int light, final ApostleRenderState given, final float yRot, final float xRot) {
			if (!(given instanceof ComradeRenderState state) || state.isInvisible || state.hauled == null && state.loose.stream().noneMatch(one -> one.silk)) {
				return;
			}
			Vec3 camera = Minecraft.getInstance().gameRenderer.mainCamera().position();
			pose.pushPose();
			this.getParentModel().leftArm.translateAndRotate(pose);
			Vector3f hand = pose.last().pose().transformPosition(new Vector3f(1.0F / 16.0F, PALM, 0.0F));
			pose.popPose();
			if (state.hauled != null) {
				SkytowLine.one(collector, camera, new SkytowLine.Strand(camera.add(hand.x, hand.y, hand.z), state.hauled, SAG, 1.0F, 0, Vec3.ZERO));
			}
			Quaternionf body = Axis.YP.rotationDegrees(-state.bodyRot);
			for (ComradeRenderState.Loose one : state.loose) {
				if (one.silk) {
					Vector3f end = one.what == ComradeRenderState.BARE ? new Vector3f() : one.turned.transform(new Vector3f(FIST).mul(SCALE));
					body.transform(end.add(one.at));
					SkytowLine.one(collector, camera, new SkytowLine.Strand(camera.add(hand.x, hand.y, hand.z), new Vec3(state.x + end.x, state.y + end.y, state.z + end.z), SAG, 1.0F, 0, Vec3.ZERO));
				}
			}
		}
	}
}
