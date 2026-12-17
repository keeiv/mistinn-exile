package life.shizune.mistinn.client.hunt;

import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.hunt.HuntBeast;
import life.shizune.mistinn.hunt.Jointleg;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

import static life.shizune.mistinn.client.hunt.CinderbackModel.fall;
import static life.shizune.mistinn.client.hunt.CinderbackModel.rise;

/**
 * 節足類的模型: the body of the scytheweaver and its kin. A raised thorax, a wedge of a head with mandibles, two
 * raptorial forelimbs ending in serrated blades, a long ribbed abdomen with wings folded along it, and six long arched legs.
 * The boxes between the GENERATED markers come from the jointleg's model spec together with its 512x256 texture layout;
 * do not edit them by hand.
 * <p>
 * It walks in a tripod gait, three legs down while the other three swing, its head turning in small jerks the way a
 * mantis watches. Every move shows its windup: a scythe drawn back to the shoulder before it cuts, both raised high and
 * spread before they come down crossed, the body sunk low on its legs before it springs, and the head lifted and the
 * mandibles parted before it sprays. Roaring, it rears and throws its wings open. A broken head loses its mandibles,
 * broken scythes their blades, a torn abdomen its wings.
 */
public class JointlegModel extends EntityModel<GreatBeastRenderState> {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(Mistinn.id("jointleg"), "main");

	private final ModelPart thorax;
	private final ModelPart head;
	private final ModelPart mandibles;
	private final ModelPart armRight;
	private final ModelPart scytheRight;
	private final ModelPart armLeft;
	private final ModelPart scytheLeft;
	private final ModelPart abdomen;
	private final ModelPart wings;
	private final ModelPart[] legsRight = new ModelPart[3];
	private final ModelPart[] feetRight = new ModelPart[3];
	private final ModelPart[] legsLeft = new ModelPart[3];
	private final ModelPart[] feetLeft = new ModelPart[3];

	public JointlegModel(final ModelPart root) {
		super(root);
		this.thorax = root.getChild("thorax");
		this.head = this.thorax.getChild("head");
		this.mandibles = this.head.getChild("mandibles");
		this.armRight = this.thorax.getChild("arm_right");
		this.scytheRight = this.armRight.getChild("scythe_right");
		this.armLeft = this.thorax.getChild("arm_left");
		this.scytheLeft = this.armLeft.getChild("scythe_left");
		this.abdomen = this.thorax.getChild("abdomen");
		this.wings = this.abdomen.getChild("wings");
		for (int i = 0; i < 3; i++) {
			this.legsRight[i] = root.getChild("leg_right_" + (i + 1));
			this.feetRight[i] = this.legsRight[i].getChild("foot_right_" + (i + 1));
			this.legsLeft[i] = root.getChild("leg_left_" + (i + 1));
			this.feetLeft[i] = this.legsLeft[i].getChild("foot_left_" + (i + 1));
		}
	}

