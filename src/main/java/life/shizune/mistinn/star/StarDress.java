package life.shizune.mistinn.star;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import life.shizune.mistinn.living.Body;
import life.shizune.mistinn.living.Channel;
import life.shizune.mistinn.living.Dress;
import life.shizune.mistinn.living.Pose;
import life.shizune.mistinn.living.Skeleton;
import life.shizune.mistinn.living.Strand;
import life.shizune.mistinn.living.Weight;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * What the starwake has that no other creature has: an arm over either shoulder with three long blades to it, whose outer side is
 * the night; plates down its breast that part when it draws breath; four pairs of blades laid back from its head, fins down its
 * back, and a tail that ends in two. The arms are no wings, so the channel a move keeps for the light in those is its own, and
 * says how far all of it is thrown open: from the shoulder out, one joint after another. So are those that a wing would be beaten
 * by: each arm has its blades laid back to blow behind it, or thrown over and put before it like a lance, or held out to its
 * side like a scythe, or anything between two of those.
 */
public final class StarDress implements Dress {
	/** How far all of it is opened, 0 to 1. */
	static final Channel OPENS = Channel.SAILS;
	/** How far each arm is laid out to blow behind it, put before it like a lance, and held out to its side like a scythe. */
	static final Channel JET_LEFT = Channel.LEFT_WING_RAISE;
	static final Channel JET_RIGHT = Channel.RIGHT_WING_RAISE;
	static final Channel LANCE_LEFT = Channel.LEFT_WING_SWEEP;
	static final Channel LANCE_RIGHT = Channel.RIGHT_WING_SWEEP;
	static final Channel SCYTHE_LEFT = Channel.LEFT_WING_TWIST;
	static final Channel SCYTHE_RIGHT = Channel.RIGHT_WING_TWIST;
	/** How far round ahead all of an arm is brought besides, and how far up, in degrees; and how far its blades stand apart. */
	static final Channel ROUND_LEFT = Channel.LEFT_WING_FOLD;
	static final Channel ROUND_RIGHT = Channel.RIGHT_WING_FOLD;
	static final Channel LIFT_LEFT = Channel.LEFT_CLAW_Y;
	static final Channel LIFT_RIGHT = Channel.RIGHT_CLAW_Y;
	static final Channel FAN_LEFT = Channel.LEFT_WING_FAN;
	static final Channel FAN_RIGHT = Channel.RIGHT_WING_FAN;
	/** How brightly the edges of each arm burn, over and above what there is in it to burn: less than nothing for not at all. That moves nothing of it either. */
	static final Channel GLINT_LEFT = Channel.LEFT_CLAW_Z;
	static final Channel GLINT_RIGHT = Channel.RIGHT_CLAW_Z;
	/** How far its crown stands up, and how hard it blows: that is light and sound, and moves nothing of it. */
	static final Channel CREST = Channel.THROAT;
	static final Channel BLOWS = Channel.FIRE;
	private static final float RAD = (float) Math.PI / 180.0F;
	private static final int BLADES = 3;
	private static final int CROWN = 4;
	private static final int RIBS = 6;
	private static final int FINS = 14;
	/** How many ways there are for an arm to be held, and how many joints it has from the shoulder to its blades. */
	private static final int HELD = 3;
	private static final int JOINTS = 4;
	/** How quickly each joint answers, in times a second: the further out the later. */
	private static final float[] ANSWERS = {5.6F, 4.9F, 4.3F, 3.9F};
	/** Which way each length of an arm goes when it is open, from the shoulder to the hand, and then each of its blades: to its own side, up, and ahead. */
	private static final Vector3f[] ARM = {new Vector3f(0.80F, 0.80F, -0.30F), new Vector3f(0.62F, 0.75F, 0.30F), new Vector3f(0.10F, -0.18F, 1.0F)};
	private static final Vector3f[] FAN = {new Vector3f(0.62F, 0.78F, -0.16F), new Vector3f(0.97F, 0.22F, -0.18F), new Vector3f(0.90F, -0.40F, -0.14F)};
	/** The same for an arm that blows behind it, for one put before it, and for one held out to its side. */
	private static final Vector3f[][] HELD_ARM = {
		{new Vector3f(0.88F, 0.28F, -0.45F), new Vector3f(0.80F, -0.05F, 0.55F), new Vector3f(0.06F, -0.10F, 1.0F)},
		{new Vector3f(0.52F, 0.52F, 0.76F), new Vector3f(0.10F, -0.42F, 0.92F), new Vector3f(-0.06F, -0.42F, 0.90F)},
		{new Vector3f(0.75F, 0.35F, 0.30F), new Vector3f(0.50F, -0.80F, 0.25F), new Vector3f(0.55F, -0.35F, 0.75F)}};
	private static final Vector3f[][] HELD_FAN = {
		{new Vector3f(0.14F, 0.13F, -1.0F), new Vector3f(0.22F, 0.0F, -1.0F), new Vector3f(0.10F, -0.14F, -1.0F)},
		{new Vector3f(-0.02F, -0.30F, 1.0F), new Vector3f(-0.01F, -0.34F, 1.0F), new Vector3f(0.0F, -0.38F, 1.0F)},
		{new Vector3f(1.0F, -0.20F, 0.12F), new Vector3f(1.0F, -0.27F, -0.10F), new Vector3f(1.0F, -0.34F, -0.32F)}};
	private static final int LANCE = 1;
	private static final Channel[][] ASKS = {{JET_LEFT, JET_RIGHT}, {LANCE_LEFT, LANCE_RIGHT}, {SCYTHE_LEFT, SCYTHE_RIGHT}};
	/** Where its blades stand half way from behind it to before it: over the top of it, and a little apart. */
	private static final Vector3f[] HALF_WAY = {new Vector3f(0.10F, 1.0F, 0.18F), new Vector3f(0.16F, 1.0F, -0.02F), new Vector3f(0.12F, 1.0F, -0.22F)};
	/**
	 * What is put before it like a lance is brought round at the wrist to whatever it is meant for: this far at the most, in
	 * degrees, and to this side of that by half what is between the two of them, in metres.
	 */
	private static final float TURNS = 24.0F;
	private static final float BESIDE = 1.1F;
	/** How high over the ground the ends of its arms and the middle of its blades are kept, and how far the ends of those go into it, in metres. */
	private static final float HAND_CLEARS = 0.7F;
	private static final float EDGE_CLEARS = 0.3F;
	private static final float GOES_IN = 0.9F;
	/** How much more its end comes over than its root. */
	private static final float BENDS = 0.06F;
	/** How far each pair of its crown stands up when it is open, and goes out to its side, in degrees. */
	private static final float[][] STANDS = {{20.0F, 0.0F}, {16.0F, 6.0F}, {6.0F, 12.0F}, {-4.0F, 14.0F}};

