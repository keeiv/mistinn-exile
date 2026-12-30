package life.shizune.mistinn.thorn;

import java.util.stream.IntStream;
import life.shizune.mistinn.living.Body;
import life.shizune.mistinn.living.Channel;
import life.shizune.mistinn.living.Dress;
import life.shizune.mistinn.living.Leg;
import life.shizune.mistinn.living.Pose;
import life.shizune.mistinn.living.Skeleton;
import life.shizune.mistinn.living.Weight;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * What the thorncrown has that no other creature has: a briar grown out of each shoulder, which it can throw open, lay along
 * its back or bring round ahead of its own head like the two halves of a trap; the thorns of six quarters, which stand up,
 * grow and are worn short; and its toes, its lips, its tongue and what other people have left in it. It has no wings, so the
 * channels a move keeps for those are its crown's.
 */
public final class ThornDress implements Dress {
	/** How far each half of the crown is thrown open past how it is carried, and how far it is brought round ahead, 0 to 1. */
	public static final Channel OPEN_LEFT = Channel.LEFT_WING_RAISE;
	public static final Channel OPEN_RIGHT = Channel.RIGHT_WING_RAISE;
	public static final Channel CLOSE_LEFT = Channel.LEFT_WING_SWEEP;
	public static final Channel CLOSE_RIGHT = Channel.RIGHT_WING_SWEEP;
	/** How far the thorns of its back and neck stand up, 0 to 1. */
	public static final Channel BRISTLE = Channel.SAILS;
	/** How far its lips are drawn off its teeth, 0 to 1. */
	public static final Channel SNARL = Channel.LEFT_WING_FOLD;
	/** How far a forefoot is cocked back off its wrist with its fingers spread, once it is up off the ground: 0 to 1. */
	public static final Channel PAW_LEFT = Channel.LEFT_WING_TWIST;
	public static final Channel PAW_RIGHT = Channel.RIGHT_WING_TWIST;

	private static final float RAD = (float) Math.PI / 180.0F;
	private static final int RAYS = 6;
	/** How far the claws of a forefoot reach out past the joint of its toes. */
	private static final float CLAWS = 2.8F;
	/** How the two joints of a half lie, and each of its rays, against the chest: thrown open, laid back, and brought round. On its left. */
	private static final Vector3f[] OPEN = way(0.72, 0.82, -0.18, 0.93, 0.30, 0.12, 1, -0.05, 0.22, 0.95, 0.42, 0.02, 0.74, 0.82, -0.12, 0.42, 1, -0.2, 0.10, 1, -0.22, -0.2, 1, -0.3);
	private static final Vector3f[] SHUT = way(0.42, 0.52, -0.85, 0.40, 0.18, -0.95, 0.32, 0.10, -1, 0.42, 0.32, -1, 0.34, 0.42, -1, 0.2, 0.45, -1, 0.02, 0.42, -1, -0.06, 0.3, -1);
	private static final Vector3f[] ROUND = way(0.66, 0.38, 0.68, 0.26, -0.40, 0.90, -0.34, -0.36, 0.88, 0.05, -0.18, 0.98, 0.30, 0.24, 0.92, 0.52, 0.48, 0.70, 0.36, 0.82, 0.45, 0.05, 0.92, 0.38);

	private final int chest;
	private final Half[] halves = new Half[2];
	private final int[] mane;
	private final int[] guards;
	private final int[] braces;
	private final int[] spurs;
	private final int[] halo;
	private final int[] burs;
	private final int[][] digits = new int[2][];
	private final int[] toes;
	private final int[] paws;
	private final int[] lips;
	private final int[] tongue;
	private final int rag;
	/** How much of each quarter's thorns there is, 0 for worn to the root: set by whoever knows, and taken up slowly. */
	public final float[] grown = new float[ThornQuarter.COUNT];
	private final Weight[] grows = new Weight[ThornQuarter.COUNT];
	private final Weight bristle = new Weight(2.6F, 0.42F);
	private final Weight[] after = new Weight[6];
	private final Weight snarl = new Weight(4.0F, 0.8F);
	private final Weight[] curls = {new Weight(3.4F, 0.8F), new Weight(3.4F, 0.8F)};
	private final Weight[] cocked = {new Weight(4.4F, 0.6F), new Weight(4.4F, 0.6F)};
	private final Weight loll = new Weight(1.6F, 0.35F);
	private final Weight sways = new Weight(0.8F, 0.18F);
	private final Weight flaps = new Weight(0.8F, 0.18F);
	private float lastYaw;
	private final Quaternionf turn = new Quaternionf();

