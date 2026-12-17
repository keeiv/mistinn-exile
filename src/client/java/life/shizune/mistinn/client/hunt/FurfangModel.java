package life.shizune.mistinn.client.hunt;

import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.hunt.Furfang;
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
 * 毛牙類的模型: the body of the frostmane and its kin. A great ape on its knuckles: a barrel chest under a thick mane,
 * long arms ending in fists as big as its head, short bowed hind legs, and a heavy head with a brow ridge, a horn crest
 * and tusks. The boxes between the GENERATED markers come from the furfang's model spec together with its 512x256
 * texture layout; do not edit them by hand.
 * <p>
 * It walks on its knuckles, each arm with the leg across from it, the shoulders rolling. Every move shows its windup: an
 * arm drawn far out to the side before it swats, the whole body reared up on the hind legs with both fists high before
 * they come down, the fists buried in the ground before a boulder is torn out and lifted overhead, a curl before it
 * rolls, a deep crouch before it leaps. A broken head loses its crest, a torn mane falls away.
 */
public class FurfangModel extends EntityModel<GreatBeastRenderState> {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(Mistinn.id("furfang"), "main");

	/** The middle of the curled body, in model units, that a roll turns round. */
	private static final float CURL_Y = 8.0F;
	private static final float CURL_Z = 2.0F;

	private final ModelPart root;
	private final ModelPart body;
	private final ModelPart chest;
	private final ModelPart mane;
	private final ModelPart head;
	private final ModelPart jaw;
	private final ModelPart crest;
	private final ModelPart armRight;
	private final ModelPart forearmRight;
	private final ModelPart armLeft;
	private final ModelPart forearmLeft;
	private final ModelPart legRight;
	private final ModelPart shinRight;
	private final ModelPart legLeft;
	private final ModelPart shinLeft;

	public FurfangModel(final ModelPart root) {
		super(root);
		this.root = root;
		this.body = root.getChild("body");
		this.chest = this.body.getChild("chest");
		this.mane = this.chest.getChild("mane");
		this.head = this.chest.getChild("head");
		this.jaw = this.head.getChild("jaw");
		this.crest = this.head.getChild("crest");
		this.armRight = this.chest.getChild("arm_right");
		this.forearmRight = this.armRight.getChild("forearm_right");
		this.armLeft = this.chest.getChild("arm_left");
		this.forearmLeft = this.armLeft.getChild("forearm_left");
		this.legRight = root.getChild("leg_right");
		this.shinRight = this.legRight.getChild("shin_right");
		this.legLeft = root.getChild("leg_left");
		this.shinLeft = this.legLeft.getChild("shin_left");
	}

