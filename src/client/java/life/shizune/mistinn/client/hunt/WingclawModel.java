package life.shizune.mistinn.client.hunt;

import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.hunt.HuntBeast;
import life.shizune.mistinn.hunt.Wingclaw;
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
 * 翼爪類的模型: the body of the scorchwing and its kin. A wyvern on two hind legs, a long neck and a narrow horned head,
 * spines down the back, a long tail ending in a flat blade, and two great wings: an arm and a forearm with a membrane
 * between each and the body, and a claw at each wrist. The boxes between the GENERATED markers come from the wingclaw's
 * model spec together with its 512x256 texture layout; do not edit them by hand.
 * <p>
 * On the ground its wings are folded down at its sides and it walks on them like forelegs, the wrists swinging with the
 * stride. Every move shows its windup: the neck drawn back before a bite or a spit, the body coiled before the tail whips
 * round, a crouch before it beats up into the air, and in the air the wings drawn high before each downstroke. Before a
 * dive it hangs with its wings half raised, then folds them tight and drops nose first with its talons forward. A broken
 * head loses its horns, torn wings their outer membranes, a cut tail its blade.
 */
public class WingclawModel extends EntityModel<GreatBeastRenderState> {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(Mistinn.id("wingclaw"), "main");

	/** How far the wings fold down at rest, and how far each forearm folds back along its arm, in radians. */
	private static final float FOLD = 1.35F;
	private static final float TUCK = 2.55F;

	private final ModelPart body;
	private final ModelPart neck;
	private final ModelPart head;
	private final ModelPart jaw;
	private final ModelPart horns;
	private final ModelPart wingRight;
	private final ModelPart wingRightTip;
	private final ModelPart webRight;
	private final ModelPart wingLeft;
	private final ModelPart wingLeftTip;
	private final ModelPart webLeft;
	private final ModelPart tail;
	private final ModelPart tailMid;
	private final ModelPart tailEnd;
	private final ModelPart legRight;
	private final ModelPart shinRight;
	private final ModelPart legLeft;
	private final ModelPart shinLeft;

	public WingclawModel(final ModelPart root) {
		super(root);
		this.body = root.getChild("body");
		this.neck = this.body.getChild("neck");
		this.head = this.neck.getChild("head");
		this.jaw = this.head.getChild("jaw");
		this.horns = this.head.getChild("horns");
		this.wingRight = this.body.getChild("wing_right");
		this.wingRightTip = this.wingRight.getChild("wing_right_tip");
		this.webRight = this.wingRightTip.getChild("web_right");
		this.wingLeft = this.body.getChild("wing_left");
		this.wingLeftTip = this.wingLeft.getChild("wing_left_tip");
		this.webLeft = this.wingLeftTip.getChild("web_left");
		this.tail = this.body.getChild("tail");
		this.tailMid = this.tail.getChild("tail_mid");
		this.tailEnd = this.tailMid.getChild("tail_end");
		this.legRight = root.getChild("leg_right");
		this.shinRight = this.legRight.getChild("shin_right");
		this.legLeft = root.getChild("leg_left");
		this.shinLeft = this.legLeft.getChild("shin_left");
	}

