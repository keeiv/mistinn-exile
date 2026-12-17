package life.shizune.mistinn.client.hunt;

import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.hunt.Heavyfoot;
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
 * 重足類的模型: the body of the rockjaw and its kin. Two pillar legs under a level body, a head as big as a cart with a
 * shovel of a jaw and two tusks, a hump of rock plates over the chest, two short clawed arms, and a tail of three
 * segments ending in a knot of rock. The boxes between the GENERATED markers come from the heavyfoot's model spec
 * together with its 512x256 texture layout; do not edit them by hand.
 * <p>
 * It walks with its whole weight in each step, the body dropping onto the planted leg and the head swinging against it.
 * Every move shows its windup plainly: it rears before its skull comes down, draws its neck back before it bites, cocks
 * its tail before it spins, drops its head and paws before a charge, buries its jaws in the ground and heaves before a
 * throw, and lifts each foot high before it stamps. A broken head loses its crest and horns, a broken back its plates, a
 * cut tail its knot.
 */
public class HeavyfootModel extends EntityModel<GreatBeastRenderState> {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(Mistinn.id("heavyfoot"), "main");

	private final ModelPart body;
	private final ModelPart chest;
	private final ModelPart back;
	private final ModelPart neck;
	private final ModelPart head;
	private final ModelPart jaw;
	private final ModelPart crest;
	private final ModelPart armRight;
	private final ModelPart armLeft;
	private final ModelPart tail;
	private final ModelPart tailMid;
	private final ModelPart tailEnd;
	private final ModelPart legRight;
	private final ModelPart shinRight;
	private final ModelPart legLeft;
	private final ModelPart shinLeft;

	public HeavyfootModel(final ModelPart root) {
		super(root);
		this.body = root.getChild("body");
		this.chest = this.body.getChild("chest");
		this.back = this.chest.getChild("back");
		this.neck = this.chest.getChild("neck");
		this.head = this.neck.getChild("head");
		this.jaw = this.head.getChild("jaw");
		this.crest = this.head.getChild("crest");
		this.armRight = this.chest.getChild("arm_right");
		this.armLeft = this.chest.getChild("arm_left");
		this.tail = this.body.getChild("tail");
		this.tailMid = this.tail.getChild("tail_mid");
		this.tailEnd = this.tailMid.getChild("tail_end");
		this.legRight = root.getChild("leg_right");
		this.shinRight = this.legRight.getChild("shin_right");
		this.legLeft = root.getChild("leg_left");
		this.shinLeft = this.legLeft.getChild("shin_left");
	}

