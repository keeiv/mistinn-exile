package life.shizune.mistinn.living;

import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * A tail: every joint's far end is a weight in the world. It keeps going the way it was going, falls, is drawn back toward
 * where the muscles hold it, as hard as they are held, and is stopped by the ground. Swung from the root, the rest of it
 * comes after, each joint later than the last, and the tip is still going when the root has stopped.
 */
final class Dangle {
	private final int[] joints;
	private final Vector3f[] tips;
	private final double[][] at;
	private final double[][] was;
	private final float hertz;
	private final float drag;
	private final float most;
	private boolean hung;
	/** How many of its joints it still has. */
	int left;
	/** How fast its last joint is going, in metres a second. */
	float whip;
	private final Vector3f work = new Vector3f();
	private final Vector3f held = new Vector3f();
	private final Vector3f bent = new Vector3f();
	private final Quaternionf turned = new Quaternionf();
	private final double[] next = new double[3];
	private final double[] want = new double[3];
	/** Where each joint hung from last. */
	private final double[][] hangs;
	/** How thick it is at its root, at its last joint and at whatever is on the end of it, which is as near as each comes to the ground. */
	private final double root;
	private final double last;
	private final double end;

	/**
	 * The joints in turn, how thick it is at its root, its last joint and its end, and where the last one's far end lies at rest. {@code hertz} is how often it would swing by its own
	 * stiffness, {@code drag} how much of its way it loses in a second, {@code most} how far one joint of it bends, in radians.
	 */
	Dangle(final Skeleton bones, final float hertz, final float drag, final float most, final float[] thick, final Vector3f end, final String... names) {
		this.root = thick[0];
		this.last = thick[1];
		this.end = thick[2];
		this.joints = new int[names.length];
		this.tips = new Vector3f[names.length];
		for (int i = 0; i < names.length; i++) {
			this.joints[i] = bones.find(names[i]);
		}
		for (int i = 0; i < names.length; i++) {
			Vector3f next = i + 1 < names.length ? bones.rest(this.joints[i + 1]) : end;
			this.tips[i] = new Vector3f(next).sub(bones.rest(this.joints[i]));
		}
		this.at = new double[names.length][3];
		this.was = new double[names.length][3];
		this.hangs = new double[names.length][3];
		this.hertz = hertz;
		this.drag = drag;
		this.most = most;
		this.left = names.length;
	}

	int joint(final int index) {
		return this.joints[index];
	}

	/** It has been put somewhere else: it lies as the muscles have it, and brings none of the way there with it. */
	void put() {
		this.hung = false;
	}

