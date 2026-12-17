package life.shizune.mistinn.client.hunt;

import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.hunt.HuntBeast;
import life.shizune.mistinn.hunt.Swiftfang;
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
 * 迅牙類的模型: the body of the stormhide and its kin. A lean beast on four long legs: a deep chest with a ruff, a long
 * neck, a narrow head with two horns swept back, armour plates and spikes down the back, and a long tail with a brush.
 * The boxes between the GENERATED markers come from the swiftfang's model spec together with its 512x256 texture layout;
 * do not edit them by hand.
 * <p>
 * It trots with its head level and runs at a full stretch, the legs reaching far out front and behind. Every move shows
 * its windup: a crouch on the haunches before each pounce, the neck drawn back before it bites, the tail cocked before it
 * sweeps, and before it gathers its element it plants its legs wide with the plates of its back standing up. A broken
 * head loses its horns, a broken back its plates, a cut tail its brush.
 */
public class SwiftfangModel extends EntityModel<GreatBeastRenderState> {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(Mistinn.id("swiftfang"), "main");

	private final ModelPart body;
	private final ModelPart neck;
	private final ModelPart head;
	private final ModelPart jaw;
	private final ModelPart horns;
	private final ModelPart plates;
	private final ModelPart tail;
	private final ModelPart tailMid;
	private final ModelPart tailEnd;
	private final ModelPart frontRight;
	private final ModelPart frontRightShin;
	private final ModelPart frontLeft;
	private final ModelPart frontLeftShin;
	private final ModelPart backRight;
	private final ModelPart backRightShin;
	private final ModelPart backLeft;
	private final ModelPart backLeftShin;

	public SwiftfangModel(final ModelPart root) {
		super(root);
		this.body = root.getChild("body");
		this.neck = this.body.getChild("neck");
		this.head = this.neck.getChild("head");
		this.jaw = this.head.getChild("jaw");
		this.horns = this.head.getChild("horns");
		this.plates = this.body.getChild("plates");
		this.tail = this.body.getChild("tail");
		this.tailMid = this.tail.getChild("tail_mid");
		this.tailEnd = this.tailMid.getChild("tail_end");
		this.frontRight = root.getChild("leg_front_right");
		this.frontRightShin = this.frontRight.getChild("shin_front_right");
		this.frontLeft = root.getChild("leg_front_left");
		this.frontLeftShin = this.frontLeft.getChild("shin_front_left");
		this.backRight = root.getChild("leg_back_right");
		this.backRightShin = this.backRight.getChild("shin_back_right");
		this.backLeft = root.getChild("leg_back_left");
		this.backLeftShin = this.backLeft.getChild("shin_back_left");
	}

