package life.shizune.mistinn.client.shore;

import life.shizune.mistinn.Mistinn;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * 鎏金燈蛾的模型: a furred thorax and ruff, a round head with two great eyes and feathered antennae, a banded abdomen
 * hanging a little, four wide wings and two pairs of tucked legs. The boxes between the GENERATED markers come from the
 * gilt moth's model spec together with its 64x64 texture layout; do not edit them by hand.
 * <p>
 * Its wings beat fast and a little unevenly, the hind pair just behind the fore; its body bobs with each beat and its
 * abdomen sways after it.
 */
public class GiltMothModel extends EntityModel<GiltMothRenderState> {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(Mistinn.id("gilt_moth"), "main");

	private final ModelPart body;
	private final ModelPart abdomen;
	private final ModelPart wingRight;
	private final ModelPart wingLeft;
	private final ModelPart hindRight;
	private final ModelPart hindLeft;

	public GiltMothModel(final ModelPart root) {
		super(root);
		this.body = root.getChild("body");
		this.abdomen = this.body.getChild("abdomen");
		this.wingRight = this.body.getChild("wing_right");
		this.wingLeft = this.body.getChild("wing_left");
		this.hindRight = this.body.getChild("hind_right");
		this.hindLeft = this.body.getChild("hind_left");
	}

	public static LayerDefinition definition() {
		// BEGIN GENERATED LAYER
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
			// thorax
			.texOffs(35, 8).addBox(-1.5F, -2.0F, -2.25F, 3.0F, 3.0F, 4.0F)
			// ruff
			.texOffs(26, 23).addBox(-2.0F, -3.0F, -2.75F, 4.0F, 3.0F, 2.0F, new CubeDeformation(0.01F)),
			PartPose.offsetAndRotation(0.0F, 16.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
			// head_ball
			.texOffs(0, 23).addBox(-1.5F, -1.5F, -2.75F, 3.0F, 3.0F, 3.0F)
			// eye_right
			.texOffs(22, 30).addBox(-2.0F, -1.0F, -2.5F, 1.0F, 2.0F, 2.0F)
			// eye_left
			.texOffs(29, 30).addBox(1.0F, -1.0F, -2.5F, 1.0F, 2.0F, 2.0F),
			PartPose.offsetAndRotation(0.0F, -0.5F, -2.0F, 0.0F, 0.0F, 0.0F));
		head.addOrReplaceChild("antenna_right", CubeListBuilder.create()
			// antenna_right_stem
			.texOffs(50, 23).addBox(-0.5F, -4.0F, -0.5F, 1.0F, 4.0F, 1.0F)
			// antenna_right_plume
			.texOffs(36, 30).addBox(-2.0F, -4.0F, 0.0F, 3.0F, 3.0F, 0.0F),
			PartPose.offsetAndRotation(-1.0F, -2.0F, -2.0F, -0.6109F, 0.0F, 0.3491F));
		head.addOrReplaceChild("antenna_left", CubeListBuilder.create()
			// antenna_left_stem
			.texOffs(55, 23).addBox(-0.5F, -4.0F, -0.5F, 1.0F, 4.0F, 1.0F)
			// antenna_left_plume
			.texOffs(43, 30).addBox(-1.0F, -4.0F, 0.0F, 3.0F, 3.0F, 0.0F),
			PartPose.offsetAndRotation(1.0F, -2.0F, -2.0F, -0.6109F, 0.0F, -0.3491F));
		body.addOrReplaceChild("abdomen", CubeListBuilder.create()
			// abdomen_front
			.texOffs(13, 23).addBox(-1.5F, -1.5F, 0.0F, 3.0F, 3.0F, 3.0F)
			// abdomen_back
			.texOffs(39, 23).addBox(-1.0F, -1.0F, 3.0F, 2.0F, 2.0F, 3.0F),
			PartPose.offsetAndRotation(0.0F, 0.0F, 1.5F, -0.3142F, 0.0F, 0.0F));
		body.addOrReplaceChild("wing_right", CubeListBuilder.create()
			// forewing_right
			.texOffs(0, 0).addBox(-10.0F, 0.0F, -3.0F, 10.0F, 0.0F, 7.0F),
			PartPose.offsetAndRotation(-1.5F, -1.5F, -1.0F, 0.0F, 0.0F, 0.0F));
		body.addOrReplaceChild("wing_left", CubeListBuilder.create()
			// forewing_left
			.texOffs(0, 8).addBox(0.0F, 0.0F, -3.0F, 10.0F, 0.0F, 7.0F),
			PartPose.offsetAndRotation(1.5F, -1.5F, -1.0F, 0.0F, 0.0F, 0.0F));
		body.addOrReplaceChild("hind_right", CubeListBuilder.create()
			// hindwing_right
			.texOffs(0, 16).addBox(-7.0F, 0.0F, -0.5F, 7.0F, 0.0F, 6.0F),
			PartPose.offsetAndRotation(-1.5F, -1.0F, 0.5F, 0.0F, 0.0F, 0.0F));
		body.addOrReplaceChild("hind_left", CubeListBuilder.create()
			// hindwing_left
			.texOffs(27, 16).addBox(0.0F, 0.0F, -0.5F, 7.0F, 0.0F, 6.0F),
			PartPose.offsetAndRotation(1.5F, -1.0F, 0.5F, 0.0F, 0.0F, 0.0F));
		body.addOrReplaceChild("legs_front", CubeListBuilder.create()
			// legs_front_pair
			.texOffs(0, 30).addBox(-2.0F, 0.0F, -0.5F, 4.0F, 3.0F, 1.0F),
			PartPose.offsetAndRotation(0.0F, 1.0F, -1.0F, -0.3491F, 0.0F, 0.0F));
		body.addOrReplaceChild("legs_back", CubeListBuilder.create()
			// legs_back_pair
			.texOffs(11, 30).addBox(-2.0F, 0.0F, -0.5F, 4.0F, 3.0F, 1.0F),
			PartPose.offsetAndRotation(0.0F, 1.0F, 0.5F, 0.2618F, 0.0F, 0.0F));
		return LayerDefinition.create(mesh, 64, 64);
		// END GENERATED LAYER
	}

	@Override
	public void setupAnim(final GiltMothRenderState state) {
		super.setupAnim(state);
		float t = state.ageInTicks * (1.1F + 0.7F * state.beat) + state.seed;
		// a beat that snaps down and drifts up, never quite even
		float flap = Mth.sin(t) * 0.85F + Mth.sin(t * 2.3F) * 0.1F;
		float hind = Mth.sin(t - 0.5F) * 0.7F;
		this.wingRight.zRot += flap;
		this.wingLeft.zRot -= flap;
		this.hindRight.zRot += hind;
		this.hindLeft.zRot -= hind;
		this.body.y += Mth.cos(t) * 0.6F;
		this.abdomen.xRot += Mth.cos(t - 1.0F) * 0.08F;
	}
}