	/** One half of the crown: two lengths of old wood, and six rays from them, each with the next bone of it. */
	private static final class Half {
		private final int[] wood;
		private final int[] rays;
		private final int[] ends;
		private final Vector3f[] rest = new Vector3f[2 + RAYS];
		private final Vector3f[] tips = new Vector3f[RAYS];
		private final float side;
		private final Weight open;
		private final Weight round;
		/** The wood comes after the shoulder, and every ray after the wood, the outermost last. */
		private final Weight[] opens = new Weight[1 + RAYS];
		private final Weight[] rounds = new Weight[1 + RAYS];

		private Half(final Skeleton bones, final String side) {
			this.side = "_l".equals(side) ? 1.0F : -1.0F;
			this.wood = new int[] {bones.find("bough1" + side), bones.find("bough2" + side), bones.find("bough3" + side)};
			this.rays = IntStream.rangeClosed(1, RAYS).map(i -> bones.find("ray" + i + "a" + side)).toArray();
			this.ends = IntStream.rangeClosed(1, RAYS).map(i -> bones.find("ray" + i + "b" + side)).toArray();
			this.rest[0] = between(bones, this.wood[0], this.wood[1]);
			this.rest[1] = between(bones, this.wood[1], this.wood[2]);
			for (int i = 0; i < RAYS; i++) {
				this.tips[i] = between(bones, this.rays[i], this.ends[i]);
				this.rest[2 + i] = new Vector3f(this.tips[i]).normalize();
			}
			this.rest[0].normalize();
			this.rest[1].normalize();
			this.open = new Weight(1.9F, 0.55F);
			this.round = new Weight(2.4F, 0.7F);
			for (int i = 0; i <= RAYS; i++) {
				float hertz = i == 0 ? 2.1F : 2.5F + 0.22F * i;
				this.opens[i] = new Weight(hertz, 0.4F);
				this.rounds[i] = new Weight(hertz + 0.6F, 0.6F);
			}
		}

		private static Vector3f between(final Skeleton bones, final int from, final int to) {
			return new Vector3f(bones.rest(to)).sub(bones.rest(from));
		}
	}

	public ThornDress(final Skeleton bones) {
		this.chest = bones.find("chest");
		this.halves[0] = new Half(bones, "_l");
		this.halves[1] = new Half(bones, "_r");
		this.mane = IntStream.rangeClosed(1, 6).map(i -> bones.find("mane" + i)).toArray();
		this.guards = pair(bones, "guard");
		this.braces = pair(bones, "brace");
		this.spurs = pair(bones, "spur");
		this.halo = pair(bones, "halo");
		this.burs = IntStream.rangeClosed(1, 4).map(i -> bones.find("bur" + i)).toArray();
		for (int side = 0; side < 2; side++) {
			String of = side == 0 ? "_l" : "_r";
			this.digits[side] = IntStream.rangeClosed(1, 4).map(i -> bones.find("digit" + i + of)).toArray();
		}
		this.toes = pair(bones, "toes1");
		this.paws = pair(bones, "hoof1");
		this.lips = pair(bones, "lip");
		this.tongue = new int[] {bones.find("tongue1"), bones.find("tongue2")};
		this.rag = bones.find("relic_rag");
		for (int i = 0; i < this.grows.length; i++) {
			this.grown[i] = 1.0F;
			this.grows[i] = new Weight(0.9F, 0.8F);
			this.grows[i].put(1.0F);
		}
		for (int i = 0; i < this.after.length; i++) {
			this.after[i] = new Weight(2.4F - 0.2F * i, 0.36F);
		}
	}

	private static int[] pair(final Skeleton bones, final String name) {
		return new int[] {bones.find(name + "_l"), bones.find(name + "_r")};
	}

	private static Vector3f[] way(final double... of) {
		Vector3f[] ways = new Vector3f[of.length / 3];
		for (int i = 0; i < ways.length; i++) {
			ways[i] = new Vector3f((float) of[i * 3], (float) of[i * 3 + 1], (float) of[i * 3 + 2]).normalize();
		}
		return ways;
	}

	/** How much of a quarter's thorns stands now, with the way it is growing or breaking. */
	public float stands(final ThornQuarter quarter) {
		return this.grows[quarter.ordinal()].at;
	}

