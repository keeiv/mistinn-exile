package life.shizune.mistinn.dawn;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import life.shizune.mistinn.living.Body;
import life.shizune.mistinn.living.Channel;
import life.shizune.mistinn.living.Dress;
import life.shizune.mistinn.living.Leg;
import life.shizune.mistinn.living.Pose;
import life.shizune.mistinn.living.Skeleton;
import life.shizune.mistinn.living.Strand;
import life.shizune.mistinn.living.Weight;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * What the dawnmane has that no other creature has: plate, in some twenty pieces, which it lifts off its hide from the neck
 * back to let out what is under it, and which jumps a little at every footfall as anything so heavy does; short thick locks in
 * the seams; ears that say what it is about to do before the rest of it does; whiskers; and its claws. It has no wings, so the
 * channels a move keeps for those are its own.
 */
public final class DawnDress implements Dress {
	/** How far its ears are laid back, 0 to 1; less than nothing for pricked. */
	public static final Channel EARS = Channel.LEFT_WING_RAISE;
	/** How far its plate stands off it, 0 to 1. */
	public static final Channel PLATES = Channel.SAILS;
	/** How far its lips are drawn off its teeth, 0 to 1. */
	public static final Channel SNARL = Channel.LEFT_WING_FOLD;
	/** How far a forefoot is cocked back off its wrist with its claws spread, once it is up off the ground: 0 to 1. */
	public static final Channel PAW_LEFT = Channel.LEFT_WING_TWIST;
	public static final Channel PAW_RIGHT = Channel.RIGHT_WING_TWIST;
	/** How much brighter than it otherwise would its light burns, 0 to 1. */
	public static final Channel BURNS = Channel.FIRE;
	private static final float RAD = (float) Math.PI / 180.0F;
	private static final int SLABS = 7;
	/** How far the claws of a forefoot reach out past the joint of its toes. */
	private static final float CLAWS = 3.0F;

	private final int[] slabs;
	private final int[] pauldrons;
	private final int[] vambraces;
	private final int[] tassets;
	private final int[] wards;
	private final int[] ears;
	private final int[] tips;
	private final int[] cheeks;
	private final int[] lips;
	private final int[] tongue;
	private final int[][] digits = new int[2][];
	private final int[] toes;
	private final int[] paws;
	private final List<Strand> strands = new ArrayList<>();
	/** The plates of its back come up one after another, each with its own weight; those of the limbs jump under what they stand on. */
	private final Weight lifts = new Weight(2.8F, 0.6F);
	private final Weight[] after = new Weight[SLABS];
	private final Weight[] jumps = new Weight[4];
	private final Weight laid = new Weight(5.0F, 0.7F);
	private final Weight snarl = new Weight(4.0F, 0.8F);
	private final Weight loll = new Weight(1.6F, 0.35F);
	private final Weight[] curls = {new Weight(3.4F, 0.8F), new Weight(3.4F, 0.8F)};
	private final Weight[] cocked = {new Weight(4.6F, 0.6F), new Weight(4.6F, 0.6F)};
	private final Quaternionf turn = new Quaternionf();

	public DawnDress(final Skeleton bones) {
		this.slabs = IntStream.rangeClosed(1, SLABS).map(i -> bones.find("slab" + i)).toArray();
		this.pauldrons = pair(bones, "pauldron");
		this.vambraces = pair(bones, "vambrace");
		this.tassets = pair(bones, "tasset");
		this.wards = IntStream.rangeClosed(1, 4).map(i -> bones.find("ward" + i)).toArray();
		this.ears = pair(bones, "ear1");
		this.tips = pair(bones, "ear2");
		this.cheeks = pair(bones, "cheek");
		this.lips = pair(bones, "lip");
		this.tongue = new int[] {bones.find("tongue1"), bones.find("tongue2")};
		this.toes = pair(bones, "toes1");
		this.paws = pair(bones, "hoof1");
		for (int side = 0; side < 2; side++) {
			String of = side == 0 ? "_l" : "_r";
			this.digits[side] = IntStream.rangeClosed(1, 4).map(i -> bones.find("digit" + i + of)).toArray();
		}
		for (int i = 0; i < SLABS; i++) {
			this.after[i] = new Weight(3.6F - 0.22F * i, 0.42F);
		}
		for (int i = 0; i < 4; i++) {
			this.jumps[i] = new Weight(4.2F, 0.24F);
		}
		this.grow(bones);
	}

