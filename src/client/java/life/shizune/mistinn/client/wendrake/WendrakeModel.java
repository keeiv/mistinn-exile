package life.shizune.mistinn.client.wendrake;

import static life.shizune.mistinn.client.wendrake.WendrakeMotion.smooth;

import life.shizune.mistinn.Mistinn;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * 曳風龍的模型: a tall two-legged runner, a long neck, wings folded at its sides, and two plumes at the end of its tail that
 * show how the wind blows. Its body is laid first, then the neck out from it with the head kept level, then the legs,
 * worked back from where each foot has to be so that a foot that is down stays where it is put.
 */
public class WendrakeModel extends EntityModel<WendrakeRenderState> {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(Mistinn.id("wendrake"), "main");
	/** How high its hips are, and its leg's lengths from there down to the joint over the foot, in texels. */
	private static final float HIPS = 27.0F;
	private static final float THIGH = 9.0F;
	private static final float SHIN = 11.0F;
	private static final float TARSUS = 10.0F;
	private static final float SOLE = 2.0F;
	/** From the joint of its foot to the end of its toes, and of the one behind. */
	private static final float TOES = 9.0F;
	private static final float HEEL = 4.0F;
	/** How far over its toes a foot is as it leaves the ground, in degrees. */
	private static final float OFF = 33.0F;
	/** Its shin is never folded up nearer to the hip than this. */
	private static final float NEAR = 8.0F;
	/** As far forward as its thigh goes, from straight down. */
	private static final float FURTHEST_UP = 76.0F * Mth.DEG_TO_RAD;
	private static final float REST_AT = -0.6F;
	private static final int FEATHERS = 12;

	private final ModelPart body;
	private final ModelPart chest;
	private final ModelPart[] neck;
	private final ModelPart head;
	private final ModelPart jaw;
	private final ModelPart[] lids;
	private final ModelPart crest;
	private final ModelPart crestTip;
	private final ModelPart ruff;
	private final ModelPart[] crestSides;
	private final ModelPart[] tufts;
	private final ModelPart[] tail = new ModelPart[4];
	private final ModelPart[] fans;
	private final ModelPart[][] plumes = new ModelPart[2][WendrakeMotion.JOINTS];
	private final ModelPart[][] legs = new ModelPart[2][];
	private final ModelPart[][] wings = new ModelPart[2][];
	private final ModelPart[][] feathers = new ModelPart[2][FEATHERS];
	private final ModelPart saddle;
	private final ModelPart collar;
	private final ModelPart bell;
	private final ModelPart bridle;
	private final ModelPart[] stirrups;
	private final ModelPart[] bags;
	private final ModelPart[] reinBacks;
	private final ModelPart[] reinFores;
	private final Quaternionf turn = new Quaternionf();
	private final Quaternionf held = new Quaternionf();
	private final Vector3f spot = new Vector3f();

	public WendrakeModel(final ModelPart root) {
		super(root);
		this.body = root.getChild("body");
		this.chest = this.body.getChild("chest");
		ModelPart first = this.chest.getChild("neck_1");
		ModelPart second = first.getChild("neck_2");
		this.neck = new ModelPart[] {first, second, second.getChild("neck_3")};
		this.head = this.neck[2].getChild("head");
		this.jaw = this.head.getChild("jaw");
		this.lids = pair(this.head, "lid");
		this.crest = this.head.getChild("crest");
		this.crestTip = this.crest.getChild("crest_tip");
		this.crestSides = pair(this.head, "crest");
		this.tufts = pair(this.head, "tuft");
		this.ruff = this.chest.getChild("ruff");
		ModelPart joint = this.body;
		for (int i = 0; i < 4; i++) {
			joint = joint.getChild("tail_" + (i + 1));
			this.tail[i] = joint;
		}
		this.fans = pair(this.tail[3], "fan");
		this.saddle = this.body.getChild("saddle");
		this.collar = first.getChild("collar");
		this.bell = this.collar.getChild("bell");
		this.bridle = this.head.getChild("bridle");
		this.stirrups = pair(this.saddle, "stirrup");
		this.bags = pair(this.saddle, "bag");
		this.reinBacks = pair(this.saddle, "rein_back");
		this.reinFores = pair(this.saddle, "rein_fore");
		for (int side = 0; side < 2; side++) {
			String s = side == 0 ? "_right" : "_left";
			ModelPart plume = this.tail[3];
			for (int i = 0; i < WendrakeMotion.JOINTS; i++) {
				plume = plume.getChild("plume_" + (i + 1) + s);
				this.plumes[side][i] = plume;
			}
			ModelPart thigh = this.body.getChild("thigh" + s);
			ModelPart shin = thigh.getChild("shin" + s);
			ModelPart tarsus = shin.getChild("tarsus" + s);
			ModelPart foot = tarsus.getChild("foot" + s);
			this.legs[side] = new ModelPart[] {thigh, shin, tarsus, foot, foot.getChild("toe_outer" + s), foot.getChild("toe_inner" + s)};
			ModelPart wing = this.chest.getChild("wing" + s);
			ModelPart arm = wing.getChild("arm" + s);
			ModelPart fore = arm.getChild("fore" + s);
			ModelPart hand = fore.getChild("hand" + s);
			this.wings[side] = new ModelPart[] {wing, arm, fore, hand};
			for (int i = 0; i < FEATHERS; i++) {
				this.feathers[side][i] = i < 3 ? arm.getChild("ter_" + (i + 1) + s) : i < 7 ? fore.getChild("sec_" + (i - 2) + s) : hand.getChild("pri_" + (i - 6) + s);
			}
		}
	}

