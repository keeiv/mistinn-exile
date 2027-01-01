package life.shizune.mistinn.client.hunt;

import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.hunt.HuntBeast;
import life.shizune.mistinn.hunt.Shellback;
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

import static life.shizune.mistinn.client.hunt.CinderbackModel.fall;
import static life.shizune.mistinn.client.hunt.CinderbackModel.rise;

/**
 * 甲殼類的模型: the body of the greatpincer and its kin. A broad domed shell with spikes along its crown, eyes on stalks,
 * two great pincers, and four jointed legs a side. The boxes between the GENERATED markers come from the shellback's model
 * spec together with its 512x256 texture layout; do not edit them by hand.
 * <p>
 * Its legs step in two alternating sets, the shell rocking over them. Every move shows its windup: a pincer drawn back
 * and opened before it snaps, the claw raised high and gaping before it seizes, the shell turned and lowered before it
 * rams, the legs gathered under it before it scuttles, and both pincers lifted over its head before they come down. Broken
 * claws lose their moving fingers, a broken shell its spikes.
 */
public class ShellbackModel extends EntityModel<GreatBeastRenderState> {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(Mistinn.id("shellback"), "main");

	private final ModelPart body;
	private final ModelPart spikes;
	private final ModelPart eyes;
	private final ModelPart armRight;
	private final ModelPart clawRight;
	private final ModelPart pincerRight;
	private final ModelPart armLeft;
	private final ModelPart clawLeft;
	private final ModelPart pincerLeft;
	private final ModelPart[] legsRight = new ModelPart[4];
	private final ModelPart[] feetRight = new ModelPart[4];
	private final ModelPart[] legsLeft = new ModelPart[4];
	private final ModelPart[] feetLeft = new ModelPart[4];

	public ShellbackModel(final ModelPart root) {
		super(root);
		this.body = root.getChild("body");
		this.spikes = this.body.getChild("spikes");
		this.eyes = this.body.getChild("eyes");
		this.armRight = this.body.getChild("arm_right");
		this.clawRight = this.armRight.getChild("claw_right");
		this.pincerRight = this.clawRight.getChild("pincer_right");
		this.armLeft = this.body.getChild("arm_left");
		this.clawLeft = this.armLeft.getChild("claw_left");
		this.pincerLeft = this.clawLeft.getChild("pincer_left");
		for (int i = 0; i < 4; i++) {
			this.legsRight[i] = root.getChild("leg_right_" + (i + 1));
			this.feetRight[i] = this.legsRight[i].getChild("foot_right_" + (i + 1));
			this.legsLeft[i] = root.getChild("leg_left_" + (i + 1));
			this.feetLeft[i] = this.legsLeft[i].getChild("foot_left_" + (i + 1));
		}
	}

