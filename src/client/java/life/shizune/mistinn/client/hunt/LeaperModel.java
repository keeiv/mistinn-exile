package life.shizune.mistinn.client.hunt;

import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.hunt.HuntBeast;
import life.shizune.mistinn.hunt.Leaper;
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
 * 蛙躍類的模型: the body of the drumbelly and its kin. A squat warty body, a broad flat head with eyes on mounds and a
 * crest of warts, a throat sac under the jaw, a tongue folded in the mouth, short forelimbs, and huge folded hind legs.
 * The boxes between the GENERATED markers come from the leaper's model spec together with its 512x256 texture layout; do
 * not edit them by hand.
 * <p>
 * It moves in heavy hops, the hind legs kicking out behind and the body landing in a squash. Every move shows its windup:
 * the head drawn back and the jaw parting before the tongue shoots out the length of a clearing, the body sunk flat before
 * it springs, the throat swollen tight before each beat of the drum, and the whole body swelling before the rare one
 * bursts. A broken head loses its crest, a burst sac hangs empty, broken legs lose their spurs.
 */
public class LeaperModel extends EntityModel<GreatBeastRenderState> {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(Mistinn.id("leaper"), "main");

	/** How far the tongue stretches when it is shot out, as a multiple of its folded length. */
	private static final float TONGUE_OUT = 15.0F;

	private final ModelPart root;
	private final ModelPart body;
	private final ModelPart head;
	private final ModelPart crest;
	private final ModelPart jaw;
	private final ModelPart tongue;
	private final ModelPart sac;
	private final ModelPart armRight;
	private final ModelPart armLeft;
	private final ModelPart legRight;
	private final ModelPart footRight;
	private final ModelPart legLeft;
	private final ModelPart footLeft;
	private final ModelPart spurRight;
	private final ModelPart spurLeft;

	public LeaperModel(final ModelPart root) {
		super(root);
		this.root = root;
		this.body = root.getChild("body");
		this.head = this.body.getChild("head");
		this.crest = this.head.getChild("crest");
		this.jaw = this.head.getChild("jaw");
		this.tongue = this.jaw.getChild("tongue");
		this.sac = this.jaw.getChild("sac");
		this.armRight = this.body.getChild("arm_right");
		this.armLeft = this.body.getChild("arm_left");
		this.legRight = root.getChild("leg_right");
		this.footRight = this.legRight.getChild("foot_right");
		this.legLeft = root.getChild("leg_left");
		this.footLeft = this.legLeft.getChild("foot_left");
		this.spurRight = this.footRight.getChild("spur_right");
		this.spurLeft = this.footLeft.getChild("spur_left");
	}

