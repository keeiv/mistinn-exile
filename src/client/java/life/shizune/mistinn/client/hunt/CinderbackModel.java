package life.shizune.mistinn.client.hunt;

import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.hunt.Cinderback;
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
 * 燼脊獸的模型: a deep barrel body on four pillar legs, a short thick neck, a wedge skull with swept brow horns and a heavy
 * jaw, three vented plates down the spine, and a long tail of three segments ending in a clubbed knot. The boxes between
 * the GENERATED markers come from the cinderback's model spec together with its 256x128 texture layout; do not edit them
 * by hand.
 * <p>
 * It walks with a heavy rolling gait, diagonal legs together, the tail swinging behind. Every move shows its windup
 * plainly before it lands: the neck draws back before a bite, the tail cocks before a sweep, the head drops and a forefoot
 * paws before a charge, the head rears and the jaw opens before the embers come, and it crouches with its plates lifting
 * before its back goes. A broken head loses its horns, a broken back its plates, a cut tail its club.
 */
public class CinderbackModel extends EntityModel<GreatBeastRenderState> {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(Mistinn.id("cinderback"), "main");

	private final ModelPart body;
	private final ModelPart back;
	private final ModelPart neck;
	private final ModelPart head;
	private final ModelPart jaw;
	private final ModelPart horns;
	private final ModelPart tail;
	private final ModelPart tailMid;
	private final ModelPart tailEnd;
	private final ModelPart frontRight;
	private final ModelPart frontLeft;
	private final ModelPart hindRight;
	private final ModelPart hindLeft;

	public CinderbackModel(final ModelPart root) {
		super(root);
		this.body = root.getChild("body");
		this.back = this.body.getChild("back");
		this.neck = this.body.getChild("neck");
		this.head = this.neck.getChild("head");
		this.jaw = this.head.getChild("jaw");
		this.horns = this.head.getChild("horns");
		this.tail = this.body.getChild("tail");
		this.tailMid = this.tail.getChild("tail_mid");
		this.tailEnd = this.tailMid.getChild("tail_end");
		this.frontRight = root.getChild("leg_front_right");
		this.frontLeft = root.getChild("leg_front_left");
		this.hindRight = root.getChild("leg_hind_right");
		this.hindLeft = root.getChild("leg_hind_left");
	}

