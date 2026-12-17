package life.shizune.mistinn.client.hunt;

import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.hunt.Elder;
import life.shizune.mistinn.hunt.HuntBeast;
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
 * 古龍類的模型: the body of the elders. A four-legged dragon with great wings besides, a long raised neck, a crown of
 * tall horn plates and a bladed tail. The boxes between the GENERATED markers come from the elder's model spec together
 * with its 512x512 texture layout; do not edit them by hand. The spec draws the wings spread; here they are folded at rest
 * and opened by the moves.
 * <p>
 * It walks with its diagonal legs together, the neck swaying low and the tail swinging long behind. Every move shows its
 * windup: the neck drawn back in an S before it bites, the body wound the other way before it spins, the neck raised and
 * the jaw glowing open before the breath, the wings lifted high and the body reared before each beat of the gale, and a
 * long climb on slow beats before it falls from the sky. Roaring, it rears with its wings thrown wide. A broken crown is
 * gone, torn wings lose their outer halves, a cut tail its blade.
 */
public class ElderModel extends EntityModel<GreatBeastRenderState> {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(Mistinn.id("elder"), "main");

	private final ModelPart body;
	private final ModelPart neck;
	private final ModelPart head;
	private final ModelPart jaw;
	private final ModelPart crown;
	private final ModelPart wingRight;
	private final ModelPart tipRight;
	private final ModelPart wingLeft;
	private final ModelPart tipLeft;
	private final ModelPart armRight;
	private final ModelPart foreRight;
	private final ModelPart armLeft;
	private final ModelPart foreLeft;
	private final ModelPart legRight;
	private final ModelPart shinRight;
	private final ModelPart legLeft;
	private final ModelPart shinLeft;
	private final ModelPart[] tail = new ModelPart[4];

	public ElderModel(final ModelPart root) {
		super(root);
		this.body = root.getChild("body");
		this.neck = this.body.getChild("neck");
		this.head = this.neck.getChild("head");
		this.jaw = this.head.getChild("jaw");
		this.crown = this.head.getChild("crown");
		this.wingRight = this.body.getChild("wing_right");
		this.tipRight = this.wingRight.getChild("tip_right");
		this.wingLeft = this.body.getChild("wing_left");
		this.tipLeft = this.wingLeft.getChild("tip_left");
		this.armRight = root.getChild("arm_right");
		this.foreRight = this.armRight.getChild("fore_right");
		this.armLeft = root.getChild("arm_left");
		this.foreLeft = this.armLeft.getChild("fore_left");
		this.legRight = root.getChild("leg_right");
		this.shinRight = this.legRight.getChild("shin_right");
		this.legLeft = root.getChild("leg_left");
		this.shinLeft = this.legLeft.getChild("shin_left");
		ModelPart at = this.body;
		for (int i = 0; i < this.tail.length; i++) {
			at = at.getChild("tail_" + (i + 1));
			this.tail[i] = at;
		}
	}