	/** The leaper's boxes and their place on the texture. */
	public static LayerDefinition createBodyLayer() {
		// BEGIN GENERATED LAYER
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
			// body
			.texOffs(0, 0).addBox(-14.0F, -12.0F, -14.0F, 28.0F, 18.0F, 32.0F)
			// back
			.texOffs(0, 51).addBox(-11.0F, -15.0F, -10.0F, 22.0F, 3.0F, 24.0F)
			// belly
			.texOffs(235, 0).addBox(-12.0F, 6.0F, -12.0F, 24.0F, 3.0F, 26.0F)
			// wart_1
			.texOffs(179, 79).addBox(5.0F, -17.0F, -4.0F, 4.0F, 3.0F, 4.0F)
			// wart_2
			.texOffs(196, 79).addBox(-9.0F, -17.0F, 2.0F, 4.0F, 3.0F, 4.0F)
			// wart_3
			.texOffs(249, 79).addBox(-1.0F, -16.0F, 8.0F, 4.0F, 2.0F, 4.0F),
			PartPose.offsetAndRotation(0.0F, 10.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
			// head
			.texOffs(93, 51).addBox(-13.0F, -6.0F, -16.0F, 26.0F, 9.0F, 16.0F)
			// mound_l
			.texOffs(440, 51).addBox(6.0F, -10.0F, -13.0F, 7.0F, 6.0F, 8.0F)
			// mound_r
			.texOffs(471, 51).addBox(-13.0F, -10.0F, -13.0F, 7.0F, 6.0F, 8.0F)
			// eye_l
			.texOffs(133, 79).addBox(6.75F, -10.0F, -14.0F, 6.0F, 3.0F, 5.0F)
			// eye_r
			.texOffs(156, 79).addBox(-12.75F, -10.0F, -14.0F, 6.0F, 3.0F, 5.0F),
			PartPose.offsetAndRotation(0.0F, -6.0F, -14.0F, 0.0F, 0.0F, 0.0F));
		head.addOrReplaceChild("crest", CubeListBuilder.create()
			// crest_1
			.texOffs(74, 79).addBox(-4.0F, -3.0F, -2.0F, 8.0F, 3.0F, 8.0F)
			// crest_2
			.texOffs(213, 79).addBox(-2.0F, -6.0F, 0.0F, 4.0F, 3.0F, 4.0F),
			PartPose.offsetAndRotation(0.0F, -6.0F, -8.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition jaw = head.addOrReplaceChild("jaw", CubeListBuilder.create()
			// jaw
			.texOffs(178, 51).addBox(-12.0F, -1.0F, -16.0F, 24.0F, 5.0F, 16.0F),
			PartPose.offsetAndRotation(0.0F, 4.0F, -1.0F, 0.0F, 0.0F, 0.0F));
		jaw.addOrReplaceChild("tongue", CubeListBuilder.create()
			// tongue
			.texOffs(230, 79).addBox(-2.5F, -1.0F, -3.0F, 5.0F, 2.0F, 4.0F)
			// tongue_tip
			.texOffs(266, 79).addBox(-3.5F, -1.5F, -5.0F, 7.0F, 3.0F, 2.0F),
			PartPose.offsetAndRotation(0.0F, 1.0F, -12.0F, 0.0F, 0.0F, 0.0F));
		jaw.addOrReplaceChild("sac", CubeListBuilder.create()
			// sac
			.texOffs(333, 51).addBox(-9.0F, 0.0F, -8.0F, 18.0F, 7.0F, 12.0F),
			PartPose.offsetAndRotation(0.0F, 4.0F, -5.0F, 0.0F, 0.0F, 0.0F));
		body.addOrReplaceChild("arm_right", CubeListBuilder.create()
			// fore_r
			.texOffs(394, 51).addBox(-3.0F, -1.0F, -4.0F, 5.0F, 11.0F, 6.0F)
			// hand_r
			.texOffs(0, 79).addBox(-5.0F, 10.0F, -8.0F, 8.0F, 2.0F, 10.0F),
			PartPose.offsetAndRotation(-11.0F, 2.0F, -10.0F, 0.0F, 0.0F, 0.0F));
		body.addOrReplaceChild("arm_left", CubeListBuilder.create()
			// fore_l
			.texOffs(417, 51).addBox(-2.0F, -1.0F, -4.0F, 5.0F, 11.0F, 6.0F)
			// hand_l
			.texOffs(37, 79).addBox(-3.0F, 10.0F, -8.0F, 8.0F, 2.0F, 10.0F),
			PartPose.offsetAndRotation(11.0F, 2.0F, -10.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition legRight = root.addOrReplaceChild("leg_right", CubeListBuilder.create()
			// thigh_r
			.texOffs(121, 0).addBox(-8.0F, -8.0F, -8.0F, 10.0F, 14.0F, 18.0F),
			PartPose.offsetAndRotation(-14.0F, 10.0F, 8.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition footRight = legRight.addOrReplaceChild("foot_right", CubeListBuilder.create()
			// shin_r
			.texOffs(259, 51).addBox(-4.0F, -4.0F, -4.0F, 6.0F, 8.0F, 12.0F)
			// foot_r
			.texOffs(336, 0).addBox(-6.0F, 4.0F, -20.0F, 10.0F, 2.0F, 26.0F),
			PartPose.offsetAndRotation(-4.0F, 8.0F, 6.0F, 0.0F, 0.0F, 0.0F));
		footRight.addOrReplaceChild("spur_right", CubeListBuilder.create()
			// spur_r
			.texOffs(107, 79).addBox(-1.0F, -3.0F, -1.0F, 2.0F, 6.0F, 4.0F),
			PartPose.offsetAndRotation(-4.0F, -3.0F, 7.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition legLeft = root.addOrReplaceChild("leg_left", CubeListBuilder.create()
			// thigh_l
			.texOffs(178, 0).addBox(-2.0F, -8.0F, -8.0F, 10.0F, 14.0F, 18.0F),
			PartPose.offsetAndRotation(14.0F, 10.0F, 8.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition footLeft = legLeft.addOrReplaceChild("foot_left", CubeListBuilder.create()
			// shin_l
			.texOffs(296, 51).addBox(-2.0F, -4.0F, -4.0F, 6.0F, 8.0F, 12.0F)
			// foot_l
			.texOffs(409, 0).addBox(-4.0F, 4.0F, -20.0F, 10.0F, 2.0F, 26.0F),
			PartPose.offsetAndRotation(4.0F, 8.0F, 6.0F, 0.0F, 0.0F, 0.0F));
		footLeft.addOrReplaceChild("spur_left", CubeListBuilder.create()
			// spur_l
			.texOffs(120, 79).addBox(-1.0F, -3.0F, -1.0F, 2.0F, 6.0F, 4.0F),
			PartPose.offsetAndRotation(4.0F, -3.0F, 7.0F, 0.0F, 0.0F, 0.0F));
		return LayerDefinition.create(mesh, 512, 256);
		// END GENERATED LAYER
	}

	@Override
	public void setupAnim(final GreatBeastRenderState state) {
		super.setupAnim(state);
		this.crest.visible = !state.broken[0];
		this.spurRight.visible = !state.broken[2];
		this.spurLeft.visible = !state.broken[2];
		float age = state.ageInTicks;
		float t = state.moveAge;
		// the throat sac pulses with its breath, or hangs slack once burst
		float throb = state.broken[1] ? 0.6F : 1.0F + Math.max(0.0F, Mth.sin(age * 0.25F)) * 0.12F;
		this.swell(this.sac, throb);
		if (state.sleeping) {
			this.squash(0.3F);
			this.head.xRot += 0.15F;
			this.body.y += Mth.sin(age * 0.045F) * 0.3F;
			return;
		}
		float speed = Math.min(1.0F, state.walkAnimationSpeed * 1.3F);
		this.hop(state.walkAnimationPos * 0.45F, speed);
		this.head.yRot += Mth.clamp(state.yRot, -35.0F, 35.0F) * Mth.DEG_TO_RAD * 0.5F;
		this.head.xRot += state.xRot * Mth.DEG_TO_RAD * 0.3F;
		this.body.y += Mth.sin(age * 0.06F) * 0.3F;
		if (state.angry) {
			// raging: puffed up, the jaw working, the sac tight
			this.body.xScale *= 1.05F;
			this.body.zScale *= 1.05F;
			this.jaw.xRot += Math.max(0.0F, Mth.sin(age * 0.4F)) * 0.12F;
			this.swell(this.sac, 1.2F);
		}
		if (state.limping) {
			this.legLeft.xRot += 0.3F;
			this.body.zRot -= 0.05F;
		}
		this.pose(state.move, t, age);
		if (state.entrance != null) {
			this.body.xRot += state.joint("joints.body_x");
			this.head.xRot += state.joint("joints.head_x");
			this.jaw.xRot += state.joint("joints.jaw_x");
			this.sac.xRot += state.joint("joints.sac_x");
			this.armLeft.xRot += state.joint("joints.armLeft_x");
			this.armRight.xRot += state.joint("joints.armRight_x");
			this.footLeft.xRot += state.joint("joints.footLeft_x");
			this.footRight.xRot += state.joint("joints.footRight_x");
		}
	}

	/** A part grown or shrunk evenly by this factor on top of whatever it already is. */
	private void swell(final ModelPart part, final float by) {
		part.xScale *= by;
		part.yScale *= by;
		part.zScale *= by;
	}

	/** The whole body flattened and spread by this much, as when it lands or crouches. */
	private void squash(final float by) {
		this.body.yScale *= 1.0F - by * 0.25F;
		this.body.xScale *= 1.0F + by * 0.12F;
		this.body.zScale *= 1.0F + by * 0.08F;
		this.body.y += by * 3.0F;
		this.legRight.y += by * 2.0F;
		this.legLeft.y += by * 2.0F;
	}

	/** The hind legs kicked out behind and the forelimbs reached ahead by this much, as in the air. */
	private void stretch(final float by) {
		this.legRight.xRot += by * 0.9F;
		this.legLeft.xRot += by * 0.9F;
		this.footRight.xRot += by * 0.6F;
		this.footLeft.xRot += by * 0.6F;
		this.armRight.xRot -= by * 0.8F;
		this.armLeft.xRot -= by * 0.8F;
		this.body.xRot -= by * 0.25F;
	}

	/** A hop at this phase: a kick off the hind legs, a moment of flight, a squash on landing. */
	private void hop(final float phase, final float speed) {
		float cycle = phase % Mth.TWO_PI;
		float air = Math.max(0.0F, Mth.sin(cycle));
		float down = Math.max(0.0F, -Mth.sin(cycle));
		this.root.y -= air * 6.0F * speed;
		this.stretch(air * speed);
		this.squash(down * 0.6F * speed);
	}

	private void pose(final int move, final float t, final float age) {
		switch (move) {
			case HuntBeast.ROAR -> {
				// reared on the forelimbs, the jaw wide, the throat blown up as far as it goes
				float up = rise(t, 8.0F) * fall(t, HuntBeast.ROAR_TIME - 8.0F, 8.0F);
				this.body.xRot -= up * 0.35F;
				this.body.y -= up * 3.0F;
				this.armRight.xRot += up * 0.3F;
				this.armLeft.xRot += up * 0.3F;
				this.jaw.xRot += up * 0.7F;
				this.head.xRot -= up * 0.2F;
				this.swell(this.sac, 1.0F + up * (1.0F + Mth.sin(age * 1.4F) * 0.15F));
			}
			case HuntBeast.STUNNED -> {
				float down = rise(t, 6.0F) * fall(t, 70.0F, 10.0F);
				this.squash(down * 0.8F);
				this.head.zRot += down * Mth.sin(age * 0.3F) * 0.25F;
				this.jaw.xRot += down * 0.4F;
			}
			case Leaper.TONGUE -> {
				// the head drawn back and the jaw parted, then the tongue shot out its whole length and reeled in
				float draw = rise(t, Leaper.TONGUE_AT - 2.0F) * (1.0F - rise(t - Leaper.TONGUE_AT, 2.0F));
				float out = rise(t - Leaper.TONGUE_AT + 1.0F, 1.0F) * fall(t, Leaper.TONGUE_AT + 2.0F, 6.0F);
				this.head.xRot -= draw * 0.25F;
				this.body.xRot -= draw * 0.1F;
				float gape = draw * 0.3F + out * 0.6F;
				this.jaw.xRot += gape;
				// the tongue flies level from the open jaw, not down along it
				this.tongue.xRot -= gape + out * 0.1F;
				this.tongue.zScale *= 1.0F + out * (TONGUE_OUT - 1.0F);
				this.head.xRot += out * 0.15F;
			}
			case Leaper.SLAM -> {
				float sink = rise(t, Leaper.SLAM_AT) * (1.0F - rise(t - Leaper.SLAM_AT, 2.0F));
				float flight = rise(t - Leaper.SLAM_AT, 2.0F) * (1.0F - rise(t - Leaper.SLAM_AT - Leaper.SLAM_FLIGHT, 2.0F));
				float land = rise(t - Leaper.SLAM_AT - Leaper.SLAM_FLIGHT, 2.0F) * fall(t, Leaper.SLAM_TIME - 10.0F, 10.0F);
				this.squash(sink * 0.8F + land * 1.2F);
				this.stretch(flight * 1.2F);
				this.armRight.zRot += flight * 0.5F;
				this.armLeft.zRot -= flight * 0.5F;
				this.jaw.xRot += land * 0.4F;
			}
			case Leaper.DRUM -> {
				// the throat blown tight, the body rocking up and slamming the sac down at every beat
				float on = rise(t, 10.0F) * fall(t, Leaper.DRUM_TIME - 6.0F, 6.0F);
				float beat = 0.0F;
				for (int at : Leaper.DRUM_BEATS) {
					beat = Math.max(beat, rise(t - at + 3.0F, 3.0F) * (1.0F - rise(t - at, 1.0F)));
				}
				float struck = 0.0F;
				for (int at : Leaper.DRUM_BEATS) {
					struck = Math.max(struck, rise(t - at, 1.0F) * fall(t, at + 1.0F, 4.0F));
				}
				this.swell(this.sac, 1.0F + on * 1.0F + beat * 0.25F);
				this.body.xRot -= on * 0.15F + beat * 0.25F;
				this.body.y -= beat * 3.0F;
				this.squash(struck * 0.5F);
				this.jaw.xRot += on * 0.15F;
			}
			case Leaper.SPEW -> {
				float wide = rise(t, Leaper.SPEW_FROM) * fall(t, Leaper.SPEW_TO + 2.0F, 8.0F);
				float heave = Mth.sin(t * 0.9F) * 0.05F * wide;
				this.jaw.xRot += wide * 0.9F;
				this.head.xRot -= wide * 0.1F + heave;
				this.body.xRot -= wide * 0.1F;
				this.swell(this.sac, 1.0F - wide * 0.3F);
			}
			case Leaper.SWELL -> {
				float grow = rise(t, Leaper.SWELL_BURST) * (1.0F - rise(t - Leaper.SWELL_BURST, 2.0F));
				float burst = rise(t - Leaper.SWELL_BURST, 2.0F) * fall(t, Leaper.SWELL_BURST + 4.0F, 14.0F);
				float shiver = Mth.sin(age * 2.0F) * 0.04F * grow;
				this.swell(this.body, 1.0F + grow * 0.35F + shiver);
				this.swell(this.sac, 1.0F + grow * 1.6F);
				this.body.y -= grow * 4.0F;
				this.squash(burst * 1.2F);
				this.jaw.xRot += burst * 0.8F;
			}
			default -> {
			}
		}
	}
}