	/** The jointleg's boxes and their place on the texture. */
	public static LayerDefinition createBodyLayer() {
		// BEGIN GENERATED LAYER
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition thorax = root.addOrReplaceChild("thorax", CubeListBuilder.create()
			// thorax
			.texOffs(281, 0).addBox(-5.0F, -4.0F, -10.0F, 10.0F, 8.0F, 16.0F)
			// collar
			.texOffs(68, 41).addBox(-6.0F, -5.0F, -11.0F, 12.0F, 3.0F, 6.0F),
			PartPose.offsetAndRotation(0.0F, 2.0F, -4.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition head = thorax.addOrReplaceChild("head", CubeListBuilder.create()
			// head
			.texOffs(0, 41).addBox(-5.0F, -4.0F, -8.0F, 10.0F, 8.0F, 8.0F)
			// brow
			.texOffs(145, 41).addBox(-6.0F, -5.0F, -7.0F, 12.0F, 3.0F, 5.0F)
			// eye_l
			.texOffs(180, 41).addBox(4.0F, -4.0F, -7.0F, 3.0F, 4.0F, 4.0F)
			// eye_r
			.texOffs(195, 41).addBox(-7.0F, -4.0F, -7.0F, 3.0F, 4.0F, 4.0F)
			// feeler_l
			.texOffs(135, 41).addBox(3.0F, -13.0F, -6.0F, 1.0F, 8.0F, 1.0F)
			// feeler_r
			.texOffs(140, 41).addBox(-4.0F, -13.0F, -6.0F, 1.0F, 8.0F, 1.0F),
			PartPose.offsetAndRotation(0.0F, -6.0F, -10.0F, 0.0F, 0.0F, 0.0F));
		head.addOrReplaceChild("mandibles", CubeListBuilder.create()
			// mandible_l
			.texOffs(210, 41).addBox(1.0F, -1.0F, -4.0F, 3.0F, 4.0F, 4.0F)
			// mandible_r
			.texOffs(225, 41).addBox(-4.0F, -1.0F, -4.0F, 3.0F, 4.0F, 4.0F),
			PartPose.offsetAndRotation(0.0F, 3.0F, -7.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition armRight = thorax.addOrReplaceChild("arm_right", CubeListBuilder.create()
			// upper_r
			.texOffs(360, 0).addBox(-2.0F, -16.0F, -2.0F, 4.0F, 16.0F, 4.0F),
			PartPose.offsetAndRotation(-7.0F, -4.0F, -8.0F, 0.5236F, 0.0F, 0.0F));
		armRight.addOrReplaceChild("scythe_right", CubeListBuilder.create()
			// blade_r
			.texOffs(334, 0).addBox(-1.0F, 0.0F, -2.0F, 2.0F, 20.0F, 4.0F)
			// teeth_r
			.texOffs(472, 0).addBox(-0.5F, 2.0F, -3.0F, 1.0F, 16.0F, 1.0F)
			// hook_r
			.texOffs(105, 41).addBox(-1.0F, 20.0F, -4.0F, 2.0F, 4.0F, 5.0F),
			PartPose.offsetAndRotation(0.0F, -16.0F, 0.0F, -0.3491F, 0.0F, 0.0F));
		PartDefinition armLeft = thorax.addOrReplaceChild("arm_left", CubeListBuilder.create()
			// upper_l
			.texOffs(377, 0).addBox(-2.0F, -16.0F, -2.0F, 4.0F, 16.0F, 4.0F),
			PartPose.offsetAndRotation(7.0F, -4.0F, -8.0F, 0.5236F, 0.0F, 0.0F));
		armLeft.addOrReplaceChild("scythe_left", CubeListBuilder.create()
			// blade_l
			.texOffs(347, 0).addBox(-1.0F, 0.0F, -2.0F, 2.0F, 20.0F, 4.0F)
			// teeth_l
			.texOffs(477, 0).addBox(-0.5F, 2.0F, -3.0F, 1.0F, 16.0F, 1.0F)
			// hook_l
			.texOffs(120, 41).addBox(-1.0F, 20.0F, -4.0F, 2.0F, 4.0F, 5.0F),
			PartPose.offsetAndRotation(0.0F, -16.0F, 0.0F, -0.3491F, 0.0F, 0.0F));
		PartDefinition abdomen = thorax.addOrReplaceChild("abdomen", CubeListBuilder.create()
			// abdomen
			.texOffs(0, 0).addBox(-8.0F, -6.0F, 0.0F, 16.0F, 14.0F, 26.0F)
			// band_1
			.texOffs(394, 0).addBox(-8.5F, -6.5F, 7.0F, 17.0F, 15.0F, 2.0F)
			// band_2
			.texOffs(433, 0).addBox(-8.5F, -6.5F, 15.0F, 17.0F, 15.0F, 2.0F)
			// tip
			.texOffs(37, 41).addBox(-5.0F, -3.0F, 26.0F, 10.0F, 9.0F, 5.0F),
			PartPose.offsetAndRotation(0.0F, 0.0F, 6.0F, 0.2094F, 0.0F, 0.0F));
		abdomen.addOrReplaceChild("wings", CubeListBuilder.create()
			// wing_r
			.texOffs(139, 0).addBox(-9.0F, 0.0F, 0.0F, 9.0F, 1.0F, 26.0F)
			// wing_l
			.texOffs(210, 0).addBox(0.0F, 0.0F, 0.0F, 9.0F, 1.0F, 26.0F),
			PartPose.offsetAndRotation(0.0F, -7.0F, 2.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition legRight1 = root.addOrReplaceChild("leg_right_1", CubeListBuilder.create()
			// thigh_r1
			.texOffs(240, 41).addBox(-17.0F, -1.5F, -1.5F, 17.0F, 3.0F, 3.0F),
			PartPose.offsetAndRotation(-6.0F, 4.0F, -8.0F, 0.0F, -0.5236F, 0.6981F));
		legRight1.addOrReplaceChild("foot_right_1", CubeListBuilder.create()
			// shin_r1
			.texOffs(85, 0).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 32.0F, 2.0F),
			PartPose.offsetAndRotation(-16.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.3491F));
		PartDefinition legLeft1 = root.addOrReplaceChild("leg_left_1", CubeListBuilder.create()
			// thigh_l1
			.texOffs(281, 41).addBox(0.0F, -1.5F, -1.5F, 17.0F, 3.0F, 3.0F),
			PartPose.offsetAndRotation(6.0F, 4.0F, -8.0F, 0.0F, 0.5236F, -0.6981F));
		legLeft1.addOrReplaceChild("foot_left_1", CubeListBuilder.create()
			// shin_l1
			.texOffs(94, 0).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 32.0F, 2.0F),
			PartPose.offsetAndRotation(16.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.3491F));
		PartDefinition legRight2 = root.addOrReplaceChild("leg_right_2", CubeListBuilder.create()
			// thigh_r2
			.texOffs(322, 41).addBox(-17.0F, -1.5F, -1.5F, 17.0F, 3.0F, 3.0F),
			PartPose.offsetAndRotation(-6.0F, 4.0F, 2.0F, 0.0F, 0.0F, 0.6981F));
		legRight2.addOrReplaceChild("foot_right_2", CubeListBuilder.create()
			// shin_r2
			.texOffs(103, 0).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 32.0F, 2.0F),
			PartPose.offsetAndRotation(-16.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.3491F));
		PartDefinition legLeft2 = root.addOrReplaceChild("leg_left_2", CubeListBuilder.create()
			// thigh_l2
			.texOffs(363, 41).addBox(0.0F, -1.5F, -1.5F, 17.0F, 3.0F, 3.0F),
			PartPose.offsetAndRotation(6.0F, 4.0F, 2.0F, 0.0F, 0.0F, -0.6981F));
		legLeft2.addOrReplaceChild("foot_left_2", CubeListBuilder.create()
			// shin_l2
			.texOffs(112, 0).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 32.0F, 2.0F),
			PartPose.offsetAndRotation(16.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.3491F));
		PartDefinition legRight3 = root.addOrReplaceChild("leg_right_3", CubeListBuilder.create()
			// thigh_r3
			.texOffs(404, 41).addBox(-17.0F, -1.5F, -1.5F, 17.0F, 3.0F, 3.0F),
			PartPose.offsetAndRotation(-6.0F, 4.0F, 10.0F, 0.0F, 0.5236F, 0.6981F));
		legRight3.addOrReplaceChild("foot_right_3", CubeListBuilder.create()
			// shin_r3
			.texOffs(121, 0).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 32.0F, 2.0F),
			PartPose.offsetAndRotation(-16.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.3491F));
		PartDefinition legLeft3 = root.addOrReplaceChild("leg_left_3", CubeListBuilder.create()
			// thigh_l3
			.texOffs(445, 41).addBox(0.0F, -1.5F, -1.5F, 17.0F, 3.0F, 3.0F),
			PartPose.offsetAndRotation(6.0F, 4.0F, 10.0F, 0.0F, -0.5236F, -0.6981F));
		legLeft3.addOrReplaceChild("foot_left_3", CubeListBuilder.create()
			// shin_l3
			.texOffs(130, 0).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 32.0F, 2.0F),
			PartPose.offsetAndRotation(16.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.3491F));
		return LayerDefinition.create(mesh, 512, 256);
		// END GENERATED LAYER
	}

