package life.shizune.mistinn.rouge;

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
import org.joml.Vector3f;

/**
 * What the rougeveil has that no other creature has: a flower behind its head, ten petals and six threads of it; silk upon silk
 * along its back and over its shoulders; and a tail that comes apart at the end into nine. None of it is ever quite still. All of
 * it can be opened, from the flower back, and each piece comes after the one before it. It has no wings, so the channel a move
 * keeps for the light in those is its own.
 */
public final class RougeDress implements Dress {
	/** How far all of it is opened, 0 to 1. */
	public static final Channel OPENS = Channel.SAILS;
	/** And the flower alone, which may be drawn together as well; the silks along its back; and its tails. */
	public static final Channel CREST = Channel.LEFT_WING_RAISE;
	public static final Channel SILKS = Channel.LEFT_WING_SWEEP;
	public static final Channel FANS = Channel.LEFT_WING_FAN;
	/** How many of its tails have been flicked forward, one after another. */
	public static final Channel FLICK = Channel.LEFT_WING_TWIST;
	/** How far its lips are drawn up off its teeth. */
	public static final Channel LIPS = Channel.LEFT_WING_FOLD;
	private static final float RAD = (float) Math.PI / 180.0F;
	/** How far round from upright each petal stands, in degrees. */
	private static final float[] STANDS = {14.0F, 40.0F, 67.0F, 96.0F, 128.0F};
	private static final int SILKEN = 11;
	private static final int SLEEVES = 3;
	private static final int THREADS = 3;
	private static final int TAILS = 9;

	private final int[][] petals = new int[2][];
	private final int[][] silks = new int[2][];
	private final int[][] sleeves = new int[2][];
	private final int[][] tails = new int[TAILS][];
	private final int[] cheeks;
	private final int[] lips;
	private final int[] tongue;
	private final List<Strand> strands = new ArrayList<>();
	private final Weight opens = new Weight(1.3F, 0.7F);
	/** The silks go up one after another, and the nine open last. */
	private final Weight[] after = new Weight[SILKEN];
	private final Weight fans = new Weight(0.8F, 0.6F);
	private final Weight crest = new Weight(4.6F, 0.55F);
	private final Weight back = new Weight(2.0F, 0.6F);
	private final Weight snarl = new Weight(4.0F, 0.8F);
	/** Which of its tails stand up because they are lit, by how far each has come. */
	private final Weight[] stand = new Weight[TAILS];
	private int lit;
	private float clock;

	public RougeDress(final Skeleton bones) {
		this.cheeks = new int[] {bones.find("cheek_l"), bones.find("cheek_r")};
		this.lips = new int[] {bones.find("lip_l"), bones.find("lip_r")};
		this.tongue = new int[] {bones.find("tongue1"), bones.find("tongue2")};
		for (int i = 0; i < TAILS; i++) {
			this.stand[i] = new Weight(1.6F, 0.6F);
		}
		for (int i = 0; i < SILKEN; i++) {
			this.after[i] = new Weight(2.4F - 0.12F * i, 0.5F);
		}
		for (int side = 0; side < 2; side++) {
			String of = side == 0 ? "_l" : "_r";
			this.petals[side] = row(bones, "petal", STANDS.length, of);
			this.silks[side] = row(bones, "silk", SILKEN, of);
			this.sleeves[side] = row(bones, "sleeve", SLEEVES, of);
			this.pairs(bones, "petal", STANDS.length, of, new float[] {3.0F, 0.26F, 0.05F, 0.35F, 1.0F});
			this.pairs(bones, "silk", SILKEN, of, new float[] {2.3F, 0.30F, 0.05F, 0.35F, 1.5F});
			this.pairs(bones, "sleeve", SLEEVES, of, new float[] {1.6F, 0.34F, 0.06F, 0.40F, 3.0F});
			for (int i = 1; i <= THREADS; i++) {
				this.strand(bones, new float[] {1.9F, 0.16F, 0.08F, 0.30F, 1.5F}, "thread" + i + "a" + of, "thread" + i + "b" + of, "thread" + i + "c" + of, "thread" + i + "d" + of);
			}
			this.hangs(bones, "cuff" + of, new Vector3f(0.0F, -0.5F, -1.5F));
			this.hangs(bones, "feather" + of, new Vector3f(0.0F, -0.4F, -1.3F));
		}
		for (int k = 0; k < TAILS; k++) {
			String name = "plume" + (k + 1);
			this.tails[k] = new int[] {bones.find(name + "a"), bones.find(name + "b"), bones.find(name + "c")};
			this.strand(bones, new float[] {1.0F, 0.40F, 0.10F, 0.50F, 1.5F}, name + "a", name + "b", name + "c");
		}
	}

	private static int[] row(final Skeleton bones, final String name, final int many, final String side) {
		return IntStream.rangeClosed(1, many).map(i -> bones.find(name + i + side)).toArray();
	}

	private void pairs(final Skeleton bones, final String name, final int many, final String side, final float[] swings) {
		for (int i = 1; i <= many; i++) {
			this.strand(bones, swings, name + i + side, name + i + "_end" + side);
		}
	}

	/** So many of its tails are lit, from the one in the middle out. */
	public void lit(final int many) {
		this.lit = many;
	}

	/** What is asked of one of those that a move done to the other side asks of the other wing it has not got. */
	private static float ask(final Body body, final Channel channel) {
		return body.ask(channel) + body.ask(channel == CREST ? Channel.RIGHT_WING_RAISE : channel == SILKS ? Channel.RIGHT_WING_SWEEP : channel == FANS ? Channel.RIGHT_WING_FAN
			: channel == FLICK ? Channel.RIGHT_WING_TWIST : Channel.RIGHT_WING_FOLD);
	}

