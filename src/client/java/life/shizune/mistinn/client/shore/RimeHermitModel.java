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
 * 霜殼寄居蟹的模型: a crab's front out of the mouth of a cracked bell furred with frost, two eyes on stalks, one great
 * right claw with a moving finger and one small left claw, and three pairs of jointed legs. The boxes between the
 * GENERATED markers come from the rime hermit's model spec together with its 128x64 texture layout; do not edit them
 * by hand.
 * <p>
 * Dug in, it lies sunk to the bell with its eyes laid down and its claws drawn in; coming up, it rises out of the
 * ground. It scuttles with its legs in alternating threes, its eyes sway on their stalks, and its great claw comes up
 * and snaps shut as it strikes.
 */
public class RimeHermitModel extends EntityModel<RimeHermitRenderState> {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(Mistinn.id("rime_hermit"), "main");

	private final ModelPart body;
	private final ModelPart eyeRight;
	private final ModelPart eyeLeft;
	private final ModelPart clawRight;
	private final ModelPart pincerRight;
	private final ModelPart clawLeft;
	private final ModelPart[] legsRight = new ModelPart[3];
	private final ModelPart[] legsLeft = new ModelPart[3];

	public RimeHermitModel(final ModelPart root) {
		super(root);
		this.body = root.getChild("body");
		this.eyeRight = this.body.getChild("eye_right");
		this.eyeLeft = this.body.getChild("eye_left");
		this.clawRight = this.body.getChild("claw_right");
		this.pincerRight = this.clawRight.getChild("pincer_right");
		this.clawLeft = this.body.getChild("claw_left");
		for (int i = 0; i < 3; i++) {
			this.legsRight[i] = this.body.getChild("leg_right_" + (i + 1));
			this.legsLeft[i] = this.body.getChild("leg_left_" + (i + 1));
		}
	}

