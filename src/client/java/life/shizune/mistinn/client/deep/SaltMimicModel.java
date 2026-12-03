package life.shizune.mistinn.client.deep;

import life.shizune.mistinn.Mistinn;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * 鹽偽蜥的模型: a long low body, a wide flat head with a hinged jaw, a thick tail in two parts, four short legs, and two
 * fans of salt crystals leaning out from its back with smaller ones down the tail. The boxes between the GENERATED
 * markers come from the salt mimic's model spec together with its 64x64 texture layout; do not edit them by hand.
 * <p>
 * Hidden, it lies sunk to the ground with its legs splayed flat, its head down and its tail laid out straight, and only
 * the crest stands up. Risen, it stands on its bowed legs, walks with a lizard's diagonal gait and a sway of the body
 * and tail, turns its head to look, and snaps its jaw open as it bites.
 */
public class SaltMimicModel extends EntityModel<SaltMimicRenderState> {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(Mistinn.id("salt_mimic"), "main");

	private final ModelPart body;
	private final ModelPart crestRight;
	private final ModelPart crestLeft;
	private final ModelPart head;
	private final ModelPart jaw;
	private final ModelPart tail;
	private final ModelPart tailTip;
	private final ModelPart legFrontRight;
	private final ModelPart legFrontLeft;
	private final ModelPart legBackRight;
	private final ModelPart legBackLeft;

	public SaltMimicModel(final ModelPart root) {
		super(root);
		this.body = root.getChild("body");
		this.crestRight = this.body.getChild("crest_right");
		this.crestLeft = this.body.getChild("crest_left");
		this.head = this.body.getChild("head");
		this.jaw = this.head.getChild("jaw");
		this.tail = this.body.getChild("tail");
		this.tailTip = this.tail.getChild("tail_tip");
		this.legFrontRight = root.getChild("leg_front_right");
		this.legFrontLeft = root.getChild("leg_front_left");
		this.legBackRight = root.getChild("leg_back_right");
		this.legBackLeft = root.getChild("leg_back_left");
	}

	public static LayerDefinition definition() {
		// BEGIN GENERATED LAYER
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
			// torso
			.texOffs(0, 0).addBox(-3.5F, -3.0F, -6.0F, 7.0F, 5.0F, 12.0F)
			// spike_mid
			.texOffs(22, 35).addBox(-0.5F, -5.5F, -5.5F, 1.0F, 3.0F, 1.0F),
			PartPose.offsetAndRotation(0.0F, 20.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		body.addOrReplaceChild("crest_right", CubeListBuilder.create()
			// spike_r1
			.texOffs(0, 27).addBox(-0.5F, -5.0F, -4.0F, 1.0F, 6.0F, 1.0F)
			// spike_r2
			.texOffs(60, 27).addBox(-1.5F, -3.0F, -1.0F, 1.0F, 4.0F, 1.0F)
			// spike_r3
			.texOffs(43, 18).addBox(-1.5F, -4.0F, 2.0F, 2.0F, 5.0F, 2.0F),
			PartPose.offsetAndRotation(-1.0F, -3.0F, 0.0F, 0.0F, 0.0F, 0.3142F));
		body.addOrReplaceChild("crest_left", CubeListBuilder.create()
			// spike_l1
			.texOffs(52, 18).addBox(-0.5F, -4.0F, -3.0F, 2.0F, 5.0F, 2.0F)
			// spike_l2
			.texOffs(38, 18).addBox(-0.5F, -6.0F, 0.0F, 1.0F, 7.0F, 1.0F)
			// spike_l3
			.texOffs(17, 35).addBox(0.5F, -2.0F, 4.0F, 1.0F, 3.0F, 1.0F),
			PartPose.offsetAndRotation(1.0F, -3.0F, 0.0F, 0.0F, 0.0F, -0.3142F));
		PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
			// skull
			.texOffs(0, 18).addBox(-2.5F, -1.5F, -5.0F, 5.0F, 3.0F, 5.0F)
			// brow
			.texOffs(0, 35).addBox(-2.5F, -2.5F, -3.0F, 5.0F, 1.0F, 3.0F),
			PartPose.offsetAndRotation(0.0F, -0.5F, -6.0F, 0.0F, 0.0F, 0.0F));
		head.addOrReplaceChild("jaw", CubeListBuilder.create()
			// jawbone
			.texOffs(5, 27).addBox(-2.0F, 0.0F, -5.0F, 4.0F, 1.0F, 5.0F),
			PartPose.offsetAndRotation(0.0F, 1.5F, 0.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
			// tail_base
			.texOffs(39, 0).addBox(-2.0F, -1.5F, 0.0F, 4.0F, 3.0F, 7.0F)
			// spike_tail
			.texOffs(27, 35).addBox(-0.5F, -4.25F, 2.0F, 1.0F, 3.0F, 1.0F),
			PartPose.offsetAndRotation(0.0F, 0.0F, 6.0F, 0.0F, 0.0F, 0.0F));
		tail.addOrReplaceChild("tail_tip", CubeListBuilder.create()
			// tail_end
			.texOffs(21, 18).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 6.0F)
			// spike_tip
			.texOffs(32, 35).addBox(-0.5F, -2.0F, 1.0F, 1.0F, 1.0F, 1.0F),
			PartPose.offsetAndRotation(0.0F, 0.0F, 7.0F, 0.0F, 0.0F, 0.0F));
		root.addOrReplaceChild("leg_front_right", CubeListBuilder.create()
			// shank_fr
			.texOffs(24, 27).addBox(-2.0F, -0.5F, -1.0F, 2.0F, 4.0F, 2.0F),
			PartPose.offsetAndRotation(-3.5F, 20.5F, -3.5F, 0.0F, 0.0F, 0.0F));
		root.addOrReplaceChild("leg_front_left", CubeListBuilder.create()
			// shank_fl
			.texOffs(33, 27).addBox(0.0F, -0.5F, -1.0F, 2.0F, 4.0F, 2.0F),
			PartPose.offsetAndRotation(3.5F, 20.5F, -3.5F, 0.0F, 0.0F, 0.0F));
		root.addOrReplaceChild("leg_back_right", CubeListBuilder.create()
			// shank_br
			.texOffs(42, 27).addBox(-2.0F, -0.5F, -1.0F, 2.0F, 4.0F, 2.0F),
			PartPose.offsetAndRotation(-3.5F, 20.5F, 3.5F, 0.0F, 0.0F, 0.0F));
		root.addOrReplaceChild("leg_back_left", CubeListBuilder.create()
			// shank_bl
			.texOffs(51, 27).addBox(0.0F, -0.5F, -1.0F, 2.0F, 4.0F, 2.0F),
			PartPose.offsetAndRotation(3.5F, 20.5F, 3.5F, 0.0F, 0.0F, 0.0F));
		return LayerDefinition.create(mesh, 64, 64);
		// END GENERATED LAYER
	}

