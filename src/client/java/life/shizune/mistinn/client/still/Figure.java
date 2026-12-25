package life.shizune.mistinn.client.still;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * One of those left standing. It is not in the world, only drawn there: a body with nothing of its own but where it is,
 * which way it is turned, what it is doing ({@link Motion}), and whose clothes it has on.
 */
final class Figure {
	Vec3 at;
	Vec3 was;
	float yaw;
	float yawWas;
	float size = 1.0F;
	/** In the hunter's own clothes. */
	final boolean yours;
	/** With nothing on the front of its head; from behind, one in the hunter's own clothes can still be taken for them. */
	boolean blank = true;
	/** Told apart from the others by nothing else: how it stands. */
	final int seed;
	/** Left for right, so that no two next to each other are the same. */
	final boolean mirrored;
	private Motion motion = Motion.STAND;
	private int age;
	private float began;
	private float pace;
	/** How it was when it began on this, and how many ticks it takes to be out of that. */
	private float[] left;
	private float out;

	Figure(final Vec3 at, final float yaw, final boolean yours, final int seed) {
		this.at = at;
		this.was = at;
		this.yaw = yaw;
		this.yawWas = yaw;
		this.yours = yours;
		this.seed = seed;
		this.mirrored = seed % 2 == 0;
		// no two of them breathe together
		this.pace = 0.8F + Track.chance(seed + 31) * 0.4F;
		this.began = -Track.chance(seed + 77) * this.motion.length() / this.pace;
		this.left = this.motion.at(-this.began * this.pace, this.mirrored);
	}

	/** What it was a tick ago, before this tick moves it. */
	void keep() {
		this.was = this.at;
		this.yawWas = this.yaw;
		this.age++;
	}

	boolean does(final Motion which) {
		return this.motion == which;
	}

	/** Begins on something else, out of however it is now; what it was turned or moved by so far, it stays turned and moved by. */
	void begin(final Motion next, final int out) {
		float[] now = this.pose(1.0F);
		this.at = this.place(now, 1.0F);
		this.was = this.at;
		this.yaw += now[Motion.YAW];
		this.yawWas = this.yaw;
		now[Motion.X] = 0.0F;
		now[Motion.Z] = 0.0F;
		now[Motion.YAW] = 0.0F;
		this.left = now;
		this.out = out;
		this.motion = next;
		this.began = this.age;
		this.pace = 1.0F;
	}

	/** Already doing it when it is first seen, and that far into it. */
	Figure in(final Motion which, final float tick) {
		this.motion = which;
		this.pace = 1.0F;
		this.began = this.age - tick;
		this.out = 0.0F;
		return this;
	}

	/** Every joint of it this frame. */
	float[] pose(final float partial) {
		float since = this.age - 1 + partial - this.began;
		float[] now = this.motion.at(since * this.pace, this.mirrored);
		return since >= this.out ? now : Motion.between(this.left, now, Track.ease(since / this.out));
	}

	/** Where that has it: a step to the side or ahead is told from the way it faces. */
	Vec3 place(final float[] pose, final float partial) {
		float yaw = Mth.rotLerp(partial, this.yawWas, this.yaw) * Mth.DEG_TO_RAD;
		double x = pose[Motion.X] * this.size;
		double z = pose[Motion.Z] * this.size;
		return this.was.lerp(this.at, partial).add(x * Mth.cos(yaw) - z * Mth.sin(yaw), 0.0, x * Mth.sin(yaw) + z * Mth.cos(yaw));
	}
}