	@Override
	public void setupAnim(final GreatBeastRenderState state) {
		super.setupAnim(state);
		this.mandibles.visible = !state.broken[0];
		this.scytheRight.visible = !state.broken[1];
		this.scytheLeft.visible = !state.broken[1];
		this.wings.visible = !state.broken[2];
		float age = state.ageInTicks;
		float t = state.moveAge;
		if (state.sleeping) {
			this.crouch(1.0F);
			this.armRight.xRot += 0.5F;
			this.armLeft.xRot += 0.5F;
			this.abdomen.xRot += Mth.sin(age * 0.045F) * 0.03F;
			return;
		}
		float speed = Math.min(1.0F, state.walkAnimationSpeed * 1.3F);
		this.step(state.walkAnimationPos * 0.9F, speed, 0.4F);
		this.thorax.y += Math.abs(Mth.sin(state.walkAnimationPos * 0.9F)) * -0.8F * speed;
		// the head turns in small jerks, the scythes sway, the abdomen breathes
		float jerk = Mth.floor(age / 12.0F);
		this.head.yRot += Mth.clamp(state.yRot, -50.0F, 50.0F) * Mth.DEG_TO_RAD * 0.7F + Mth.sin(jerk * 1.7F) * 0.12F;
		this.head.zRot += Mth.sin(jerk * 2.3F) * 0.1F;
		this.head.xRot += state.xRot * Mth.DEG_TO_RAD * 0.4F;
		float sway = Mth.sin(age * 0.08F) * 0.06F;
		this.armRight.xRot += sway;
		this.armLeft.xRot -= sway;
		this.abdomen.xRot += Mth.sin(age * 0.06F) * 0.03F;
		this.mandibles.xRot += Math.max(0.0F, Mth.sin(age * 0.2F)) * 0.1F;
		if (state.angry) {
			// raging: reared, the scythes spread wide, the wings half open
			this.thorax.xRot -= 0.15F;
			this.armRight.zRot -= 0.25F;
			this.armLeft.zRot += 0.25F;
			this.scytheRight.xRot -= 0.3F;
			this.scytheLeft.xRot -= 0.3F;
			this.wings.xRot -= 0.15F;
		}
		if (state.limping) {
			this.legsLeft[2].zRot -= 0.4F;
			this.thorax.zRot += 0.06F;
		}
		this.pose(state.move, t, age);
		if (state.entrance != null) {
			this.thorax.zRot += state.joint("joints.thorax_z");
			this.head.zRot += state.joint("joints.head_z");
			this.mandibles.yRot += state.joint("joints.mandibles_y");
			this.armRight.xRot += state.joint("joints.armRight_x");
			this.armLeft.xRot += state.joint("joints.armLeft_x");
			this.scytheRight.xRot += state.joint("joints.scytheRight_x");
			this.scytheLeft.xRot += state.joint("joints.scytheLeft_x");
			this.wings.xRot += state.joint("joints.wings_x");
			this.abdomen.xRot += state.joint("joints.abdomen_x");
		}
	}