	private static ModelPart[] pair(final ModelPart of, final String name) {
		return new ModelPart[] {of.getChild(name + "_right"), of.getChild(name + "_left")};
	}

	public static LayerDefinition createBodyLayer() {
		return WendrakeLayer.create();
	}

	@Override
	public void setupAnim(final WendrakeRenderState state) {
		super.setupAnim(state);
		float[] b = state.body;
		float pace = b[WendrakeMotion.PACE];
		float moves = b[WendrakeMotion.MOVES];
		float run = WendrakeMotion.run(pace) * moves;
		float fast = WendrakeMotion.fast(pace) * moves;
		float off = Math.max(b[WendrakeMotion.AIR], Math.max(b[WendrakeMotion.SWIM], b[WendrakeMotion.CLIMB]));
		float gait = moves * (1.0F - off);
		float age = b[WendrakeMotion.AGE];
		float sit = smooth(0.0F, 1.0F, b[WendrakeMotion.SIT]);
		float fallen = WendrakeBack.over(b);
		float still = (1.0F - moves) * (1.0F - off);
		float breath = WendrakeBack.breath(b);
		float pant = WendrakeBack.pant(b);
		this.body(b, run, fast, breath, pant);
		this.neck(b, run, fast, sit, fallen, still, breath, pant, age);
		this.tail(b, run, sit, fallen, still, age);
		for (int side = 0; side < 2; side++) {
			this.wing(side, b, run, sit, fallen, breath, age);
			this.leg(side, b, pace, gait, run, sit, fallen);
		}
		this.tack(state, b, pace, gait);
	}

	private void body(final float[] b, final float run, final float fast, final float breath, final float pant) {
		WendrakeBack.State lies = WendrakeBack.of(b, true);
		this.body.x += lies.x();
		this.body.y += lies.y();
		this.body.z += lies.z();
		this.body.setRotation(lies.pitch(), lies.yaw(), lies.roll());
		float swell = 1.0F + (breath * 0.012F + pant * 0.03F);
		this.chest.xScale = swell;
		this.chest.yScale = swell;
		this.ruff.xRot += rad(-3.0F * breath - 5.0F * pant - 10.0F * run - 6.0F * fast);
	}

