package life.shizune.mistinn.living;

import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * One thing that hangs from a creature by one end: a strip of old sail, a piece of iron on its ring. Its loose end is a
 * weight in the world, held at its length from where it hangs. It falls, it goes on the way it was going, the air holds it
 * back, and so it streams behind whatever is moving and hangs from whatever is still.
 */
final class Hung {
	/** How the strips of sail along each wing lie at rest: to its side and ahead, in metres. */
	private static final float[][] STRIPS = {{1.89F, -0.97F}, {1.86F, -2.03F}, {0.67F, -2.28F}, {-0.48F, -3.21F}};
	private static final float FALLS = 9.81F;
	/** Moved further than this in one step it was put somewhere else, and is hung anew. */
	private static final double PUT = 3.0;

	private final int joint;
	/** The two joints it hangs between, or -1 where it hangs from its own parent, which has been found already. */
	private final int first;
	private final int second;
	/** Which way it lies when nothing pulls at it, and how long it is. */
	private final Vector3f lies;
	private final float length;
	private final float drag;
	private final float stiff;
	private final float least;
	private final double[] tip = new double[3];
	private final double[] speed = new double[3];
	private boolean begun;
	private boolean against;
	/** How fast it came up against what stops it on this step, 0 for not at all: a piece of iron is heard then. */
	float knock;
	private final Vector3f one = new Vector3f();
	private final Vector3f two = new Vector3f();
	private final Vector3f line = new Vector3f();
	private final Quaternionf turned = new Quaternionf();

	/**
	 * {@code hangs} is from its joint to its loose end at rest; {@code drag} how much of its speed the air takes in a second,
	 * {@code stiff} how hard it is drawn back to how it lies, and {@code most} how far from that it can swing, in radians.
	 */
	Hung(final Skeleton bones, final String joint, final String first, final String second, final Vector3f hangs, final float drag, final float stiff, final float most) {
		this.joint = bones.find(joint);
		this.first = first == null ? -1 : bones.find(first);
		this.second = second == null ? -1 : bones.find(second);
		this.lies = new Vector3f(hangs).normalize();
		this.length = hangs.length();
		this.drag = drag;
		this.stiff = stiff;
		this.least = (float) Math.cos(most);
	}

	/** One step of it, once what it hangs from has been laid out. */
	void step(final Pose pose, final double[] origin, final Ground ground, final float time) {
		if (this.first >= 0) {
			Vector3f rest = pose.bones.rest(this.joint);
			pose.point(this.first, rest, this.one).lerp(pose.point(this.second, rest, this.two), 0.5F);
			this.turned.set(pose.way[this.first]).slerp(pose.way[this.second], 0.5F);
			pose.place(this.joint, this.one, this.turned);
		} else {
			pose.carry(this.joint);
		}
		Vector3f at = pose.at[this.joint];
		Vector3f natural = this.two.set(this.lies).rotate(pose.way[this.joint]);
		double x = origin[0] + at.x;
		double y = origin[1] + at.y;
		double z = origin[2] + at.z;
		this.line.set((float) (this.tip[0] - x), (float) (this.tip[1] - y), (float) (this.tip[2] - z));
		if (!this.begun || Math.abs(this.line.length() - this.length) > PUT) {
			this.begun = true;
			this.line.set(natural).add(0.0F, -1.2F, 0.0F).normalize(this.length);
			this.speed[0] = 0.0;
			this.speed[1] = 0.0;
			this.speed[2] = 0.0;
			this.tip[0] = x + this.line.x;
			this.tip[1] = y + this.line.y;
			this.tip[2] = z + this.line.z;
		}
		if (time <= 0.0F) {
			this.hang(pose, natural);
			return;
		}
		double keep = Math.exp(-this.drag * time);
		double px = this.tip[0];
		double py = this.tip[1];
		double pz = this.tip[2];
		this.speed[0] = this.speed[0] * keep + (natural.x * this.length - this.line.x) * this.stiff * time;
		this.speed[1] = this.speed[1] * keep + ((natural.y * this.length - this.line.y) * this.stiff - FALLS) * time;
		this.speed[2] = this.speed[2] * keep + (natural.z * this.length - this.line.z) * this.stiff * time;
		this.line.set((float) (px + this.speed[0] * time - x), (float) (py + this.speed[1] * time - y), (float) (pz + this.speed[2] * time - z)).normalize();
		this.stop(natural, time);
		this.line.mul(this.length);
		double floor = ground.top(x + this.line.x, z + this.line.z, y + 1.0) + 0.05;
		this.tip[0] = x + this.line.x;
		this.tip[1] = Math.max(y + this.line.y, Math.min(floor, y));
		this.tip[2] = z + this.line.z;
		this.speed[0] = (this.tip[0] - px) / time;
		this.speed[1] = (this.tip[1] - py) / time;
		this.speed[2] = (this.tip[2] - pz) / time;
		this.line.set((float) (this.tip[0] - x), (float) (this.tip[1] - y), (float) (this.tip[2] - z)).normalize();
		this.hang(pose, natural);
	}

	/** Keeps it within the cone it can swing in, and notes how hard it met the edge of that. */
	private void stop(final Vector3f natural, final float time) {
		float along = this.line.dot(natural);
		this.knock = 0.0F;
		if (along >= this.least) {
			this.against = false;
			return;
		}
		Vector3f out = this.one.set(this.line).sub(natural.x * along, natural.y * along, natural.z * along);
		if (out.lengthSquared() < 1.0E-8F) {
			out.set(natural.y, -natural.x, 0.0F);
		}
		out.normalize((float) Math.sqrt(1.0F - this.least * this.least));
		float past = (float) (Math.acos(this.least) - Math.acos(Math.clamp(along, -1.0F, 1.0F)));
		if (!this.against) {
			this.knock = Math.abs(past) * this.length / time;
		}
		this.against = true;
		this.line.set(natural).mul(this.least).add(out);
	}

	private void hang(final Pose pose, final Vector3f natural) {
		pose.face(this.joint, new Quaternionf().rotationTo(natural, this.one.set(this.line).normalize()).mul(pose.way[this.joint]));
	}

	/** All that hangs from it: the strips of sail along its wings, and last the piece of iron in its ring. */
	static Hung[] all(final Skeleton bones) {
		Hung[] all = new Hung[STRIPS.length * 2 + 1];
		for (int i = 0; i < STRIPS.length; i++) {
			for (int side = 0; side < 2; side++) {
				String end = side == 0 ? "_l" : "_r";
				Vector3f hangs = new Vector3f(side == 0 ? STRIPS[i][0] : -STRIPS[i][0], 0.0F, STRIPS[i][1]);
				// the last lies where the wing's own skin has already put it
				boolean last = i == STRIPS.length - 1;
				all[i * 2 + side] = new Hung(bones, "rag" + (i + 1) + end, last ? null : "f" + (i + 1) + "b" + end, last ? null : "f" + (i + 2) + "b" + end, hangs, 3.2F, 5.0F, 2.0F);
			}
		}
		all[all.length - 1] = new Hung(bones, "iron", null, null, new Vector3f(0.0F, -1.2F, 0.0F), 0.22F, 0.0F, 0.62F);
		return all;
	}
}