	private static int[] pair(final Skeleton bones, final String name) {
		return new int[] {bones.find(name + "_l"), bones.find(name + "_r")};
	}

	/** Everything on it that comes after: the locks of its collar, those behind its limbs, its beard and its whiskers. */
	private void grow(final Skeleton bones) {
		for (int ring = 1; ring <= 5; ring++) {
			for (String lock : new String[] {"a", "b_l", "b_r", "c_l", "c_r", "d_l", "d_r", "e"}) {
				String stem = "lock" + ring + lock.charAt(0);
				String side = lock.substring(1);
				int root = bones.find(stem + side);
				int end = bones.find(stem + "_end" + side);
				Vector3f past = new Vector3f(bones.rest(end)).mul(2.0F).sub(bones.rest(root));
				this.strands.add(new Strand(bones, past, 3.4F - 0.2F * ring, 0.36F, 0.03F, 0.42F, 5.0F, root, end));
			}
		}
		for (String side : new String[] {"_l", "_r"}) {
			this.strands.add(new Strand(bones, off(bones, "cuff" + side, 0.0F, -0.6F, -1.5F), 3.2F, 0.36F, 0.03F, 0.4F, 5.0F, bones.find("cuff" + side)));
			this.strands.add(new Strand(bones, off(bones, "feather" + side, 0.0F, -0.4F, -1.3F), 3.2F, 0.36F, 0.03F, 0.4F, 5.0F, bones.find("feather" + side)));
			int[] whisker = IntStream.rangeClosed(1, 5).map(i -> bones.find("whisk" + i + side)).toArray();
			float out = side.equals("_l") ? 0.35F : -0.35F;
			this.strands.add(new Strand(bones, off(bones, "whisk5" + side, out, -0.75F, -1.45F), 2.2F, 0.5F, 0.04F, 0.2F, 3.0F, whisker));
		}
		this.strands.add(new Strand(bones, off(bones, "beard2", 0.0F, -0.8F, -0.8F), 2.6F, 0.36F, 0.03F, 0.5F, 5.0F, bones.find("beard1"), bones.find("beard2")));
	}

	private static Vector3f off(final Skeleton bones, final String joint, final float x, final float y, final float z) {
		return new Vector3f(bones.rest(bones.find(joint))).add(x, y, z);
	}

	/** How far its plate stands off now, for the light that comes out from under it. */
	public float stands() {
		return Math.clamp(this.lifts.at, 0.0F, 1.2F);
	}

	@Override
	public void lay(final Body body, final float time) {
		this.plate(body, time);
		this.head(body, time);
		this.toes(body, time);
		for (Strand each : this.strands) {
			each.step(body, time);
		}
	}

	private void plate(final Body body, final float time) {
		Pose pose = body.pose;
		float up = this.lifts.toward(Math.clamp(body.ask(PLATES), -0.2F, 1.25F), time);
		float breath = body.full() * (1.0F + body.ask(Channel.BREATH)) * 0.03F;
		for (int i = 0; i < SLABS; i++) {
			float raised = this.after[i].toward(up, time) + breath;
			pose.turn[this.slabs[i]].rotationX(17.0F * raised * RAD);
			pose.shift[this.slabs[i]].set(0.0F, 0.16F * raised, 0.0F);
		}
		for (int i = 0; i < 4; i++) {
			Leg leg = body.gait.legs[i];
			this.jumps[i].knock(leg.struck * 1.5F);
			this.jumps[i].toward(0.0F, time);
		}
		for (int side = 0; side < 2; side++) {
			float s = side == 0 ? 1.0F : -1.0F;
			float fore = up * 13.0F + this.jumps[1 + side * 2].at * 34.0F + breath * 60.0F;
			float hind = up * 12.0F + this.jumps[side * 2].at * 34.0F;
			pose.turn[this.pauldrons[side]].rotationZ(s * fore * RAD);
			pose.shift[this.pauldrons[side]].set(s * 0.10F * up, 0.06F * up, 0.0F);
			pose.turn[this.vambraces[side]].rotationX(-7.0F * up * RAD);
			pose.shift[this.vambraces[side]].set(s * 0.05F * up, 0.0F, 0.09F * up);
			pose.turn[this.tassets[side]].rotationZ(s * hind * RAD);
		}
		for (int i = 0; i < this.wards.length; i++) {
			pose.turn[this.wards[i]].rotationX(9.0F * this.after[Math.min(SLABS - 1, 3 + i)].at * RAD);
		}
	}