	/** The heavyfoot's boxes and their place on the texture. */
	public static LayerDefinition createBodyLayer() {
		// BEGIN GENERATED LAYER
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
			// hips
			.texOffs(171, 0).addBox(-9.0F, -6.0F, -6.0F, 18.0F, 13.0F, 14.0F)
			// belly
			.texOffs(49, 35).addBox(-7.0F, 6.0F, -12.0F, 14.0F, 3.0F, 16.0F),
			PartPose.offsetAndRotation(0.0F, 1.0F, 2.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition chest = body.addOrReplaceChild("chest", CubeListBuilder.create()
			// chest_box
			.texOffs(0, 0).addBox(-10.0F, -7.0F, -16.0F, 20.0F, 16.0F, 18.0F),
			PartPose.offsetAndRotation(0.0F, -1.0F, -8.0F, 0.0F, 0.0F, 0.0F));
		chest.addOrReplaceChild("back", CubeListBuilder.create()
			// hump
			.texOffs(110, 35).addBox(-8.0F, -4.0F, -8.0F, 16.0F, 4.0F, 14.0F)
			// ridge_1
			.texOffs(193, 58).addBox(-3.0F, -8.0F, -7.0F, 6.0F, 4.0F, 6.0F)
			// ridge_2
			.texOffs(273, 58).addBox(-2.5F, -6.0F, 1.0F, 5.0F, 3.0F, 5.0F)
			// shoulder_l
			.texOffs(473, 35).addBox(9.0F, -1.0F, -8.0F, 3.0F, 6.0F, 9.0F)
			// shoulder_r
			.texOffs(0, 58).addBox(-12.0F, -1.0F, -8.0F, 3.0F, 6.0F, 9.0F),
			PartPose.offsetAndRotation(0.0F, -6.0F, -6.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition neck = chest.addOrReplaceChild("neck", CubeListBuilder.create()
			// neck_box
			.texOffs(419, 0).addBox(-6.5F, -5.0F, -10.0F, 13.0F, 11.0F, 12.0F),
			PartPose.offsetAndRotation(0.0F, -2.0F, -12.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
			// skull
			.texOffs(236, 0).addBox(-8.0F, -6.0F, -14.0F, 16.0F, 11.0F, 14.0F)
			// snout
			.texOffs(327, 35).addBox(-6.0F, -3.0F, -22.0F, 12.0F, 8.0F, 8.0F)
			// brow
			.texOffs(55, 58).addBox(-9.0F, -7.0F, -13.0F, 18.0F, 4.0F, 8.0F)
			// teeth_l
			.texOffs(147, 58).addBox(4.0F, 4.75F, -21.75F, 2.0F, 2.0F, 9.0F, new CubeDeformation(0.02F))
			// teeth_r
			.texOffs(170, 58).addBox(-6.0F, 4.75F, -21.75F, 2.0F, 2.0F, 9.0F, new CubeDeformation(0.02F))
			// nose_horn
			.texOffs(332, 58).addBox(-1.5F, -7.0F, -21.0F, 3.0F, 4.0F, 4.0F),
			PartPose.offsetAndRotation(0.0F, -1.0F, -6.0F, 0.0F, 0.0F, 0.0F));
		head.addOrReplaceChild("jaw", CubeListBuilder.create()
			// jaw_box
			.texOffs(297, 0).addBox(-7.0F, 1.0F, -19.0F, 14.0F, 5.0F, 19.0F)
			// chin
			.texOffs(108, 58).addBox(-5.0F, 6.0F, -18.0F, 10.0F, 2.0F, 9.0F)
			// tusk_l
			.texOffs(347, 58).addBox(5.5F, -3.0F, -19.0F, 2.0F, 5.0F, 2.0F, new CubeDeformation(0.02F))
			// tusk_r
			.texOffs(356, 58).addBox(-7.5F, -3.0F, -19.0F, 2.0F, 5.0F, 2.0F, new CubeDeformation(0.02F)),
			PartPose.offsetAndRotation(0.0F, 4.0F, -2.0F, 0.0F, 0.0F, 0.0F));
		head.addOrReplaceChild("crest", CubeListBuilder.create()
			// crest_box
			.texOffs(440, 35).addBox(-3.0F, -6.0F, -4.0F, 6.0F, 5.0F, 10.0F)
			// horn_l
			.texOffs(218, 58).addBox(5.0F, -4.0F, 2.0F, 2.0F, 4.0F, 6.0F)
			// horn_r
			.texOffs(235, 58).addBox(-7.0F, -4.0F, 2.0F, 2.0F, 4.0F, 6.0F),
			PartPose.offsetAndRotation(0.0F, -5.0F, -6.0F, 0.0F, 0.0F, 0.0F));
		chest.addOrReplaceChild("arm_right", CubeListBuilder.create()
			// arm_r
			.texOffs(25, 58).addBox(-2.0F, -2.0F, -3.0F, 3.0F, 9.0F, 4.0F)
			// claw_r
			.texOffs(294, 58).addBox(-2.0F, 7.0F, -6.0F, 3.0F, 2.0F, 6.0F),
			PartPose.offsetAndRotation(-9.0F, 5.0F, -9.0F, 0.0F, 0.0F, 0.0F));
		chest.addOrReplaceChild("arm_left", CubeListBuilder.create()
			// arm_l
			.texOffs(40, 58).addBox(-1.0F, -2.0F, -3.0F, 3.0F, 9.0F, 4.0F)
			// claw_l
			.texOffs(313, 58).addBox(-1.0F, 7.0F, -6.0F, 3.0F, 2.0F, 6.0F),
			PartPose.offsetAndRotation(9.0F, 5.0F, -9.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
			// tail_1
			.texOffs(364, 0).addBox(-7.0F, -5.0F, 0.0F, 14.0F, 11.0F, 13.0F)
			// ridge_3
			.texOffs(252, 58).addBox(-2.0F, -8.0F, 2.0F, 4.0F, 3.0F, 6.0F),
			PartPose.offsetAndRotation(0.0F, -2.0F, 7.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition tailMid = tail.addOrReplaceChild("tail_mid", CubeListBuilder.create()
			// tail_2
			.texOffs(0, 35).addBox(-5.5F, -4.5F, 0.0F, 11.0F, 9.0F, 13.0F),
			PartPose.offsetAndRotation(0.0F, 1.0F, 12.0F, 0.0F, 0.0F, 0.0F));
		tailMid.addOrReplaceChild("tail_end", CubeListBuilder.create()
			// tail_3
			.texOffs(405, 35).addBox(-4.0F, -3.0F, 0.0F, 8.0F, 6.0F, 9.0F)
			// knot
			.texOffs(368, 35).addBox(-5.5F, -4.5F, 7.0F, 11.0F, 9.0F, 7.0F),
			PartPose.offsetAndRotation(0.0F, 1.0F, 12.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition legRight = root.addOrReplaceChild("leg_right", CubeListBuilder.create()
			// thigh_r
			.texOffs(77, 0).addBox(-5.5F, -3.0F, -7.0F, 10.0F, 17.0F, 13.0F),
			PartPose.offsetAndRotation(-9.0F, 0.0F, 2.0F, 0.0F, 0.0F, 0.0F));
		legRight.addOrReplaceChild("shin_right", CubeListBuilder.create()
			// shin_r
			.texOffs(171, 35).addBox(-4.25F, -1.0F, -4.0F, 8.0F, 9.0F, 8.0F)
			// foot_r
			.texOffs(237, 35).addBox(-4.5F, 8.0F, -10.0F, 9.0F, 3.0F, 13.0F)
			// toes_r
			.texOffs(365, 58).addBox(-4.0F, 9.0F, -13.0F, 8.0F, 2.0F, 3.0F, new CubeDeformation(0.02F)),
			PartPose.offsetAndRotation(-0.5F, 13.0F, 2.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition legLeft = root.addOrReplaceChild("leg_left", CubeListBuilder.create()
			// thigh_l
			.texOffs(124, 0).addBox(-4.5F, -3.0F, -7.0F, 10.0F, 17.0F, 13.0F),
			PartPose.offsetAndRotation(9.0F, 0.0F, 2.0F, 0.0F, 0.0F, 0.0F));
		legLeft.addOrReplaceChild("shin_left", CubeListBuilder.create()
			// shin_l
			.texOffs(204, 35).addBox(-3.75F, -1.0F, -4.0F, 8.0F, 9.0F, 8.0F)
			// foot_l
			.texOffs(282, 35).addBox(-4.5F, 8.0F, -10.0F, 9.0F, 3.0F, 13.0F)
			// toes_l
			.texOffs(388, 58).addBox(-4.0F, 9.0F, -13.0F, 8.0F, 2.0F, 3.0F, new CubeDeformation(0.02F)),
			PartPose.offsetAndRotation(0.5F, 13.0F, 2.0F, 0.0F, 0.0F, 0.0F));
		return LayerDefinition.create(mesh, 512, 256);
		// END GENERATED LAYER
	}

	@Override
	public void setupAnim(final GreatBeastRenderState state) {
		super.setupAnim(state);
		this.crest.visible = !state.broken[0];
		this.back.visible = !state.broken[1];
		this.tailEnd.visible = !state.broken[2];
		float age = state.ageInTicks;
		float t = state.moveAge;
		if (state.sleeping) {
			this.sleep(age);
			return;
		}
		// at rest the tail hangs a little and the head is carried low and forward
		this.tail.xRot -= 0.06F;
		this.tailMid.xRot -= 0.06F;
		this.neck.xRot += 0.08F;
		// the gait: the body drops onto each planted leg, the head swings against it, the tail against the head
		float speed = Math.min(1.0F, state.walkAnimationSpeed * 1.4F);
		float phase = state.walkAnimationPos * 0.5F;
		this.stride(phase, speed, 0.65F);
		this.body.y += Math.abs(Mth.cos(phase)) * 1.4F * speed;
		this.body.zRot += Mth.sin(phase) * 0.05F * speed;
		this.neck.yRot -= Mth.sin(phase) * 0.07F * speed;
		this.tail.yRot += Mth.sin(phase - 0.6F) * 0.14F * speed;
		this.tailMid.yRot += Mth.sin(phase - 1.2F) * 0.18F * speed;
		// breathing; the tail and the head never quite still
		float breath = Mth.sin(age * 0.05F);
		this.chest.y += breath * 0.4F;
		this.tail.yRot += Mth.sin(age * 0.035F) * 0.07F;
		this.tailMid.yRot += Mth.sin(age * 0.035F - 0.8F) * 0.09F;
		this.tailEnd.yRot += Mth.sin(age * 0.035F - 1.6F) * 0.11F;
		this.neck.yRot += Mth.clamp(state.yRot, -45.0F, 45.0F) * Mth.DEG_TO_RAD * 0.45F;
		this.head.yRot += Mth.clamp(state.yRot, -45.0F, 45.0F) * Mth.DEG_TO_RAD * 0.25F;
		this.head.xRot += state.xRot * Mth.DEG_TO_RAD * 0.4F;
		if (state.angry) {
			// raging: the head low and forward, the jaw working, the arms flexing
			this.neck.xRot += 0.14F;
			this.jaw.xRot += 0.15F + Mth.sin(age * 0.55F) * 0.08F;
			this.armRight.xRot -= 0.3F + Mth.sin(age * 0.4F) * 0.1F;
			this.armLeft.xRot -= 0.3F + Mth.sin(age * 0.4F + 1.0F) * 0.1F;
		}
		if (state.limping) {
			this.shinLeft.xRot += 0.4F;
			this.legLeft.xRot -= 0.2F;
			this.neck.xRot += 0.3F;
			this.tail.xRot -= 0.15F;
		}
		this.pose(state.move, t, age);
		if (state.entrance != null) {
			this.chest.xRot += state.joint("joints.chest_x");
			this.neck.xRot += state.joint("joints.neck_x");
			this.head.xRot += state.joint("joints.head_x");
			this.jaw.xRot += state.joint("joints.jaw_x");
			this.tail.xRot += state.joint("joints.tail_x");
			this.tailMid.xRot += state.joint("joints.tailMid_x");
			this.tailEnd.xRot += state.joint("joints.tailEnd_x");
			this.armRight.zRot += state.joint("joints.armRight_z");
			this.armLeft.zRot += state.joint("joints.armLeft_z");
		}
	}

	/** Both legs through a stride at this phase: thighs swinging, the shin folding as the foot comes forward. */
	private void stride(final float phase, final float speed, final float reach) {
		float right = Mth.sin(phase);
		float left = Mth.sin(phase + Mth.PI);
		this.legRight.xRot += right * reach * speed;
		this.legLeft.xRot += left * reach * speed;
		this.shinRight.xRot += Math.max(0.0F, -Mth.sin(phase + 0.9F)) * reach * 1.2F * speed;
		this.shinLeft.xRot += Math.max(0.0F, -Mth.sin(phase + Mth.PI + 0.9F)) * reach * 1.2F * speed;
	}

	private void pose(final int move, final float t, final float age) {
		switch (move) {
			case HuntBeast.ROAR -> this.roar(t, age);
			case HuntBeast.STUNNED -> this.stunned(t, age);
			case Heavyfoot.BITE -> {
				float draw = rise(t, 8.0F) * (1.0F - rise(t - 8.0F, 2.0F));
				float lunge = rise(t - 8.0F, 3.0F) * fall(t, 14.0F, 7.0F);
				float open = rise(t, 7.0F) * (1.0F - rise(t - 9.5F, 1.5F));
				this.neck.xRot -= draw * 0.35F;
				this.neck.z += draw * 3.0F - lunge * 6.0F;
				this.neck.xRot += lunge * 0.4F;
				this.body.xRot -= draw * 0.07F - lunge * 0.1F;
				this.jaw.xRot += open * 1.0F;
				this.legRight.xRot -= lunge * 0.25F;
				this.legLeft.xRot += lunge * 0.2F;
				this.tail.xRot += lunge * 0.15F;
			}
			case Heavyfoot.SLAM -> {
				// it rears with the head high, then brings the whole skull down
				float rear = rise(t, 14.0F) * (1.0F - rise(t - 16.0F, 4.0F));
				float slam = rise(t - 16.0F, 4.0F) * fall(t, 28.0F, 10.0F);
				this.body.xRot -= rear * 0.28F - slam * 0.28F;
				this.body.y -= rear * 2.0F - slam * 2.5F;
				this.neck.xRot -= rear * 0.48F - slam * 0.9F;
				this.head.xRot -= rear * 0.15F - slam * 0.2F;
				this.jaw.xRot += rear * 0.6F;
				this.armRight.xRot -= rear * 0.9F;
				this.armLeft.xRot -= rear * 0.9F;
				this.armRight.zRot -= rear * 0.4F;
				this.armLeft.zRot += rear * 0.4F;
				this.legRight.xRot += rear * 0.2F - slam * 0.35F;
				this.legLeft.xRot += rear * 0.2F + slam * 0.25F;
				this.shinRight.xRot += slam * 0.4F;
				this.tail.xRot -= rear * 0.25F - slam * 0.45F;
				this.tailMid.xRot += slam * 0.2F;
				this.head.zRot += slam * Mth.sin(age * 2.2F) * 0.05F;
			}
			case Heavyfoot.SPIN -> {
				// the tail cocks to one side, then lags and whips round as the body turns
				float cock = rise(t, 8.0F) * (1.0F - rise(t - 8.0F, 3.0F));
				float whip = rise(t - 8.0F, 4.0F) * fall(t, 22.0F, 6.0F);
				this.tail.yRot -= cock * 0.6F - whip * 0.35F;
				this.tailMid.yRot -= cock * 0.45F - whip * 0.45F;
				this.tailEnd.yRot -= cock * 0.35F - whip * 0.5F;
				this.tail.xRot += whip * 0.15F;
				this.neck.yRot += cock * 0.4F - whip * 0.25F;
				this.body.zRot -= cock * 0.08F - whip * 0.12F;
				this.body.y += whip * 1.5F;
				this.stride(t * 0.9F, whip, 0.35F);
			}
			case Heavyfoot.CHARGE -> this.charge(t, age);
			case Heavyfoot.THROW -> {
				// the jaws buried in the ground and wrenching, then a heave of the whole body up and over
				float dig = rise(t, 6.0F) * (1.0F - rise(t - 17.0F, 4.0F));
				float heave = rise(t - 17.0F, 5.0F) * fall(t, 28.0F, 10.0F);
				this.neck.xRot += dig * 0.95F - heave * 0.55F;
				this.head.xRot += dig * 0.3F - heave * 0.3F;
				this.body.xRot += dig * 0.18F - heave * 0.18F;
				this.body.y += dig * 2.0F - heave * 1.5F;
				this.jaw.xRot += dig * 0.55F + heave * 0.4F;
				this.head.zRot += dig * Mth.sin(age * 2.0F) * 0.12F;
				this.neck.yRot += dig * Mth.sin(age * 1.3F) * 0.1F;
				this.legRight.xRot -= dig * 0.25F;
				this.legLeft.xRot += dig * 0.3F;
				this.shinLeft.xRot += dig * 0.4F;
				this.tail.xRot += dig * 0.25F - heave * 0.2F;
			}
			case Heavyfoot.BREATH -> {
				float draw = rise(t, 14.0F) * (1.0F - rise(t - 14.0F, 3.0F));
				float pour = rise(t - 14.0F, 3.0F) * fall(t, 44.0F, 6.0F);
				this.neck.xRot -= draw * 0.55F - pour * 0.15F;
				this.chest.y -= draw * 1.2F;
				this.body.xRot -= draw * 0.12F;
				this.jaw.xRot += draw * 0.45F + pour * 1.05F;
				this.head.zRot += pour * Mth.sin(age * 1.7F) * 0.05F;
				this.armRight.xRot -= draw * 0.4F;
				this.armLeft.xRot -= draw * 0.4F;
				this.tail.xRot += pour * 0.12F;
			}
			case Heavyfoot.QUAKE -> this.quake(t, age);
			default -> {
			}
		}
	}

	private void roar(final float t, final float age) {
		float p = rise(t, 10.0F) * fall(t, 32.0F, 8.0F);
		float shake = Mth.sin(age * 1.6F) * p;
		this.body.xRot -= p * 0.2F;
		this.body.y -= p * 1.2F;
		this.neck.xRot -= p * 0.42F;
		this.head.xRot -= p * 0.12F;
		this.jaw.xRot += p * 1.1F;
		this.head.zRot += shake * 0.07F;
		this.neck.yRot += shake * 0.04F;
		this.armRight.xRot -= p * 0.7F;
		this.armLeft.xRot -= p * 0.7F;
		this.armRight.zRot -= p * 0.5F;
		this.armLeft.zRot += p * 0.5F;
		this.legRight.xRot += p * 0.25F;
		this.legLeft.xRot -= p * 0.15F;
		this.tail.xRot += p * 0.35F;
		this.tailMid.xRot += p * 0.2F;
	}

	private void stunned(final float t, final float age) {
		float p = rise(t, 6.0F) * fall(t, 72.0F, 8.0F);
		float sway = Mth.sin(age * 0.3F) * p;
		this.body.y += p * 3.5F;
		this.body.zRot += sway * 0.08F;
		this.neck.xRot += p * 0.65F;
		this.head.zRot += sway * 0.18F;
		this.jaw.xRot += p * 0.45F;
		this.legRight.zRot -= p * 0.12F;
		this.legLeft.zRot += p * 0.12F;
		this.shinRight.xRot += p * 0.45F;
		this.shinLeft.xRot += p * 0.45F;
		this.legRight.xRot -= p * 0.3F;
		this.legLeft.xRot -= p * 0.3F;
		this.tail.xRot -= p * 0.3F;
		this.armRight.xRot += p * 0.4F;
		this.armLeft.xRot += p * 0.4F;
	}

	private void charge(final float t, final float age) {
		float wind = Heavyfoot.CHARGE_WIND;
		if (t < wind) {
			// the head dropped, a foot pawing the ground, the tail lifting
			float p = rise(t, 6.0F);
			this.neck.xRot += p * 0.4F;
			this.head.xRot += p * 0.12F;
			this.body.xRot += p * 0.08F;
			this.body.y += p * 1.5F;
			this.legRight.xRot += p * Mth.sin(t * 0.75F) * 0.55F;
			this.shinRight.xRot += p * Math.max(0.0F, Mth.sin(t * 0.75F)) * 0.6F;
			this.tail.xRot += p * 0.3F;
			this.jaw.xRot += p * 0.25F;
			return;
		}
		// a thundering run: long strides, the body pitching, the head low and the tail out straight behind
		float run = (t - wind) * 0.9F;
		this.stride(run, 1.0F, 0.8F);
		this.body.y += Math.abs(Mth.cos(run)) * 2.0F;
		this.body.xRot += 0.05F + Mth.sin(run * 2.0F) * 0.04F;
		this.neck.xRot += 0.24F;
		this.head.xRot += 0.06F;
		this.jaw.xRot += 0.3F + Mth.sin(age * 0.8F) * 0.05F;
		this.neck.yRot -= Mth.sin(run) * 0.08F;
		this.tail.xRot += 0.28F;
		this.tail.yRot += Mth.sin(run - 0.6F) * 0.1F;
		this.armRight.xRot += 0.5F;
		this.armLeft.xRot += 0.5F;
	}

	private void quake(final float t, final float age) {
		// three stamps, each foot lifted high and driven down, each harder than the last
		float rearAll = rise(t, 8.0F) * fall(t, Heavyfoot.QUAKE_AT[2] + 4.0F, 8.0F);
		this.neck.xRot -= rearAll * 0.4F;
		this.jaw.xRot += rearAll * 0.5F;
		this.armRight.xRot -= rearAll * 0.6F;
		this.armLeft.xRot -= rearAll * 0.6F;
		for (int i = 0; i < Heavyfoot.QUAKE_AT.length; i++) {
			float at = Heavyfoot.QUAKE_AT[i];
			float lift = rise(t - (at - 10.0F), 8.0F) * (1.0F - rise(t - (at - 2.0F), 2.0F));
			float land = rise(t - at, 1.0F) * fall(t, at + 2.0F, 6.0F);
			boolean right = i % 2 == 0;
			ModelPart leg = right ? this.legRight : this.legLeft;
			ModelPart shin = right ? this.shinRight : this.shinLeft;
			leg.xRot -= lift * 0.9F;
			shin.xRot += lift * 0.9F;
			this.body.zRot += (right ? -1.0F : 1.0F) * lift * 0.1F;
			this.body.xRot -= lift * 0.12F;
			this.body.y += land * (2.0F + i);
			this.head.zRot += land * Mth.sin(age * 2.4F) * 0.08F;
			this.tail.xRot += land * 0.25F;
		}
	}

	/** Lying down in its lair: legs folded under it, the jaw laid on the ground, the tail curled round, its sides rising. */
	private void sleep(final float age) {
		float breath = Mth.sin(age * 0.045F);
		this.body.y += 9.0F + breath * 0.5F;
		this.legRight.y += 8.0F;
		this.legLeft.y += 8.0F;
		this.legRight.xRot = -0.9F;
		this.legLeft.xRot = -0.9F;
		this.shinRight.xRot = 1.7F;
		this.shinLeft.xRot = 1.7F;
		this.neck.xRot += 0.35F;
		this.head.xRot += 0.15F;
		this.tail.yRot += 0.5F;
		this.tailMid.yRot += 0.45F;
		this.tailEnd.yRot += 0.4F;
		this.armRight.xRot = 0.6F;
		this.armLeft.xRot = 0.6F;
		this.chest.y += breath * 0.3F;
	}
}
