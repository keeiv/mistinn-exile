package life.shizune.mistinn.living;

import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Where it looks, and how it comes to: the eyes go first and at once, the head after them, then the neck swings round to
 * bring the head to bear, and last the chest gives a little. Everything is found against the way the trunk faces.
 */
final class Gaze {
	private static final float SIDEWAYS = 104.0F;
	private final Weight eyeYaw = new Weight(4.5F, 0.9F);
	private final Weight eyePitch = new Weight(4.5F, 0.9F);
	private final Weight headYaw = new Weight(1.1F, 0.8F);
	private final Weight headPitch = new Weight(1.1F, 0.8F);
	private final Weight neckYaw = new Weight(0.55F, 0.9F);
	private final Weight chest = new Weight(0.35F, 1.0F);
	private final Vector3f toward = new Vector3f();
	/** Nearer to its head than the first there is no telling which way something lies, and past the second it is plain, in blocks. */
	private static final float UNDER_IT = 1.2F;
	private static final float PLAIN = 3.6F;
	private float wasYaw;
	private float wasPitch;
	/** Once it has begun to look round one way for what is behind it, it keeps to that way. */
	private float round;

	/**
	 * Moves the look on. {@code at} is what it looks at and {@code head} where its head is, from its own feet with the axes
	 * of the world; {@code stoops} is how far it puts its nose down for anything.
	 */
	void step(final Quaternionf trunk, final Vector3f head, final Vector3f at, final float eager, final float stoops, final float time) {
		float yaw = 0.0F;
		float pitch = 0.0F;
		if (eager > 0.0F) {
			this.toward.set(at).sub(head).rotate(new Quaternionf(trunk).conjugate());
			yaw = (float) Math.toDegrees(Math.atan2(this.toward.x, this.toward.z));
			pitch = (float) Math.toDegrees(-Math.atan2(this.toward.y, Math.hypot(this.toward.x, this.toward.z)));
			if (Math.abs(yaw) > 140.0F && this.round != 0.0F) {
				yaw = Math.copySign(Math.abs(yaw), this.round);
			}
			// what is at its very nose jumps from side to side of it with every sway: it goes on looking where it looked
			float sure = Math.clamp((this.toward.length() - UNDER_IT) / (PLAIN - UNDER_IT), 0.0F, 1.0F);
			yaw = this.wasYaw + (yaw - this.wasYaw) * sure;
			pitch = this.wasPitch + (pitch - this.wasPitch) * sure;
			this.wasYaw = yaw;
			this.wasPitch = pitch;
			this.round = Math.abs(yaw) > 60.0F ? Math.signum(yaw) : 0.0F;
			yaw = Math.clamp(yaw, -SIDEWAYS, SIDEWAYS) * eager;
			pitch = Math.clamp(pitch, -50.0F, stoops) * eager;
		}
		this.neckYaw.toward(yaw * 0.62F, time);
		this.headYaw.toward(yaw, time);
		this.headPitch.toward(pitch, time);
		this.eyeYaw.toward(Math.clamp(yaw - this.headYaw.at, -28.0F, 28.0F), time);
		this.eyePitch.toward(Math.clamp(pitch - this.headPitch.at, -18.0F, 18.0F), time);
		this.chest.toward(yaw * 0.09F, time);
	}

	/** The head thrown aside by a blow. */
	void flinch(final float left, final float down) {
		this.headYaw.knock(left * 90.0F);
		this.neckYaw.knock(left * 40.0F);
		this.headPitch.knock(down * 90.0F);
	}

	/** How far round the neck is swung, and how the head is turned against the trunk in all. */
	float neckYaw() {
		return this.neckYaw.at;
	}

	float headYaw() {
		return Math.clamp(this.headYaw.at, this.neckYaw.at - 52.0F, this.neckYaw.at + 52.0F);
	}

	float headPitch() {
		return this.headPitch.at;
	}

	float eyeYaw() {
		return this.eyeYaw.at;
	}

	float eyePitch() {
		return this.eyePitch.at;
	}

	float chestYaw() {
		return this.chest.at;
	}
}