	/** One of its arms: its joints, where each goes when it is open, as it lies in its breast, and how far it has come to that. */
	private static final class Arm {
		private final int[] joints = new int[3];
		private final Quaternionf[] opened = new Quaternionf[3];
		private final int[][] blades = new int[BLADES][2];
		private final Quaternionf[][] fanned = new Quaternionf[BLADES][2];
		private final Weight[] come = {new Weight(1.1F, 0.72F), new Weight(1.5F, 0.66F), new Weight(1.9F, 0.62F)};
		private final Weight[] fan = new Weight[BLADES];
		/** The same for each way it can be held: where its joints go, and its blades, and how far each joint has come to that. */
		private final Quaternionf[][] held = new Quaternionf[HELD][3];
		private final Quaternionf[][][] laid = new Quaternionf[HELD][BLADES][2];
		private final Quaternionf[] half = new Quaternionf[BLADES];
		private final Weight[][] goes = new Weight[HELD][JOINTS];
		private final Weight[] round = new Weight[JOINTS];
		private final Weight[] lift = new Weight[JOINTS];
		/** From each joint to the next as it all lies at rest, and from that of each blade to the middle of it. */
		private final Vector3f[] lies = new Vector3f[3];
		private final Vector3f[] edge = new Vector3f[BLADES];
		private final Weight turns = new Weight(3.4F, 0.9F);
	}

