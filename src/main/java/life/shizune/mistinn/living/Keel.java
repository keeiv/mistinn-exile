package life.shizune.mistinn.living;

import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The underside of a trunk, which the ground stops. Let down farther than it can go, the creature lies on its belly or its
 * breast: the hinder end is held up where it is, and the fore end is brought up about it.
 */
final class Keel {
	/** From how far over the ground it begins to be held, so that it settles rather than stopping dead. */
	private static final float GIVES = 0.45F;

	private final float[][] fore;
	private final float[][] hind;
	private final Vector3f found = new Vector3f();
	private final Vector3f along = new Vector3f();
	private final Quaternionf turned = new Quaternionf();
	/** How hard it lies on the ground, before and behind, from 0 to 1. */
	float lies;

	Keel(final float[][] fore, final float[][] hind) {
		this.fore = fore;
		this.hind = hind;
	}

	/**
	 * Holds a trunk out of the ground: moves where its pelvis is, and turns its two ends. Gives whether it had to, and so
	 * whether the joints between them have to be laid again.
	 */
	boolean hold(final Pose pose, final int pelvis, final int chest, final Vector3f at, final Quaternionf hips, final Quaternionf ribs,
		final Ground ground, final double[] origin) {
		float up = this.under(pose, pelvis, this.hind, ground, origin);
		float nose = Math.max(0.0F, soft(this.deep(pose, chest, this.fore, ground, origin) - up));
		this.lies = Math.clamp((up + nose) * 2.0F, 0.0F, 1.0F);
		if (up <= 0.0F && nose <= 0.0F) {
			return false;
		}
		at.y += up;
		this.along.set(pose.at[chest]).sub(pose.at[pelvis]);
		float far = Math.max(1.0F, (float) Math.hypot(this.along.x, this.along.z));
		// about the level line across it, whichever way it is lying
		this.found.set(-this.along.z / far, 0.0F, this.along.x / far);
		this.turned.rotationAxis((float) Math.atan2(nose, far), this.found.normalize());
		hips.premul(this.turned);
		ribs.premul(this.turned);
		return true;
	}

	private float under(final Pose pose, final int joint, final float[][] points, final Ground ground, final double[] origin) {
		return soft(this.deep(pose, joint, points, ground, origin));
	}

	private float deep(final Pose pose, final int joint, final float[][] points, final Ground ground, final double[] origin) {
		float most = -9.0F;
		for (float[] point : points) {
			Vector3f here = pose.point(joint, this.found.set(point[0], point[1], point[2]), this.found);
			double top = ground.top(origin[0] + here.x, origin[2] + here.z, origin[1] + here.y + 3.0);
			most = Math.max(most, (float) (top - origin[1] - here.y));
		}
		return most;
	}

	/** How far something is held up that would otherwise be this deep in the ground: it begins to be held before it is there. */
	static float soft(final float deep) {
		if (deep <= -GIVES) {
			return 0.0F;
		}
		return deep >= GIVES ? deep : (deep + GIVES) * (deep + GIVES) / (4.0F * GIVES);
	}
}