	/** The swiftfang's boxes and their place on the texture. */
	public static LayerDefinition createBodyLayer() {
		// BEGIN GENERATED LAYER
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
			// torso
			.texOffs(0, 0).addBox(-6.0F, -5.0F, -15.0F, 12.0F, 10.0F, 28.0F)
			// ruff
			.texOffs(240, 0).addBox(-6.5F, -4.75F, -16.0F, 13.0F, 11.0F, 7.0F, new CubeDeformation(0.05F)),
			PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
			// neck_box
			.texOffs(143, 0).addBox(-3.5F, -4.0F, -10.0F, 7.0F, 7.0F, 12.0F)
			// neck_mane
			.texOffs(152, 39).addBox(-1.0F, -6.0F, -8.0F, 2.0F, 2.0F, 9.0F),
			PartPose.offsetAndRotation(0.0F, -2.0F, -14.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
			// skull
			.texOffs(320, 0).addBox(-4.5F, -3.0F, -10.0F, 9.0F, 7.0F, 10.0F)
			// snout
			.texOffs(127, 39).addBox(-3.0F, -1.25F, -16.0F, 6.0F, 5.0F, 6.0F)
			// teeth_l
			.texOffs(393, 39).addBox(-3.25F, 3.5F, -15.75F, 2.0F, 1.0F, 6.0F, new CubeDeformation(0.02F))
			// teeth_r
			.texOffs(410, 39).addBox(1.25F, 3.5F, -15.75F, 2.0F, 1.0F, 6.0F, new CubeDeformation(0.02F)),
			PartPose.offsetAndRotation(0.0F, -2.0F, -8.0F, 0.0F, 0.0F, 0.0F));
		head.addOrReplaceChild("jaw", CubeListBuilder.create()
			// jaw_box
			.texOffs(359, 0).addBox(-3.0F, 0.75F, -11.0F, 6.0F, 3.0F, 12.0F),
			PartPose.offsetAndRotation(0.0F, 3.0F, -4.0F, 0.0F, 0.0F, 0.0F));
		head.addOrReplaceChild("horns", CubeListBuilder.create()
			// horn_l
			.texOffs(427, 0).addBox(-4.0F, -1.0F, -2.0F, 2.0F, 2.0F, 12.0F)
			// horn_r
			.texOffs(456, 0).addBox(2.0F, -1.0F, -2.0F, 2.0F, 2.0F, 12.0F)
			// horn_tip_l
			.texOffs(440, 39).addBox(-3.5F, -3.0F, 9.0F, 1.0F, 3.0F, 3.0F)
			// horn_tip_r
			.texOffs(449, 39).addBox(2.5F, -3.0F, 9.0F, 1.0F, 3.0F, 3.0F),
			PartPose.offsetAndRotation(0.0F, -3.0F, -2.0F, 0.0F, 0.0F, 0.0F));
		body.addOrReplaceChild("plates", CubeListBuilder.create()
			// plate_1
			.texOffs(198, 39).addBox(-5.0F, -2.0F, -12.0F, 10.0F, 2.0F, 8.0F)
			// plate_2
			.texOffs(63, 39).addBox(-5.0F, -2.75F, -3.0F, 10.0F, 3.0F, 8.0F)
			// plate_3
			.texOffs(351, 39).addBox(-4.0F, -1.75F, 6.0F, 8.0F, 2.0F, 6.0F)
			// spike_1
			.texOffs(427, 39).addBox(-1.0F, -5.0F, -10.0F, 2.0F, 3.0F, 4.0F)
			// spike_2
			.texOffs(380, 39).addBox(-1.0F, -6.25F, -1.0F, 2.0F, 4.0F, 4.0F),
			PartPose.offsetAndRotation(0.0F, -5.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
			// tail_1
			.texOffs(281, 0).addBox(-3.0F, -2.0F, 0.0F, 6.0F, 5.0F, 13.0F),
			PartPose.offsetAndRotation(0.0F, -2.0F, 13.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition tailMid = tail.addOrReplaceChild("tail_mid", CubeListBuilder.create()
			// tail_2
			.texOffs(396, 0).addBox(-2.0F, -2.0F, 0.0F, 4.0F, 4.0F, 11.0F),
			PartPose.offsetAndRotation(0.0F, 0.5F, 12.0F, 0.0F, 0.0F, 0.0F));
		tailMid.addOrReplaceChild("tail_end", CubeListBuilder.create()
			// tail_3
			.texOffs(175, 39).addBox(-1.5F, -1.5F, 0.0F, 3.0F, 3.0F, 8.0F)
			// brush
			.texOffs(100, 39).addBox(-3.0F, -2.0F, 5.0F, 6.0F, 4.0F, 7.0F),
			PartPose.offsetAndRotation(0.0F, 0.0F, 10.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition legFrontRight = root.addOrReplaceChild("leg_front_right", CubeListBuilder.create()
			// thigh_fr
			.texOffs(182, 0).addBox(-3.25F, -2.0F, -4.0F, 6.0F, 11.0F, 8.0F),
			PartPose.offsetAndRotation(-5.0F, 8.0F, -10.0F, 0.0F, 0.0F, 0.0F));
		legFrontRight.addOrReplaceChild("shin_front_right", CubeListBuilder.create()
			// shin_fr
			.texOffs(21, 39).addBox(-2.5F, -1.0F, -2.5F, 5.0F, 7.0F, 5.0F)
			// paw_fr
			.texOffs(235, 39).addBox(-3.0F, 6.0F, -5.0F, 6.0F, 2.0F, 8.0F),
			PartPose.offsetAndRotation(-0.25F, 8.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition legFrontLeft = root.addOrReplaceChild("leg_front_left", CubeListBuilder.create()
			// thigh_fl
			.texOffs(211, 0).addBox(-2.75F, -2.0F, -4.0F, 6.0F, 11.0F, 8.0F),
			PartPose.offsetAndRotation(5.0F, 8.0F, -10.0F, 0.0F, 0.0F, 0.0F));
		legFrontLeft.addOrReplaceChild("shin_front_left", CubeListBuilder.create()
			// shin_fl
			.texOffs(42, 39).addBox(-2.5F, -1.0F, -2.5F, 5.0F, 7.0F, 5.0F)
			// paw_fl
			.texOffs(264, 39).addBox(-3.0F, 6.0F, -5.0F, 6.0F, 2.0F, 8.0F),
			PartPose.offsetAndRotation(0.25F, 8.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition legBackRight = root.addOrReplaceChild("leg_back_right", CubeListBuilder.create()
			// thigh_br
			.texOffs(81, 0).addBox(-3.0F, -3.0F, -4.0F, 6.0F, 11.0F, 9.0F),
			PartPose.offsetAndRotation(-5.5F, 8.0F, 10.0F, 0.0F, 0.0F, 0.0F));
		legBackRight.addOrReplaceChild("shin_back_right", CubeListBuilder.create()
			// shin_br
			.texOffs(485, 0).addBox(-2.5F, -1.0F, -2.5F, 5.0F, 8.0F, 5.0F)
			// paw_br
			.texOffs(293, 39).addBox(-3.0F, 7.0F, -5.5F, 6.0F, 2.0F, 8.0F),
			PartPose.offsetAndRotation(0.25F, 7.0F, 2.5F, 0.0F, 0.0F, 0.0F));
		PartDefinition legBackLeft = root.addOrReplaceChild("leg_back_left", CubeListBuilder.create()
			// thigh_bl
			.texOffs(112, 0).addBox(-3.0F, -3.0F, -4.0F, 6.0F, 11.0F, 9.0F),
			PartPose.offsetAndRotation(5.5F, 8.0F, 10.0F, 0.0F, 0.0F, 0.0F));
		legBackLeft.addOrReplaceChild("shin_back_left", CubeListBuilder.create()
			// shin_bl
			.texOffs(0, 39).addBox(-2.5F, -1.0F, -2.5F, 5.0F, 8.0F, 5.0F)
			// paw_bl
			.texOffs(322, 39).addBox(-3.0F, 7.0F, -5.5F, 6.0F, 2.0F, 8.0F),
			PartPose.offsetAndRotation(-0.25F, 7.0F, 2.5F, 0.0F, 0.0F, 0.0F));
		return LayerDefinition.create(mesh, 512, 256);
		// END GENERATED LAYER
	}

	@Override
	public void setupAnim(final GreatBeastRenderState state) {
		super.setupAnim(state);
		this.horns.visible = !state.broken[0];
		this.plates.visible = !state.broken[1];
		this.tailEnd.visible = !state.broken[2];
		float age = state.ageInTicks;
		float t = state.moveAge;
		if (state.sleeping) {
			this.sleep(age);
			return;
		}
		this.neck.xRot -= 0.15F;
		this.tail.xRot += 0.15F;
		this.tailMid.xRot += 0.1F;
		float speed = Math.min(1.0F, state.walkAnimationSpeed * 1.2F);
		float phase = state.walkAnimationPos * 0.6F;
		this.gait(phase, speed, 0.5F + speed * 0.4F);
		this.body.y += Math.abs(Mth.cos(phase)) * 1.0F * speed;
		this.body.xRot += Mth.sin(phase * 2.0F) * 0.04F * speed;
		this.tail.yRot += Mth.sin(phase - 0.6F) * 0.15F * speed;
		float breath = Mth.sin(age * 0.08F);
		this.body.y += breath * 0.3F;
		this.tail.yRot += Mth.sin(age * 0.05F) * 0.08F;
		this.tailMid.yRot += Mth.sin(age * 0.05F - 0.8F) * 0.12F;
		this.tailEnd.yRot += Mth.sin(age * 0.05F - 1.6F) * 0.16F;
		this.neck.yRot += Mth.clamp(state.yRot, -50.0F, 50.0F) * Mth.DEG_TO_RAD * 0.5F;
		this.head.yRot += Mth.clamp(state.yRot, -50.0F, 50.0F) * Mth.DEG_TO_RAD * 0.3F;
		this.head.xRot += state.xRot * Mth.DEG_TO_RAD * 0.4F;
		if (state.angry) {
			// raging: the head low, the plates raised, the jaw working
			this.neck.xRot += 0.2F;
			this.plates.y -= 0.8F;
			this.jaw.xRot += 0.12F + Mth.sin(age * 0.7F) * 0.08F;
		}
		if (state.limping) {
			this.backLeftShin.xRot += 0.4F;
			this.backLeft.xRot -= 0.2F;
			this.body.zRot -= 0.05F;
		}
		this.pose(state.move, t, age);
		if (state.entrance != null) {
			this.body.zRot += state.joint("joints.body_z");
			this.neck.yRot += state.joint("joints.neck_y");
			this.head.yRot += state.joint("joints.head_y");
			this.horns.zRot += state.joint("joints.horns_z");
			this.plates.zRot += state.joint("joints.plates_z");
			this.tail.yRot += state.joint("joints.tail_y");
			this.tailMid.yRot += state.joint("joints.tailMid_y");
			this.tailEnd.yRot += state.joint("joints.tailEnd_y");
		}
	}

	/** The four legs through a stride at this phase, each front leg with the hind leg across from it. */
	private void gait(final float phase, final float speed, final float reach) {
		float right = Mth.sin(phase);
		this.frontRight.xRot += right * reach * speed;
		this.backLeft.xRot += right * reach * speed;
		this.frontLeft.xRot -= right * reach * speed;
		this.backRight.xRot -= right * reach * speed;
		this.frontRightShin.xRot -= Math.max(0.0F, Mth.sin(phase + 0.9F)) * reach * speed;
		this.frontLeftShin.xRot -= Math.max(0.0F, -Mth.sin(phase + 0.9F)) * reach * speed;
		this.backRightShin.xRot += Math.max(0.0F, Mth.sin(phase + 0.9F)) * reach * speed;
		this.backLeftShin.xRot += Math.max(0.0F, -Mth.sin(phase + 0.9F)) * reach * speed;
	}

	/** Every leg drawn up under it by this much, the body sinking toward the ground. */
	private void crouch(final float by) {
		this.body.y += by * 5.0F;
		this.frontRight.xRot += by * 0.5F;
		this.frontLeft.xRot += by * 0.5F;
		this.frontRightShin.xRot -= by * 0.9F;
		this.frontLeftShin.xRot -= by * 0.9F;
		this.backRight.xRot -= by * 0.6F;
		this.backLeft.xRot -= by * 0.6F;
		this.backRightShin.xRot += by * 1.0F;
		this.backLeftShin.xRot += by * 1.0F;
		this.frontRight.y += by * 3.0F;
		this.frontLeft.y += by * 3.0F;
		this.backRight.y += by * 3.0F;
		this.backLeft.y += by * 3.0F;
	}

	/** At full stretch in the air: front legs reaching far forward, hind legs thrown back. */
	private void stretch(final float by) {
		this.frontRight.xRot -= by * 1.1F;
		this.frontLeft.xRot -= by * 1.0F;
		this.backRight.xRot += by * 1.0F;
		this.backLeft.xRot += by * 1.1F;
		this.frontRightShin.xRot -= by * 0.3F;
		this.frontLeftShin.xRot -= by * 0.3F;
		this.tail.xRot -= by * 0.25F;
	}

	private void pose(final int move, final float t, final float age) {
		switch (move) {
			case HuntBeast.ROAR -> {
				float up = rise(t, 6.0F) * fall(t, HuntBeast.ROAR_TIME - 8.0F, 8.0F);
				float shake = Mth.sin(age * 1.9F) * 0.05F * up;
				this.crouch(up * 0.3F);
				this.body.xRot -= up * 0.12F;
				this.neck.xRot += up * 0.35F;
				this.head.xRot -= up * 0.2F + shake;
				this.jaw.xRot += up * 1.0F;
				this.plates.y -= up * 1.2F;
				this.tail.xRot -= up * 0.4F;
				this.tailEnd.yRot += shake * 4.0F;
			}
			case HuntBeast.STUNNED -> {
				float down = rise(t, 6.0F) * fall(t, 70.0F, 10.0F);
				this.crouch(down * 0.6F);
				this.neck.xRot += down * 0.5F;
				this.head.zRot += down * Mth.sin(age * 0.3F) * 0.25F;
				this.jaw.xRot += down * 0.4F;
				this.tail.xRot += down * 0.3F;
			}
			case Swiftfang.POUNCE -> {
				float c = t % Swiftfang.POUNCE_EACH;
				float coil = rise(c, Swiftfang.POUNCE_AT - 1.0F) * (1.0F - rise(c - Swiftfang.POUNCE_AT, 2.0F));
				float air = rise(c - Swiftfang.POUNCE_AT, 2.0F) * (1.0F - rise(c - Swiftfang.POUNCE_AT - Swiftfang.POUNCE_FLIGHT + 2.0F, 2.0F));
				float land = rise(c - Swiftfang.POUNCE_AT - Swiftfang.POUNCE_FLIGHT + 1.0F, 1.5F) * fall(c, Swiftfang.POUNCE_EACH - 2.0F, 2.0F);
				this.crouch(coil * 0.8F + land * 0.5F);
				this.body.xRot += coil * 0.15F - air * 0.2F + land * 0.2F;
				this.neck.xRot += coil * 0.25F;
				this.stretch(air);
				this.jaw.xRot += air * 0.9F;
				this.frontRight.xRot -= land * 0.4F;
				this.frontLeft.xRot -= land * 0.4F;
			}
			case Swiftfang.BITE -> {
				float draw = rise(t, 7.0F) * (1.0F - rise(t - 7.0F, 2.0F));
				float lunge = rise(t - 7.0F, 2.5F) * fall(t, 12.0F, 5.0F);
				this.neck.xRot -= draw * 0.4F - lunge * 0.5F;
				this.neck.z += draw * 3.0F - lunge * 6.0F;
				this.jaw.xRot += rise(t, 6.0F) * (1.0F - rise(t - 8.5F, 1.5F)) * 1.1F;
				this.crouch(draw * 0.3F);
				this.body.xRot += lunge * 0.1F;
			}
			case Swiftfang.SWEEP -> {
				float cock = rise(t, 6.0F) * (1.0F - rise(t - 6.0F, 3.0F));
				float whip = rise(t - 6.0F, 4.0F) * fall(t, 16.0F, 6.0F);
				this.tail.yRot -= cock * 0.7F - whip * 0.4F;
				this.tailMid.yRot -= cock * 0.5F - whip * 0.6F;
				this.tailEnd.yRot -= cock * 0.4F - whip * 0.8F;
				this.neck.yRot += cock * 0.4F - whip * 0.3F;
				this.body.zRot -= cock * 0.08F - whip * 0.12F;
				this.crouch(whip * 0.3F);
			}
			case Swiftfang.DASH -> {
				float wind = Swiftfang.DASH_WIND;
				float coil = rise(t, wind * 0.7F) * (1.0F - rise(t - wind, 2.0F));
				float run = rise(t - wind, 2.0F) * fall(t, Swiftfang.DASH_TIME - 5.0F, 5.0F);
				this.crouch(coil * 0.7F);
				this.neck.xRot += coil * 0.3F + run * 0.3F;
				this.head.xRot -= run * 0.2F;
				this.gait(t * 0.9F, run, 1.0F);
				this.body.y += Math.abs(Mth.cos(t * 0.9F)) * 2.0F * run;
				this.tail.xRot -= run * 0.3F;
			}
			case Swiftfang.GATHER -> {
				// legs planted wide, plates standing up, the element drawn in until its whole body jolts
				float plant = rise(t, 8.0F) * fall(t, Swiftfang.GATHER_TIME - 6.0F, 6.0F);
				float jolt = rise(t - Swiftfang.GATHER_TIME + 7.0F, 1.0F) * fall(t, Swiftfang.GATHER_TIME - 5.0F, 4.0F);
				float tremble = Mth.sin(age * 2.4F) * 0.03F * plant;
				this.crouch(plant * 0.4F);
				this.frontRight.zRot -= plant * 0.25F;
				this.frontLeft.zRot += plant * 0.25F;
				this.backRight.zRot -= plant * 0.2F;
				this.backLeft.zRot += plant * 0.2F;
				this.neck.xRot += plant * 0.45F - jolt * 0.8F;
				this.head.xRot += tremble;
				this.plates.y -= plant * 2.0F + jolt * 1.5F;
				this.tail.xRot -= plant * 0.5F;
				this.tailMid.xRot -= plant * 0.2F;
				this.jaw.xRot += plant * 0.4F + jolt * 0.8F;
				this.body.zRot += tremble;
			}
			case Swiftfang.NOVA -> {
				float coil = rise(t, Swiftfang.NOVA_AT - 2.0F) * (1.0F - rise(t - Swiftfang.NOVA_AT, 1.5F));
				float burst = rise(t - Swiftfang.NOVA_AT, 1.5F) * fall(t, Swiftfang.NOVA_TIME - 6.0F, 6.0F);
				this.crouch(coil * 0.9F);
				this.neck.xRot += coil * 0.5F - burst * 0.9F;
				this.plates.y -= coil * 2.0F + burst * 2.5F;
				this.jaw.xRot += burst * 1.1F;
				this.frontRight.zRot -= burst * 0.4F;
				this.frontLeft.zRot += burst * 0.4F;
				this.backRight.zRot -= burst * 0.3F;
				this.backLeft.zRot += burst * 0.3F;
				this.tail.xRot -= burst * 0.6F;
				this.body.y -= burst * 1.5F;
			}
			default -> {
			}
		}
	}

	private void sleep(final float age) {
		float breath = Mth.sin(age * 0.045F);
		this.crouch(1.2F);
		this.body.y += breath * 0.4F;
		this.neck.xRot += 0.4F;
		this.neck.yRot += 0.8F;
		this.head.yRot += 0.3F;
		this.tail.yRot += 0.7F;
		this.tailMid.yRot += 0.6F;
		this.tailEnd.yRot += 0.5F;
	}
}