	@Override
	public void lay(final Body body, final float time) {
		Pose pose = body.pose;
		for (int i = 0; i < this.grows.length; i++) {
			this.grows[i].toward(this.grown[i], time);
		}
		float round = wrap(body.yaw - this.lastYaw) / Math.max(time, 1.0E-4F);
		this.lastYaw = body.yaw;
		float breath = body.full() * (1.0F + body.ask(Channel.BREATH));
		for (int side = 0; side < 2; side++) {
			Half half = this.halves[side];
			// what turns under it leaves the outer half behind and lets the inner one come on
			float left = Math.clamp(round * half.side * 0.05F, -0.12F, 0.12F);
			float open = body.ask(side == 0 ? OPEN_LEFT : OPEN_RIGHT) + breath * 0.018F + left - Math.clamp(body.gathering() * 0.006F, -0.08F, 0.08F);
			this.crown(pose, half, open, body.ask(side == 0 ? CLOSE_LEFT : CLOSE_RIGHT), this.stands(side == 0 ? ThornQuarter.LEFT_CROWN : ThornQuarter.RIGHT_CROWN), time);
		}
		this.thorns(pose, Math.clamp(body.ask(BRISTLE), 0.0F, 1.3F), breath, time);
		this.toes(body, time);
		this.mouth(body, time);
		this.rags(body, round, time);
	}

	/** Lays one half of the crown: the wood goes, and each ray comes after the wood it grows from. */
	private void crown(final Pose pose, final Half half, final float open, final float round, final float grown, final float time) {
		float opened = half.open.toward(open, time);
		float brought = half.round.toward(round, time);
		this.turned(pose, half, 0, half.wood[0], opened, brought);
		this.turned(pose, half, 1, half.wood[1], half.opens[0].toward(opened, time), half.rounds[0].toward(brought, time));
		pose.carry(half.wood[2]);
		float size = 0.42F + 0.58F * grown;
		for (int i = 0; i < RAYS; i++) {
			this.turned(pose, half, 2 + i, half.rays[i], half.opens[1 + i].toward(half.opens[0].at, time), half.rounds[1 + i].toward(half.rounds[0].at, time));
			pose.swell[half.rays[i]].set(size);
			pose.swell[half.ends[i]].set(size);
			pose.shift[half.ends[i]].set(half.tips[i]).mul(size - 1.0F);
			// the end of a ray whips past where the ray has stopped
			this.turn.rotationTo(half.rest[2 + i], this.aimed(half, 2 + i, half.opens[1 + i].at + half.opens[1 + i].going * 0.035F, half.rounds[1 + i].at));
			Quaternionf way = new Quaternionf(pose.way[this.chest]).mul(this.turn);
			pose.face(half.ends[i], way);
		}
	}

	private void turned(final Pose pose, final Half half, final int part, final int joint, final float open, final float round) {
		this.turn.rotationTo(half.rest[part], this.aimed(half, part, open, round));
		pose.face(joint, new Quaternionf(pose.way[this.chest]).mul(this.turn));
	}

	/** Which way a part of it runs against the chest, so far open and so far brought round. */
	private Vector3f aimed(final Half half, final int part, final float open, final float round) {
		Vector3f way = new Vector3f(SHUT[part]).lerp(OPEN[part], Math.clamp(open, -0.15F, 1.2F)).normalize();
		way.lerp(ROUND[part], Math.clamp(round, 0.0F, 1.1F)).normalize();
		way.x *= half.side;
		return way;
	}

	/** Sets the thorns of its neck, back, arms and tail by how much of them there is and how far they stand up. */
	private void thorns(final Pose pose, final float up, final float breath, final float time) {
		float stands = this.bristle.toward(up, time);
		float back = this.stands(ThornQuarter.BACK);
		for (int i = 0; i < this.mane.length; i++) {
			// from the head to the hips, one after another
			float raised = this.after[i].toward(stands, time);
			set(pose, this.mane[i], back, 0.55F);
			pose.turn[this.mane[i]].rotationX((30.0F * raised - 8.0F + breath * 1.4F) * RAD);
		}
		for (int side = 0; side < 2; side++) {
			float s = side == 0 ? 1.0F : -1.0F;
			float arm = this.stands(side == 0 ? ThornQuarter.LEFT_ARM : ThornQuarter.RIGHT_ARM);
			set(pose, this.guards[side], arm, 0.5F);
			set(pose, this.braces[side], arm, 0.4F);
			set(pose, this.spurs[side], back, 0.4F);
			pose.turn[this.guards[side]].rotationZ(-s * 16.0F * this.after[2].at * RAD);
			pose.turn[this.braces[side]].rotationZ(-s * 10.0F * this.after[3].at * RAD);
			pose.turn[this.spurs[side]].rotationZ(-s * 12.0F * this.after[5].at * RAD);
			pose.turn[this.halo[side]].rotationX(-14.0F * this.after[0].at * RAD).rotateZ(-s * 9.0F * this.after[0].at * RAD);
		}
		for (int i = 0; i < this.burs.length; i++) {
			set(pose, this.burs[i], this.stands(ThornQuarter.TAIL), 0.35F);
			pose.turn[this.burs[i]].rotationX(-18.0F * this.after[Math.min(5, 3 + i)].at * RAD);
		}
	}