	/** The wingclaw's boxes and their place on the texture. */
	public static LayerDefinition createBodyLayer() {
		// BEGIN GENERATED LAYER
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
			// torso
			.texOffs(0, 0).addBox(-7.0F, -5.0F, -12.0F, 14.0F, 11.0F, 21.0F)
			// belly
			.texOffs(169, 33).addBox(-5.5F, 5.75F, -8.0F, 11.0F, 2.0F, 14.0F)
			// spine_1
			.texOffs(175, 52).addBox(-1.0F, -8.0F, -10.0F, 2.0F, 3.0F, 5.0F)
			// spine_2
			.texOffs(122, 52).addBox(-1.0F, -9.0F, -3.0F, 2.0F, 4.0F, 5.0F)
			// spine_3
			.texOffs(276, 52).addBox(-1.0F, -7.0F, 4.0F, 2.0F, 2.0F, 4.0F),
			PartPose.offsetAndRotation(0.0F, 4.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
			// neck_box
			.texOffs(188, 0).addBox(-4.0F, -4.25F, -11.0F, 8.0F, 8.0F, 12.0F)
			// neck_spine
			.texOffs(64, 52).addBox(-1.0F, -6.0F, -9.0F, 2.0F, 2.0F, 8.0F),
			PartPose.offsetAndRotation(0.0F, -2.0F, -11.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
			// skull
			.texOffs(424, 0).addBox(-5.0F, -4.0F, -12.0F, 10.0F, 7.0F, 12.0F)
			// snout
			.texOffs(369, 33).addBox(-3.5F, -2.25F, -19.0F, 7.0F, 5.0F, 7.0F)
			// teeth_l
			.texOffs(137, 52).addBox(1.75F, 2.5F, -18.75F, 2.0F, 1.0F, 7.0F, new CubeDeformation(0.02F))
			// teeth_r
			.texOffs(156, 52).addBox(-3.75F, 2.5F, -18.75F, 2.0F, 1.0F, 7.0F, new CubeDeformation(0.02F)),
			PartPose.offsetAndRotation(0.0F, -2.0F, -10.0F, 0.0F, 0.0F, 0.0F));
		head.addOrReplaceChild("jaw", CubeListBuilder.create()
			// jaw_box
			.texOffs(375, 0).addBox(-4.0F, 1.0F, -15.0F, 8.0F, 3.0F, 16.0F),
			PartPose.offsetAndRotation(0.0F, 2.0F, -3.0F, 0.0F, 0.0F, 0.0F));
		head.addOrReplaceChild("horns", CubeListBuilder.create()
			// horn_l
			.texOffs(249, 33).addBox(3.0F, -2.0F, -1.0F, 2.0F, 2.0F, 11.0F)
			// horn_r
			.texOffs(276, 33).addBox(-5.0F, -2.0F, -1.0F, 2.0F, 2.0F, 11.0F)
			// crest
			.texOffs(43, 52).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 3.0F, 8.0F),
			PartPose.offsetAndRotation(0.0F, -3.0F, -5.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition wingRight = body.addOrReplaceChild("wing_right", CubeListBuilder.create()
			// arm_r
			.texOffs(190, 52).addBox(-17.0F, -1.5F, -2.0F, 17.0F, 3.0F, 4.0F)
			// membrane_r
			.texOffs(229, 0).addBox(-17.0F, 0.5F, 2.0F, 17.0F, 0.0F, 19.0F),
			PartPose.offsetAndRotation(-7.0F, -3.0F, -7.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition wingRightTip = wingRight.addOrReplaceChild("wing_right_tip", CubeListBuilder.create()
			// fore_r
			.texOffs(315, 52).addBox(-22.0F, -1.0F, -1.75F, 22.0F, 2.0F, 3.0F)
			// claw_r
			.texOffs(289, 52).addBox(-2.0F, 0.25F, -3.0F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.02F)),
			PartPose.offsetAndRotation(-17.0F, 0.5F, 0.0F, 0.0F, 0.0F, 0.0F));
		wingRightTip.addOrReplaceChild("web_right", CubeListBuilder.create()
			// membrane_tip_r
			.texOffs(0, 33).addBox(-14.0F, 0.0F, 1.0F, 14.0F, 0.0F, 18.0F)
			// membrane_end_r
			.texOffs(436, 33).addBox(-24.0F, 0.0F, 1.0F, 10.0F, 0.0F, 11.0F),
			PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition wingLeft = body.addOrReplaceChild("wing_left", CubeListBuilder.create()
			// arm_l
			.texOffs(233, 52).addBox(0.0F, -1.5F, -2.0F, 17.0F, 3.0F, 4.0F)
			// membrane_l
			.texOffs(302, 0).addBox(0.0F, 0.5F, 2.0F, 17.0F, 0.0F, 19.0F),
			PartPose.offsetAndRotation(7.0F, -3.0F, -7.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition wingLeftTip = wingLeft.addOrReplaceChild("wing_left_tip", CubeListBuilder.create()
			// fore_l
			.texOffs(366, 52).addBox(0.0F, -1.0F, -1.75F, 22.0F, 2.0F, 3.0F)
			// claw_l
			.texOffs(302, 52).addBox(-1.0F, 0.25F, -3.0F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.02F)),
			PartPose.offsetAndRotation(17.0F, 0.5F, 0.0F, 0.0F, 0.0F, 0.0F));
		wingLeftTip.addOrReplaceChild("web_left", CubeListBuilder.create()
			// membrane_tip_l
			.texOffs(65, 33).addBox(0.0F, 0.0F, 1.0F, 14.0F, 0.0F, 18.0F)
			// membrane_end_l
			.texOffs(0, 52).addBox(14.0F, 0.0F, 1.0F, 10.0F, 0.0F, 11.0F),
			PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
			// tail_1
			.texOffs(71, 0).addBox(-4.5F, -3.25F, 0.0F, 9.0F, 8.0F, 14.0F),
			PartPose.offsetAndRotation(0.0F, -1.0F, 8.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition tailMid = tail.addOrReplaceChild("tail_mid", CubeListBuilder.create()
			// tail_2
			.texOffs(130, 33).addBox(-3.0F, -2.5F, 0.0F, 6.0F, 5.0F, 13.0F),
			PartPose.offsetAndRotation(0.0F, 1.0F, 13.0F, 0.0F, 0.0F, 0.0F));
		tailMid.addOrReplaceChild("tail_end", CubeListBuilder.create()
			// tail_3
			.texOffs(220, 33).addBox(-2.0F, -1.5F, 0.0F, 4.0F, 3.0F, 10.0F)
			// blade
			.texOffs(85, 52).addBox(-5.0F, -0.5F, 6.0F, 10.0F, 1.0F, 8.0F),
			PartPose.offsetAndRotation(0.0F, 0.5F, 12.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition legRight = root.addOrReplaceChild("leg_right", CubeListBuilder.create()
			// thigh_r
			.texOffs(118, 0).addBox(-4.0F, -3.0F, -5.0F, 7.0F, 12.0F, 10.0F),
			PartPose.offsetAndRotation(-5.0F, 6.0F, 4.0F, 0.0F, 0.0F, 0.0F));
		legRight.addOrReplaceChild("shin_right", CubeListBuilder.create()
			// shin_r
			.texOffs(398, 33).addBox(-2.0F, -1.0F, -3.0F, 4.0F, 7.0F, 5.0F)
			// foot_r
			.texOffs(303, 33).addBox(-3.5F, 6.0F, -9.0F, 7.0F, 3.0F, 9.0F)
			// talons_r
			.texOffs(417, 52).addBox(-3.0F, 7.0F, -11.0F, 6.0F, 2.0F, 2.0F, new CubeDeformation(0.02F)),
			PartPose.offsetAndRotation(-0.5F, 9.0F, 2.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition legLeft = root.addOrReplaceChild("leg_left", CubeListBuilder.create()
			// thigh_l
			.texOffs(153, 0).addBox(-3.0F, -3.0F, -5.0F, 7.0F, 12.0F, 10.0F),
			PartPose.offsetAndRotation(5.0F, 6.0F, 4.0F, 0.0F, 0.0F, 0.0F));
		legLeft.addOrReplaceChild("shin_left", CubeListBuilder.create()
			// shin_l
			.texOffs(417, 33).addBox(-2.0F, -1.0F, -3.0F, 4.0F, 7.0F, 5.0F)
			// foot_l
			.texOffs(336, 33).addBox(-3.5F, 6.0F, -9.0F, 7.0F, 3.0F, 9.0F)
			// talons_l
			.texOffs(434, 52).addBox(-3.0F, 7.0F, -11.0F, 6.0F, 2.0F, 2.0F, new CubeDeformation(0.02F)),
			PartPose.offsetAndRotation(0.5F, 9.0F, 2.0F, 0.0F, 0.0F, 0.0F));
		return LayerDefinition.create(mesh, 512, 256);
		// END GENERATED LAYER
	}

	@Override
	public void setupAnim(final GreatBeastRenderState state) {
		super.setupAnim(state);
		this.horns.visible = !state.broken[0];
		this.webRight.visible = !state.broken[1];
		this.webLeft.visible = !state.broken[1];
		this.tailEnd.visible = !state.broken[2];
		float age = state.ageInTicks;
		float t = state.moveAge;
		if (state.sleeping) {
			this.sleep(age);
			return;
		}
		boolean flying = Wingclaw.aloft(state.move);
		if (!flying) {
			this.ground(state, age);
		}
		this.neck.yRot += Mth.clamp(state.yRot, -50.0F, 50.0F) * Mth.DEG_TO_RAD * 0.5F;
		this.head.yRot += Mth.clamp(state.yRot, -50.0F, 50.0F) * Mth.DEG_TO_RAD * 0.3F;
		this.head.xRot += state.xRot * Mth.DEG_TO_RAD * 0.4F;
		if (state.angry) {
			// raging: the neck low and weaving, the jaw working, the wings held a little open
			this.neck.xRot += 0.1F;
			this.neck.yRot += Mth.sin(age * 0.18F) * 0.1F;
			this.jaw.xRot += 0.12F + Mth.sin(age * 0.6F) * 0.08F;
			if (!flying) {
				this.spread(0.18F, 0.25F);
			}
		}
		if (state.limping && !flying) {
			this.shinLeft.xRot += 0.4F;
			this.legLeft.xRot -= 0.2F;
			this.body.zRot -= 0.06F;
		}
		this.pose(state.move, t, age);
		if (state.entrance != null) {
			this.wingRight.zRot += state.joint("joints.wingRight_z");
			this.wingLeft.zRot += state.joint("joints.wingLeft_z");
			this.wingRightTip.yRot += state.joint("joints.wingRightTip_y");
			this.wingLeftTip.yRot += state.joint("joints.wingLeftTip_y");
			this.neck.xRot += state.joint("joints.neck_x");
			this.head.xRot += state.joint("joints.head_x");
			this.tail.yRot += state.joint("joints.tail_y");
			this.tailMid.yRot += state.joint("joints.tailMid_y");
			this.tailEnd.yRot += state.joint("joints.tailEnd_y");
		}
	}

	/** On the ground: wings folded down as forelegs, the stride, breathing, the tail never quite still. */
	private void ground(final GreatBeastRenderState state, final float age) {
		this.wingRight.zRot -= FOLD;
		this.wingLeft.zRot += FOLD;
		this.wingRightTip.yRot += TUCK;
		this.wingLeftTip.yRot -= TUCK;
		this.body.xRot += 0.12F;
		this.neck.xRot -= 0.3F;
		this.head.xRot += 0.2F;
		this.tail.xRot -= 0.12F;
		this.tailMid.xRot += 0.05F;
		float speed = Math.min(1.0F, state.walkAnimationSpeed * 1.4F);
		float phase = state.walkAnimationPos * 0.55F;
		this.stride(phase, speed, 0.6F);
		this.body.y += Math.abs(Mth.cos(phase)) * 1.1F * speed;
		this.neck.yRot -= Mth.sin(phase) * 0.08F * speed;
		this.tail.yRot += Mth.sin(phase - 0.6F) * 0.16F * speed;
		this.tailMid.yRot += Mth.sin(phase - 1.2F) * 0.2F * speed;
		float breath = Mth.sin(age * 0.06F);
		this.body.y += breath * 0.35F;
		this.wingRight.zRot -= breath * 0.03F;
		this.wingLeft.zRot += breath * 0.03F;
		this.tail.yRot += Mth.sin(age * 0.04F) * 0.08F;
		this.tailMid.yRot += Mth.sin(age * 0.04F - 0.8F) * 0.1F;
		this.tailEnd.yRot += Mth.sin(age * 0.04F - 1.6F) * 0.14F;
	}

	/** The legs and the folded wings through a stride at this phase, each wing with the leg across from it. */
	private void stride(final float phase, final float speed, final float reach) {
		float right = Mth.sin(phase);
		this.legRight.xRot += right * reach * speed;
		this.legLeft.xRot -= right * reach * speed;
		this.shinRight.xRot += Math.max(0.0F, -Mth.sin(phase + 0.9F)) * reach * 1.2F * speed;
		this.shinLeft.xRot += Math.max(0.0F, -Mth.sin(phase + Mth.PI + 0.9F)) * reach * 1.2F * speed;
		this.wingRight.xRot -= right * reach * 0.7F * speed;
		this.wingLeft.xRot += right * reach * 0.7F * speed;
	}

	/** Opens the folded wings by this much (0 folded, 1 spread flat), the forearms by that much. */
	private void spread(final float arms, final float hands) {
		this.wingRight.zRot += FOLD * arms;
		this.wingLeft.zRot -= FOLD * arms;
		this.wingRightTip.yRot -= TUCK * hands;
		this.wingLeftTip.yRot += TUCK * hands;
	}

	/** Wings spread and beating, high on the upstroke and swept down past level, the forearms lagging behind the arms. */
	private void beat(final float phase, final float depth) {
		float stroke = Mth.sin(phase);
		float lag = Mth.sin(phase - 0.8F);
		this.wingRight.zRot += stroke * depth + 0.1F;
		this.wingLeft.zRot -= stroke * depth + 0.1F;
		this.wingRightTip.zRot += lag * depth * 0.6F;
		this.wingLeftTip.zRot -= lag * depth * 0.6F;
		this.body.y -= stroke * 1.2F * depth;
	}

	/** Legs hanging under it in the air, the talons forward and half closed. */
	private void dangle(final float reach) {
		this.legRight.xRot -= 0.5F * reach;
		this.legLeft.xRot -= 0.4F * reach;
		this.shinRight.xRot += 0.7F * reach;
		this.shinLeft.xRot += 0.8F * reach;
	}

	private void pose(final int move, final float t, final float age) {
		switch (move) {
			case HuntBeast.ROAR -> this.roar(t, age);
			case HuntBeast.STUNNED -> {
				float down = rise(t, 6.0F) * fall(t, 70.0F, 10.0F);
				this.neck.xRot += down * 0.6F;
				this.head.zRot += down * Mth.sin(age * 0.3F) * 0.2F;
				this.jaw.xRot += down * 0.4F;
				this.body.y += down * 3.0F;
				this.wingRight.zRot += down * 0.3F;
				this.wingLeft.zRot -= down * 0.3F;
				this.tail.xRot += down * 0.25F;
			}
			case Wingclaw.BITE -> {
				float draw = rise(t, 7.0F) * (1.0F - rise(t - 7.0F, 2.0F));
				float lunge = rise(t - 7.0F, 3.0F) * fall(t, 13.0F, 6.0F);
				float open = rise(t, 6.0F) * (1.0F - rise(t - 9.0F, 1.5F));
				this.neck.xRot -= draw * 0.5F - lunge * 0.55F;
				this.neck.z += draw * 3.0F - lunge * 7.0F;
				this.head.xRot -= draw * 0.2F;
				this.jaw.xRot += open * 1.1F;
				this.body.xRot += lunge * 0.12F;
				this.spread(lunge * 0.2F, 0.0F);
				this.tail.xRot += lunge * 0.2F;
			}
			case Wingclaw.WHIP -> {
				// the body coils one way, the tail cocked, then whips the blade round through half a turn
				float coil = rise(t, 8.0F) * (1.0F - rise(t - 8.0F, 3.0F));
				float whip = rise(t - 8.0F, 4.0F) * fall(t, 20.0F, 7.0F);
				this.tail.yRot -= coil * 0.7F - whip * 0.4F;
				this.tailMid.yRot -= coil * 0.5F - whip * 0.55F;
				this.tailEnd.yRot -= coil * 0.4F - whip * 0.7F;
				this.tail.xRot += whip * 0.25F;
				this.neck.yRot += coil * 0.5F - whip * 0.3F;
				this.body.zRot -= coil * 0.1F - whip * 0.15F;
				this.spread(whip * 0.35F, whip * 0.3F);
				this.body.y += whip * 1.5F;
			}
			case Wingclaw.CHARGE -> this.charge(t, age);
			case Wingclaw.SPIT -> {
				// it rears, the neck drawn far back and the glow in its throat, then thrusts the head out as the orb leaves
				float rear = rise(t, Wingclaw.SPIT_AT - 2.0F) * (1.0F - rise(t - Wingclaw.SPIT_AT + 2.0F, 3.0F));
				float spit = rise(t - Wingclaw.SPIT_AT + 2.0F, 3.0F) * fall(t, Wingclaw.SPIT_AT + 6.0F, 6.0F);
				this.body.xRot -= rear * 0.3F - spit * 0.15F;
				this.body.y -= rear * 2.0F;
				this.neck.xRot -= rear * 0.75F - spit * 0.9F;
				this.neck.z += rear * 2.0F - spit * 5.0F;
				this.head.xRot += rear * 0.25F;
				this.jaw.xRot += rear * 0.5F + spit * 0.9F;
				this.spread(rear * 0.45F + spit * 0.2F, rear * 0.5F);
				this.legRight.xRot += rear * 0.25F;
				this.legLeft.xRot += rear * 0.25F;
				this.tail.xRot += rear * 0.25F;
			}
			case Wingclaw.SWEEP -> {
				// the head low along the ground, jaws wide, the breath swept from side to side
				float low = rise(t, Wingclaw.SWEEP_FROM) * fall(t, Wingclaw.SWEEP_TIME - 6.0F, 6.0F);
				this.neck.xRot += low * 0.55F;
				this.neck.z -= low * 3.0F;
				this.head.xRot -= low * 0.4F;
				this.jaw.xRot += low * 1.0F;
				this.body.xRot += low * 0.15F;
				this.body.y += low * 1.5F;
				this.spread(low * 0.35F, low * 0.2F);
				this.legRight.xRot -= low * 0.3F;
				this.legLeft.xRot += low * 0.3F;
			}
			case Wingclaw.TAKEOFF -> {
				// a deep crouch, wings flung high, then the first great downstrokes
				float crouch = rise(t, 7.0F) * (1.0F - rise(t - 7.0F, 2.0F));
				float up = rise(t - 6.0F, 4.0F);
				this.body.y += crouch * 5.0F;
				this.legRight.xRot -= crouch * 0.6F;
				this.legLeft.xRot -= crouch * 0.6F;
				this.shinRight.xRot += crouch * 1.0F;
				this.shinLeft.xRot += crouch * 1.0F;
				this.neck.xRot -= crouch * 0.3F + up * 0.2F;
				this.wingRight.zRot -= FOLD * (1.0F - up);
				this.wingLeft.zRot += FOLD * (1.0F - up);
				this.wingRightTip.yRot += TUCK * (1.0F - up);
				this.wingLeftTip.yRot -= TUCK * (1.0F - up);
				this.wingRight.zRot += crouch * 1.2F;
				this.wingLeft.zRot -= crouch * 1.2F;
				this.beat((t - 8.0F) * 0.42F, up * 0.85F);
				this.dangle(up);
				this.body.xRot -= up * 0.25F;
			}
			case Wingclaw.HOVER -> {
				this.beat(age * 0.3F, 0.75F);
				this.dangle(1.0F);
				this.body.xRot -= 0.3F;
				this.neck.xRot += 0.35F;
				this.head.xRot += 0.15F;
				this.tail.xRot += 0.2F;
				this.tailMid.xRot += Mth.sin(age * 0.15F) * 0.1F;
				// it spits from the air: the neck back, then out, each time it does
				float c = t % Wingclaw.HOVER_SPIT;
				float rear = rise(c, Wingclaw.HOVER_SPIT - 6.0F) * (1.0F - rise(c - Wingclaw.HOVER_SPIT + 3.0F, 2.0F));
				this.neck.xRot -= rear * 0.5F;
				this.jaw.xRot += rear * 0.8F;
			}
			case Wingclaw.DIVE -> {
				// hung with wings half raised, then folded tight and dropping nose first, talons out
				float hang = 1.0F - rise(t - Wingclaw.DIVE_WIND + 3.0F, 3.0F);
				float drop = rise(t - Wingclaw.DIVE_WIND + 2.0F, 3.0F);
				this.beat(age * 0.18F, 0.4F * hang);
				this.wingRight.zRot += hang * 0.5F;
				this.wingLeft.zRot -= hang * 0.5F;
				this.body.xRot -= hang * 0.35F;
				this.neck.xRot -= hang * 0.3F;
				this.dangle(hang);
				// folded back along the body: arms swept back and up, the forearms tucked
				this.wingRight.yRot += drop * 1.1F;
				this.wingLeft.yRot -= drop * 1.1F;
				this.wingRight.zRot += drop * 0.35F;
				this.wingLeft.zRot -= drop * 0.35F;
				this.wingRightTip.yRot += drop * TUCK * 0.7F;
				this.wingLeftTip.yRot -= drop * TUCK * 0.7F;
				this.body.xRot += drop * 0.55F;
				this.neck.xRot -= drop * 0.2F;
				this.jaw.xRot += drop * 0.7F;
				this.legRight.xRot -= drop * 1.1F;
				this.legLeft.xRot -= drop * 1.1F;
				this.shinRight.xRot -= drop * 0.3F;
				this.shinLeft.xRot -= drop * 0.3F;
				this.tail.xRot -= drop * 0.25F;
			}
			case Wingclaw.LAND -> {
				// back-beating against the drop, legs reaching for the ground, then the wings folding as it settles
				float settle = rise(t, Wingclaw.LAND_TIME - 6.0F);
				this.beat(age * 0.34F, 0.8F * (1.0F - settle));
				this.wingRight.zRot -= FOLD * settle;
				this.wingLeft.zRot += FOLD * settle;
				this.wingRightTip.yRot += TUCK * settle;
				this.wingLeftTip.yRot -= TUCK * settle;
				this.body.xRot -= 0.45F * (1.0F - settle);
				this.legRight.xRot -= 0.6F * (1.0F - settle);
				this.legLeft.xRot -= 0.6F * (1.0F - settle);
				this.tail.xRot += 0.3F * (1.0F - settle);
			}
			default -> {
			}
		}
	}

	/** It rears up on its legs with wings flung wide and the neck thrown up, then roars forward along the ground. */
	private void roar(final float t, final float age) {
		float rear = rise(t, 8.0F) * fall(t, HuntBeast.ROAR_TIME - 8.0F, 8.0F);
		float shake = Mth.sin(age * 1.8F) * 0.04F * rear;
		this.body.xRot -= rear * 0.35F;
		this.body.y -= rear * 2.5F;
		this.neck.xRot -= rear * 0.2F;
		this.head.xRot += rear * 0.25F + shake;
		this.jaw.xRot += rear * 1.1F;
		this.spread(rear * 0.9F, rear * 0.85F);
		this.wingRight.zRot += rear * 0.35F + shake;
		this.wingLeft.zRot -= rear * 0.35F + shake;
		this.tail.xRot += rear * 0.3F;
		this.tailEnd.yRot += shake * 3.0F;
		this.legRight.xRot += rear * 0.2F;
		this.legLeft.xRot += rear * 0.2F;
	}

	/** Head low, wings striking the ground as forelegs at a gallop. */
	private void charge(final float t, final float age) {
		float wind = Wingclaw.CHARGE_WIND;
		float crouch = rise(t, wind * 0.6F) * (1.0F - rise(t - wind, 3.0F));
		float run = rise(t - wind, 3.0F) * fall(t, Wingclaw.CHARGE_TIME - 6.0F, 6.0F);
		this.body.y += crouch * 2.5F;
		this.neck.xRot += crouch * 0.3F + run * 0.4F;
		this.head.xRot -= run * 0.25F;
		this.jaw.xRot += run * 0.3F;
		this.body.xRot += run * 0.2F;
		float phase = t * 0.75F;
		this.stride(phase, run, 0.85F);
		this.body.y += Math.abs(Mth.cos(phase)) * 2.2F * run;
		this.tail.xRot += run * 0.2F;
		this.tail.yRot += Mth.sin(phase - 0.6F) * 0.2F * run;
	}

	private void sleep(final float age) {
		float breath = Mth.sin(age * 0.045F);
		this.wingRight.zRot -= FOLD;
		this.wingLeft.zRot += FOLD;
		this.wingRightTip.yRot += TUCK;
		this.wingLeftTip.yRot -= TUCK;
		this.body.y += 8.0F + breath * 0.5F;
		this.legRight.y += 7.0F;
		this.legLeft.y += 7.0F;
		this.legRight.xRot = -0.9F;
		this.legLeft.xRot = -0.9F;
		this.shinRight.xRot = 1.7F;
		this.shinLeft.xRot = 1.7F;
		this.neck.xRot += 0.5F;
		this.neck.yRot += 0.7F;
		this.head.xRot += 0.2F;
		this.tail.yRot += 0.6F;
		this.tailMid.yRot += 0.5F;
		this.tailEnd.yRot += 0.45F;
	}
}