	/** The cinderback's boxes and their place on the texture. */
	public static LayerDefinition createBodyLayer() {
		// BEGIN GENERATED LAYER
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
			// torso
			.texOffs(0, 0).addBox(-10.0F, -8.0F, -12.0F, 20.0F, 13.0F, 24.0F)
			// hump
			.texOffs(158, 0).addBox(-11.0F, -10.0F, -15.5F, 22.0F, 9.0F, 10.0F)
			// belly
			.texOffs(89, 0).addBox(-8.0F, 5.0F, -9.0F, 16.0F, 2.0F, 18.0F)
			// haunch
			.texOffs(0, 58).addBox(-9.5F, -6.0F, 7.0F, 19.0F, 10.0F, 7.0F),
			PartPose.offsetAndRotation(0.0F, 10.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		body.addOrReplaceChild("back", CubeListBuilder.create()
			// plate_1
			.texOffs(103, 76).addBox(-6.0F, -6.0F, -11.0F, 12.0F, 6.0F, 7.0F)
			// plate_2
			.texOffs(142, 76).addBox(-5.0F, -7.0F, -3.0F, 10.0F, 7.0F, 6.0F)
			// plate_3
			.texOffs(175, 76).addBox(-4.0F, -4.0F, 4.0F, 8.0F, 4.0F, 6.0F)
			// vent_1
			.texOffs(21, 93).addBox(6.0F, -4.0F, -9.0F, 2.0F, 3.0F, 4.0F, new CubeDeformation(0.02F))
			// vent_2
			.texOffs(34, 93).addBox(-8.0F, -4.0F, -9.0F, 2.0F, 3.0F, 4.0F, new CubeDeformation(0.02F)),
			PartPose.offsetAndRotation(0.0F, -8.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
			// neck_box
			.texOffs(219, 58).addBox(-5.0F, -4.5F, -7.0F, 10.0F, 9.0F, 8.0F),
			PartPose.offsetAndRotation(0.0F, -3.0F, -12.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
			// skull
			.texOffs(105, 38).addBox(-6.0F, -4.0F, -10.0F, 12.0F, 8.0F, 10.0F)
			// snout
			.texOffs(204, 76).addBox(-4.0F, -1.0F, -15.0F, 8.0F, 5.0F, 5.0F),
			PartPose.offsetAndRotation(0.0F, 1.0F, -6.0F, 0.0F, 0.0F, 0.0F));
		head.addOrReplaceChild("jaw", CubeListBuilder.create()
			// jaw_box
			.texOffs(53, 58).addBox(-5.0F, 0.0F, -13.0F, 10.0F, 4.0F, 13.0F)
			// fang_l
			.texOffs(47, 93).addBox(1.5F, -0.5F, -12.5F, 2.0F, 1.0F, 2.0F, new CubeDeformation(0.02F))
			// fang_r
			.texOffs(56, 93).addBox(-3.5F, -0.5F, -12.5F, 2.0F, 1.0F, 2.0F, new CubeDeformation(0.02F)),
			PartPose.offsetAndRotation(0.0F, 4.0F, -1.0F, 0.0F, 0.0F, 0.0F));
		head.addOrReplaceChild("horns", CubeListBuilder.create()
			// horn_l
			.texOffs(231, 76).addBox(5.0F, -5.0F, -6.0F, 3.0F, 3.0F, 7.0F)
			// horn_r
			.texOffs(0, 93).addBox(-8.0F, -5.0F, -6.0F, 3.0F, 3.0F, 7.0F),
			PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
			// tail_1
			.texOffs(0, 38).addBox(-6.0F, -3.5F, 0.0F, 12.0F, 8.0F, 11.0F),
			PartPose.offsetAndRotation(0.0F, -3.0F, 12.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition tailMid = tail.addOrReplaceChild("tail_mid", CubeListBuilder.create()
			// tail_2
			.texOffs(150, 38).addBox(-5.0F, -4.0F, 0.0F, 10.0F, 7.0F, 11.0F),
			PartPose.offsetAndRotation(0.0F, 1.0F, 10.0F, 0.0F, 0.0F, 0.0F));
		tailMid.addOrReplaceChild("tail_end", CubeListBuilder.create()
			// tail_3
			.texOffs(70, 76).addBox(-4.0F, -4.5F, 0.0F, 8.0F, 6.0F, 8.0F)
			// club
			.texOffs(100, 58).addBox(-6.0F, -5.0F, 7.0F, 12.0F, 9.0F, 8.0F),
			PartPose.offsetAndRotation(0.0F, 1.0F, 10.0F, 0.0F, 0.0F, 0.0F));
		root.addOrReplaceChild("leg_front_right", CubeListBuilder.create()
			// upper_fr
			.texOffs(47, 38).addBox(-4.0F, -2.0F, -5.0F, 6.0F, 11.0F, 8.0F)
			// foot_fr
			.texOffs(141, 58).addBox(-5.0F, 9.0F, -6.0F, 8.0F, 6.0F, 11.0F),
			PartPose.offsetAndRotation(-10.0F, 9.0F, -8.0F, 0.0F, 0.0F, 0.0F));
		root.addOrReplaceChild("leg_front_left", CubeListBuilder.create()
			// upper_fl
			.texOffs(76, 38).addBox(-2.0F, -2.0F, -5.0F, 6.0F, 11.0F, 8.0F)
			// foot_fl
			.texOffs(180, 58).addBox(-3.0F, 9.0F, -6.0F, 8.0F, 6.0F, 11.0F),
			PartPose.offsetAndRotation(10.0F, 9.0F, -8.0F, 0.0F, 0.0F, 0.0F));
		root.addOrReplaceChild("leg_hind_right", CubeListBuilder.create()
			// upper_hr
			.texOffs(193, 38).addBox(-3.0F, -1.0F, -5.0F, 5.0F, 10.0F, 8.0F)
			// foot_hr
			.texOffs(0, 76).addBox(-4.0F, 9.0F, -5.0F, 7.0F, 6.0F, 10.0F),
			PartPose.offsetAndRotation(-9.0F, 9.0F, 8.0F, 0.0F, 0.0F, 0.0F));
		root.addOrReplaceChild("leg_hind_left", CubeListBuilder.create()
			// upper_hl
			.texOffs(220, 38).addBox(-2.0F, -1.0F, -5.0F, 5.0F, 10.0F, 8.0F)
			// foot_hl
			.texOffs(35, 76).addBox(-3.0F, 9.0F, -5.0F, 7.0F, 6.0F, 10.0F),
			PartPose.offsetAndRotation(9.0F, 9.0F, 8.0F, 0.0F, 0.0F, 0.0F));
		return LayerDefinition.create(mesh, 256, 128);
		// END GENERATED LAYER
	}

	@Override
	public void setupAnim(final GreatBeastRenderState state) {
		super.setupAnim(state);
		this.horns.visible = !state.broken[0];
		this.back.visible = !state.broken[1];
		this.tailEnd.visible = !state.broken[2];
		float age = state.ageInTicks;
		float t = state.moveAge;
		if (state.sleeping) {
			this.sleep(age);
			return;
		}
		// the heavy gait: diagonal pairs together, the body rolling a little side to side
		float speed = Math.min(1.0F, state.walkAnimationSpeed * 1.4F);
		float phase = state.walkAnimationPos * 0.55F;
		float swing = Mth.sin(phase) * 0.5F * speed;
		this.frontRight.xRot += swing;
		this.hindLeft.xRot += swing;
		this.frontLeft.xRot -= swing;
		this.hindRight.xRot -= swing;
		this.body.zRot += Mth.sin(phase) * 0.04F * speed;
		this.body.y += Math.abs(Mth.cos(phase)) * 0.8F * speed;
		this.tail.yRot += Mth.sin(phase - 0.6F) * 0.12F * speed;
		this.tailMid.yRot += Mth.sin(phase - 1.2F) * 0.16F * speed;
		// breathing, and the tail and head never quite still
		float breath = Mth.sin(age * 0.06F);
		this.body.y += breath * 0.3F;
		this.tail.yRot += Mth.sin(age * 0.04F) * 0.08F;
		this.tailMid.yRot += Mth.sin(age * 0.04F - 0.8F) * 0.1F;
		this.tailEnd.yRot += Mth.sin(age * 0.04F - 1.6F) * 0.12F;
		this.neck.yRot += Mth.clamp(state.yRot, -40.0F, 40.0F) * Mth.DEG_TO_RAD * 0.5F;
		this.head.yRot += Mth.clamp(state.yRot, -40.0F, 40.0F) * Mth.DEG_TO_RAD * 0.3F;
		this.head.xRot += state.xRot * Mth.DEG_TO_RAD * 0.5F;
		if (state.angry) {
			// raging: the head carried low, the jaw working
			this.neck.xRot += 0.12F;
			this.jaw.xRot += 0.12F + Mth.sin(age * 0.5F) * 0.06F;
		}
		if (state.limping) {
			this.hindRight.xRot = 0.35F;
			this.neck.xRot += 0.3F;
			this.tail.xRot += 0.2F;
		}
		this.pose(state.move, t, age);
		if (state.entrance != null) {
			this.back.xRot += state.joint("joints.back_x");
			this.neck.xRot += state.joint("joints.neck_x");
			this.head.xRot += state.joint("joints.head_x");
			this.horns.zRot += state.joint("joints.horns_z");
			this.jaw.xRot += state.joint("joints.jaw_x");
			this.tail.xRot += state.joint("joints.tail_x");
			this.tailMid.xRot += state.joint("joints.tailMid_x");
			this.tailEnd.xRot += state.joint("joints.tailEnd_x");
		}
	}

	private void pose(final int move, final float t, final float age) {
		switch (move) {
			case Cinderback.ROAR -> {
				float p = rise(t, 8.0F) * fall(t, 22.0F, 8.0F);
				this.body.xRot -= p * 0.18F;
				this.neck.xRot -= p * 0.7F;
				this.head.xRot -= p * 0.3F;
				this.jaw.xRot += p * 0.9F;
				this.frontRight.xRot -= p * 0.3F;
				this.frontLeft.xRot -= p * 0.3F;
				this.head.zRot += p * Mth.sin(age * 1.4F) * 0.06F;
			}
			case Cinderback.BITE_WINDUP -> {
				float p = rise(t, 10.0F);
				this.neck.xRot -= p * 0.35F;
				this.neck.z += p * 2.0F;
				this.jaw.xRot += p * 0.7F;
				this.body.xRot -= p * 0.06F;
			}
			case Cinderback.BITE -> {
				float lunge = rise(t, 3.0F) * fall(t, 5.0F, 3.0F);
				this.neck.xRot += 0.2F + lunge * 0.35F;
				this.neck.z -= lunge * 4.0F;
				this.jaw.xRot += t < 4.0F ? 0.7F * (1.0F - rise(t, 4.0F)) : 0.0F;
				this.body.xRot += lunge * 0.08F;
			}
			case Cinderback.SWEEP_WINDUP -> {
				float p = rise(t, 12.0F);
				this.tail.yRot -= p * 0.5F;
				this.tailMid.yRot -= p * 0.4F;
				this.tailEnd.yRot -= p * 0.35F;
				this.neck.yRot += p * 0.35F;
				this.body.zRot -= p * 0.06F;
			}
			case Cinderback.SWEEP -> {
				// the body spins on the spot (the server turns it); the tail lags and then whips through
				float p = rise(t, 10.0F);
				float lag = Mth.sin(p * Mth.PI);
				this.tail.yRot -= 0.5F - lag * 1.0F;
				this.tailMid.yRot -= 0.3F - lag * 0.8F;
				this.tailEnd.yRot -= 0.2F - lag * 0.7F;
				this.body.zRot += lag * 0.08F;
			}
			case Cinderback.CHARGE_WINDUP -> {
				float p = rise(t, 8.0F);
				this.neck.xRot += p * 0.45F;
				this.head.xRot += p * 0.2F;
				this.body.xRot += p * 0.08F;
				// a forefoot paws the ground
				this.frontRight.xRot += p * Mth.sin(t * 0.7F) * 0.6F;
				this.tail.xRot -= p * 0.3F;
			}
			case Cinderback.CHARGE -> {
				float gallop = t * 1.1F;
				this.neck.xRot += 0.5F;
				this.head.xRot += 0.2F;
				this.frontRight.xRot = Mth.sin(gallop) * 0.9F;
				this.frontLeft.xRot = Mth.sin(gallop + 0.5F) * 0.9F;
				this.hindRight.xRot = Mth.sin(gallop + Mth.PI) * 0.8F;
				this.hindLeft.xRot = Mth.sin(gallop + Mth.PI + 0.5F) * 0.8F;
				this.body.xRot += Mth.sin(gallop * 2.0F) * 0.05F;
				this.tail.xRot -= 0.25F;
			}
			case Cinderback.SPEW_WINDUP -> {
				float p = rise(t, 14.0F);
				this.neck.xRot -= p * 0.55F;
				this.head.xRot -= p * 0.2F;
				this.jaw.xRot += p * 0.5F;
				this.body.xRot -= p * 0.1F;
				this.back.y -= p * 0.6F;
			}
			case Cinderback.SPEW -> {
				this.neck.xRot += 0.1F;
				this.head.xRot += 0.15F;
				this.jaw.xRot += 0.95F;
				this.head.yRot += Mth.sin(t * 0.5F) * 0.18F;
				this.head.zRot += Mth.sin(age * 1.6F) * 0.04F;
			}
			case Cinderback.ERUPT_WINDUP -> {
				float p = rise(t, 18.0F);
				this.body.y += p * 2.5F;
				this.frontRight.xRot -= p * 0.15F;
				this.frontLeft.xRot -= p * 0.15F;
				this.hindRight.xRot += p * 0.15F;
				this.hindLeft.xRot += p * 0.15F;
				this.neck.xRot += p * 0.35F;
				// the plates lift and shudder as the heat builds under them
				this.back.y -= p * 1.5F + Mth.sin(age * 2.2F) * p * 0.4F;
				this.tail.xRot += p * 0.15F;
			}
			case Cinderback.ERUPT -> {
				float slam = 1.0F - rise(t, 10.0F);
				this.back.y -= 3.0F * slam;
				this.body.y += slam * 1.5F;
				this.neck.xRot -= slam * 0.5F;
				this.jaw.xRot += slam * 0.8F;
			}
			case Cinderback.STUNNED -> {
				float p = rise(t, 6.0F);
				this.body.y += p * 2.0F;
				this.neck.xRot += p * 0.7F;
				this.head.zRot += Mth.sin(age * 0.3F) * 0.15F * p;
				this.jaw.xRot += p * 0.35F;
				this.frontRight.xRot -= p * 0.25F;
				this.frontLeft.xRot -= p * 0.25F;
				this.tail.xRot += p * 0.3F;
			}
			default -> {
			}
		}
	}

	/** Lying down in its lair: belly to the ground, legs folded, head laid down, its sides rising and falling. */
	private void sleep(final float age) {
		float breath = Mth.sin(age * 0.05F);
		this.body.y += 6.0F + breath * 0.4F;
		this.frontRight.xRot = -1.4F;
		this.frontLeft.xRot = -1.4F;
		this.hindRight.xRot = 1.4F;
		this.hindLeft.xRot = 1.4F;
		this.frontRight.y += 5.0F;
		this.frontLeft.y += 5.0F;
		this.hindRight.y += 5.0F;
		this.hindLeft.y += 5.0F;
		this.neck.xRot += 0.5F;
		this.head.xRot += 0.2F;
		this.tail.yRot += 0.6F;
		this.tailMid.yRot += 0.5F;
		this.tailEnd.yRot += 0.4F;
		this.back.y += breath * 0.2F;
	}

	/** Eases from 0 to 1 over this many ticks. */
	static float rise(final float t, final float over) {
		float x = Mth.clamp(t / over, 0.0F, 1.0F);
		return x * x * (3.0F - 2.0F * x);
	}

	/** 1 until this tick, then eases to 0 over this many more. */
	static float fall(final float t, final float from, final float over) {
		return 1.0F - rise(t - from, over);
	}
}