	private final Arm[] arms = new Arm[2];
	private final int[][] crown = new int[2][];
	private final int[][] ribs = new int[2][];
	private final int[] fins;
	private final int[] tongue;
	private final List<Strand> strands = new ArrayList<>();
	private final Weight opens = new Weight(1.2F, 0.75F);
	private final Weight breast = new Weight(1.6F, 0.7F);
	private final Weight stands = new Weight(1.9F, 0.55F);
	private final Weight[] raised = new Weight[FINS];
	private final Quaternionf from = new Quaternionf();
	private final Quaternionf to = new Quaternionf();
	private final Vector3f goes = new Vector3f();
	private float clock;

	public StarDress(final Skeleton bones) {
		this.fins = IntStream.rangeClosed(1, FINS).map(i -> bones.find("fin" + i)).toArray();
		this.tongue = new int[] {bones.find("tongue1"), bones.find("tongue2")};
		for (int i = 0; i < FINS; i++) {
			this.raised[i] = new Weight(3.2F, 0.6F);
		}
		for (int side = 0; side < 2; side++) {
			String of = side == 0 ? "_l" : "_r";
			this.arms[side] = arm(bones, of, side == 0 ? 1.0F : -1.0F);
			this.crown[side] = IntStream.rangeClosed(1, CROWN).map(i -> bones.find("crown" + i + of)).toArray();
			this.ribs[side] = IntStream.rangeClosed(1, RIBS).map(i -> bones.find("rib" + i + of)).toArray();
			this.hangs(bones, "cuff" + of, new Vector3f(0.0F, 0.4F, -2.0F));
			this.hangs(bones, "feather" + of, new Vector3f(0.0F, 0.5F, -1.6F));
		}
		this.strand(bones, new float[] {1.1F, 0.38F, 0.10F, 0.40F, 1.2F}, new Vector3f(0.0F, 0.3F, -3.4F), "veil1", "veil2", "veil3");
		this.strand(bones, new float[] {2.6F, 0.30F, 0.04F, 0.16F, 0.4F}, new Vector3f(0.0F, 1.25F, -5.0F), "needle1", "needle2");
	}

	private static Arm arm(final Skeleton bones, final String of, final float s) {
		Arm arm = new Arm();
		Vector3f hand = new Vector3f(4.90F * s, 11.75F, 8.6F);
		for (int i = 0; i < 3; i++) {
			arm.joints[i] = bones.find("wing" + (i + 1) + of);
		}
		for (int i = 0; i < 3; i++) {
			Vector3f next = i < 2 ? bones.rest(arm.joints[i + 1]) : hand;
			Vector3f lies = new Vector3f(next).sub(bones.rest(arm.joints[i]));
			arm.lies[i] = lies;
			arm.opened[i] = turned(lies, ARM[i], s, 0.0F);
			for (int way = 0; way < HELD; way++) {
				arm.held[way][i] = turned(lies, HELD_ARM[way][i], s, 0.0F);
			}
		}
		for (int k = 0; k < JOINTS; k++) {
			for (int way = 0; way < HELD; way++) {
				arm.goes[way][k] = new Weight(ANSWERS[k], 0.8F);
			}
			arm.round[k] = new Weight(ANSWERS[k], 0.8F);
			arm.lift[k] = new Weight(ANSWERS[k], 0.8F);
		}
		for (int i = 0; i < BLADES; i++) {
			arm.blades[i] = new int[] {bones.find("lance" + (i + 1) + "a" + of), bones.find("lance" + (i + 1) + "b" + of)};
			Vector3f lies = new Vector3f(bones.rest(arm.blades[i][1])).sub(bones.rest(arm.blades[i][0]));
			arm.edge[i] = lies;
			arm.fanned[i] = new Quaternionf[] {turned(lies, FAN[i], s, 0.0F), turned(lies, FAN[i], s, BENDS)};
			arm.fan[i] = new Weight(2.5F - 0.25F * i, 0.55F);
			arm.half[i] = turned(lies, HALF_WAY[i], s, 0.0F);
			for (int way = 0; way < HELD; way++) {
				for (int k = 0; k < 2; k++) {
					arm.laid[way][i][k] = way != LANCE ? turned(lies, HELD_FAN[way][i], s, k * BENDS)
						: turned(new Vector3f(HALF_WAY[i]).mul(s, 1.0F, 1.0F), HELD_FAN[way][i], s, k * BENDS).mul(arm.half[i]);
				}
			}
		}
		return arm;
	}