	/** The shellback's boxes and their place on the texture. */
	public static LayerDefinition createBodyLayer() {
		// BEGIN GENERATED LAYER
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
			// shell
			.texOffs(0, 0).addBox(-20.0F, -9.0F, -14.0F, 40.0F, 14.0F, 28.0F)
			// dome
			.texOffs(0, 43).addBox(-15.0F, -12.0F, -10.0F, 30.0F, 3.0F, 20.0F)
			// rim
			.texOffs(371, 43).addBox(-18.0F, -6.0F, -16.0F, 36.0F, 9.0F, 2.0F)
			// under
			.texOffs(375, 0).addBox(-16.0F, 5.0F, -12.0F, 32.0F, 3.0F, 24.0F)
			// face
			.texOffs(322, 67).addBox(-8.0F, 0.0F, -17.0F, 16.0F, 6.0F, 1.0F, new CubeDeformation(0.02F))
			// mouth
			.texOffs(391, 67).addBox(-5.0F, 5.0F, -18.0F, 10.0F, 3.0F, 2.0F, new CubeDeformation(0.02F)),
			PartPose.offsetAndRotation(0.0F, 4.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		body.addOrReplaceChild("spikes", CubeListBuilder.create()
			// spike_1
			.texOffs(465, 43).addBox(7.0F, -7.0F, -6.0F, 4.0F, 5.0F, 4.0F)
			// spike_2
			.texOffs(482, 43).addBox(-11.0F, -7.0F, -6.0F, 4.0F, 5.0F, 4.0F)
			// spike_3
			.texOffs(448, 43).addBox(-2.0F, -9.0F, -4.0F, 4.0F, 7.0F, 4.0F)
			// spike_4
			.texOffs(305, 67).addBox(-2.0F, -6.0F, 4.0F, 4.0F, 4.0F, 4.0F),
			PartPose.offsetAndRotation(0.0F, -10.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		body.addOrReplaceChild("eyes", CubeListBuilder.create()
			// stalk_l
			.texOffs(499, 43).addBox(5.0F, -7.0F, -1.0F, 2.0F, 7.0F, 2.0F)
			// eye_l
			.texOffs(357, 67).addBox(4.0F, -9.0F, -2.0F, 4.0F, 3.0F, 4.0F)
			// stalk_r
			.texOffs(0, 67).addBox(-7.0F, -7.0F, -1.0F, 2.0F, 7.0F, 2.0F)
			// eye_r
			.texOffs(374, 67).addBox(-8.0F, -9.0F, -2.0F, 4.0F, 3.0F, 4.0F),
			PartPose.offsetAndRotation(0.0F, -6.0F, -15.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition armRight = body.addOrReplaceChild("arm_right", CubeListBuilder.create()
			// upper_r
			.texOffs(101, 43).addBox(-5.0F, -3.0F, -13.0F, 8.0F, 8.0F, 14.0F),
			PartPose.offsetAndRotation(-17.0F, 0.0F, -12.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition clawRight = armRight.addOrReplaceChild("claw_right", CubeListBuilder.create()
			// palm_r
			.texOffs(137, 0).addBox(-7.0F, -7.0F, -16.0F, 13.0F, 16.0F, 16.0F)
			// finger_r
			.texOffs(281, 43).addBox(-5.0F, -7.0F, -28.0F, 10.0F, 5.0F, 12.0F),
			PartPose.offsetAndRotation(-1.0F, 1.0F, -12.0F, 0.0F, 0.0F, 0.0F));
		clawRight.addOrReplaceChild("pincer_right", CubeListBuilder.create()
			// dactyl_r
			.texOffs(191, 43).addBox(-5.0F, -1.0F, -12.0F, 10.0F, 6.0F, 12.0F),
			PartPose.offsetAndRotation(0.0F, 6.0F, -16.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition armLeft = body.addOrReplaceChild("arm_left", CubeListBuilder.create()
			// upper_l
			.texOffs(146, 43).addBox(-3.0F, -3.0F, -13.0F, 8.0F, 8.0F, 14.0F),
			PartPose.offsetAndRotation(17.0F, 0.0F, -12.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition clawLeft = armLeft.addOrReplaceChild("claw_left", CubeListBuilder.create()
			// palm_l
			.texOffs(196, 0).addBox(-6.0F, -7.0F, -16.0F, 13.0F, 16.0F, 16.0F)
			// finger_l
			.texOffs(326, 43).addBox(-5.0F, -7.0F, -28.0F, 10.0F, 5.0F, 12.0F),
			PartPose.offsetAndRotation(1.0F, 1.0F, -12.0F, 0.0F, 0.0F, 0.0F));
		clawLeft.addOrReplaceChild("pincer_left", CubeListBuilder.create()
			// dactyl_l
			.texOffs(236, 43).addBox(-5.0F, -1.0F, -12.0F, 10.0F, 6.0F, 12.0F),
			PartPose.offsetAndRotation(0.0F, 6.0F, -16.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition legRight1 = root.addOrReplaceChild("leg_right_1", CubeListBuilder.create()
			// thigh_r1
			.texOffs(9, 67).addBox(-14.0F, -2.0F, -2.0F, 14.0F, 4.0F, 4.0F),
			PartPose.offsetAndRotation(-19.0F, 4.0F, -8.0F, 0.0F, -0.4189F, 0.5236F));
		legRight1.addOrReplaceChild("foot_right_1", CubeListBuilder.create()
			// shin_r1
			.texOffs(255, 0).addBox(-2.0F, 0.0F, -1.5F, 4.0F, 28.0F, 3.0F),
			PartPose.offsetAndRotation(-13.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.192F));
		PartDefinition legLeft1 = root.addOrReplaceChild("leg_left_1", CubeListBuilder.create()
			// thigh_l1
			.texOffs(46, 67).addBox(0.0F, -2.0F, -2.0F, 14.0F, 4.0F, 4.0F),
			PartPose.offsetAndRotation(19.0F, 4.0F, -8.0F, 0.0F, 0.4189F, -0.5236F));
		legLeft1.addOrReplaceChild("foot_left_1", CubeListBuilder.create()
			// shin_l1
			.texOffs(270, 0).addBox(-2.0F, 0.0F, -1.5F, 4.0F, 28.0F, 3.0F),
			PartPose.offsetAndRotation(13.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.192F));
		PartDefinition legRight2 = root.addOrReplaceChild("leg_right_2", CubeListBuilder.create()
			// thigh_r2
			.texOffs(83, 67).addBox(-14.0F, -2.0F, -2.0F, 14.0F, 4.0F, 4.0F),
			PartPose.offsetAndRotation(-19.0F, 4.0F, -1.0F, 0.0F, -0.1396F, 0.5236F));
		legRight2.addOrReplaceChild("foot_right_2", CubeListBuilder.create()
			// shin_r2
			.texOffs(285, 0).addBox(-2.0F, 0.0F, -1.5F, 4.0F, 28.0F, 3.0F),
			PartPose.offsetAndRotation(-13.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.192F));
		PartDefinition legLeft2 = root.addOrReplaceChild("leg_left_2", CubeListBuilder.create()
			// thigh_l2
			.texOffs(120, 67).addBox(0.0F, -2.0F, -2.0F, 14.0F, 4.0F, 4.0F),
			PartPose.offsetAndRotation(19.0F, 4.0F, -1.0F, 0.0F, 0.1396F, -0.5236F));
		legLeft2.addOrReplaceChild("foot_left_2", CubeListBuilder.create()
			// shin_l2
			.texOffs(300, 0).addBox(-2.0F, 0.0F, -1.5F, 4.0F, 28.0F, 3.0F),
			PartPose.offsetAndRotation(13.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.192F));
		PartDefinition legRight3 = root.addOrReplaceChild("leg_right_3", CubeListBuilder.create()
			// thigh_r3
			.texOffs(157, 67).addBox(-14.0F, -2.0F, -2.0F, 14.0F, 4.0F, 4.0F),
			PartPose.offsetAndRotation(-19.0F, 4.0F, 6.0F, 0.0F, 0.1396F, 0.5236F));
		legRight3.addOrReplaceChild("foot_right_3", CubeListBuilder.create()
			// shin_r3
			.texOffs(315, 0).addBox(-2.0F, 0.0F, -1.5F, 4.0F, 28.0F, 3.0F),
			PartPose.offsetAndRotation(-13.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.192F));
		PartDefinition legLeft3 = root.addOrReplaceChild("leg_left_3", CubeListBuilder.create()
			// thigh_l3
			.texOffs(194, 67).addBox(0.0F, -2.0F, -2.0F, 14.0F, 4.0F, 4.0F),
			PartPose.offsetAndRotation(19.0F, 4.0F, 6.0F, 0.0F, -0.1396F, -0.5236F));
		legLeft3.addOrReplaceChild("foot_left_3", CubeListBuilder.create()
			// shin_l3
			.texOffs(330, 0).addBox(-2.0F, 0.0F, -1.5F, 4.0F, 28.0F, 3.0F),
			PartPose.offsetAndRotation(13.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.192F));
		PartDefinition legRight4 = root.addOrReplaceChild("leg_right_4", CubeListBuilder.create()
			// thigh_r4
			.texOffs(231, 67).addBox(-14.0F, -2.0F, -2.0F, 14.0F, 4.0F, 4.0F),
			PartPose.offsetAndRotation(-19.0F, 4.0F, 13.0F, 0.0F, 0.4189F, 0.5236F));
		legRight4.addOrReplaceChild("foot_right_4", CubeListBuilder.create()
			// shin_r4
			.texOffs(345, 0).addBox(-2.0F, 0.0F, -1.5F, 4.0F, 28.0F, 3.0F),
			PartPose.offsetAndRotation(-13.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.192F));
		PartDefinition legLeft4 = root.addOrReplaceChild("leg_left_4", CubeListBuilder.create()
			// thigh_l4
			.texOffs(268, 67).addBox(0.0F, -2.0F, -2.0F, 14.0F, 4.0F, 4.0F),
			PartPose.offsetAndRotation(19.0F, 4.0F, 13.0F, 0.0F, -0.4189F, -0.5236F));
		legLeft4.addOrReplaceChild("foot_left_4", CubeListBuilder.create()
			// shin_l4
			.texOffs(360, 0).addBox(-2.0F, 0.0F, -1.5F, 4.0F, 28.0F, 3.0F),
			PartPose.offsetAndRotation(13.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.192F));
		return LayerDefinition.create(mesh, 512, 256);
		// END GENERATED LAYER
	}

	@Override
	public void setupAnim(final GreatBeastRenderState state) {
		super.setupAnim(state);
		this.pincerRight.visible = !state.broken[0];
		this.pincerLeft.visible = !state.broken[0];
		this.spikes.visible = !state.broken[1];
		float age = state.ageInTicks;
		float t = state.moveAge;
		if (state.sleeping) {
			this.settle(1.0F);
			this.body.y += Mth.sin(age * 0.045F) * 0.3F;
			return;
		}
		float speed = Math.min(1.0F, state.walkAnimationSpeed * 1.3F);
		this.step(state.walkAnimationPos * 0.8F, speed, 0.35F);
		this.body.zRot += Mth.sin(state.walkAnimationPos * 0.8F) * 0.04F * speed;
		float breath = Mth.sin(age * 0.06F);
		this.body.y += breath * 0.3F;
		// the pincers held up and a little open, the eyes turning
		this.armRight.xRot -= 0.15F;
		this.armLeft.xRot -= 0.15F;
		this.pincerRight.xRot += 0.15F + Mth.sin(age * 0.1F) * 0.05F;
		this.pincerLeft.xRot += 0.15F + Mth.sin(age * 0.1F + 1.0F) * 0.05F;
		this.eyes.yRot += Mth.clamp(state.yRot, -40.0F, 40.0F) * Mth.DEG_TO_RAD * 0.6F;
		this.eyes.zRot += Mth.sin(age * 0.07F) * 0.05F;
		if (state.angry) {
			// raging: both pincers raised and snapping
			this.armRight.xRot -= 0.35F;
			this.armLeft.xRot -= 0.35F;
			this.armRight.zRot += 0.2F;
			this.armLeft.zRot -= 0.2F;
			this.pincerRight.xRot += Math.max(0.0F, Mth.sin(age * 0.5F)) * 0.4F;
			this.pincerLeft.xRot += Math.max(0.0F, Mth.sin(age * 0.5F + 1.6F)) * 0.4F;
		}
		if (state.limping) {
			this.legsLeft[3].zRot -= 0.4F;
			this.body.zRot += 0.06F;
		}
		this.pose(state.move, t, age);
		if (state.entrance != null) {
			this.eyes.yRot += state.joint("joints.eyes_y");
			this.armRight.yRot += state.joint("joints.armRight_y");
			this.armLeft.yRot += state.joint("joints.armLeft_y");
			this.clawRight.xRot += state.joint("joints.clawRight_x");
			this.clawLeft.xRot += state.joint("joints.clawLeft_x");
			this.pincerRight.yRot += state.joint("joints.pincerRight_y");
			this.pincerLeft.yRot += state.joint("joints.pincerLeft_y");
			this.spikes.zRot += state.joint("joints.spikes_z");
		}
	}

	/** The legs in two alternating sets at this phase: each lifted and swung forward, then set down and pushed back. */
	private void step(final float phase, final float speed, final float reach) {
		for (int i = 0; i < 4; i++) {
			float p = phase + (i % 2 == 0 ? 0.0F : Mth.PI);
			float lift = Math.max(0.0F, Mth.sin(p)) * reach * speed;
			float swing = Mth.cos(p) * reach * 0.8F * speed;
			this.legsRight[i].zRot += lift;
			this.legsRight[i].yRot += swing;
			this.legsLeft[i].zRot -= Math.max(0.0F, -Mth.sin(p)) * reach * speed;
			this.legsLeft[i].yRot += swing;
		}
	}

	/** The shell lowered onto bent legs by this much. */
	private void settle(final float by) {
		this.body.y += by * 6.0F;
		for (int i = 0; i < 4; i++) {
			this.legsRight[i].zRot += by * 0.35F;
			this.legsLeft[i].zRot -= by * 0.35F;
			this.feetRight[i].zRot -= by * 0.5F;
			this.feetLeft[i].zRot += by * 0.5F;
		}
	}

	private void pose(final int move, final float t, final float age) {
		switch (move) {
			case HuntBeast.ROAR -> {
				// up on its legs, both pincers spread high and wide, snapping
				float up = rise(t, 8.0F) * fall(t, HuntBeast.ROAR_TIME - 8.0F, 8.0F);
				float snap = Math.max(0.0F, Mth.sin(age * 0.9F)) * up;
				this.body.y -= up * 3.0F;
				this.body.xRot -= up * 0.2F;
				this.armRight.xRot -= up * 0.9F;
				this.armLeft.xRot -= up * 0.9F;
				this.armRight.zRot += up * 0.6F;
				this.armLeft.zRot -= up * 0.6F;
				this.pincerRight.xRot += snap * 0.6F;
				this.pincerLeft.xRot += snap * 0.6F;
				this.eyes.xRot -= up * 0.3F;
			}
			case HuntBeast.STUNNED -> {
				float down = rise(t, 6.0F) * fall(t, 70.0F, 10.0F);
				this.settle(down);
				this.armRight.xRot += down * 0.4F;
				this.armLeft.xRot += down * 0.4F;
				this.eyes.zRot += down * Mth.sin(age * 0.3F) * 0.3F;
			}
			case Shellback.PINCH -> {
				float draw = rise(t, Shellback.PINCH_AT - 2.0F) * (1.0F - rise(t - Shellback.PINCH_AT + 2.0F, 2.0F));
				float snap = rise(t - Shellback.PINCH_AT + 2.0F, 2.0F) * fall(t, Shellback.PINCH_AT + 4.0F, 6.0F);
				this.armRight.yRot += draw * 0.5F - snap * 0.3F;
				this.armRight.xRot -= draw * 0.3F - snap * 0.2F;
				this.clawRight.xRot -= draw * 0.2F;
				this.armRight.z -= snap * 5.0F;
				this.pincerRight.xRot += draw * 0.7F;
				this.body.yRot += draw * 0.1F - snap * 0.12F;
			}
			case Shellback.GRAB -> {
				// the claw raised and gaping, then shut and lifted with whoever is in it, then swung out to fling
				float reach = rise(t, Shellback.GRAB_AT - 2.0F) * (1.0F - rise(t - Shellback.GRAB_AT, 2.0F));
				float hold = rise(t - Shellback.GRAB_AT, 6.0F) * (1.0F - rise(t - Shellback.GRAB_FLING + 3.0F, 3.0F));
				float fling = rise(t - Shellback.GRAB_FLING + 3.0F, 3.0F) * fall(t, Shellback.GRAB_FLING + 4.0F, 8.0F);
				float squeeze = hold * Math.max(0.0F, Mth.sin((t - Shellback.GRAB_AT) * 0.8F)) * 0.08F;
				this.armRight.xRot -= reach * 0.5F + hold * 0.9F + fling * 0.6F;
				this.armRight.z -= reach * 4.0F;
				this.clawRight.xRot -= hold * 0.4F;
				this.pincerRight.xRot += reach * 0.9F - squeeze;
				this.armRight.yRot -= fling * 0.9F;
				this.body.yRot -= fling * 0.2F;
				this.body.y -= hold * 1.5F;
				this.armLeft.xRot -= hold * 0.3F;
			}
			case Shellback.RAM -> {
				// turned, the shell lowered behind it, then driven back on hammering legs
				float low = rise(t, Shellback.RAM_WIND) * fall(t, Shellback.RAM_TIME - 6.0F, 6.0F);
				float run = rise(t - Shellback.RAM_WIND, 2.0F) * fall(t, Shellback.RAM_TIME - 6.0F, 6.0F);
				this.settle(low * 0.4F);
				this.body.xRot += low * 0.2F;
				this.armRight.xRot += low * 0.5F;
				this.armLeft.xRot += low * 0.5F;
				this.step(t * 1.4F, run, 0.5F);
			}
			case Shellback.SCUTTLE -> {
				float gather = rise(t, Shellback.SCUTTLE_WIND) * (1.0F - rise(t - Shellback.SCUTTLE_WIND, 2.0F));
				float run = rise(t - Shellback.SCUTTLE_WIND, 2.0F) * fall(t, Shellback.SCUTTLE_TIME - 6.0F, 6.0F);
				this.settle(gather * 0.5F);
				// its legs already going as it comes round side on
				this.step(t * 1.6F, Math.max(run, gather * 0.5F), 0.6F);
				this.body.zRot += Mth.sin(t * 1.6F) * 0.08F * run;
				this.armRight.zRot += run * 0.4F;
				this.armLeft.zRot -= run * 0.4F;
			}
			case Shellback.SPRAY -> {
				float up = rise(t, Shellback.SPRAY_FROM) * fall(t, Shellback.SPRAY_TIME - 6.0F, 6.0F);
				this.body.xRot -= up * 0.25F;
				this.body.y -= up * 2.0F;
				this.armRight.zRot += up * 0.5F;
				this.armLeft.zRot -= up * 0.5F;
				this.armRight.xRot -= up * 0.3F;
				this.armLeft.xRot -= up * 0.3F;
			}
			case Shellback.CLAP -> {
				// both pincers lifted high over the shell, then brought down together
				float up = rise(t, Shellback.CLAP_AT - 4.0F) * (1.0F - rise(t - Shellback.CLAP_AT + 3.0F, 3.0F));
				float down = rise(t - Shellback.CLAP_AT + 3.0F, 3.0F) * fall(t, Shellback.CLAP_AT + 6.0F, 10.0F);
				this.body.y -= up * 3.0F;
				this.body.xRot -= up * 0.3F - down * 0.25F;
				this.armRight.xRot -= up * 2.2F - down * 0.4F;
				this.armLeft.xRot -= up * 2.2F - down * 0.4F;
				this.clawRight.xRot -= up * 0.5F;
				this.clawLeft.xRot -= up * 0.5F;
				this.pincerRight.xRot += up * 0.5F;
				this.pincerLeft.xRot += up * 0.5F;
				this.settle(down * 0.5F);
			}
			default -> {
			}
		}
	}
}