	/** Its neck, joint after joint, and its head level at the end of it, looking where it looks. */
	private void neck(final float[] b, final float run, final float fast, final float sit, final float fallen, final float still, final float breath,
		final float pant, final float age) {
		float ridden = b[WendrakeMotion.RIDDEN];
		float[] n = {38.0F, 27.0F, -7.0F, 0.0F, 0.0F};
		over(n, ridden, 24.0F, 24.0F, -12.0F, 0.0F, 0.0F);
		over(n, run, 13.0F, 20.0F, -4.0F, 0.0F, 0.0F);
		over(n, fast, 5.0F, 11.0F, 0.0F, 0.0F, 0.0F);
		over(n, b[WendrakeMotion.REST] * 0.85F, 21.0F, 6.0F, -10.0F, 9.0F, 7.0F);
		over(n, b[WendrakeMotion.SWIM], 50.0F, 32.0F, -8.0F, -4.0F, 0.0F);
		over(n, b[WendrakeMotion.AIR], 22.0F, 20.0F, -4.0F, 0.0F, 0.0F);
		over(n, b[WendrakeMotion.GLIDE], 8.0F, 10.0F, 2.0F, 0.0F, 0.0F);
		over(n, b[WendrakeMotion.CLIMB], 14.0F, 0.0F, -22.0F, -40.0F, 0.0F);
		over(n, smooth(0.0F, 1.0F, b[WendrakeMotion.PECK]), -34.0F, -24.0F, -18.0F, 58.0F, 0.0F);
		float greet = smooth(0.0F, 1.0F, b[WendrakeMotion.GREET]);
		over(n, greet, 8.0F, 4.0F, -20.0F, 14.0F + 9.0F * Mth.sin(age * 0.42F), 0.0F);
		float cry = smooth(0.0F, 1.0F, b[WendrakeMotion.CRY]);
		over(n, cry * (1.0F - 0.6F * run), 50.0F, 34.0F, 2.0F, -27.0F, 26.0F);
		over(n, sit, 8.0F, -14.0F, -12.0F, 4.0F, 0.0F);
		over(n, fallen, 6.0F, -4.0F, -6.0F, 0.0F, 3.0F);
		float phase = b[WendrakeMotion.PHASE] * Mth.TWO_PI;
		float gives = Mth.cos(2.0F * phase - 1.9F) * (1.4F + 2.2F * run) * b[WendrakeMotion.MOVES] * (1.0F - b[WendrakeMotion.AIR]);
		float yaw = b[WendrakeMotion.YAW] * (1.0F - 0.5F * run) * (1.0F - fallen);
		float idle = still * (1.0F - sit) * (1.0F - fallen);
		this.neck[0].xRot = -rad(n[0] + gives + breath * 0.6F + pant * 1.6F - b[WendrakeMotion.LEAN] * 0.6F);
		this.neck[1].xRot = -rad(n[1] - gives * 0.7F + pant * 1.2F);
		this.neck[2].xRot = -rad(n[2] - gives * 0.5F);
		float sway = Mth.sin(age * 0.031F) * 2.5F * idle;
		this.neck[0].yRot = rad(yaw * 0.16F + sway);
		this.neck[1].yRot = rad(yaw * 0.24F);
		this.neck[2].yRot = rad(yaw * 0.2F);
		if (sit > 0.0F) {
			// its chin on the ground, its neck laid round to one side
			float laid = smooth(0.0F, 1.0F, b[WendrakeMotion.LAID]);
			this.neck[0].yRot += rad(34.0F * laid);
			this.neck[1].yRot += rad(38.0F * laid);
			this.neck[2].yRot += rad(26.0F * laid);
			yaw += 128.0F * laid;
		}
		float look = b[WendrakeMotion.PITCH] * (1.0F - cry) * (1.0F - greet) * (1.0F - b[WendrakeMotion.PECK]) + n[3] + 0.7F * pant;
		// the head's own turn is whatever is left over from the neck's to have it level
		this.held.rotationZYX(this.body.zRot * 0.25F * (1.0F - fallen) + this.body.zRot * fallen, rad(yaw), rad(look));
		this.turn(this.body, this.chest, this.neck[0], this.neck[1], this.neck[2]).invert().mul(this.held);
		lay(this.head, this.turn);
		this.jaw.xRot = rad(n[4] + 4.0F * Math.max(0.0F, pant));
		boolean shut = b[WendrakeMotion.BLINK] > 0.5F;
		this.lids[0].visible = shut;
		this.lids[1].visible = shut;
		float crest = b[WendrakeMotion.CREST];
		float wind = run * 0.5F + fast * 0.5F;
		float shakes = Mth.sin(age * 0.9F) * 1.6F * wind;
		this.crest.xRot += rad(Mth.lerp(crest, 30.0F, -26.0F) * -1.0F + shakes);
		this.crestTip.xRot += rad(Mth.lerp(crest, -6.0F, -10.0F) + shakes * 1.5F);
		for (int side = 0; side < 2; side++) {
			float out = side == 0 ? 1.0F : -1.0F;
			this.crestSides[side].xRot += rad(Mth.lerp(crest, -17.0F, 16.0F) + shakes);
			this.crestSides[side].yRot -= rad(Mth.lerp(crest, -6.0F, 16.0F) * out);
			this.tufts[side].yRot -= rad((Mth.lerp(crest, -10.0F, 14.0F) + 3.0F * Mth.sin(age * 0.05F + side)) * out);
		}
	}