	/** The shortest turn from the way a thing lies to the way it is to go. */
	private static Quaternionf turned(final Vector3f lies, final Vector3f goes, final float s, final float over) {
		return new Quaternionf().rotationTo(lies, new Vector3f(goes.x * s, goes.y - over, goes.z));
	}

	/** One that swings so: how often, how soon it is still, how much it is left behind, how far it bends and how much it sags; and how the last of its joints goes on. */
	private void strand(final Skeleton bones, final float[] swings, final Vector3f on, final String... names) {
		int[] joints = IntStream.range(0, names.length).map(i -> bones.find(names[i])).toArray();
		Vector3f end = new Vector3f(bones.rest(joints[joints.length - 1])).add(on);
		this.strands.add(new Strand(bones, end, swings[0], swings[1], swings[2], swings[3], swings[4], joints));
	}

	private void hangs(final Skeleton bones, final String name, final Vector3f way) {
		this.strand(bones, new float[] {3.4F, 0.36F, 0.02F, 0.14F, 0.5F}, way, name);
	}

	/** How far it stands open now, and its breast, for the light in it. */
	float open() {
		return Math.clamp(this.opens.at, 0.0F, 1.0F);
	}

	float drawn() {
		return Math.clamp(this.breast.at, 0.0F, 1.0F);
	}

	@Override
	public void lay(final Body body, final float time) {
		this.clock += time;
		float open = this.opens.toward(Math.clamp(body.ask(OPENS), -0.1F, 1.1F), time);
		float breath = body.full() * (1.0F + body.ask(Channel.BREATH));
		this.head(body, breath, time);
		this.breast(body, breath, time);
		this.fins(body.pose, breath, time);
		for (int side = 0; side < 2; side++) {
			this.arm(body, side, open, breath, time);
		}
		for (Strand each : this.strands) {
			each.step(body, time);
		}
	}

	private void head(final Body body, final float breath, final float time) {
		Pose pose = body.pose;
		float up = this.stands.toward(this.opens.at + body.ask(CREST), time);
		for (int i = 0; i < CROWN; i++) {
			float stirs = 1.1F * sin(0.8F, 0.9F * i) + 1.2F * breath;
			for (int side = 0; side < 2; side++) {
				float s = side == 0 ? 1.0F : -1.0F;
				pose.turn[this.crown[side][i]].rotationY(s * STANDS[i][1] * up * RAD).rotateX((STANDS[i][0] * up + stirs) * RAD);
			}
		}
		float hangs = Math.clamp((body.ask(Channel.JAW) - 10.0F) / 24.0F, 0.0F, 1.0F);
		pose.turn[this.tongue[0]].rotationX(-8.0F * hangs * RAD);
		pose.turn[this.tongue[1]].rotationX(-10.0F * hangs * RAD);
	}