	public static LayerDefinition definition() {
		// BEGIN GENERATED LAYER
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
			// carapace
			.texOffs(100, 0).addBox(-4.0F, -2.0F, -6.75F, 8.0F, 4.0F, 5.0F)
			// mouthparts
			.texOffs(10, 24).addBox(-2.0F, 1.0F, -7.25F, 4.0F, 2.0F, 2.0F, new CubeDeformation(0.01F)),
			PartPose.offsetAndRotation(0.0F, 19.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		body.addOrReplaceChild("shell", CubeListBuilder.create()
			// bell_rim
			.texOffs(31, 0).addBox(-5.5F, -5.5F, -4.0F, 11.0F, 11.0F, 2.0F)
			// bell_body
			.texOffs(0, 0).addBox(-4.5F, -4.5F, -2.0F, 9.0F, 9.0F, 6.0F)
			// bell_shoulder
			.texOffs(58, 0).addBox(-3.5F, -3.5F, 4.0F, 7.0F, 7.0F, 3.0F)
			// bell_crown
			.texOffs(17, 16).addBox(-2.5F, -2.5F, 7.0F, 5.0F, 5.0F, 2.0F)
			// bell_loop
			.texOffs(84, 16).addBox(-1.0F, -1.0F, 8.75F, 2.0F, 2.0F, 3.0F)
			// bell_lip_chip
			.texOffs(23, 24).addBox(-6.5F, -5.0F, -4.75F, 3.0F, 2.0F, 2.0F, new CubeDeformation(0.02F))
			// ice_top
			.texOffs(47, 16).addBox(0.0F, -7.5F, -1.0F, 3.0F, 3.0F, 3.0F)
			// ice_top_small
			.texOffs(34, 24).addBox(-3.5F, -6.5F, 1.0F, 3.0F, 2.0F, 2.0F)
			// ice_side
			.texOffs(73, 16).addBox(-6.5F, -3.0F, 1.0F, 2.0F, 3.0F, 3.0F)
			// ice_back
			.texOffs(45, 24).addBox(0.5F, -5.5F, 4.0F, 3.0F, 2.0F, 2.0F),
			PartPose.offsetAndRotation(0.0F, -1.0F, 1.0F, 0.1047F, 0.0F, 0.0F));
		body.addOrReplaceChild("eye_right", CubeListBuilder.create()
			// eye_right_stalk
			.texOffs(74, 24).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F)
			// eye_right_ball
			.texOffs(56, 24).addBox(-1.0F, -5.0F, -1.0F, 2.0F, 2.0F, 2.0F),
			PartPose.offsetAndRotation(-1.5F, -2.0F, -5.0F, 0.0F, 0.0F, 0.1745F));
		body.addOrReplaceChild("eye_left", CubeListBuilder.create()
			// eye_left_stalk
			.texOffs(79, 24).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F)
			// eye_left_ball
			.texOffs(65, 24).addBox(-1.0F, -5.0F, -1.0F, 2.0F, 2.0F, 2.0F),
			PartPose.offsetAndRotation(1.5F, -2.0F, -5.0F, 0.0F, 0.0F, -0.1745F));
		PartDefinition clawRight = body.addOrReplaceChild("claw_right", CubeListBuilder.create()
			// arm_right
			.texOffs(32, 16).addBox(-2.5F, -1.0F, -4.0F, 3.0F, 2.0F, 4.0F)
			// palm_right
			.texOffs(79, 0).addBox(-4.0F, -2.5F, -9.0F, 5.0F, 5.0F, 5.0F),
			PartPose.offsetAndRotation(-3.5F, 0.5F, -5.0F, 0.0F, 0.2618F, 0.0F));
		clawRight.addOrReplaceChild("pincer_right", CubeListBuilder.create()
			// finger_right
			.texOffs(0, 16).addBox(-1.5F, 1.75F, -5.25F, 3.0F, 2.0F, 5.0F),
			PartPose.offsetAndRotation(-1.0F, 0.5F, -4.0F, 0.0F, 0.0F, 0.0F));
		body.addOrReplaceChild("claw_left", CubeListBuilder.create()
			// arm_left
			.texOffs(95, 16).addBox(0.0F, -0.75F, -3.0F, 2.0F, 2.0F, 3.0F)
			// palm_left
			.texOffs(60, 16).addBox(-0.5F, -1.5F, -6.0F, 3.0F, 3.0F, 3.0F),
			PartPose.offsetAndRotation(3.0F, 0.5F, -5.0F, 0.0F, -0.2618F, 0.0F));
		body.addOrReplaceChild("leg_right_1", CubeListBuilder.create()
			// leg_right_1_upper
			.texOffs(114, 24).addBox(-5.0F, -0.5F, -0.5F, 5.0F, 1.0F, 1.0F)
			// leg_right_1_lower
			.texOffs(106, 16).addBox(-5.0F, 0.0F, -0.5F, 1.0F, 4.0F, 1.0F),
			PartPose.offsetAndRotation(-4.0F, 1.0F, -3.0F, 0.0F, -0.2618F, 0.0F));
		body.addOrReplaceChild("leg_right_2", CubeListBuilder.create()
			// leg_right_2_upper
			.texOffs(84, 24).addBox(-6.0F, -0.5F, -0.5F, 6.0F, 1.0F, 1.0F)
			// leg_right_2_lower
			.texOffs(111, 16).addBox(-6.0F, 0.0F, -0.5F, 1.0F, 4.0F, 1.0F),
			PartPose.offsetAndRotation(-4.5F, 1.0F, -0.5F, 0.0F, 0.0F, 0.0F));
		body.addOrReplaceChild("leg_right_3", CubeListBuilder.create()
			// leg_right_3_upper
			.texOffs(0, 30).addBox(-5.0F, -0.5F, -0.5F, 5.0F, 1.0F, 1.0F)
			// leg_right_3_lower
			.texOffs(116, 16).addBox(-5.0F, 0.0F, -0.5F, 1.0F, 4.0F, 1.0F),
			PartPose.offsetAndRotation(-4.0F, 1.0F, 2.0F, 0.0F, 0.2618F, 0.0F));
		body.addOrReplaceChild("leg_left_1", CubeListBuilder.create()
			// leg_left_1_upper
			.texOffs(13, 30).addBox(0.0F, -0.5F, -0.5F, 5.0F, 1.0F, 1.0F)
			// leg_left_1_lower
			.texOffs(121, 16).addBox(4.0F, 0.0F, -0.5F, 1.0F, 4.0F, 1.0F),
			PartPose.offsetAndRotation(4.0F, 1.0F, -3.0F, 0.0F, 0.2618F, 0.0F));
		body.addOrReplaceChild("leg_left_2", CubeListBuilder.create()
			// leg_left_2_upper
			.texOffs(99, 24).addBox(0.0F, -0.5F, -0.5F, 6.0F, 1.0F, 1.0F)
			// leg_left_2_lower
			.texOffs(0, 24).addBox(5.0F, 0.0F, -0.5F, 1.0F, 4.0F, 1.0F),
			PartPose.offsetAndRotation(4.5F, 1.0F, -0.5F, 0.0F, 0.0F, 0.0F));
		body.addOrReplaceChild("leg_left_3", CubeListBuilder.create()
			// leg_left_3_upper
			.texOffs(26, 30).addBox(0.0F, -0.5F, -0.5F, 5.0F, 1.0F, 1.0F)
			// leg_left_3_lower
			.texOffs(5, 24).addBox(4.0F, 0.0F, -0.5F, 1.0F, 4.0F, 1.0F),
			PartPose.offsetAndRotation(4.0F, 1.0F, 2.0F, 0.0F, -0.2618F, 0.0F));
		return LayerDefinition.create(mesh, 128, 64);
		// END GENERATED LAYER
	}

	@Override
	public void setupAnim(final RimeHermitRenderState state) {
		super.setupAnim(state);
		float up = state.up;
		float down = 1.0F - up;
		// dug in: sunk to the bell, eyes laid down, claws drawn in
		this.body.y += down * 5.0F;
		this.eyeRight.xRot += down * 1.2F;
		this.eyeLeft.xRot += down * 1.2F;
		this.clawRight.yRot -= down * 0.5F;
		this.clawLeft.yRot += down * 0.5F;

		// alternating threes: the right first and third legs with the left second, then the others
		float pos = state.walkAnimationPos * 1.6F;
		float speed = Math.min(1.0F, state.walkAnimationSpeed * 1.5F) * up;
		for (int i = 0; i < 3; i++) {
			float phase = (i % 2 == 0) ? 0.0F : Mth.PI;
			float right = pos + phase;
			float left = pos + phase + Mth.PI;
			this.legsRight[i].yRot += Mth.cos(right) * 0.45F * speed;
			this.legsRight[i].zRot -= Math.max(0.0F, Mth.sin(right)) * 0.4F * speed;
			this.legsLeft[i].yRot += Mth.cos(left) * 0.45F * speed;
			this.legsLeft[i].zRot += Math.max(0.0F, Mth.sin(left)) * 0.4F * speed;
		}
		// eyes sway on their stalks
		float age = state.ageInTicks;
		this.eyeRight.zRot += Mth.sin(age * 0.09F) * 0.12F * up;
		this.eyeLeft.zRot -= Mth.sin(age * 0.08F + 1.0F) * 0.12F * up;
		// the great claw comes up as it strikes, its finger open and then snapping shut
		float strike = Mth.sin(state.strike * Mth.PI);
		this.clawRight.xRot -= strike * 0.6F;
		this.pincerRight.xRot += (0.3F * (1.0F - state.strike) + Mth.sin(age * 0.2F) * 0.04F) * up;
		this.clawLeft.xRot -= Mth.sin(age * 0.12F) * 0.05F * up;
	}
}
