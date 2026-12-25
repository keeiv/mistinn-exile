package life.shizune.mistinn.client.still;

import net.minecraft.world.phys.Vec3;

/**
 * One of those left standing. It is not in the world, only drawn there: a body with nothing of its own but where it is,
 * which way it and its head are turned, how far it has fallen, and whose clothes it has on.
 */
final class Figure {
	Vec3 at;
	Vec3 was;
	float yaw;
	float yawWas;
	/** The head beside the body, in degrees. */
	float head;
	float headWas;
	float nod;
	/** The right arm, from hanging (0) to reaching out ahead (1). */
	float arm;
	/** How far over it has fallen: 0 stands, 1 lies on its face, -1 on its back. */
	float fallen;
	float fallenWas;
	float size = 1.0F;
	/** In the hunter's own clothes. */
	final boolean yours;
	/** With nothing on the front of its head; from behind, one in the hunter's own clothes can still be taken for them. */
	boolean blank = true;
	/** Told apart from the others by nothing else: how it stands. */
	final int seed;

	Figure(final Vec3 at, final float yaw, final boolean yours, final int seed) {
		this.at = at;
		this.was = at;
		this.yaw = yaw;
		this.yawWas = yaw;
		this.yours = yours;
		this.seed = seed;
	}

	/** What it was a tick ago, before this tick moves it. */
	void keep() {
		this.was = this.at;
		this.yawWas = this.yaw;
		this.headWas = this.head;
		this.fallenWas = this.fallen;
	}
}