	/** Goes over, by {@code part}, into another way of holding its neck: three joints, the head's pitch, the beak. */
	private static void over(final float[] n, final float part, final float... to) {
		for (int i = 0; i < n.length; i++) {
			n[i] = Mth.lerp(part, n[i], to[i]);
		}
	}

	private void tail(final float[] b, final float run, final float sit, final float fallen, final float still, final float age) {
		float phase = b[WendrakeMotion.PHASE] * Mth.TWO_PI;
		float level = -this.body.xRot * 0.75F * (1.0F - b[WendrakeMotion.CLIMB]);
		float spread = Math.max(b[WendrakeMotion.WING], b[WendrakeMotion.GLIDE]);
		for (int i = 0; i < 4; i++) {
			ModelPart joint = this.tail[i];
			float lag = i * 0.8F;
			joint.xRot += level * (i == 0 ? 0.6F : 0.14F) + rad(Mth.cos(2.0F * phase - 1.2F - lag) * (0.6F + 1.4F * run) * b[WendrakeMotion.MOVES]);
			joint.xRot += rad(Mth.lerp(run, -3.0F + 1.2F * Mth.sin(age * 0.04F - lag), 1.5F) - (i < 2 ? 9.0F : 1.0F) * b[WendrakeMotion.CLIMB]);
			joint.xRot += rad(sit * (i == 0 ? -10.0F : 3.0F));
			joint.yRot = rad(b[WendrakeMotion.TAIL + i] + Mth.sin(age * 0.047F - i * 0.7F) * 3.2F * still + Mth.cos(phase - 1.6F - lag) * 2.2F * b[WendrakeMotion.MOVES]);
			if (sit > 0.0F) {
				joint.yRot = Mth.lerp(sit, joint.yRot, rad(17.0F + Mth.sin(age * 0.02F - lag) * 1.5F));
			}
		}
		for (int side = 0; side < 2; side++) {
			this.fans[side].yRot -= (side == 0 ? 1.0F : -1.0F) * rad(16.0F * spread - 7.0F * (1.0F - spread) * run);
			// each joint of a plume lies as the air has it, whatever the tail does under it
			this.turn(this.body, this.tail[0], this.tail[1], this.tail[2], this.tail[3]);
			this.held.set(this.turn);
			for (int i = 0; i < WendrakeMotion.JOINTS; i++) {
				float up = b[WendrakeMotion.UP + side * WendrakeMotion.JOINTS + i];
				float round = b[WendrakeMotion.ROUND + side * WendrakeMotion.JOINTS + i] + (side == 0 ? -0.05F : 0.05F);
				if (fallen > 0.0F) {
					up *= 1.0F - fallen;
				}
				Quaternionf lies = new Quaternionf().rotationZYX(0.0F, round, up);
				lay(this.plumes[side][i], new Quaternionf(this.held).invert().mul(lies));
				this.held.set(lies);
			}
		}
	}