	/** Thorns so much grown: drawn small, and down into the hide they come from. */
	private static void set(final Pose pose, final int joint, final float grown, final float deep) {
		float size = 0.34F + 0.66F * grown;
		pose.swell[joint].set(size);
		pose.shift[joint].set(0.0F, -deep * (1.0F - grown), 0.0F);
	}

	/** Its fingers are spread by what they bear, closed as a foot is lifted, and thrown wide on one that is raised to strike. */
	private void toes(final Body body, final float time) {
		for (int side = 0; side < 2; side++) {
			Leg leg = body.gait.legs[1 + side * 2];
			float want = leg.down ? -5.0F * Math.clamp(leg.load * 3.0F, 0.0F, 1.0F) : 12.0F + 26.0F * Math.clamp(leg.held, 0.0F, 1.0F);
			// closed no further than the claws have room for over the ground
			float room = (float) (body.y + body.pose.at[this.toes[side]].y - leg.floor) - 0.36F;
			float most = (float) Math.toDegrees(Math.asin(Math.clamp(room / CLAWS, 0.0F, 0.9F)));
			float high = Math.clamp((float) (leg.y - leg.floor - 0.3) / 2.0F, 0.0F, 1.0F) * leg.loose;
			float back = this.cocked[side].toward(high * body.ask(side == 0 ? PAW_LEFT : PAW_RIGHT), time);
			// it is flat again before it is on the ground, whatever it was thrown with
			back = Math.clamp(back, 0.0F, Math.min(1.1F, (float) Math.max(0.0, leg.y - leg.floor) * 1.6F));
			float curl = Math.min(this.curls[side].toward(want, time), most) * (1.0F - back);
			if (back > 0.0F) {
				this.cock(body.pose, side, leg.facing, back);
			}
			for (int i = 0; i < 4; i++) {
				float out = (i - 1.5F) * (side == 0 ? 1.0F : -1.0F);
				float bend = Math.max(0.0F, curl) + (i == 0 || i == 3 ? 4.0F : 10.0F) * back;
				body.pose.turn[this.digits[side][i]].rotationY(out * (Math.clamp(-curl, 0.0F, 6.0F) * 1.1F + 15.0F * back) * RAD).rotateX(bend * RAD);
			}
		}
	}

	/** Bent back at the wrist, its palm to whatever is in front of it. */
	private void cock(final Pose pose, final int side, final float facing, final float back) {
		int paw = this.paws[side];
		pose.carry(paw);
		this.turn.rotationY(-facing).rotateX(-52.0F * RAD);
		pose.face(paw, new Quaternionf(pose.way[paw]).slerp(this.turn, Math.min(1.0F, back)));
		this.turn.rotationY(-facing).rotateX(-64.0F * RAD);
		pose.carry(this.toes[side]);
		pose.face(this.toes[side], new Quaternionf(pose.way[this.toes[side]]).slerp(this.turn, Math.min(1.0F, back)));
	}

	private void mouth(final Body body, final float time) {
		Pose pose = body.pose;
		float jaw = body.ask(Channel.JAW);
		float bared = this.snarl.toward(Math.clamp(body.ask(SNARL) + body.ask(Channel.RIGHT_WING_FOLD) + jaw / 60.0F, 0.0F, 1.2F), time);
		for (int side = 0; side < 2; side++) {
			float s = side == 0 ? 1.0F : -1.0F;
			pose.turn[this.lips[side]].rotationZ(s * 9.0F * bared * RAD).rotateX(-7.0F * bared * RAD);
			pose.shift[this.lips[side]].set(s * 0.05F * bared, 0.14F * bared, 0.0F);
		}
		float hangs = this.loll.toward(Math.clamp((jaw - 12.0F) / 26.0F, 0.0F, 1.0F), time);
		pose.turn[this.tongue[0]].rotationX((-7.0F * hangs + 2.0F * body.full()) * RAD);
		pose.turn[this.tongue[1]].rotationX(-13.0F * hangs * RAD);
	}

	/** The strip of somebody's coat that is still tied to what they left in its back. */
	private void rags(final Body body, final float round, final float time) {
		float back = this.sways.toward(Math.clamp(body.speed() * 3.2F + body.gathering() * 1.6F, -40.0F, 58.0F), time);
		float aside = this.flaps.toward(Math.clamp(round * 26.0F, -45.0F, 45.0F), time);
		body.pose.turn[this.rag].rotationZ(aside * RAD).rotateX(back * RAD);
	}

	private static float wrap(final float of) {
		return (float) Math.IEEEremainder(of, Math.PI * 2.0);
	}
}