	@Override
	public void setupAnim(final SaltMimicRenderState state) {
		super.setupAnim(state);
		float up = state.risen;
		float down = 1.0F - up;
		float age = state.ageInTicks;
		// hidden: sunk to the ground, legs splayed flat, head down, tail laid out
		this.body.y += down * 2.0F;
		this.legFrontRight.y += down * 2.0F;
		this.legFrontLeft.y += down * 2.0F;
		this.legBackRight.y += down * 2.0F;
		this.legBackLeft.y += down * 2.0F;
		this.legFrontRight.zRot += down * 1.35F;
		this.legBackRight.zRot += down * 1.35F;
		this.legFrontLeft.zRot -= down * 1.35F;
		this.legBackLeft.zRot -= down * 1.35F;
		this.head.xRot += down * 0.12F;
		// a breath now and then lifts the crest a hair, even lying still
		float breath = Mth.sin(age * 0.05F) * 0.02F;
		this.crestRight.zRot += breath;
		this.crestLeft.zRot -= breath;

		// risen: it looks about, and walks with a lizard's diagonal gait, body and tail swaying
		this.head.yRot += state.yRot * Mth.DEG_TO_RAD * 0.5F * up;
		this.head.xRot += state.xRot * Mth.DEG_TO_RAD * 0.5F * up;
		float pos = state.walkAnimationPos * 0.9F;
		float speed = Math.min(1.0F, state.walkAnimationSpeed * 1.4F) * up;
		float swing = Mth.cos(pos) * 0.9F * speed;
		this.legFrontRight.xRot += swing;
		this.legBackLeft.xRot += swing;
		this.legFrontLeft.xRot -= swing;
		this.legBackRight.xRot -= swing;
		float sway = Mth.sin(pos) * speed;
		this.body.yRot += sway * 0.12F;
		this.tail.yRot -= sway * 0.3F + Mth.sin(age * 0.08F) * 0.05F * up;
		this.tailTip.yRot -= sway * 0.35F;
		// the jaw hangs a little open while it hunts, and snaps wide as it bites
		this.jaw.xRot += up * (0.08F + Mth.sin(state.bite * Mth.PI) * 0.75F);
	}
}
