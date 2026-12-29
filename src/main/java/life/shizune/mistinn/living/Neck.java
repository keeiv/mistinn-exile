package life.shizune.mistinn.living;

import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * A long neck, laid along one smooth curve from where it leaves the chest to where the head is held. The curve is as long
 * as the neck is, however near or far the head: brought close, the neck doubles into its bends; thrown out, it straightens,
 * and never past what it has. Its middle has weight of its own and comes after both ends.
 */
final class Neck {
	private static final int SAMPLES = 40;
	/** The most of its length it is ever drawn out to. */
	private static final float DRAWN = 0.975F;
	/** The most any joint of it bends, in radians. */
	private static final float MOST = 0.8F;
	private static final int ROUNDS = 12;
	/** How far any joint goes after the curve in one step, in metres, and how much of what it is behind besides. */
	private static final float QUICK = 0.045F;
	private static final float HURRY = 0.06F;
	/** How fast it is twisted, in radians a second, and how far at most. */
	private static final float TWISTS = 7.0F;
	private static final float MOST_TWIST = 3.6F;
	/** With the head nearer than this much of its length it arches up out of the chest and comes down to the head from above. */
	private static final float ARCHES = 0.74F;

	private final int[] joints;
	private final int head;
	private final float[] lengths;
	private final Vector3f[] along;
	private final float whole;
	private final Vector3f[] points;
	private final Vector3f[] curve = new Vector3f[SAMPLES + 1];
	private final float[] far = new float[SAMPLES + 1];
	private final Weight[] lag = {new Weight(1.5F, 0.42F), new Weight(1.5F, 0.42F), new Weight(1.5F, 0.42F)};
	private final double[] mid = new double[3];
	private boolean begun;
	private final Vector3f leaves = new Vector3f();
	private final Vector3f comes = new Vector3f();
	/** Where its joints were a moment ago, as the chest sees them, and how far it was twisted. */
	private final Vector3f[] kept;
	private float twisted;
	private final Vector3f[] lefts;
	private final Vector3f work = new Vector3f();
	private final Vector3f part = new Vector3f();
	private final Quaternionf q = new Quaternionf();

	Neck(final Skeleton bones, final int head, final String... names) {
		this.head = head;
		this.joints = new int[names.length];
		for (int i = 0; i < names.length; i++) {
			this.joints[i] = bones.find(names[i]);
		}
		this.lengths = new float[names.length];
		this.along = new Vector3f[names.length];
		this.points = new Vector3f[names.length + 1];
		float all = 0.0F;
		for (int i = 0; i < names.length; i++) {
			Vector3f next = bones.rest(i + 1 < names.length ? this.joints[i + 1] : head);
			this.along[i] = new Vector3f(next).sub(bones.rest(this.joints[i]));
			this.lengths[i] = this.along[i].length();
			this.along[i].normalize();
			all += this.lengths[i];
			this.points[i] = new Vector3f();
		}
		this.points[names.length] = new Vector3f();
		this.kept = new Vector3f[names.length + 1];
		for (int i = 0; i <= names.length; i++) {
			this.kept[i] = new Vector3f();
		}
		this.lefts = new Vector3f[names.length];
		for (int i = 0; i < names.length; i++) {
			this.lefts[i] = new Vector3f(1.0F, 0.0F, 0.0F);
		}
		this.whole = all;
		for (int i = 0; i <= SAMPLES; i++) {
			this.curve[i] = new Vector3f();
		}
	}

	/** How far the head can be from where the neck leaves the chest. */
	float reach() {
		return this.whole * DRAWN;
	}

	/** Where the neck leaves the chest. */
	int root() {
		return this.joints[0];
	}