	/** The plates that meet over the light in its breast part a little with every breath, from the throat down, and wide as it opens. */
	private void breast(final Body body, final float breath, final float time) {
		float wide = this.breast.toward(Math.max(this.opens.at, body.ask(Channel.CAGE)), time);
		for (int i = 0; i < RIBS; i++) {
			float part = Math.clamp(wide, -0.1F, 1.2F) + 0.16F * Math.max(0.0F, breath) + 0.05F * sin(1.0F, -0.6F * i);
			for (int side = 0; side < 2; side++) {
				float s = side == 0 ? 1.0F : -1.0F;
				body.pose.turn[this.ribs[side][i]].rotationY(s * 14.0F * part * RAD).rotateZ(s * 20.0F * part * RAD);
			}
		}
	}

	private void fins(final Pose pose, final float breath, final float time) {
		float up = this.opens.at;
		for (int i = 0; i < FINS; i++) {
			up = this.raised[i].toward(up, time);
			pose.turn[this.fins[i]].rotationX((22.0F * up + 1.4F * sin(0.9F, -0.5F * i) + 1.2F * breath) * RAD);
		}
	}

	/** Each joint comes round to where it goes, as that lies in its breast, and not by way of the one before it: so the hand keeps its point ahead while the arm goes out. */
	private void arm(final Body body, final int side, final float open, final float breath, final float time) {
		Arm arm = this.arms[side];
		Pose pose = body.pose;
		float s = side == 0 ? 1.0F : -1.0F;
		for (int k = 0; k < JOINTS; k++) {
			for (int way = 0; way < HELD; way++) {
				arm.goes[way][k].toward(body.ask(ASKS[way][side]), time);
			}
			arm.round[k].toward(body.ask(side == 0 ? ROUND_LEFT : ROUND_RIGHT), time);
			arm.lift[k].toward(body.ask(side == 0 ? LIFT_LEFT : LIFT_RIGHT), time);
		}
		float comes = open;
		this.from.identity();
		for (int i = 0; i < 3; i++) {
			comes = arm.come[i].toward(comes, time);
			toward(arm.opened[i], comes, this.to);
			for (int way = 0; way < HELD; way++) {
				this.goes(arm.held[way][i], arm.goes[way][i].at);
			}
			// it goes up and out by a hair as it breathes, and sinks again
			this.to.rotateLocalZ(-s * (0.5F + 0.3F * i) * breath * RAD).rotateLocalX(0.6F * sin(0.55F, 1.1F * i + 0.7F * side) * RAD);
			this.to.rotateLocalX(-arm.lift[i].at * RAD).rotateLocalY(-s * arm.round[i].at * RAD);
			this.lay(pose, arm.joints[i]);
			this.stops(body, arm.joints[i], arm.lies[i], HAND_CLEARS);
		}
		Quaternionf hand = new Quaternionf(this.from);
		float wide = body.ask(side == 0 ? FAN_LEFT : FAN_RIGHT);
		float turns = arm.turns.toward(this.turns(body, arm, s), time);
		for (int i = 0; i < BLADES; i++) {
			float apart = arm.fan[i].toward(comes, time);
			this.from.set(hand);
			for (int k = 0; k < 2; k++) {
				toward(arm.fanned[i][k], apart, this.to);
				for (int way = 0; way < HELD; way++) {
					float how = arm.goes[way][JOINTS - 1].at;
					if (way == LANCE && how > 0.0F) {
						// what lies behind and goes before goes over the top of it, and not round beside or under it
						this.goes(arm.half[i], Math.min(1.0F, how * 2.0F));
						this.goes(arm.laid[way][i][k], Math.max(0.0F, how * 2.0F - 1.0F));
					} else {
						this.goes(arm.laid[way][i][k], how);
					}
				}
				this.to.rotateLocalY(turns * RAD);
				// the three of them open and close on each other, no more than a breath of air would have them
				this.to.rotateLocalX(((1 - i) * (1.3F * breath + 9.0F * wide) + (0.5F + 0.5F * k) * sin(0.7F, 1.4F * i + 0.9F * side)) * RAD);
				this.to.rotateLocalX(-arm.lift[JOINTS - 1].at * RAD).rotateLocalY(-s * arm.round[JOINTS - 1].at * RAD);
				this.lay(pose, arm.blades[i][k]);
				this.stops(body, arm.blades[i][k], arm.edge[i], k == 0 ? EDGE_CLEARS : -GOES_IN);
			}
		}
	}