	/** A wing: folded along its side, or out, or somewhere on the way between. */
	private void wing(final int side, final float[] b, final float run, final float sit, final float fallen, final float breath, final float age) {
		float out = side == 0 ? 1.0F : -1.0F;
		float open = smooth(0.0F, 1.0F, Mth.clamp(b[WendrakeMotion.WING], 0.0F, 1.0F)) * (1.0F - b[WendrakeMotion.CLIMB]) * (1.0F - fallen);
		ModelPart[] w = this.wings[side];
		PartPose folded = w[0].getInitialPose();
		float glide = b[WendrakeMotion.GLIDE];
		// it beats as it goes up, and only trims itself as it comes down
		float beats = b[WendrakeMotion.AIR] * Mth.clamp(b[WendrakeMotion.RISE] * 4.0F + 0.15F * (1.0F - glide), 0.0F, 1.0F);
		float stroke = Mth.sin(b[WendrakeMotion.BEAT] * 1.9F) * 34.0F * beats + Mth.sin(age * 0.09F) * 2.0F * glide;
		float lift = 13.0F - 6.0F * (1.0F - glide) + stroke - b[WendrakeMotion.BANK] * 0.35F * out;
		Quaternionf shut = new Quaternionf().rotationZYX(folded.zRot(), folded.yRot(), folded.xRot());
		Quaternionf wide = new Quaternionf().rotationZYX(rad(lift) * out, rad(-9.0F) * out, rad(-3.0F));
		lay(w[0], shut.slerp(wide, open));
		float loose = (breath * 0.8F + Mth.cos(b[WendrakeMotion.PHASE] * Mth.TWO_PI * 2.0F - 0.8F) * 2.4F * run) * (1.0F - open);
		w[0].zRot += rad(loose) * out;
		w[1].yRot = Mth.lerp(open, w[1].getInitialPose().yRot(), rad(7.0F) * out);
		w[2].yRot = Mth.lerp(open, w[2].getInitialPose().yRot(), rad(-14.0F) * out);
		w[3].yRot = Mth.lerp(open, w[3].getInitialPose().yRot(), rad(16.0F) * out);
		// the hand comes after the arm on every beat
		float after = Mth.sin(b[WendrakeMotion.BEAT] * 1.9F - 0.9F) * 26.0F * beats;
		w[2].zRot = rad(after * 0.5F + 2.0F) * out * open;
		w[3].zRot = rad(after * 0.7F + 5.0F * glide) * out * open;
		for (int i = 0; i < FEATHERS; i++) {
			ModelPart feather = this.feathers[side][i];
			float fan = i < 3 ? 10.0F - 4.0F * i : i < 7 ? 6.0F - 3.0F * (i - 3) : -6.0F - 11.0F * (i - 7);
			feather.yRot = Mth.lerp(open, feather.getInitialPose().yRot(), rad(fan) * out);
			if (i >= 7) {
				feather.xRot = rad((3.0F + (i - 7)) * glide + Mth.sin(age * 0.8F + i * 1.3F) * 1.6F * glide) * open;
			}
		}
		if (b[WendrakeMotion.CLIMB] > 0.0F) {
			// the claws of its wings hook up over one another
			float climb = smooth(0.0F, 1.0F, b[WendrakeMotion.CLIMB]);
			float reach = Mth.sin(b[WendrakeMotion.REACH] * Mth.TWO_PI + (side == 0 ? 0.0F : Mth.PI));
			Quaternionf hook = new Quaternionf().rotationZYX(rad(18.0F) * out, rad(-64.0F - 14.0F * reach) * out, rad(-20.0F));
			lay(w[0], this.held.rotationZYX(w[0].zRot, w[0].yRot, w[0].xRot).slerp(hook, climb));
			w[2].yRot = Mth.lerp(climb, w[2].yRot, rad(-34.0F + 26.0F * reach) * out);
			w[3].yRot = Mth.lerp(climb, w[3].yRot, rad(38.0F) * out);
		}
		if (fallen > 0.0F && side == 1) {
			// the upper one slips open over it
			w[0].zRot -= rad(9.0F) * fallen;
		}
	}

