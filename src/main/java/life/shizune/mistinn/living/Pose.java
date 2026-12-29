package life.shizune.mistinn.living;

import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Every joint of a creature at one moment. Each is given how it is turned against the one it hangs from; {@link #carry}
 * then finds where each is, and which way it is turned in all. A joint may also be shifted out of its place, and the flesh
 * about it swollen or drawn thin without any of that reaching the joints below.
 */
public final class Pose {
	public final Skeleton bones;
	/** How each joint is turned against its parent, how far it is out of its place there, and how swollen it is. */
	public final Quaternionf[] turn;
	public final Vector3f[] shift;
	public final Vector3f[] swell;
	/** Where each joint is and how it is turned, from the creature's feet with the axes of the world. */
	public final Vector3f[] at;
	public final Quaternionf[] way;
	private final Vector3f[] arm;
	private final Vector3f work = new Vector3f();

	public Pose(final Skeleton bones) {
		this.bones = bones;
		int size = bones.size();
		this.turn = new Quaternionf[size];
		this.shift = new Vector3f[size];
		this.swell = new Vector3f[size];
		this.at = new Vector3f[size];
		this.way = new Quaternionf[size];
		this.arm = new Vector3f[size];
		for (int i = 0; i < size; i++) {
			this.turn[i] = new Quaternionf();
			this.shift[i] = new Vector3f();
			this.swell[i] = new Vector3f(1.0F);
			this.at[i] = new Vector3f();
			this.way[i] = new Quaternionf();
			this.arm[i] = new Vector3f(bones.rest(i));
			if (bones.parent(i) >= 0) {
				this.arm[i].sub(bones.rest(bones.parent(i)));
			}
		}
	}

	/** Puts every joint back as it lies at rest. */
	public void clear() {
		for (int i = 0; i < this.turn.length; i++) {
			this.turn[i].identity();
			this.shift[i].zero();
			this.swell[i].set(1.0F);
		}
	}

	/** Finds where one joint is from the one it hangs from, which must have been found already. */
	public void carry(final int joint) {
		int parent = this.bones.parent(joint);
		if (parent < 0) {
			this.at[joint].set(this.shift[joint]);
			this.way[joint].set(this.turn[joint]);
			return;
		}
		this.work.set(this.arm[joint]).add(this.shift[joint]).rotate(this.way[parent]);
		this.at[joint].set(this.at[parent]).add(this.work);
		this.way[joint].set(this.way[parent]).mul(this.turn[joint]);
	}

	/** Finds where every joint is. */
	public void carry() {
		for (int i = 0; i < this.turn.length; i++) {
			this.carry(i);
		}
	}

	/** Turns a joint so that in all it is turned this way, whatever it hangs from. */
	public void face(final int joint, final Quaternionf way) {
		int parent = this.bones.parent(joint);
		this.turn[joint].set(this.way[parent]).invert().mul(way);
		this.carry(joint);
	}

	/** Puts a joint at a place, turned this way in all, whatever it hangs from. */
	public void place(final int joint, final Vector3f at, final Quaternionf way) {
		int parent = this.bones.parent(joint);
		this.work.set(at).sub(this.at[parent]);
		this.turn[joint].set(this.way[parent]).conjugate();
		this.work.rotate(this.turn[joint]).sub(this.arm[joint]);
		this.shift[joint].set(this.work);
		this.turn[joint].mul(way);
		this.carry(joint);
	}

	/** Where a point of the creature at rest now is, if it followed this joint alone. */
	public Vector3f point(final int joint, final Vector3f rest, final Vector3f into) {
		return into.set(rest).sub(this.bones.rest(joint)).mul(this.swell[joint]).rotate(this.way[joint]).add(this.at[joint]);
	}

	/** Writes every joint as the hide needs it: from where it lay at rest to where it is now, twelve numbers by rows. */
	public void write(final float[] into) {
		for (int i = 0; i < this.turn.length; i++) {
			Quaternionf q = this.way[i];
			Vector3f s = this.swell[i];
			float xx = q.x * q.x;
			float yy = q.y * q.y;
			float zz = q.z * q.z;
			float xy = q.x * q.y;
			float xz = q.x * q.z;
			float yz = q.y * q.z;
			float xw = q.x * q.w;
			float yw = q.y * q.w;
			float zw = q.z * q.w;
			float m00 = (1.0F - 2.0F * (yy + zz)) * s.x;
			float m01 = 2.0F * (xy - zw) * s.y;
			float m02 = 2.0F * (xz + yw) * s.z;
			float m10 = 2.0F * (xy + zw) * s.x;
			float m11 = (1.0F - 2.0F * (xx + zz)) * s.y;
			float m12 = 2.0F * (yz - xw) * s.z;
			float m20 = 2.0F * (xz - yw) * s.x;
			float m21 = 2.0F * (yz + xw) * s.y;
			float m22 = (1.0F - 2.0F * (xx + yy)) * s.z;
			Vector3f rest = this.bones.rest(i);
			Vector3f now = this.at[i];
			int b = i * 12;
			into[b] = m00;
			into[b + 1] = m01;
			into[b + 2] = m02;
			into[b + 3] = now.x - m00 * rest.x - m01 * rest.y - m02 * rest.z;
			into[b + 4] = m10;
			into[b + 5] = m11;
			into[b + 6] = m12;
			into[b + 7] = now.y - m10 * rest.x - m11 * rest.y - m12 * rest.z;
			into[b + 8] = m20;
			into[b + 9] = m21;
			into[b + 10] = m22;
			into[b + 11] = now.z - m20 * rest.x - m21 * rest.y - m22 * rest.z;
		}
	}
}
