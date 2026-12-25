package life.shizune.mistinn.client.path;

import com.mojang.blaze3d.vertex.PoseStack;
import life.shizune.mistinn.client.gear.CaseShape;
import life.shizune.mistinn.client.gear.GearLayer;
import life.shizune.mistinn.client.skytow.SkytowLine;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.ArmorModelSet;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.phys.Vec3;

/** What 3412 wears, moved by their choreography as the body under it is: the chestplate, and the skytow case at the left hip. */
final class ApostleGear {
	private ApostleGear() {
	}

	/** The chestplate over one of the two builds of the player's shape: drawn only on whoever has that build. */
	static final class Armour extends HumanoidArmorLayer<ApostleRenderState, ApostleModel, ApostleModel> {
		private final PlayerModelType build;

		Armour(final RenderLayerParent<ApostleRenderState, ApostleModel> parent, final EntityRendererProvider.Context context, final PlayerModelType build) {
			super(parent, ArmorModelSet.bake(build == PlayerModelType.SLIM ? ModelLayers.PLAYER_SLIM_ARMOR : ModelLayers.PLAYER_ARMOR, context.getModelSet(),
				ApostleModel::new), context.getEquipmentRenderer());
			this.build = build;
		}

		@Override
		public void submit(final PoseStack pose, final SubmitNodeCollector collector, final int light, final ApostleRenderState state, final float yRot, final float xRot) {
			if (state.skin.model() == this.build) {
				super.submit(pose, collector, light, state, yRot, xRot);
			}
		}
	}

	/** The case on the belt, with a light in it for each bug at home: how many lines they have left can be read off it. */
	static final class Case extends RenderLayer<ApostleRenderState, ApostleModel> {
		private final CaseModel model;

		Case(final RenderLayerParent<ApostleRenderState, ApostleModel> parent, final EntityRendererProvider.Context context) {
			super(parent);
			this.model = new CaseModel(context.bakeLayer(GearLayer.CASE_LAYER), context);
		}

		@Override
		public void submit(final PoseStack pose, final SubmitNodeCollector collector, final int light, final ApostleRenderState state, final float yRot, final float xRot) {
			if (state.bugs >= 0) {
				coloredCutoutModelCopyLayerRender(this.model, CaseShape.TEXTURE, pose, collector, light, state, -1, 2);
			}
		}
	}

	/** The silk from the hand that threw it, wherever the choreography has that hand, or from the case once it is made fast there. */
	static final class Silk extends RenderLayer<ApostleRenderState, ApostleModel> {
		/** The palm of the free hand in its arm's own pixels, and the case's mouth in the body's. */
		private static final float PALM = 9.5F / 16.0F;
		private static final org.joml.Vector3fc BELT = new org.joml.Vector3f(4.5F / 16.0F, 9.5F / 16.0F, 0.0F);

		Silk(final RenderLayerParent<ApostleRenderState, ApostleModel> parent) {
			super(parent);
		}

		@Override
		public void submit(final PoseStack pose, final SubmitNodeCollector collector, final int light, final ApostleRenderState state, final float yRot, final float xRot) {
			if (state.silk.isEmpty()) {
				return;
			}
			Vec3 camera = Minecraft.getInstance().gameRenderer.mainCamera().position();
			ApostleModel model = this.getParentModel();
			for (ApostleLine.Silk silk : state.silk) {
				pose.pushPose();
				(silk.belt() ? model.body : model.leftArm).translateAndRotate(pose);
				org.joml.Vector3f from = pose.last().pose().transformPosition(silk.belt() ? new org.joml.Vector3f(BELT) : new org.joml.Vector3f(1.0F / 16.0F, PALM, 0.0F));
				pose.popPose();
				SkytowLine.one(collector, camera, silk.strand(camera.add(from.x, from.y, from.z)));
			}
		}
	}

	/** The body alone, turned and leaned as theirs is, with the case hung on it. */
	private static final class CaseModel extends ApostleModel {
		private final CaseShape shape;

		CaseModel(final ModelPart root, final EntityRendererProvider.Context context) {
			super(root);
			this.shape = new CaseShape(this.body, context);
		}

		@Override
		public void setupAnim(final ApostleRenderState state) {
			super.setupAnim(state);
			for (ModelPart part : new ModelPart[] {this.head, this.hat, this.rightArm, this.leftArm, this.rightLeg, this.leftLeg}) {
				part.visible = false;
			}
			// a loop hangs straight down whichever way the body over it leans, as far as the hip lets it
			this.shape.hang(state, null, Math.clamp(this.body.xRot, -0.5F, 0.9F), state.bugs, null);
		}
	}
}