	/** The legs in a tripod gait at this phase: the first and last on one side with the middle on the other. */
	private void step(final float phase, final float speed, final float reach) {
		for (int i = 0; i < 3; i++) {
			float right = phase + (i % 2 == 0 ? 0.0F : Mth.PI);
			float left = right + Mth.PI;
			this.legsRight[i].zRot += Math.max(0.0F, Mth.sin(right)) * reach * speed;
			this.legsRight[i].yRot += Mth.cos(right) * reach * 0.7F * speed;
			this.legsLeft[i].zRot -= Math.max(0.0F, Mth.sin(left)) * reach * speed;
			this.legsLeft[i].yRot -= Mth.cos(left) * reach * 0.7F * speed;
		}
	}

	/** The body sunk down on bent legs by this much. */
	private void crouch(final float by) {
		this.thorax.y += by * 6.0F;
		for (int i = 0; i < 3; i++) {
			this.legsRight[i].zRot -= by * 0.2F;
			this.legsLeft[i].zRot += by * 0.2F;
			this.feetRight[i].zRot += by * 0.35F;
			this.feetLeft[i].zRot -= by * 0.35F;
		}
	}

	/** Both scythes raised overhead by this much, the blades opened out. */
	private void raise(final float by) {
		this.armRight.xRot -= by * 1.1F;
		this.armLeft.xRot -= by * 1.1F;
		this.scytheRight.xRot -= by * 0.9F;
		this.scytheLeft.xRot -= by * 0.9F;
	}