	/** Moves it on from the muscles' own pose, already set. {@code held} is how hard they hold it, 0 to 1. */
	void step(final Pose pose, final double[] origin, final Ground ground, final float held, final float time) {
		for (int i = 0; i < this.joints.length; i++) {
			int joint = this.joints[i];
			pose.carry(joint);
			Vector3f root = pose.at[joint];
			this.held.set(this.tips[i]).rotate(pose.way[joint]).add(root);
			double[] here = this.at[i];
			double[] before = this.was[i];
			float length = this.tips[i].length();
			this.want[0] = origin[0] + this.held.x;
			this.want[1] = origin[1] + this.held.y;
			this.want[2] = origin[2] + this.held.z;
			boolean anew = !this.hung || Math.abs(here[0] - this.want[0]) + Math.abs(here[1] - this.want[1]) + Math.abs(here[2] - this.want[2]) > 9.0;
			if (anew) {
				System.arraycopy(this.want, 0, here, 0, 3);
				System.arraycopy(here, 0, before, 0, 3);
			}
			// held hard it follows the root nearly at once; let go, it is so much weight on a rope
			float pace = this.hertz * (0.55F + 2.6F * held) * (1.0F - 0.012F * i) * 2.0F * (float) Math.PI;
			double stiff = pace * pace;
			// slowed enough that no joint ever swings wider than the one it hangs from: twelve of them in a row would whip themselves up
			double keep = Math.exp(-(this.drag + pace * (1.38F + 0.3F * held)) * time);
			double pull = stiff * time * time / (1.0 + stiff * time * time);
			for (int k = 0; k < 3; k++) {
				// slowed against what it hangs from, not against the air: a chain of these held back by the air would lash about
				double hangs = origin[k] + root.get(k);
				double borne = anew ? 0.0 : hangs - this.hangs[i][k];
				this.hangs[i][k] = hangs;
				this.next[k] = here[k] + borne + (here[k] - before[k] - borne) * keep;
				this.next[k] += (this.want[k] - this.next[k]) * pull;
			}
			this.next[1] -= 9.81 * 0.3 * (1.0F - held) * time * time;
			double rx = origin[0] + root.x;
			double ry = origin[1] + root.y;
			double rz = origin[2] + root.z;
			this.keep(rx, ry, rz, length);
			double thick = i == this.joints.length - 1 ? this.end : this.root + (this.last - this.root) * i / (this.joints.length - 1);
			double floor = ground.top(this.next[0], this.next[2], Math.max(this.next[1], here[1]) + 1.4) + thick;
			if (this.next[1] < floor) {
				this.next[1] = floor;
				// the ground takes most of the way it had along it
				this.next[0] = here[0] + (this.next[0] - here[0]) * 0.93;
				this.next[2] = here[2] + (this.next[2] - here[2]) * 0.93;
				this.keep(rx, ry, rz, length);
			}
			this.bend(rx, ry, rz, root, here);
			// the ground does not give, whatever its bones would rather
			for (int again = 0; again < 2 && this.next[1] < floor; again++) {
				this.next[1] = floor;
				this.keep(rx, ry, rz, length);
			}
			System.arraycopy(here, 0, before, 0, 3);
			System.arraycopy(this.next, 0, here, 0, 3);
			this.work.set((float) (this.next[0] - rx), (float) (this.next[1] - ry), (float) (this.next[2] - rz));
			this.held.sub(root);
			this.turned.rotationTo(this.held, this.work).mul(pose.way[joint]);
			pose.face(joint, new Quaternionf(this.turned));
		}
		double[] tip = this.at[this.left - 1];
		double[] from = this.was[this.left - 1];
		this.whip = this.hung ? (float) (Math.sqrt((tip[0] - from[0]) * (tip[0] - from[0]) + (tip[1] - from[1]) * (tip[1] - from[1]) + (tip[2] - from[2]) * (tip[2] - from[2])) / time) : 0.0F;
		this.hung = true;
	}

	/** No joint of it bends further than its bones let it. */
	private void bend(final double rx, final double ry, final double rz, final Vector3f root, final double[] here) {
		this.bent.set((float) (this.next[0] - rx), (float) (this.next[1] - ry), (float) (this.next[2] - rz));
		this.work.set(this.held).sub(root);
		float off = this.bent.angle(this.work);
		float free = this.most * 0.55F;
		if (off <= free) {
			return;
		}
		// the nearer to as far as it goes, the harder it is to bend it on
		float rest = this.most - free;
		float kept = free + rest * (1.0F - (float) Math.exp((free - off) / rest));
		this.turned.rotationTo(this.work, this.bent);
		this.turned.set(new Quaternionf().slerp(this.turned, kept / off));
		this.work.rotate(this.turned);
		this.next[0] = rx + this.work.x;
		this.next[1] = ry + this.work.y;
		this.next[2] = rz + this.work.z;
		for (int k = 0; k < 3; k++) {
			here[k] = this.next[k] + (here[k] - this.next[k]) * 0.85;
		}
	}

	/** Kept as long as it is, from the joint it hangs by. */
	private void keep(final double x, final double y, final double z, final double length) {
		double dx = this.next[0] - x;
		double dy = this.next[1] - y;
		double dz = this.next[2] - z;
		double far = Math.sqrt(dx * dx + dy * dy + dz * dz);
		double share = far < 1.0E-6 ? 0.0 : length / far;
		this.next[0] = x + dx * share;
		this.next[1] = y + dy * share;
		this.next[2] = z + dz * share;
	}
}
