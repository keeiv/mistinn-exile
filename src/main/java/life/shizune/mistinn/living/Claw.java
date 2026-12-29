package life.shizune.mistinn.living;

import org.joml.Vector3f;

/**
 * The claw of one wing when it is stood upon. Set down, it stays exactly where it is in the world, as a foot does, until
 * it is lifted or the body has drawn it out further than it goes.
 */
final class Claw {
	/** Where it is set at rest: how far out, and how far ahead of the middle. */
	private static final float WIDE = 5.1F;
	private static final float AHEAD = 4.4F;
	/** How far the wrist stands over the ground on the claw. */
	private static final float HIGH = 0.55F;
	private final int side;
	/** Whether it is on the ground, and how hard it came there, on the one step in which it did. */
	boolean down;
	float struck;
	private double x;
	private double z;
	private double y;
	private double last;
	private final Vector3f to = new Vector3f();

	Claw(final int side) {
		this.side = side;
	}

	/** Lets go of wherever it was. */
	void free() {
		this.down = false;
		this.struck = 0.0F;
	}

	/** Where it is to be, from the body's own feet. {@code asked} holds its channels, beginning at {@code first}. */
	Vector3f step(final Body body, final Ground ground, final float[] asked, final int first, final Vector3f shoulder, final float reach, final float time) {
		float out = asked[first];
		float up = asked[first + 1];
		float on = asked[first + 2];
		float held = asked[first + 3];
		double cos = Math.cos(body.yaw);
		double sin = Math.sin(body.yaw);
		double side = this.side * WIDE + out;
		double ahead = AHEAD + on;
		double toX = body.x + side * cos - ahead * sin;
		double toZ = body.z + side * sin + ahead * cos;
		float aims = asked[first + 4];
		if (aims > 0.0F) {
			toX += (body.aimedX() - toX) * aims;
			toZ += (body.aimedZ() - toZ) * aims;
		}
		this.struck = 0.0F;
		boolean stands = held > 0.6F && up < 0.05F;
		if (this.down) {
			double far = Math.hypot(this.x - body.x - shoulder.x, this.z - body.z - shoulder.z);
			this.down = stands && Math.hypot(far, shoulder.y) < reach * 1.06F;
		}
		if (this.down) {
			toX = this.x;
			toZ = this.z;
		} else if (stands) {
			this.down = true;
			this.struck = (float) Math.clamp((this.last - this.y) / Math.max(time, 1.0E-3F) * 0.2, 0.2, 3.0);
			this.x = toX;
			this.z = toZ;
		}
		double floor = ground.top(toX, toZ, body.y + 2.0);
		this.last = this.y;
		this.y = (Ground.none(floor, body.y + 2.0) ? body.y : floor) + HIGH + Math.max(0.0F, up);
		return this.to.set((float) (toX - body.x), (float) (this.y - body.y), (float) (toZ - body.z));
	}
}
