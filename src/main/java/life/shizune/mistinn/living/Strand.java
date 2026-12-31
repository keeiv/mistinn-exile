package life.shizune.mistinn.living;

import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Something on it that is carried by one end and comes after by the other: a lock of a mane, a whisker, a petal. The far end of each
 * joint is a weight in the world, drawn back to where it grows as stiffly as it does, and never let further from that than it
 * goes. {@code spring} is how many times a second it would swing by itself, {@code calm} how soon it is still again (1 for at
 * once), {@code slips} how much of what carries it it is left behind by, and {@code most} how far it bends at a joint, in radians.
 */
public final class Strand {
	/** Moved further than this in one step it was put somewhere else, and hangs there as it grows. */
	private static final double PUT = 3.0;
	/** How far over the ground it lies, in metres. */
	private static final double CLEARS = 0.12;

	private final int[] joints;
	private final Vector3f[] rest;
	private final double[][] at;
	private final double[][] was;
	private final double[][] hung;
	private final float pace;
	private final float calm;
	private final float slips;
	private final float least;
	private final float falls;
	private boolean begun;
	private final Vector3f grows = new Vector3f();
	private final Vector3f lies = new Vector3f();
	private final Quaternionf turned = new Quaternionf();

	/** The joints in turn from where it grows, and where the far end of the last one lies at rest. */
	public Strand(final Skeleton bones, final Vector3f end, final float spring, final float calm, final float slips, final float most, final float falls, final int... joints) {
		this.joints = joints;
		this.rest = new Vector3f[joints.length];
		for (int i = 0; i < joints.length; i++) {
			Vector3f next = i + 1 < joints.length ? bones.rest(joints[i + 1]) : end;
			this.rest[i] = new Vector3f(next).sub(bones.rest(joints[i]));
		}
		this.at = new double[joints.length][3];
		this.was = new double[joints.length][3];
		this.hung = new double[joints.length][3];
		this.pace = (float) (spring * 2.0 * Math.PI);
		this.calm = calm;
		this.slips = slips;
		this.least = (float) Math.cos(most);
		this.falls = falls;
	}

	/** One step of it, once what it grows from has been laid. */
	public void step(final Body body, final float time) {
		Pose pose = body.pose;
		for (int i = 0; i < this.joints.length; i++) {
			int joint = this.joints[i];
			pose.carry(joint);
			Vector3f root = pose.at[joint];
			this.grows.set(this.rest[i]).rotate(pose.way[joint]);
			double[] from = {body.x + root.x, body.y + root.y, body.z + root.z};
			double[] tip = this.at[i];
			double[] before = this.was[i];
			double[] hangs = this.hung[i];
			boolean anew = !this.begun || Math.abs(from[0] - hangs[0]) + Math.abs(from[1] - hangs[1]) + Math.abs(from[2] - hangs[2]) > PUT;
			double keep = Math.exp(-this.calm * 2.0 * this.pace * time);
			double share = this.pace * this.pace * time * time;
			share /= 1.0 + share;
			for (int k = 0; k < 3; k++) {
				double want = from[k] + this.grows.get(k);
				if (anew) {
					tip[k] = want;
					before[k] = want;
					hangs[k] = from[k];
				}
				// it is stilled against what carries it and not against the air, or a row of these would whip itself up
				double borne = (from[k] - hangs[k]) * (1.0 - this.slips);
				double next = tip[k] + borne + (tip[k] - before[k] - borne) * keep;
				before[k] = tip[k];
				hangs[k] = from[k];
				tip[k] = next + (want - next) * share;
			}
			tip[1] -= this.falls * time * time;
			this.lies.set((float) (tip[0] - from[0]), (float) (tip[1] - from[1]), (float) (tip[2] - from[2]));
			this.within(this.grows.length());
			tip[0] = from[0] + this.lies.x;
			tip[1] = from[1] + this.lies.y;
			tip[2] = from[2] + this.lies.z;
			double floor = Math.min(from[1], body.y - body.above + CLEARS);
			if (tip[1] < floor) {
				// it lies along the ground rather than in it
				tip[1] = floor;
				this.lies.y = (float) (floor - from[1]);
			}
			pose.face(joint, new Quaternionf(this.turned.rotationTo(this.grows, this.lies)).mul(pose.way[joint]));
		}
		this.begun = true;
	}

	/** Keeps it as long as it is, and inside the cone it can go in. */
	private void within(final float length) {
		if (this.lies.lengthSquared() < 1.0E-8F) {
			this.lies.set(this.grows);
		}
		this.lies.normalize();
		Vector3f way = new Vector3f(this.grows).normalize();
		float along = this.lies.dot(way);
		if (along < this.least) {
			Vector3f out = new Vector3f(this.lies).fma(-along, way);
			if (out.lengthSquared() < 1.0E-8F) {
				out.set(way.y, -way.x, 0.0F);
			}
			out.normalize((float) Math.sqrt(1.0F - this.least * this.least));
			this.lies.set(way).mul(this.least).add(out);
		}
		this.lies.mul(length);
	}
}