	/** A leg, worked back from where its foot is. */
	private void leg(final int side, final float[] b, final float pace, final float gait, final float run, final float sit, final float fallen) {
		float phase = b[WendrakeMotion.PHASE] + (side == 0 ? 0.0F : 0.5F);
		phase -= Mth.floor(phase);
		float duty = WendrakeMotion.duty(pace);
		float sweep = WendrakeMotion.sweep(pace);
		// where the foot is, back from under the hip and up from the ground; how the bone over it stands, and how the foot does
		float[] f = {REST_AT + (side == 0 ? 0.5F : -0.7F), SOLE, 14.0F, 0.0F};
		float[] g = new float[4];
		float fast = WendrakeMotion.fast(pace);
		float pushes = Mth.lerp(fast, -24.0F, -32.0F);
		float lands = Mth.lerp(run, 28.0F, 42.0F);
		if (phase < duty) {
			// flat under it, then up over the toes
			float on = phase / duty;
			float heel = OFF * smooth(0.58F, 1.0F, on);
			g[0] = sweep * (on - 0.5F) + 0.4F + TOES * (Mth.cos(rad(heel)) - 1.0F) - SOLE * Mth.sin(rad(heel));
			g[1] = clear(-heel);
			g[2] = Mth.lerp(on, lands, pushes);
			g[3] = -heel;
		} else {
			// folded up behind it, swung through under the body, and out before it
			float q = (phase - duty) / (1.0F - duty);
			float carries = sweep / duty * (1.0F - duty) * 0.45F;
			float leaves = sweep * 0.5F + TOES * (Mth.cos(rad(OFF)) - 1.0F) - SOLE * Mth.sin(rad(OFF));
			g[0] = hermite(q, leaves, -sweep * 0.5F, carries, carries) + 0.4F;
			g[2] = Mth.lerp(smooth(0.35F, 1.0F, q), pushes, lands) - Mth.lerp(run, 28.0F, 52.0F) * Mth.sin(Mth.PI * Math.min(1.0F, q / 0.8F));
			g[3] = Mth.lerp(smooth(0.3F, 0.9F, q), -OFF, 8.0F * (1.0F - smooth(0.88F, 1.0F, q))) - Mth.lerp(run, 22.0F, 42.0F) * Mth.sin(Mth.PI * Math.min(1.0F, q / 0.7F));
			float lifts = Mth.lerp(fast, Mth.lerp(run, 5.0F, 8.5F), 11.0F) * Mth.sin(Mth.PI * (float) Math.pow(q, 0.8));
			g[1] = Math.max(Mth.lerp(smooth(0.0F, 0.85F, q), clear(-OFF), SOLE) + lifts, clear(g[3]) + 0.8F * Mth.sin(Mth.PI * q));
		}
		blend(f, gait, g);
		float beat = Mth.TWO_PI * (b[WendrakeMotion.PHASE] + (side == 0 ? 0.0F : 0.5F));
		blend(f, b[WendrakeMotion.SWIM] * (1.0F - b[WendrakeMotion.CLIMB]), 6.0F + 7.0F * Mth.cos(beat), 5.5F + 4.0F * Mth.sin(beat), -30.0F - 22.0F * Mth.cos(beat + 0.6F),
			-40.0F - 26.0F * Mth.cos(beat));
		float air = b[WendrakeMotion.AIR] * (1.0F - b[WendrakeMotion.SWIM]) * (1.0F - b[WendrakeMotion.CLIMB]);
		float falls = smooth(0.05F, -0.45F, b[WendrakeMotion.RISE]);
		float glide = b[WendrakeMotion.GLIDE];
		blend(f, air, Mth.lerp(falls, 12.0F, -4.0F) + (side == 0 ? 2.0F : -3.0F), Mth.lerp(falls, 6.0F, 4.0F), Mth.lerp(falls, -48.0F, 24.0F), Mth.lerp(falls, -80.0F, -14.0F));
		blend(f, air * glide, 15.0F + (side == 0 ? 1.0F : -1.0F), 17.0F, -72.0F, -96.0F);
		float folds = Math.max(sit, WendrakeBack.buckles(b));
		blend(f, folds, -3.5F, SOLE, 84.0F, 0.0F);
		float thighs;
		float shins;
		float hips = 24.0F - this.body.y;
		float tarsus = f[2];
		float hockZ = 0.0F;
		float hockY = 0.0F;
		for (int i = 0; i < 12; i++) {
			hockZ = f[0] + TARSUS * Mth.sin(rad(tarsus));
			hockY = f[1] + TARSUS * Mth.cos(rad(tarsus));
			float far = Mth.sqrt(hockZ * hockZ + (hips - hockY) * (hips - hockY));
			if (far > THIGH + SHIN - 0.25F) {
				// out of reach: the bone over the foot stands up towards the hip
				tarsus += Mth.clamp(deg((float) Math.atan2(-f[0], hips - f[1])) - tarsus, -5.0F, 5.0F);
			} else if (far < NEAR && folds < 0.3F) {
				// no room for the thigh: that bone lies back further, and takes the joint over it down and forward
				tarsus -= 5.0F;
			} else {
				break;
			}
		}
		float dz = hockZ;
		float dy = hips - hockY;
		float far = Mth.clamp(Mth.sqrt(dz * dz + dy * dy), 2.6F, THIGH + SHIN - 0.05F);
		// angles from straight down, forward positive
		float along = (float) Math.atan2(-dz, dy);
		float knee = (float) Math.acos(Mth.clamp((THIGH * THIGH + far * far - SHIN * SHIN) / (2.0F * THIGH * far), -1.0F, 1.0F));
		// its thigh is not brought up past its own flank: the shin goes down from there instead
		thighs = Math.min(along + knee, FURTHEST_UP);
		float kneeZ = -THIGH * Mth.sin(thighs);
		float kneeY = -THIGH * Mth.cos(thighs);
		shins = (float) Math.atan2(-(dz - kneeZ), -(-dy - kneeY));
		float needs = clear(f[3]) + Mth.clamp(f[1] - clear(f[3]), 0.0F, 1.5F);
		for (int i = 0; i < 16 && thighs >= FURTHEST_UP && folds < 0.3F && hips + kneeY - SHIN * Mth.cos(shins) - TARSUS * Mth.cos(rad(tarsus)) < needs; i++) {
			// folded back until its foot clears the ground
			shins -= 0.06F;
			tarsus -= 1.5F;
		}
		float lean = this.body.xRot;
		if (b[WendrakeMotion.CLIMB] > 0.0F) {
			// up a face: its feet go up it by turns, before it and not under it
			float climb = smooth(0.0F, 1.0F, b[WendrakeMotion.CLIMB]);
			float reach = Mth.sin(b[WendrakeMotion.REACH] * Mth.TWO_PI + (side == 0 ? Mth.PI : 0.0F));
			thighs = Mth.lerp(climb, thighs, rad(82.0F + 24.0F * reach));
			shins = Mth.lerp(climb, shins, rad(-24.0F + 20.0F * reach));
			tarsus = Mth.lerp(climb, tarsus, 66.0F + 6.0F * reach);
			f[3] = Mth.lerp(climb, f[3], 74.0F);
		}
		if (fallen > 0.0F) {
			float slack = side == 0 ? 0.0F : 14.0F;
			float loose = smooth(0.75F, 1.0F, fallen);
			thighs = Mth.lerp(loose, thighs, rad(30.0F + slack));
			shins = Mth.lerp(loose, shins, rad(-36.0F + slack));
			tarsus = Mth.lerp(loose, tarsus, 2.0F + slack);
			f[3] = Mth.lerp(loose, f[3], -34.0F);
		}
		ModelPart[] leg = this.legs[side];
		leg[0].xRot = -thighs - lean * (1.0F - fallen);
		leg[1].xRot = thighs - shins;
		leg[2].xRot = shins - rad(tarsus);
		leg[3].xRot = rad(tarsus) - rad(f[3]);
		// the body rolls and turns over a foot, and does not take it along
		leg[0].zRot = -this.body.zRot * (1.0F - fallen) * (1.0F - air) + (side == 0 ? 1.0F : -1.0F) * rad(2.0F * run * gait - 7.0F * sit + 3.0F * air);
		// the leg it lies on is out along the ground
		leg[0].zRot -= rad(side == 0 ? 13.0F : 3.0F) * fallen;
		leg[0].yRot = -this.body.yRot * (1.0F - fallen);
		float curls = smooth(SOLE + 1.0F, SOLE + 6.0F, f[1]) * (1.0F - sit);
		leg[4].yRot *= 1.0F - 0.75F * curls;
		leg[5].yRot *= 1.0F - 0.75F * curls;
	}