	/** The furfang's boxes and their place on the texture. */
	public static LayerDefinition createBodyLayer() {
		// BEGIN GENERATED LAYER
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
			// hips
			.texOffs(85, 0).addBox(-8.0F, -5.0F, -5.0F, 16.0F, 12.0F, 12.0F),
			PartPose.offsetAndRotation(0.0F, 4.0F, 10.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition chest = body.addOrReplaceChild("chest", CubeListBuilder.create()
			// chest_box
			.texOffs(0, 0).addBox(-11.0F, -10.0F, -18.0F, 22.0F, 17.0F, 20.0F)
			// belly
			.texOffs(206, 38).addBox(-8.0F, 7.0F, -14.0F, 16.0F, 2.0F, 14.0F),
			PartPose.offsetAndRotation(0.0F, -4.0F, -6.0F, 0.0F, 0.0F, 0.0F));
		chest.addOrReplaceChild("mane", CubeListBuilder.create()
			// mane_box
			.texOffs(267, 0).addBox(-10.0F, -4.0F, -9.0F, 20.0F, 4.0F, 17.0F)
			// mane_ruff
			.texOffs(0, 56).addBox(-12.0F, -3.0F, -11.0F, 24.0F, 7.0F, 5.0F, new CubeDeformation(0.05F))
			// mane_tail
			.texOffs(59, 56).addBox(-7.0F, -2.0F, 8.0F, 14.0F, 4.0F, 8.0F),
			PartPose.offsetAndRotation(0.0F, -10.0F, -8.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition head = chest.addOrReplaceChild("head", CubeListBuilder.create()
			// skull
			.texOffs(142, 0).addBox(-6.0F, -5.0F, -11.0F, 12.0F, 11.0F, 11.0F)
			// brow
			.texOffs(161, 56).addBox(-7.0F, -5.0F, -13.0F, 14.0F, 3.0F, 4.0F)
			// muzzle
			.texOffs(104, 56).addBox(-4.5F, 0.0F, -16.0F, 9.0F, 6.0F, 6.0F),
			PartPose.offsetAndRotation(0.0F, -4.0F, -17.0F, 0.0F, 0.0F, 0.0F));
		head.addOrReplaceChild("jaw", CubeListBuilder.create()
			// jaw_box
			.texOffs(267, 38).addBox(-5.0F, 0.5F, -10.0F, 10.0F, 4.0F, 11.0F)
			// tusk_l
			.texOffs(198, 56).addBox(-4.5F, -3.25F, -10.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(0.02F))
			// tusk_r
			.texOffs(207, 56).addBox(2.5F, -3.25F, -10.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(0.02F)),
			PartPose.offsetAndRotation(0.0F, 5.0F, -5.0F, 0.0F, 0.0F, 0.0F));
		head.addOrReplaceChild("crest", CubeListBuilder.create()
			// crest_box
			.texOffs(454, 38).addBox(-2.0F, -3.0F, -6.0F, 4.0F, 4.0F, 10.0F)
			// horn_l
			.texOffs(135, 56).addBox(-6.0F, -4.0F, -3.0F, 3.0F, 6.0F, 3.0F)
			// horn_r
			.texOffs(148, 56).addBox(3.0F, -4.0F, -3.0F, 3.0F, 6.0F, 3.0F),
			PartPose.offsetAndRotation(0.0F, -6.0F, -5.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition armRight = chest.addOrReplaceChild("arm_right", CubeListBuilder.create()
			// shoulder_r
			.texOffs(86, 38).addBox(-7.0F, -3.0F, -5.0F, 9.0F, 7.0F, 10.0F)
			// upper_r
			.texOffs(416, 0).addBox(-6.0F, 3.0F, -4.0F, 7.0F, 13.0F, 8.0F),
			PartPose.offsetAndRotation(-11.0F, -6.0F, -11.0F, 0.0F, 0.0F, 0.0F));
		armRight.addOrReplaceChild("forearm_right", CubeListBuilder.create()
			// fore_r
			.texOffs(189, 0).addBox(-5.0F, -1.0F, -5.0F, 9.0F, 12.0F, 10.0F)
			// guard_r
			.texOffs(164, 38).addBox(-6.25F, 0.0F, -4.0F, 2.0F, 9.0F, 8.0F, new CubeDeformation(0.02F))
			// fist_r
			.texOffs(0, 38).addBox(-5.5F, 9.0F, -7.0F, 10.0F, 6.0F, 11.0F),
			PartPose.offsetAndRotation(-2.0F, 15.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition armLeft = chest.addOrReplaceChild("arm_left", CubeListBuilder.create()
			// shoulder_l
			.texOffs(125, 38).addBox(-2.0F, -3.0F, -5.0F, 9.0F, 7.0F, 10.0F)
			// upper_l
			.texOffs(447, 0).addBox(-1.0F, 3.0F, -4.0F, 7.0F, 13.0F, 8.0F),
			PartPose.offsetAndRotation(11.0F, -6.0F, -11.0F, 0.0F, 0.0F, 0.0F));
		armLeft.addOrReplaceChild("forearm_left", CubeListBuilder.create()
			// fore_l
			.texOffs(228, 0).addBox(-4.0F, -1.0F, -5.0F, 9.0F, 12.0F, 10.0F)
			// guard_l
			.texOffs(185, 38).addBox(4.25F, 0.0F, -4.0F, 2.0F, 9.0F, 8.0F, new CubeDeformation(0.02F))
			// fist_l
			.texOffs(43, 38).addBox(-4.5F, 9.0F, -7.0F, 10.0F, 6.0F, 11.0F),
			PartPose.offsetAndRotation(2.0F, 15.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition legRight = root.addOrReplaceChild("leg_right", CubeListBuilder.create()
			// thigh_r
			.texOffs(342, 0).addBox(-4.0F, -2.0F, -5.0F, 8.0F, 11.0F, 10.0F),
			PartPose.offsetAndRotation(-6.0F, 8.0F, 12.0F, 0.0F, 0.0F, 0.0F));
		legRight.addOrReplaceChild("shin_right", CubeListBuilder.create()
			// shin_r
			.texOffs(310, 38).addBox(-3.5F, -1.0F, -4.0F, 7.0F, 7.0F, 8.0F)
			// foot_r
			.texOffs(372, 38).addBox(-4.0F, 6.0F, -9.0F, 8.0F, 2.0F, 12.0F),
			PartPose.offsetAndRotation(0.0F, 8.0F, 1.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition legLeft = root.addOrReplaceChild("leg_left", CubeListBuilder.create()
			// thigh_l
			.texOffs(379, 0).addBox(-4.0F, -2.0F, -5.0F, 8.0F, 11.0F, 10.0F),
			PartPose.offsetAndRotation(6.0F, 8.0F, 12.0F, 0.0F, 0.0F, 0.0F));
		legLeft.addOrReplaceChild("shin_left", CubeListBuilder.create()
			// shin_l
			.texOffs(341, 38).addBox(-3.5F, -1.0F, -4.0F, 7.0F, 7.0F, 8.0F)
			// foot_l
			.texOffs(413, 38).addBox(-4.0F, 6.0F, -9.0F, 8.0F, 2.0F, 12.0F),
			PartPose.offsetAndRotation(0.0F, 8.0F, 1.0F, 0.0F, 0.0F, 0.0F));
		return LayerDefinition.create(mesh, 512, 256);
		// END GENERATED LAYER
	}

	@Override
	public void setupAnim(final GreatBeastRenderState state) {
		super.setupAnim(state);
		this.crest.visible = !state.broken[0];
		this.mane.visible = !state.broken[1];
		float age = state.ageInTicks;
		float t = state.moveAge;
		if (state.sleeping) {
			this.sleep(age);
			return;
		}
		float speed = Math.min(1.0F, state.walkAnimationSpeed * 1.4F);
		float phase = state.walkAnimationPos * 0.6F;
		this.stride(phase, speed, 0.55F);
		this.body.y += Math.abs(Mth.cos(phase)) * 1.2F * speed;
		this.chest.zRot += Mth.sin(phase) * 0.06F * speed;
		this.head.zRot -= Mth.sin(phase) * 0.04F * speed;
		float breath = Mth.sin(age * 0.07F);
		this.chest.y += breath * 0.5F;
		this.mane.xRot += breath * 0.02F;
		this.head.yRot += Mth.clamp(state.yRot, -50.0F, 50.0F) * Mth.DEG_TO_RAD * 0.7F;
		this.head.xRot += state.xRot * Mth.DEG_TO_RAD * 0.5F;
		if (state.angry) {
			// raging: the shoulders hunched up, the mane bristling, the jaw working
			this.chest.xRot += 0.08F;
			this.mane.y -= 1.0F;
			this.mane.xRot -= 0.08F;
			this.jaw.xRot += 0.15F + Mth.sin(age * 0.6F) * 0.08F;
			this.armRight.zRot += 0.08F;
			this.armLeft.zRot -= 0.08F;
		}
		if (state.limping) {
			this.shinLeft.xRot += 0.4F;
			this.legLeft.xRot -= 0.2F;
			this.chest.zRot -= 0.06F;
		}
		this.pose(state.move, t, age);
		if (state.entrance != null) {
			this.chest.xRot += state.joint("joints.chest_x");
			this.mane.xRot += state.joint("joints.mane_x");
			this.head.xRot += state.joint("joints.head_x");
			this.jaw.xRot += state.joint("joints.jaw_x");
			this.armRight.xRot += state.joint("joints.armRight_x");
			this.forearmRight.xRot += state.joint("joints.forearmRight_x");
			this.armLeft.xRot += state.joint("joints.armLeft_x");
			this.forearmLeft.xRot += state.joint("joints.forearmLeft_x");
			this.crest.zRot += state.joint("joints.crest_z");
		}
	}

	/** Arms and legs through a stride at this phase, each arm with the leg across from it. */
	private void stride(final float phase, final float speed, final float reach) {
		float right = Mth.sin(phase);
		this.armRight.xRot -= right * reach * speed;
		this.legLeft.xRot -= right * reach * speed;
		this.armLeft.xRot += right * reach * speed;
		this.legRight.xRot += right * reach * speed;
		this.forearmRight.xRot += Math.max(0.0F, Mth.sin(phase + 0.9F)) * reach * 0.8F * speed;
		this.forearmLeft.xRot += Math.max(0.0F, -Mth.sin(phase + 0.9F)) * reach * 0.8F * speed;
		this.shinRight.xRot += Math.max(0.0F, -Mth.sin(phase + 0.9F)) * reach * speed;
		this.shinLeft.xRot += Math.max(0.0F, Mth.sin(phase + 0.9F)) * reach * speed;
	}

	/** Reared up on the hind legs by this much (0 on its knuckles, 1 upright), the legs taking the weight. */
	private void rear(final float by) {
		this.body.xRot -= by * 1.05F;
		this.chest.xRot -= by * 0.1F;
		this.head.xRot += by * 0.9F;
		this.armRight.xRot += by * 0.6F;
		this.armLeft.xRot += by * 0.6F;
		this.legRight.xRot -= by * 0.3F;
		this.legLeft.xRot -= by * 0.3F;
		this.shinRight.xRot += by * 0.3F;
		this.shinLeft.xRot += by * 0.3F;
	}

	private void pose(final int move, final float t, final float age) {
		switch (move) {
			case HuntBeast.ROAR -> this.roar(t, age);
			case HuntBeast.STUNNED -> {
				float down = rise(t, 6.0F) * fall(t, 70.0F, 10.0F);
				this.body.y += down * 3.0F;
				this.head.xRot += down * 0.5F;
				this.head.zRot += down * Mth.sin(age * 0.3F) * 0.25F;
				this.jaw.xRot += down * 0.4F;
				this.armRight.zRot += down * 0.25F;
				this.armLeft.zRot -= down * 0.25F;
			}
			case Furfang.SWIPE -> {
				// the right arm flung out wide, then swept across in front of it
				float draw = rise(t, 10.0F) * (1.0F - rise(t - 10.0F, 2.0F));
				float sweep = rise(t - 10.0F, 3.0F) * fall(t, 17.0F, 7.0F);
				this.armRight.zRot += draw * 1.3F - sweep * 0.4F;
				this.armRight.xRot += draw * 0.4F - sweep * 1.2F;
				this.armRight.yRot -= sweep * 0.7F;
				this.forearmRight.xRot -= draw * 0.4F;
				this.chest.yRot += draw * 0.35F - sweep * 0.45F;
				this.body.zRot -= draw * 0.08F - sweep * 0.1F;
				this.head.yRot -= draw * 0.2F;
				this.jaw.xRot += draw * 0.5F + sweep * 0.3F;
			}
			case Furfang.SMASH -> {
				// up on its hind legs with both fists high, then the whole body brought down behind them
				float up = rise(t, 16.0F) * (1.0F - rise(t - 20.0F, 4.0F));
				float down = rise(t - 20.0F, 4.0F) * fall(t, 32.0F, 10.0F);
				this.rear(up);
				this.armRight.xRot -= up * 2.6F - down * 0.3F;
				this.armLeft.xRot -= up * 2.6F - down * 0.3F;
				this.armRight.zRot -= up * 0.25F;
				this.armLeft.zRot += up * 0.25F;
				this.forearmRight.xRot -= up * 0.5F;
				this.forearmLeft.xRot -= up * 0.5F;
				this.body.xRot += down * 0.25F;
				this.body.y += down * 2.5F;
				this.head.xRot -= down * 0.2F;
				this.jaw.xRot += up * 0.7F + down * 0.4F;
				this.chest.zRot += down * Mth.sin(age * 2.0F) * 0.04F;
			}
			case Furfang.HURL -> {
				// fists dug into the ground, the rock torn out and heaved overhead, then flung forward
				float dig = rise(t, 6.0F) * (1.0F - rise(t - 14.0F, 4.0F));
				float lift = rise(t - 14.0F, 8.0F) * (1.0F - rise(t - Furfang.HURL_AT + 2.0F, 3.0F));
				float throwing = rise(t - Furfang.HURL_AT + 2.0F, 3.0F) * fall(t, Furfang.HURL_AT + 8.0F, 8.0F);
				this.body.y += dig * 3.0F;
				this.body.xRot += dig * 0.2F;
				this.armRight.xRot -= dig * 0.4F;
				this.armLeft.xRot -= dig * 0.4F;
				this.forearmRight.xRot += dig * Mth.sin(age * 1.4F) * 0.15F;
				this.forearmLeft.xRot -= dig * Mth.sin(age * 1.4F) * 0.15F;
				this.rear(lift * 0.9F + throwing * 0.4F);
				this.armRight.xRot -= lift * 3.0F + throwing * 1.5F;
				this.armLeft.xRot -= lift * 3.0F + throwing * 1.5F;
				this.armRight.zRot -= lift * 0.2F;
				this.armLeft.zRot += lift * 0.2F;
				this.forearmRight.xRot -= lift * 0.6F;
				this.forearmLeft.xRot -= lift * 0.6F;
				this.body.xRot += throwing * 0.3F;
				this.jaw.xRot += lift * 0.5F + throwing * 0.8F;
			}
			case Furfang.ROLL -> this.roll(t);
			case Furfang.LEAP -> {
				// a deep crouch, a spring with the arms swept back, then both fists down as it lands
				float crouch = rise(t, Furfang.LEAP_AT - 2.0F) * (1.0F - rise(t - Furfang.LEAP_AT, 2.0F));
				float air = rise(t - Furfang.LEAP_AT, 3.0F) * (1.0F - rise(t - Furfang.LEAP_AT - Furfang.LEAP_FLIGHT + 4.0F, 3.0F));
				float land = rise(t - Furfang.LEAP_AT - Furfang.LEAP_FLIGHT + 2.0F, 3.0F) * fall(t, Furfang.LEAP_TIME - 8.0F, 8.0F);
				this.body.y += crouch * 6.0F + land * 3.0F;
				this.legRight.xRot -= crouch * 0.7F - air * 0.4F;
				this.legLeft.xRot -= crouch * 0.7F - air * 0.4F;
				this.shinRight.xRot += crouch * 1.1F + air * 0.6F;
				this.shinLeft.xRot += crouch * 1.1F + air * 0.6F;
				this.armRight.xRot += crouch * 0.6F;
				this.armLeft.xRot += crouch * 0.6F;
				this.rear(air * 0.6F);
				this.armRight.xRot -= air * 2.8F;
				this.armLeft.xRot -= air * 2.8F;
				this.armRight.zRot += air * 0.3F;
				this.armLeft.zRot -= air * 0.3F;
				this.body.xRot += land * 0.3F;
				this.armRight.xRot -= land * 0.5F;
				this.armLeft.xRot -= land * 0.5F;
				this.jaw.xRot += air * 0.8F;
			}
			case Furfang.BREATH -> {
				float heave = rise(t, Furfang.BREATH_FROM) * (1.0F - rise(t - Furfang.BREATH_FROM, 3.0F));
				float out = rise(t - Furfang.BREATH_FROM, 3.0F) * fall(t, Furfang.BREATH_TIME - 6.0F, 6.0F);
				this.rear(heave * 0.3F);
				this.chest.y -= heave * 1.5F;
				this.head.xRot -= heave * 0.4F - out * 0.3F;
				this.jaw.xRot += heave * 0.3F + out * 1.0F;
				this.body.xRot += out * 0.15F;
				this.armRight.zRot += out * 0.2F;
				this.armLeft.zRot -= out * 0.2F;
			}
			case Furfang.SURGE -> {
				// upright with both arms flung wide, head thrown back, jolting at every strike
				float up = rise(t, 12.0F) * fall(t, Furfang.SURGE_TIME - 8.0F, 8.0F);
				float jolt = 0.0F;
				for (int at : Furfang.SURGE_AT) {
					jolt = Math.max(jolt, rise(t - at + 1.0F, 1.0F) * fall(t, at + 1.0F, 4.0F));
				}
				this.rear(up);
				this.armRight.xRot -= up * 2.2F;
				this.armLeft.xRot -= up * 2.2F;
				this.armRight.zRot += up * 0.9F + jolt * 0.2F;
				this.armLeft.zRot -= up * 0.9F + jolt * 0.2F;
				this.head.xRot -= up * 0.5F + jolt * 0.2F;
				this.jaw.xRot += up * 1.0F;
				this.mane.y -= up * 1.5F + jolt * 1.0F;
				this.body.y -= jolt * 1.5F;
			}
			default -> {
			}
		}
	}

	/** It rears up and beats its chest, fist after fist, then roars down at the ground. */
	private void roar(final float t, final float age) {
		float up = rise(t, 8.0F) * fall(t, HuntBeast.ROAR_TIME - 8.0F, 8.0F);
		float beat = Mth.sin(age * 1.3F);
		this.rear(up * 0.85F);
		this.armRight.xRot -= up * (1.6F + Math.max(0.0F, beat) * 0.5F);
		this.armLeft.xRot -= up * (1.6F + Math.max(0.0F, -beat) * 0.5F);
		this.armRight.yRot += up * 0.6F;
		this.armLeft.yRot -= up * 0.6F;
		this.forearmRight.xRot -= up * 1.2F;
		this.forearmLeft.xRot -= up * 1.2F;
		this.head.xRot -= up * 0.35F;
		this.jaw.xRot += up * 1.1F;
		this.chest.zRot += up * beat * 0.04F;
	}

	/** Curled up, then turning over and over round the middle of its body. */
	private void roll(final float t) {
		float wind = Furfang.ROLL_WIND;
		float curl = rise(t, wind * 0.8F) * fall(t, Furfang.ROLL_TIME - 6.0F, 6.0F);
		float run = rise(t - wind, 2.0F) * fall(t, Furfang.ROLL_TIME - 6.0F, 6.0F);
		this.body.xRot += curl * 0.9F;
		this.body.y += curl * 4.0F;
		this.head.xRot += curl * 0.7F;
		this.armRight.xRot -= curl * 1.3F;
		this.armLeft.xRot -= curl * 1.3F;
		this.armRight.yRot += curl * 0.6F;
		this.armLeft.yRot -= curl * 0.6F;
		this.forearmRight.xRot -= curl * 1.4F;
		this.forearmLeft.xRot -= curl * 1.4F;
		this.legRight.xRot -= curl * 1.2F;
		this.legLeft.xRot -= curl * 1.2F;
		this.legRight.y -= curl * 5.0F;
		this.legLeft.y -= curl * 5.0F;
		this.shinRight.xRot += curl * 1.4F;
		this.shinLeft.xRot += curl * 1.4F;
		// over and over: the whole body turned round its middle, kept where it is
		float spin = run * Math.max(0.0F, t - wind) * 0.55F;
		float y = 24.0F - CURL_Y;
		float cos = Mth.cos(spin);
		float sin = Mth.sin(spin);
		this.root.xRot += spin;
		this.root.y += y - (y * cos - CURL_Z * sin);
		this.root.z += CURL_Z - (y * sin + CURL_Z * cos);
	}

	private void sleep(final float age) {
		float breath = Mth.sin(age * 0.045F);
		this.body.y += 7.0F + breath * 0.5F;
		this.legRight.y += 6.0F;
		this.legLeft.y += 6.0F;
		this.legRight.xRot = -1.0F;
		this.legLeft.xRot = -1.0F;
		this.shinRight.xRot = 1.6F;
		this.shinLeft.xRot = 1.6F;
		this.armRight.xRot -= 0.6F;
		this.armLeft.xRot -= 0.6F;
		this.forearmRight.xRot -= 1.2F;
		this.forearmLeft.xRot -= 1.2F;
		this.armRight.yRot += 0.5F;
		this.armLeft.yRot -= 0.5F;
		this.head.xRot += 0.4F;
		this.head.yRot += 0.4F;
		this.chest.y += breath * 0.4F;
	}
}
