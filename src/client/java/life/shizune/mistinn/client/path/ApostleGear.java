package life.shizune.mistinn.client.path;

import com.mojang.blaze3d.vertex.PoseStack;
import life.shizune.mistinn.client.gear.CaseShape;
import life.shizune.mistinn.client.gear.GearLayer;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.ArmorModelSet;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.player.PlayerModelType;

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
			this.shape.hang(state, null, Math.clamp(this.body.xRot, -0.5F, 0.9F), state.bugs);
		}
	}
}