	/** How far round to its left its blades have to be brought to have what it is aimed at before them, for as much as they are put there, in degrees. */
	private float turns(final Body body, final Arm arm, final float s) {
		float how = Math.clamp(arm.goes[LANCE][JOINTS - 1].at * 2.0F - 1.0F, 0.0F, 1.0F);
		if (how <= 0.0F) {
			return 0.0F;
		}
		Pose pose = body.pose;
		pose.carry(arm.blades[1][0]);
		Vector3f from = pose.at[arm.blades[1][0]];
		Vector3f way = this.goes.set(HELD_FAN[LANCE][1]).rotate(pose.way[pose.bones.parent(arm.joints[0])]);
		float cos = (float) Math.cos(body.yaw);
		float sin = (float) Math.sin(body.yaw);
		// one alone goes for the middle of it, and two together to either side
		float beside = BESIDE * s * Math.clamp(body.ask(ASKS[LANCE][s > 0.0F ? 1 : 0]), 0.0F, 1.0F);
		float x = (float) (body.aimedX() - body.x) - from.x + beside * cos;
		float z = (float) (body.aimedZ() - body.z) - from.z + beside * sin;
		float off = (float) Math.toDegrees(Math.atan2(x, z) - Math.atan2(way.x, way.z));
		off -= 360.0F * Math.round(off / 360.0F);
		return Math.abs(off) > 90.0F ? 0.0F : how * Math.clamp(off, -TURNS, TURNS);
	}

	/** Brings what it lies like now this much of the way over to lying like that. */
	private void goes(final Quaternionf held, final float how) {
		if (Math.abs(how) > 1.0E-4F) {
			this.to.slerp(held, Math.clamp(how, -0.12F, 1.1F));
		}
	}

	private static void toward(final Quaternionf opened, final float how, final Quaternionf into) {
		into.identity().slerp(opened, Math.clamp(how, -0.06F, 1.08F));
	}

	/** Turns a joint so that it lies as {@link #to} has it, upon one that lies as {@link #from} has it; the next lies upon this one. */
	private void lay(final Pose pose, final int joint) {
		this.from.conjugate().mul(this.to, pose.turn[joint]);
		this.from.set(this.to);
	}

	/** What would be under the ground goes no further into it than this: it is brought up about where it grows until its end is this high over that. */
	private void stops(final Body body, final int joint, final Vector3f lies, final float clears) {
		Pose pose = body.pose;
		pose.carry(joint);
		Vector3f way = this.goes.set(lies).rotate(pose.way[joint]);
		float floor = clears - body.above - pose.at[joint].y;
		float flat = (float) Math.hypot(way.x, way.z);
		if (way.y >= floor || flat < 1.0E-3F) {
			return;
		}
		float long1 = way.length();
		float down = Math.clamp(floor / long1, -0.99F, 0.99F);
		float out = (float) Math.sqrt(1.0F - down * down) * long1 / flat;
		this.to.rotationTo(way, new Vector3f(way.x * out, down * long1, way.z * out));
		pose.face(joint, this.to.mul(pose.way[joint], new Quaternionf()));
	}

	/** A slow back and forth, so many radians a second and so far on in it. */
	private float sin(final float pace, final float on) {
		return (float) Math.sin(this.clock * pace + on);
	}
}