	/**
	 * Lays it to a head at this place, turned this way in all. {@code out} is which way it leaves the chest; {@code bowX} and
	 * {@code bowY} bow its middle, along these two ways, by so many metres.
	 */
	void lay(final Pose pose, final Vector3f to, final Quaternionf headWay, final Vector3f out, final Vector3f across, final float bowX, final float bowY,
		final double[] origin, final float time) {
		int root = this.joints[0];
		pose.carry(root);
		Vector3f from = pose.at[root];
		this.work.set(to).sub(from);
		float gap = this.work.length();
		if (gap > this.reach()) {
			to.set(this.work.mul(this.reach() / gap)).add(from);
			gap = this.reach();
		}
		this.leaves.set(out).normalize();
		this.comes.set(0.0F, -0.12F, 1.0F).rotate(headWay).normalize();
		float arch = Leg.ease(Math.clamp((ARCHES - gap / this.whole) / 0.4F, 0.0F, 1.0F));
		this.leaves.y += arch * 0.9F;
		this.leaves.normalize();
		this.comes.y -= arch * 1.3F;
		this.comes.normalize();
		boolean known = this.begun;
		this.trail(from, to, origin, time);
		float bx = bowX * across.x + this.lag[0].at;
		float by = bowY + this.lag[1].at;
		float bz = bowX * across.z + this.lag[2].at;
		// the further its ends pull it out of straight the longer the curve: find how far makes it just as long as the neck
		float least = 0.0F;
		float most = 3.4F;
		for (int i = 0; i < 13; i++) {
			float pull = (least + most) * 0.5F;
			if (this.draw(from, to, pull * this.whole, bx, by, bz) < this.whole) {
				least = pull;
			} else {
				most = pull;
			}
		}
		this.draw(from, to, (least + most) * 0.5F * this.whole, bx, by, bz);
		this.space();
		Quaternionf chest = pose.way[pose.bones.parent(root)];
		this.bend(from, to, chest, known);
		this.turn(pose, headWay, chest, time);
	}

	/** The middle of it is left behind by whatever carries its ends, and swings after them. */
	private void trail(final Vector3f from, final Vector3f to, final double[] origin, final float time) {
		double x = origin[0] + (from.x + to.x) * 0.5;
		double y = origin[1] + (from.y + to.y) * 0.5;
		double z = origin[2] + (from.z + to.z) * 0.5;
		if (!this.begun || Math.abs(x - this.mid[0]) + Math.abs(y - this.mid[1]) + Math.abs(z - this.mid[2]) > 6.0) {
			this.begun = true;
			for (Weight each : this.lag) {
				each.put(0.0F);
			}
		} else {
			this.lag[0].at -= (float) (x - this.mid[0]) * 0.55F;
			this.lag[1].at -= (float) (y - this.mid[1]) * 0.55F;
			this.lag[2].at -= (float) (z - this.mid[2]) * 0.55F;
		}
		this.mid[0] = x;
		this.mid[1] = y;
		this.mid[2] = z;
		for (Weight each : this.lag) {
			each.at = Math.clamp(each.toward(0.0F, time), -1.6F, 1.6F);
		}
	}

	/** Draws the curve with its ends pulled this hard, and gives how long it is. */
	private float draw(final Vector3f from, final Vector3f to, final float pull, final float bx, final float by, final float bz) {
		float all = 0.0F;
		for (int i = 0; i <= SAMPLES; i++) {
			float t = (float) i / SAMPLES;
			float tt = t * t;
			float ttt = tt * t;
			float a = 2.0F * ttt - 3.0F * tt + 1.0F;
			float b = (ttt - 2.0F * tt + t) * pull;
			float c = 3.0F * tt - 2.0F * ttt;
			float d = (ttt - tt) * pull;
			float bow = 16.0F * tt * (1.0F - t) * (1.0F - t);
			Vector3f at = this.curve[i];
			at.set(a * from.x + b * this.leaves.x + c * to.x + d * this.comes.x + bow * bx,
				a * from.y + b * this.leaves.y + c * to.y + d * this.comes.y + bow * by,
				a * from.z + b * this.leaves.z + c * to.z + d * this.comes.z + bow * bz);
			if (i > 0) {
				all += at.distance(this.curve[i - 1]);
			}
			this.far[i] = all;
		}
		return all;
	}

	/** Sets the joints along the curve, each as far after the last as its bone is long. */
	private void space() {
		float scale = this.far[SAMPLES] / this.whole;
		float want = 0.0F;
		int i = 1;
		this.points[0].set(this.curve[0]);
		for (int joint = 0; joint < this.lengths.length; joint++) {
			want += this.lengths[joint] * scale;
			while (i < SAMPLES && this.far[i] < want) {
				i++;
			}
			float span = this.far[i] - this.far[i - 1];
			float share = span < 1.0E-5F ? 1.0F : Math.clamp((want - this.far[i - 1]) / span, 0.0F, 1.0F);
			this.points[joint + 1].set(this.curve[i - 1]).lerp(this.curve[i], share);
		}
	}

