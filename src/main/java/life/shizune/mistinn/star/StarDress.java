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
 * says how far all of it is thrown open: from the shoulder out, one joint after another.
 */
final class StarDress implements Dress {
	/** How far all of it is opened, 0 to 1. */
	static final Channel OPENS = Channel.SAILS;
	private static final float RAD = (float) Math.PI / 180.0F;
	private static final int BLADES = 3;
	private static final int CROWN = 4;
	private static final int RIBS = 6;
	private static final int FINS = 14;
	/** Which way each length of an arm goes when it is open, from the shoulder to the hand, and then each of its blades: to its own side, up, and ahead. */
	private static final Vector3f[] ARM = {new Vector3f(0.80F, 0.80F, -0.30F), new Vector3f(0.62F, 0.75F, 0.30F), new Vector3f(0.10F, -0.18F, 1.0F)};
	private static final Vector3f[] FAN = {new Vector3f(0.62F, 0.78F, -0.16F), new Vector3f(0.97F, 0.22F, -0.18F), new Vector3f(0.90F, -0.40F, -0.14F)};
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
	private float clock;

	StarDress(final Skeleton bones) {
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
			arm.opened[i] = turned(new Vector3f(next).sub(bones.rest(arm.joints[i])), ARM[i], s, 0.0F);
		}
		for (int i = 0; i < BLADES; i++) {
			arm.blades[i] = new int[] {bones.find("lance" + (i + 1) + "a" + of), bones.find("lance" + (i + 1) + "b" + of)};
			Vector3f lies = new Vector3f(bones.rest(arm.blades[i][1])).sub(bones.rest(arm.blades[i][0]));
			arm.fanned[i] = new Quaternionf[] {turned(lies, FAN[i], s, 0.0F), turned(lies, FAN[i], s, BENDS)};
			arm.fan[i] = new Weight(2.5F - 0.25F * i, 0.55F);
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
			this.arm(body.pose, side, open, breath, time);
		}
		for (Strand each : this.strands) {
			each.step(body, time);
		}
	}

	private void head(final Body body, final float breath, final float time) {
		Pose pose = body.pose;
		float up = this.stands.toward(this.opens.at, time);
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
	private void arm(final Pose pose, final int side, final float open, final float breath, final float time) {
		Arm arm = this.arms[side];
		float s = side == 0 ? 1.0F : -1.0F;
		float comes = open;
		this.from.identity();
		for (int i = 0; i < 3; i++) {
			comes = arm.come[i].toward(comes, time);
			toward(arm.opened[i], comes, this.to);
			// it goes up and out by a hair as it breathes, and sinks again
			this.to.rotateLocalZ(-s * (0.5F + 0.3F * i) * breath * RAD).rotateLocalX(0.6F * sin(0.55F, 1.1F * i + 0.7F * side) * RAD);
			this.lay(pose, arm.joints[i]);
		}
		Quaternionf hand = new Quaternionf(this.from);
		for (int i = 0; i < BLADES; i++) {
			float apart = arm.fan[i].toward(comes, time);
			this.from.set(hand);
			for (int k = 0; k < 2; k++) {
				toward(arm.fanned[i][k], apart, this.to);
				// the three of them open and close on each other, no more than a breath of air would have them
				this.to.rotateLocalX(((1 - i) * 1.3F * breath + (0.5F + 0.5F * k) * sin(0.7F, 1.4F * i + 0.9F * side)) * RAD);
				this.lay(pose, arm.blades[i][k]);
			}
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

	/** A slow back and forth, so many radians a second and so far on in it. */
	private float sin(final float pace, final float on) {
		return (float) Math.sin(this.clock * pace + on);
	}
}