	private void pose(final int move, final float t, final float age) {
		switch (move) {
			case HuntBeast.ROAR -> {
				// reared up, scythes spread and wings thrown open: the threat display
				float up = rise(t, 8.0F) * fall(t, HuntBeast.ROAR_TIME - 8.0F, 8.0F);
				float shiver = Mth.sin(age * 2.2F) * 0.05F * up;
				this.thorax.xRot -= up * 0.45F;
				this.thorax.y -= up * 2.0F;
				this.abdomen.xRot += up * 0.3F;
				this.raise(up * 0.8F);
				this.armRight.zRot -= up * 0.5F;
				this.armLeft.zRot += up * 0.5F;
				this.wings.xRot -= up * 0.9F + shiver;
				this.head.xRot += up * 0.3F;
				this.mandibles.xRot += up * 0.4F;
			}
			case HuntBeast.STUNNED -> {
				float down = rise(t, 6.0F) * fall(t, 70.0F, 10.0F);
				this.crouch(down);
				this.armRight.xRot += down * 0.6F;
				this.armLeft.xRot += down * 0.6F;
				this.head.zRot += down * Mth.sin(age * 0.3F) * 0.3F;
			}
			case Jointleg.SLASH -> {
				// the right scythe drawn back to the shoulder, then whipped down and across
				float draw = rise(t, Jointleg.SLASH_AT - 2.0F) * (1.0F - rise(t - Jointleg.SLASH_AT + 2.0F, 2.0F));
				float cut = rise(t - Jointleg.SLASH_AT + 2.0F, 2.0F) * fall(t, Jointleg.SLASH_AT + 3.0F, 7.0F);
				this.armRight.xRot -= draw * 0.9F - cut * 0.9F;
				this.armRight.yRot += draw * 0.4F - cut * 0.7F;
				this.scytheRight.xRot += draw * 0.5F - cut * 1.2F;
				this.thorax.yRot += draw * 0.15F - cut * 0.25F;
				this.head.yRot -= cut * 0.1F;
			}
			case Jointleg.CROSS -> {
				// both scythes high and spread, then brought down crossed before it
				float up = rise(t, Jointleg.CROSS_AT - 3.0F) * (1.0F - rise(t - Jointleg.CROSS_AT + 2.0F, 2.0F));
				float down = rise(t - Jointleg.CROSS_AT + 2.0F, 2.0F) * fall(t, Jointleg.CROSS_AT + 4.0F, 10.0F);
				this.raise(up * 1.2F);
				this.armRight.zRot -= up * 0.5F - down * 0.4F;
				this.armLeft.zRot += up * 0.5F - down * 0.4F;
				this.armRight.xRot += down * 1.0F;
				this.armLeft.xRot += down * 1.0F;
				this.scytheRight.xRot -= down * 1.0F;
				this.scytheLeft.xRot -= down * 1.0F;
				this.thorax.xRot -= up * 0.25F - down * 0.25F;
				this.crouch(down * 0.4F);
			}
			case Jointleg.POUNCE -> {
				float sink = rise(t, Jointleg.POUNCE_AT) * (1.0F - rise(t - Jointleg.POUNCE_AT, 2.0F));
				float flight = rise(t - Jointleg.POUNCE_AT, 2.0F) * (1.0F - rise(t - Jointleg.POUNCE_AT - Jointleg.POUNCE_FLIGHT, 2.0F));
				float land = rise(t - Jointleg.POUNCE_AT - Jointleg.POUNCE_FLIGHT, 2.0F) * fall(t, Jointleg.POUNCE_TIME - 10.0F, 10.0F);
				this.crouch(sink - flight * 0.6F + land * 0.5F);
				this.raise(sink * 0.5F + flight * 0.9F);
				this.armRight.xRot += land * 1.3F;
				this.armLeft.xRot += land * 1.3F;
				this.scytheRight.xRot -= land * 0.8F;
				this.scytheLeft.xRot -= land * 0.8F;
				this.wings.xRot -= flight * 0.8F;
				this.thorax.xRot -= flight * 0.2F - land * 0.2F;
			}
			case Jointleg.THREAD -> {
				float up = rise(t, Jointleg.THREAD_FROM) * fall(t, Jointleg.THREAD_TIME - 6.0F, 6.0F);
				this.thorax.xRot -= up * 0.3F;
				this.head.xRot += up * 0.4F;
				this.mandibles.xRot += up * 0.6F;
				this.armRight.zRot -= up * 0.3F;
				this.armLeft.zRot += up * 0.3F;
				this.abdomen.xRot += up * 0.2F;
			}
			case Jointleg.WHIRL -> {
				float out = rise(t, Jointleg.WHIRL_FROM) * fall(t, Jointleg.WHIRL_TO, 8.0F);
				this.armRight.zRot -= out * 1.2F;
				this.armLeft.zRot += out * 1.2F;
				this.scytheRight.xRot -= out * 1.2F;
				this.scytheLeft.xRot -= out * 1.2F;
				this.wings.xRot -= out * 0.6F;
				this.crouch(out * 0.3F);
			}
			default -> {
			}
		}
	}
}