	/** One that swings so: how often, how soon it is still, how much it is left behind, how far it bends and how much it sags. The last of its joints is as long as the one before. */
	private void strand(final Skeleton bones, final float[] swings, final String... names) {
		int[] joints = IntStream.range(0, names.length).map(i -> bones.find(names[i])).toArray();
		Vector3f last = bones.rest(joints[joints.length - 1]);
		Vector3f end = new Vector3f(last).mul(2.0F).sub(bones.rest(joints[joints.length - 2]));
		this.strands.add(new Strand(bones, end, swings[0], swings[1], swings[2], swings[3], swings[4], joints));
	}

	private void hangs(final Skeleton bones, final String name, final Vector3f way) {
		int joint = bones.find(name);
		this.strands.add(new Strand(bones, new Vector3f(bones.rest(joint)).add(way), 3.0F, 0.36F, 0.03F, 0.4F, 5.0F, joint));
	}

	/** How far it stands open now, for the light in it. */
	float open() {
		return Math.clamp(this.opens.at, 0.0F, 1.0F);
	}

	@Override
	public void lay(final Body body, final float time) {
		this.clock += time;
		float open = this.opens.toward(Math.clamp(body.ask(OPENS), -0.1F, 1.15F), time);
		float breath = body.full() * (1.0F + body.ask(Channel.BREATH));
		this.head(body, open + this.crest.toward(ask(body, CREST), time), breath, this.snarl.toward(Math.clamp(ask(body, LIPS), 0.0F, 1.1F), time));
		this.silk(body.pose, open + this.back.toward(ask(body, SILKS), time), breath, time);
		this.nine(body.pose, open + ask(body, FANS), ask(body, FLICK), time);
		for (Strand each : this.strands) {
			each.step(body, time);
		}
	}

	private void head(final Body body, final float open, final float breath, final float bared) {
		Pose pose = body.pose;
		float jaw = body.ask(Channel.JAW);
		for (int side = 0; side < 2; side++) {
			float s = side == 0 ? 1.0F : -1.0F;
			for (int i = 0; i < STANDS.length; i++) {
				// each is turned forward about its own foot, so that the flower goes flat to whatever is before it
				float stands = STANDS[i] * RAD;
				float stirs = 1.8F * sin(0.9F, 0.7F * i + 0.4F * side) + 1.6F * breath;
				pose.turn[this.petals[side][i]].rotationAxis((24.0F * open + stirs) * RAD, (float) Math.cos(stands), -s * (float) Math.sin(stands), 0.0F);
			}
			pose.turn[this.cheeks[side]].rotationY(s * 8.0F * jaw / 30.0F * RAD);
			pose.turn[this.lips[side]].rotationX(-(4.0F * jaw / 30.0F + 11.0F * bared) * RAD);
		}
		float hangs = Math.clamp((jaw - 10.0F) / 24.0F, 0.0F, 1.0F);
		pose.turn[this.tongue[0]].rotationX(-8.0F * hangs * RAD);
		pose.turn[this.tongue[1]].rotationX(-11.0F * hangs * RAD);
	}

	private void silk(final Pose pose, final float open, final float breath, final float time) {
		float up = open;
		for (int i = 0; i < SILKEN; i++) {
			up = this.after[i].toward(up, time);
			// the air goes along it from the neck to the hips
			float stirs = 1.7F * sin(0.8F, -0.55F * i) + 2.4F * breath;
			for (int side = 0; side < 2; side++) {
				float s = side == 0 ? 1.0F : -1.0F;
				pose.turn[this.silks[side][i]].rotationZ(-s * (9.0F * up + 0.6F * stirs) * RAD).rotateX((17.0F * up + stirs) * RAD);
				if (i < SLEEVES) {
					pose.turn[this.sleeves[side][i]].rotationY(-s * (13.0F * up + 1.2F * breath) * RAD).rotateZ(s * 13.0F * up * RAD);
				}
			}
		}
	}

	private void nine(final Pose pose, final float open, final float flicked, final float time) {
		float wide = this.fans.toward(open, time);
		for (int k = 0; k < TAILS; k++) {
			int out = k - TAILS / 2;
			// the one in the middle first, and then out to either side of that
			int place = out == 0 ? 0 : out > 0 ? 2 * out - 1 : -2 * out;
			float stands = this.stand[k].toward(place < this.lit ? 1.0F : 0.0F, time);
			float goes = flicked - place;
			float flicks = goes <= 0.0F || goes >= 1.0F ? 0.0F : (float) Math.sin(Math.PI * goes);
			for (int i = 0; i < 3; i++) {
				// a slow wave down each of them, no two of them together
				float lifts = (1.6F + 1.6F * i) * sin(0.62F, 1.3F * k - 0.8F * i);
				float swings = (2.0F + 1.8F * i) * sin(0.47F, 0.9F * k - 0.9F * i);
				float up = i == 0 ? 16.0F - Math.abs(out) : i == 1 ? 8.0F : 3.0F;
				float round = i == 0 ? 8.0F * out : i == 1 ? 3.0F * out : 0.0F;
				float high = stands * (i == 0 ? 17.0F : i == 1 ? 9.0F : 5.0F) + flicks * (i == 0 ? 34.0F : i == 1 ? 30.0F : 24.0F);
				pose.turn[this.tails[k][i]].rotationY(-(round * Math.max(wide, 0.45F * stands) + swings) * RAD).rotateX((up * wide + high + lifts) * RAD);
			}
		}
	}

	/** A slow back and forth, so many radians a second and so far on in it. */
	private float sin(final float pace, final float on) {
		return (float) Math.sin(this.clock * pace + on);
	}
}