	/**
	 * The curve can come out arched one moment and sagging the next, and one brought in close would break the neck's joints. So
	 * the neck goes on from how it lay a moment ago, carried by its two ends, and after the curve no faster than it can.
	 */
	private void bend(final Vector3f from, final Vector3f to, final Quaternionf chest, final boolean known) {
		int last = this.lengths.length;
		if (known) {
			Vector3f went = new Vector3f(this.kept[last]).rotate(chest).add(from).sub(to).negate();
			for (int i = 1; i < last; i++) {
				this.work.set(this.kept[i]).rotate(chest).add(from).fma((float) i / last, went);
				this.part.set(this.points[i]).sub(this.work);
				float off = this.part.length();
				float most = QUICK + off * HURRY;
				this.points[i].set(this.work).fma(off > most ? most / off : 1.0F, this.part);
			}
		}
		for (int round = 0; round < ROUNDS; round++) {
			this.settle(last);
		}
		Quaternionf back = new Quaternionf(chest).conjugate();
		for (int i = 0; i <= last; i++) {
			this.kept[i].set(this.points[i]).sub(from).rotate(back);
		}
	}

	/** Brings the joints back to where their bones and their bends allow, once. */
	private void settle(final int last) {
		for (int i = 1; i < last; i++) {
			float a = this.lengths[i - 1];
			float b = this.lengths[i];
			float least = (float) Math.sqrt(a * a + b * b + 2.0F * a * b * Math.cos(MOST));
			this.work.set(this.points[i + 1]).sub(this.points[i - 1]);
			float gap = this.work.length();
			if (gap < least && gap > 1.0E-4F) {
				this.apart(i - 1, i + 1, last, (least - gap) / gap * 0.7F);
			}
		}
		for (int i = 0; i < last; i++) {
			this.work.set(this.points[i + 1]).sub(this.points[i]);
			float gap = Math.max(1.0E-4F, this.work.length());
			this.apart(i, i + 1, last, (this.lengths[i] - gap) / gap);
		}
	}

	/** Moves two joints apart along what lies between them; the two ends of the neck stay where they are. */
	private void apart(final int one, final int other, final int last, final float by) {
		boolean holds = one == 0;
		boolean held = other == last;
		if (holds && held) {
			return;
		}
		if (!holds) {
			this.points[one].fma(held ? -by : -0.5F * by, this.work);
		}
		if (!held) {
			this.points[other].fma(holds ? by : 0.5F * by, this.work);
		}
	}

	/**
	 * Turns each joint along the way it runs, its left carried on from the chest's from bone to bone; what is then still left
	 * between the last and the head is spread over all of them, and never goes round faster than a neck can.
	 */
	private void turn(final Pose pose, final Quaternionf headWay, final Quaternionf chest, final float time) {
		int count = this.joints.length;
		Vector3f left = new Vector3f(1.0F, 0.0F, 0.0F).rotate(chest);
		Vector3f was = new Vector3f(this.leaves);
		for (int i = 0; i < count; i++) {
			this.work.set(this.points[i + 1]).sub(this.points[i]).normalize();
			left.rotate(this.q.rotationTo(was, this.work));
			left.fma(-left.dot(this.work), this.work).normalize();
			this.lefts[i].set(left);
			was.set(this.work);
		}
		Vector3f brow = new Vector3f(1.0F, 0.0F, 0.0F).rotate(headWay);
		brow.fma(-brow.dot(was), was);
		if (brow.lengthSquared() > 0.02F) {
			float off = Gait.wrap(left.angleSigned(brow, was) - this.twisted);
			float most = TWISTS * time;
			this.twisted += Math.clamp(off * 0.35F, -most, most);
			if (Math.abs(this.twisted) > MOST_TWIST) {
				// wound up: it is let run back the way it came
				this.twisted -= Math.signum(this.twisted) * most * 2.0F;
			}
		}
		Vector3f above = new Vector3f();
		Matrix3f lies = new Matrix3f();
		Matrix3f stands = new Matrix3f();
		for (int i = 0; i < count; i++) {
			this.work.set(this.points[i + 1]).sub(this.points[i]).normalize();
			left.set(this.lefts[i]).rotateAxis(this.twisted * (i + 1.0F) / (count + 1.0F), this.work.x, this.work.y, this.work.z);
			stands.set(left, this.work, left.cross(this.work, above));
			this.part.set(1.0F, 0.0F, 0.0F).fma(-this.along[i].x, this.along[i]).normalize();
			lies.set(this.part, this.along[i], this.part.cross(this.along[i], above)).transpose();
			pose.face(this.joints[i], this.q.setFromNormalized(stands.mul(lies)));
		}
		pose.face(this.head, headWay);
	}

	/** The turn that lays a thing with one way ahead of it and another above, for whoever aims the head. */
	static Quaternionf facing(final Vector3f ahead, final Vector3f above, final Quaternionf into) {
		Vector3f z = new Vector3f(ahead).normalize();
		Vector3f x = new Vector3f(above).cross(z).normalize();
		Vector3f y = new Vector3f(z).cross(x);
		return into.setFromNormalized(new Matrix3f(x, y, z));
	}
}