	private void head(final Body body, final float time) {
		Pose pose = body.pose;
		float jaw = body.ask(Channel.JAW);
		float back = this.laid.toward(Math.clamp(body.ask(EARS) + body.ask(Channel.RIGHT_WING_RAISE), -0.7F, 1.0F), time);
		float bared = this.snarl.toward(Math.clamp(body.ask(SNARL) + body.ask(Channel.RIGHT_WING_FOLD) + jaw / 60.0F, 0.0F, 1.2F), time);
		for (int side = 0; side < 2; side++) {
			float s = side == 0 ? 1.0F : -1.0F;
			// laid back they lie down along its neck; pricked they come up and round to the front
			pose.turn[this.ears[side]].rotationY(-s * (20.0F * Math.max(0.0F, back) + 44.0F * Math.min(0.0F, back)) * RAD).rotateZ(-s * 26.0F * back * RAD).rotateX(-10.0F * back * RAD);
			pose.turn[this.tips[side]].rotationZ(-s * (9.0F * back + this.laid.going * 1.6F) * RAD);
			pose.turn[this.cheeks[side]].rotationY(s * 10.0F * bared * RAD);
			pose.turn[this.lips[side]].rotationZ(s * 9.0F * bared * RAD).rotateX(-7.0F * bared * RAD);
			pose.shift[this.lips[side]].set(s * 0.06F * bared, 0.17F * bared, 0.0F);
		}
		float hangs = this.loll.toward(Math.clamp((jaw - 12.0F) / 26.0F, 0.0F, 1.0F), time);
		pose.turn[this.tongue[0]].rotationX((-7.0F * hangs + 2.0F * body.full()) * RAD);
		pose.turn[this.tongue[1]].rotationX(-13.0F * hangs * RAD);
	}

	/** Its toes are spread by what they bear, closed as a foot is lifted, and thrown wide on one that is raised to strike. */
	private void toes(final Body body, final float time) {
		for (int side = 0; side < 2; side++) {
			Leg leg = body.gait.legs[1 + side * 2];
			float want = leg.down ? -5.0F * Math.clamp(leg.load * 3.0F, 0.0F, 1.0F) : 10.0F + 22.0F * Math.clamp(leg.held, 0.0F, 1.0F);
			// closed no further than the claws have room for over the ground
			float room = (float) (body.y + body.pose.at[this.toes[side]].y - leg.floor) - 0.36F;
			float most = (float) Math.toDegrees(Math.asin(Math.clamp(room / CLAWS, 0.0F, 0.9F)));
			float high = Math.clamp((float) (leg.y - leg.floor - 0.3) / 2.0F, 0.0F, 1.0F) * Math.max(leg.loose, leg.held * 0.8F);
			float back = this.cocked[side].toward(high * body.ask(side == 0 ? PAW_LEFT : PAW_RIGHT), time);
			// it is flat again before it is on the ground, whatever it was thrown with
			back = Math.clamp(back, 0.0F, Math.min(1.1F, (float) Math.max(0.0, leg.y - leg.floor) * 1.6F));
			float curl = Math.min(this.curls[side].toward(want, time), most) * (1.0F - back);
			if (back > 0.0F) {
				this.cock(body.pose, side, leg.facing, back);
			}
			for (int i = 0; i < 4; i++) {
				float out = (i - 1.5F) * (side == 0 ? 1.0F : -1.0F);
				float bend = Math.max(0.0F, curl) + (i == 0 || i == 3 ? 6.0F : 12.0F) * back;
				body.pose.turn[this.digits[side][i]].rotationY(out * (Math.clamp(-curl, 0.0F, 6.0F) * 1.1F + 13.0F * back) * RAD).rotateX(bend * RAD);
			}
		}
	}

	/** Bent back at the wrist, its palm to whatever is in front of it. */
	private void cock(final Pose pose, final int side, final float facing, final float back) {
		int paw = this.paws[side];
		pose.carry(paw);
		this.turn.rotationY(-facing).rotateX(-46.0F * RAD);
		pose.face(paw, new Quaternionf(pose.way[paw]).slerp(this.turn, Math.min(1.0F, back)));
		this.turn.rotationY(-facing).rotateX(-54.0F * RAD);
		pose.carry(this.toes[side]);
		pose.face(this.toes[side], new Quaternionf(pose.way[this.toes[side]]).slerp(this.turn, Math.min(1.0F, back)));
	}
}