	/** How high the joint of a foot pitched so has to be for no toe to be under the ground. */
	private static float clear(final float pitch) {
		float up = Mth.abs(Mth.sin(rad(pitch)));
		return SOLE * Mth.cos(rad(pitch)) + (pitch < 0.0F ? TOES : HEEL) * up;
	}

	private static void blend(final float[] f, final float part, final float... to) {
		for (int i = 0; i < f.length; i++) {
			f[i] = Mth.lerp(part, f[i], to[i]);
		}
	}

	/** Its saddle and all that hangs from it, swinging a little behind its going, and the reins from the saddle to its beak. */
	private void tack(final WendrakeRenderState state, final float[] b, final float pace, final float gait) {
		this.neck[0].visible = !state.within;
		this.saddle.visible = state.saddled;
		this.collar.visible = state.saddled;
		this.bridle.visible = state.saddled;
		if (!state.saddled) {
			return;
		}
		float beat = b[WendrakeMotion.PHASE] * Mth.TWO_PI * 2.0F;
		float hangs = -this.body.xRot;
		this.bell.xRot = -(this.turn(this.body, this.chest, this.neck[0]).getEulerAnglesZYX(this.spot).x) + rad(Mth.sin(beat - 1.4F) * (8.0F + 10.0F * WendrakeMotion.run(pace)) * gait);
		for (int side = 0; side < 2; side++) {
			float out = side == 0 ? 1.0F : -1.0F;
			this.reinBacks[side].visible = !state.within;
			this.reinFores[side].visible = !state.within;
			this.stirrups[side].xRot = hangs * 0.8F + rad(Mth.sin(beat - 1.1F) * 6.0F * gait * (1.0F - b[WendrakeMotion.RIDDEN]));
			this.bags[side].zRot += rad((1.5F + 2.5F * Mth.sin(beat - 0.9F)) * gait) * out;
			ModelPart back = this.reinBacks[side];
			ModelPart fore = this.reinFores[side];
			// where the bit is, seen from the saddle
			this.spot.set(-3.0F * out, 0.0F, -2.5F);
			carry(this.spot, this.bridle);
			carry(this.spot, this.head);
			carry(this.spot, this.neck[2]);
			carry(this.spot, this.neck[1]);
			carry(this.spot, this.neck[0]);
			carry(this.spot, this.chest);
			float bitX = this.spot.x - this.saddle.x;
			float bitY = this.spot.y - this.saddle.y;
			float bitZ = this.spot.z - this.saddle.z;
			float slack = state.reined ? 0.8F : 3.2F;
			float midX = Mth.lerp(0.46F, back.x, bitX) - 2.0F * out;
			float midY = Mth.lerp(0.46F, back.y, bitY) + slack;
			float midZ = Mth.lerp(0.46F, back.z, bitZ);
			aim(back, midX, midY, midZ, 12.0F);
			fore.setPos(midX, midY, midZ);
			aim(fore, bitX, bitY, bitZ, 14.0F);
		}
	}