	/** The elder's boxes and their place on the texture. */
	public static LayerDefinition createBodyLayer() {
		// BEGIN GENERATED LAYER
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
			// torso
			.texOffs(0, 0).addBox(-14.0F, -12.0F, -22.0F, 28.0F, 20.0F, 42.0F)
			// chest
			.texOffs(311, 63).addBox(-12.0F, -2.0F, -26.0F, 24.0F, 14.0F, 18.0F)
			// spine_1
			.texOffs(145, 155).addBox(-2.0F, -18.0F, -16.0F, 4.0F, 6.0F, 6.0F)
			// spine_2
			.texOffs(103, 155).addBox(-2.0F, -20.0F, -6.0F, 4.0F, 8.0F, 6.0F)
			// spine_3
			.texOffs(124, 155).addBox(-2.0F, -19.0F, 4.0F, 4.0F, 7.0F, 6.0F)
			// spine_4
			.texOffs(201, 155).addBox(-2.0F, -16.0F, 13.0F, 4.0F, 4.0F, 5.0F),
			PartPose.offsetAndRotation(0.0F, -6.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
			// neck
			.texOffs(230, 0).addBox(-7.0F, -6.0F, -22.0F, 14.0F, 12.0F, 24.0F)
			// neck_ridge
			.texOffs(208, 128).addBox(-2.0F, -9.0F, -20.0F, 4.0F, 3.0F, 18.0F),
			PartPose.offsetAndRotation(0.0F, -8.0F, -20.0F, 0.4363F, 0.0F, 0.0F));
		PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
			// skull
			.texOffs(396, 63).addBox(-8.0F, -7.0F, -16.0F, 16.0F, 12.0F, 18.0F)
			// snout
			.texOffs(155, 128).addBox(-6.0F, -3.0F, -30.0F, 12.0F, 7.0F, 14.0F)
			// eye_l
			.texOffs(342, 155).addBox(5.75F, -4.0F, -14.0F, 3.0F, 3.0F, 4.0F)
			// eye_r
			.texOffs(357, 155).addBox(-8.75F, -4.0F, -14.0F, 3.0F, 3.0F, 4.0F),
			PartPose.offsetAndRotation(0.0F, -2.0F, -20.0F, -0.4363F, 0.0F, 0.0F));
		head.addOrReplaceChild("jaw", CubeListBuilder.create()
			// jaw
			.texOffs(106, 97).addBox(-6.0F, 0.0F, -22.0F, 12.0F, 5.0F, 24.0F)
			// fangs
			.texOffs(166, 155).addBox(-5.0F, -2.0F, -21.0F, 10.0F, 2.0F, 7.0F, new CubeDeformation(0.02F)),
			PartPose.offsetAndRotation(0.0F, 4.0F, -6.0F, 0.0F, 0.0F, 0.0F));
		head.addOrReplaceChild("crown", CubeListBuilder.create()
			// crown_1
			.texOffs(490, 128).addBox(5.0F, -14.0F, -2.0F, 4.0F, 13.0F, 4.0F)
			// crown_2
			.texOffs(0, 155).addBox(-9.0F, -14.0F, -2.0F, 4.0F, 13.0F, 4.0F)
			// crown_3
			.texOffs(311, 128).addBox(-2.5F, -18.0F, 2.0F, 5.0F, 17.0F, 4.0F)
			// horn_l
			.texOffs(57, 128).addBox(7.0F, -2.0F, 4.0F, 4.0F, 4.0F, 20.0F)
			// horn_r
			.texOffs(106, 128).addBox(-11.0F, -2.0F, 4.0F, 4.0F, 4.0F, 20.0F),
			PartPose.offsetAndRotation(0.0F, -6.0F, -8.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition wingRight = body.addOrReplaceChild("wing_right", CubeListBuilder.create()
			// wing_arm_r
			.texOffs(220, 155).addBox(-26.0F, -2.0F, -2.0F, 26.0F, 4.0F, 4.0F)
			// web_r
			.texOffs(0, 63).addBox(-26.0F, -1.0F, 2.0F, 26.0F, 1.0F, 32.0F),
			PartPose.offsetAndRotation(-14.0F, -10.0F, -12.0F, 0.0F, 0.0F, 0.0F));
		wingRight.addOrReplaceChild("tip_right", CubeListBuilder.create()
			// finger_r
			.texOffs(372, 155).addBox(-28.0F, -1.5F, -1.5F, 28.0F, 3.0F, 3.0F)
			// webtip_r
			.texOffs(179, 97).addBox(-28.0F, -1.0F, 1.25F, 28.0F, 1.0F, 27.0F),
			PartPose.offsetAndRotation(-26.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition wingLeft = body.addOrReplaceChild("wing_left", CubeListBuilder.create()
			// wing_arm_l
			.texOffs(281, 155).addBox(0.0F, -2.0F, -2.0F, 26.0F, 4.0F, 4.0F)
			// web_l
			.texOffs(117, 63).addBox(0.0F, -1.0F, 2.0F, 26.0F, 1.0F, 32.0F),
			PartPose.offsetAndRotation(14.0F, -10.0F, -12.0F, 0.0F, 0.0F, 0.0F));
		wingLeft.addOrReplaceChild("tip_left", CubeListBuilder.create()
			// finger_l
			.texOffs(435, 155).addBox(0.0F, -1.5F, -1.5F, 28.0F, 3.0F, 3.0F)
			// webtip_l
			.texOffs(290, 97).addBox(0.0F, -1.0F, 1.25F, 28.0F, 1.0F, 27.0F),
			PartPose.offsetAndRotation(26.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition tail1 = body.addOrReplaceChild("tail_1", CubeListBuilder.create()
			// tail_1
			.texOffs(141, 0).addBox(-9.0F, -6.0F, 0.0F, 18.0F, 12.0F, 26.0F),
			PartPose.offsetAndRotation(0.0F, -4.0F, 18.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition tail2 = tail1.addOrReplaceChild("tail_2", CubeListBuilder.create()
			// tail_2
			.texOffs(234, 63).addBox(-7.0F, -4.0F, 0.0F, 14.0F, 9.0F, 24.0F),
			PartPose.offsetAndRotation(0.0F, 0.0F, 24.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition tail3 = tail2.addOrReplaceChild("tail_3", CubeListBuilder.create()
			// tail_3
			.texOffs(0, 97).addBox(-5.0F, -3.0F, 0.0F, 10.0F, 6.0F, 24.0F),
			PartPose.offsetAndRotation(0.0F, 1.0F, 22.0F, 0.0F, 0.0F, 0.0F));
		tail3.addOrReplaceChild("tail_4", CubeListBuilder.create()
			// tail_4
			.texOffs(0, 128).addBox(-3.0F, -2.0F, 0.0F, 6.0F, 4.0F, 22.0F)
			// blade
			.texOffs(69, 97).addBox(-1.0F, -8.0F, 10.0F, 2.0F, 14.0F, 16.0F),
			PartPose.offsetAndRotation(0.0F, 0.0F, 22.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition armRight = root.addOrReplaceChild("arm_right", CubeListBuilder.create()
			// upper_fr
			.texOffs(401, 97).addBox(-5.0F, -4.0F, -5.0F, 8.0F, 18.0F, 10.0F),
			PartPose.offsetAndRotation(-13.0F, -4.0F, -16.0F, 0.0F, 0.0F, 0.0F));
		armRight.addOrReplaceChild("fore_right", CubeListBuilder.create()
			// fore_fr
			.texOffs(253, 128).addBox(-3.0F, 0.0F, -4.0F, 6.0F, 13.0F, 8.0F)
			// hand_fr
			.texOffs(17, 155).addBox(-4.0F, 13.0F, -9.0F, 8.0F, 3.0F, 13.0F),
			PartPose.offsetAndRotation(-1.0F, 12.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition armLeft = root.addOrReplaceChild("arm_left", CubeListBuilder.create()
			// upper_fl
			.texOffs(438, 97).addBox(-3.0F, -4.0F, -5.0F, 8.0F, 18.0F, 10.0F),
			PartPose.offsetAndRotation(13.0F, -4.0F, -16.0F, 0.0F, 0.0F, 0.0F));
		armLeft.addOrReplaceChild("fore_left", CubeListBuilder.create()
			// fore_fl
			.texOffs(282, 128).addBox(-3.0F, 0.0F, -4.0F, 6.0F, 13.0F, 8.0F)
			// hand_fl
			.texOffs(60, 155).addBox(-4.0F, 13.0F, -9.0F, 8.0F, 3.0F, 13.0F),
			PartPose.offsetAndRotation(1.0F, 12.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition legRight = root.addOrReplaceChild("leg_right", CubeListBuilder.create()
			// thigh_r
			.texOffs(307, 0).addBox(-6.0F, -6.0F, -7.0F, 10.0F, 20.0F, 16.0F),
			PartPose.offsetAndRotation(-14.0F, -6.0F, 12.0F, 0.0F, 0.0F, 0.0F));
		legRight.addOrReplaceChild("shin_right", CubeListBuilder.create()
			// shin_r
			.texOffs(330, 128).addBox(-4.0F, 0.0F, -3.0F, 8.0F, 13.0F, 7.0F)
			// foot_r
			.texOffs(392, 128).addBox(-5.0F, 13.0F, -9.0F, 10.0F, 3.0F, 14.0F),
			PartPose.offsetAndRotation(-1.0F, 14.0F, 3.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition legLeft = root.addOrReplaceChild("leg_left", CubeListBuilder.create()
			// thigh_l
			.texOffs(360, 0).addBox(-4.0F, -6.0F, -7.0F, 10.0F, 20.0F, 16.0F),
			PartPose.offsetAndRotation(14.0F, -6.0F, 12.0F, 0.0F, 0.0F, 0.0F));
		legLeft.addOrReplaceChild("shin_left", CubeListBuilder.create()
			// shin_l
			.texOffs(361, 128).addBox(-4.0F, 0.0F, -3.0F, 8.0F, 13.0F, 7.0F)
			// foot_l
			.texOffs(441, 128).addBox(-5.0F, 13.0F, -9.0F, 10.0F, 3.0F, 14.0F),
			PartPose.offsetAndRotation(1.0F, 14.0F, 3.0F, 0.0F, 0.0F, 0.0F));
		return LayerDefinition.create(mesh, 512, 512);
		// END GENERATED LAYER
	}

	@Override
	public void setupAnim(final GreatBeastRenderState state) {
		super.setupAnim(state);
		this.crown.visible = !state.broken[0];
		this.tipRight.visible = !state.broken[1];
		this.tipLeft.visible = !state.broken[1];
		this.tail[3].visible = !state.broken[2];
		float age = state.ageInTicks;
		float t = state.moveAge;
		if (state.sleeping) {
			this.wings(0.0F, 0.0F);
			this.body.y += 8.0F;
			this.legs(0.0F, 0.0F, 1.0F);
			this.neck.xRot += 0.6F;
			this.head.xRot -= 0.3F;
			this.tailWave(age * 0.02F, 0.15F);
			for (ModelPart part : this.tail) {
				part.yRot += 0.25F;
			}
			this.body.y += Mth.sin(age * 0.04F) * 0.5F;
			return;
		}
		float speed = Math.min(1.0F, state.walkAnimationSpeed * 1.2F);
		float phase = state.walkAnimationPos * 0.5F;
		this.legs(phase, speed, 0.0F);
		this.body.y -= Math.abs(Mth.sin(phase)) * 1.0F * speed;
		this.tailWave(phase * 0.5F + age * 0.03F, 0.08F + speed * 0.06F);
		this.neck.yRot += Mth.sin(phase * 0.5F) * 0.06F * speed;
		this.neck.yRot += Mth.clamp(state.yRot, -50.0F, 50.0F) * Mth.DEG_TO_RAD * 0.35F;
		this.head.yRot += Mth.clamp(state.yRot, -50.0F, 50.0F) * Mth.DEG_TO_RAD * 0.35F;
		this.head.xRot += state.xRot * Mth.DEG_TO_RAD * 0.4F;
		this.neck.xRot += Mth.sin(age * 0.05F) * 0.03F;
		float open = 0.0F;
		float beat = 0.0F;
		if (state.angry) {
			// raging: the wings half raised, the neck high, the jaw parted
			open = 0.3F;
			this.neck.xRot -= 0.15F;
			this.jaw.xRot += 0.15F + Math.max(0.0F, Mth.sin(age * 0.3F)) * 0.1F;
		}
		float[] wing = this.pose(state.move, t, age, open, beat);
		this.wings(wing[0], wing[1]);
		if (state.entrance != null) {
			this.wingRight.zRot += state.joint("joints.wingRight_z");
			this.wingLeft.zRot += state.joint("joints.wingLeft_z");
			this.tipRight.yRot += state.joint("joints.tipRight_y");
			this.tipLeft.yRot += state.joint("joints.tipLeft_y");
			this.neck.xRot += state.joint("joints.neck_x");
			this.head.xRot += state.joint("joints.head_x");
			this.crown.zRot += state.joint("joints.crown_z");
			this.jaw.xRot += state.joint("joints.jaw_x");
			this.tail[0].yRot += state.joint("joints.tail_0_y");
			this.tail[1].yRot += state.joint("joints.tail_1_y");
			this.tail[2].yRot += state.joint("joints.tail_2_y");
			this.tail[3].yRot += state.joint("joints.tail_3_y");
		}
	}

	/** The wings opened by {@code open} (nothing is folded at the sides, one is spread wide) and beaten by {@code beat}. */
	private void wings(final float open, final float beat) {
		float shut = 1.0F - Mth.clamp(open, 0.0F, 1.0F);
		this.wingRight.zRot += shut * 1.15F + beat;
		this.wingRight.yRot += shut * 0.55F;
		this.tipRight.zRot -= shut * 2.5F + beat * 0.6F;
		this.tipRight.yRot += shut * 0.45F;
		this.wingLeft.zRot -= shut * 1.15F + beat;
		this.wingLeft.yRot -= shut * 0.55F;
		this.tipLeft.zRot += shut * 2.5F + beat * 0.6F;
		this.tipLeft.yRot -= shut * 0.45F;
	}

	/** The legs at this phase of a walk with diagonal pairs together, bent down by {@code crouch}. */
	private void legs(final float phase, final float speed, final float crouch) {
		float a = Mth.sin(phase) * 0.45F * speed;
		float b = Mth.sin(phase + Mth.PI) * 0.45F * speed;
		this.armRight.xRot += a;
		this.legLeft.xRot += a;
		this.armLeft.xRot += b;
		this.legRight.xRot += b;
		this.foreRight.xRot -= Math.max(0.0F, -a) * 0.8F;
		this.foreLeft.xRot -= Math.max(0.0F, -b) * 0.8F;
		this.shinRight.xRot += Math.max(0.0F, b) * 0.6F;
		this.shinLeft.xRot += Math.max(0.0F, a) * 0.6F;
		if (crouch > 0.0F) {
			this.armRight.xRot -= crouch * 0.9F;
			this.armLeft.xRot -= crouch * 0.9F;
			this.foreRight.xRot += crouch * 1.6F;
			this.foreLeft.xRot += crouch * 1.6F;
			this.legRight.xRot -= crouch * 0.8F;
			this.legLeft.xRot -= crouch * 0.8F;
			this.shinRight.xRot += crouch * 1.4F;
			this.shinLeft.xRot += crouch * 1.4F;
		}
	}

	/** A wave down the tail at this phase. */
	private void tailWave(final float phase, final float depth) {
		for (int i = 0; i < this.tail.length; i++) {
			this.tail[i].yRot += Mth.sin(phase - i * 0.8F) * depth;
			this.tail[i].xRot += 0.04F;
		}
	}

	/** The whole front reared up off the forelegs by this much. */
	private void rear(final float by) {
		this.body.xRot -= by * 0.45F;
		this.body.y -= by * 4.0F;
		this.armRight.xRot -= by * 1.0F;
		this.armLeft.xRot -= by * 1.0F;
		this.foreRight.xRot += by * 0.8F;
		this.foreLeft.xRot += by * 0.8F;
		this.armRight.y -= by * 8.0F;
		this.armLeft.y -= by * 8.0F;
		for (ModelPart part : this.tail) {
			part.xRot += by * 0.1F;
		}
	}

	/** The pose of a move at this age; how open the wings are and how far beaten, for {@link #wings}. */
	private float[] pose(final int move, final float t, final float age, final float open, final float beat) {
		switch (move) {
			case HuntBeast.ROAR -> {
				float up = rise(t, 8.0F) * fall(t, HuntBeast.ROAR_TIME - 8.0F, 8.0F);
				this.rear(up);
				this.neck.xRot -= up * 0.5F;
				this.head.xRot -= up * 0.2F;
				this.jaw.xRot += up * 0.9F;
				this.head.zRot += Mth.sin(age * 1.6F) * 0.04F * up;
				return new float[] {Math.max(open, up), up * Mth.sin(age * 0.5F) * 0.1F};
			}
			case HuntBeast.STUNNED -> {
				float down = rise(t, 6.0F) * fall(t, 70.0F, 10.0F);
				this.body.y += down * 6.0F;
				this.legs(0.0F, 0.0F, down);
				this.neck.xRot += down * 0.6F;
				this.head.zRot += down * Mth.sin(age * 0.3F) * 0.3F;
				this.jaw.xRot += down * 0.4F;
				return new float[] {down * 0.4F, -down * 0.4F};
			}
			case Elder.BITE -> {
				float draw = rise(t, Elder.BITE_AT - 2.0F) * (1.0F - rise(t - Elder.BITE_AT + 2.0F, 2.0F));
				float snap = rise(t - Elder.BITE_AT + 2.0F, 2.0F) * fall(t, Elder.BITE_AT + 4.0F, 7.0F);
				this.neck.xRot -= draw * 0.5F - snap * 0.7F;
				this.head.xRot += draw * 0.4F - snap * 0.2F;
				this.neck.z -= snap * 6.0F;
				this.jaw.xRot += draw * 0.8F;
				this.body.xRot += snap * 0.1F;
				return new float[] {open + draw * 0.2F, 0.0F};
			}
			case Elder.SPIN -> {
				float wind = rise(t, Elder.SPIN_FROM - 2.0F) * (1.0F - rise(t - Elder.SPIN_FROM, 3.0F));
				float spin = rise(t - Elder.SPIN_FROM, 3.0F) * fall(t, Elder.SPIN_TO, 8.0F);
				this.body.yRot -= wind * 0.35F;
				for (ModelPart part : this.tail) {
					part.yRot += wind * 0.3F - spin * 0.25F;
					part.xRot -= spin * 0.06F;
				}
				this.body.zRot += spin * 0.1F;
				this.legs(0.0F, 0.0F, wind * 0.4F);
				return new float[] {open + spin * 0.4F, 0.0F};
			}
			case Elder.BREATH -> {
				float up = rise(t, Elder.BREATH_FROM) * (1.0F - rise(t - Elder.BREATH_FROM, 4.0F));
				float out = rise(t - Elder.BREATH_FROM, 4.0F) * fall(t, Elder.BREATH_TO + 2.0F, 10.0F);
				float sweep = Mth.sin((t - Elder.BREATH_FROM) / (Elder.BREATH_TO - Elder.BREATH_FROM) * Mth.PI - Mth.HALF_PI) * out;
				this.neck.xRot -= up * 0.5F - out * 0.35F;
				this.head.xRot += up * 0.3F + out * 0.15F;
				this.jaw.xRot += up * 0.4F + out * 0.9F;
				this.neck.yRot += sweep * 0.5F;
				this.head.yRot += sweep * 0.3F;
				this.legs(0.0F, 0.0F, out * 0.3F);
				return new float[] {open + up * 0.4F + out * 0.3F, 0.0F};
			}
			case Elder.GALE -> {
				float spread = rise(t, Elder.GALE_BEATS[0] - 4.0F) * fall(t, Elder.GALE_TIME - 6.0F, 6.0F);
				float flap = 0.0F;
				for (int at : Elder.GALE_BEATS) {
					flap += rise(t - at + 4.0F, 4.0F) * (1.0F - rise(t - at, 2.0F)) * 0.8F
						- rise(t - at, 2.0F) * fall(t, at + 2.0F, 3.0F) * 0.6F;
				}
				this.rear(spread * 0.6F);
				this.neck.xRot -= spread * 0.3F;
				this.jaw.xRot += spread * 0.3F;
				return new float[] {spread, flap};
			}
			case Elder.SKYFALL -> {
				float climb = rise(t, 6.0F) * (1.0F - rise(t - Elder.SKYFALL_RAIN, 4.0F));
				float drawn = rise(t - Elder.SKYFALL_RAIN, 4.0F) * (1.0F - rise(t - Elder.SKYFALL_DIVE, 2.0F));
				float dive = rise(t - Elder.SKYFALL_DIVE, 2.0F) * (1.0F - rise(t - Elder.SKYFALL_DIVE - 10.0F, 2.0F));
				float land = rise(t - Elder.SKYFALL_DIVE - 10.0F, 2.0F) * fall(t, Elder.SKYFALL_TIME - 12.0F, 12.0F);
				float flap = Mth.sin(age * (t < Elder.SKYFALL_UP ? 0.7F : 0.4F)) * 0.6F * climb;
				this.legs(0.0F, 0.0F, 0.0F);
				this.armRight.xRot += climb * 0.6F - dive * 0.8F;
				this.armLeft.xRot += climb * 0.6F - dive * 0.8F;
				this.legRight.xRot += climb * 0.7F + dive * 0.6F;
				this.legLeft.xRot += climb * 0.7F + dive * 0.6F;
				this.body.xRot -= drawn * 0.5F - dive * 0.5F;
				this.neck.xRot -= drawn * 0.4F - dive * 0.6F;
				this.jaw.xRot += drawn * 0.8F + dive * 0.5F;
				for (ModelPart part : this.tail) {
					part.xRot -= dive * 0.08F;
				}
				this.body.y += land * 6.0F;
				this.legs(0.0F, 0.0F, land * 0.8F);
				float spread = Math.max(climb, drawn) * (1.0F - dive * 0.6F) + land * 0.5F;
				return new float[] {spread, flap + drawn * 0.5F - dive * 0.7F};
			}
			default -> {
				return new float[] {open, beat};
			}
		}
	}
}