	/** Turns a strap that lies {@code length} forward so that it reaches from where it is to a place. */
	private static void aim(final ModelPart strap, final float x, final float y, final float z, final float length) {
		float dx = x - strap.x;
		float dy = y - strap.y;
		float dz = z - strap.z;
		float flat = Mth.sqrt(dx * dx + dz * dz);
		strap.yRot = (float) Math.atan2(-dx, -dz);
		strap.xRot = (float) Math.atan2(dy, flat);
		strap.zRot = 0.0F;
		strap.zScale = Mth.sqrt(flat * flat + dy * dy) / length;
	}

	/** Takes a place in {@code part}'s own frame out into the frame it hangs in. */
	private static void carry(final Vector3f place, final ModelPart part) {
		place.mul(part.xScale, part.yScale, part.zScale);
		new Quaternionf().rotationZYX(part.zRot, part.yRot, part.xRot).transform(place);
		place.add(part.x, part.y, part.z);
	}

	/** How the last of a chain of parts is turned, all told. */
	private Quaternionf turn(final ModelPart... chain) {
		this.turn.identity();
		for (ModelPart part : chain) {
			this.turn.rotateZYX(part.zRot, part.yRot, part.xRot);
		}
		return this.turn;
	}

	private static void lay(final ModelPart part, final Quaternionf turn) {
		Vector3f angles = turn.getEulerAnglesZYX(new Vector3f());
		part.setRotation(angles.x, angles.y, angles.z);
	}

	private static float hermite(final float t, final float from, final float to, final float leaves, final float comes) {
		float t2 = t * t;
		float t3 = t2 * t;
		return (2.0F * t3 - 3.0F * t2 + 1.0F) * from + (t3 - 2.0F * t2 + t) * leaves + (-2.0F * t3 + 3.0F * t2) * to + (t3 - t2) * comes;
	}

	private static float rad(final float degrees) {
		return degrees * Mth.DEG_TO_RAD;
	}

	private static float deg(final float radians) {
		return radians * Mth.RAD_TO_DEG;
	}
}
