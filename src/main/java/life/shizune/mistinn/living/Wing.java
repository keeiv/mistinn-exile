package life.shizune.mistinn.living;

import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * One wing: an upper arm, a forearm, a claw to stand or strike with, and four long fingers with skin between. It is laid
 * out by how far it is raised, swept, turned and folded; its claw can be held to a place in the world instead, and then the
 * two long bones reach for that. The fingers are springs: the air they are swept through holds them back, more toward the
 * tips, and the skin between them fills with it.
 */
final class Wing {
	/** How far back from straight out each finger lies when the wing is folded, and when it is stood upon, in degrees. */
	private static final float[] FOLDED = {80.0F, 85.0F, 90.0F, 95.0F};
	private static final float[] STOOD = {20.0F, 26.0F, 32.0F, 39.0F};
	/** The middles of its five sheets of skin, and the hem between the last finger and the flank. */
	private static final int SHEETS = 6;
	private static final float UPPER_FOLDS = 58.0F;
	private static final float FORE_FOLDS = -86.0F;
	private static final float RAD = (float) Math.PI / 180.0F;

	/** 1 for the left, -1 for the right. */
	private final int side;
	private final int shoulder;
	private final int elbow;
	private final int wrist;
	private final int thumb;
	private final int flank;
	private final Vector3f edge;
	private final Vector3f seam;
	private final int[] near = new int[4];
	private final int[] tips = new int[4];
	private final int[] sails = new int[SHEETS];
	private final float[] lies = new float[4];
	private final Vector3f upper;
	private final Vector3f fore;
	/** How far the air bends the hand, and how full of it each sheet of skin is. */
	private final Weight hand = new Weight(2.1F, 0.5F);
	private final Weight finger = new Weight(1.7F, 0.42F);
	private final Weight[] fill = new Weight[SHEETS];
	private final double[] was = new double[3];
	private boolean begun;
	/** Where the claw is, from the creature's feet with the axes of the world, and how it is moving against its own skin. */
	final Vector3f claw = new Vector3f();
	float push;
	private final Vector3f a = new Vector3f();
	private final Vector3f b = new Vector3f();
	private final Quaternionf q = new Quaternionf();

	/** How it is laid out: degrees, but for the fold and the fan, which are shares. */
	record Laid(float raise, float sweep, float twist, float fold, float fan) {
	}

	Wing(final Skeleton bones, final String side) {
		this.side = "l".equals(side) ? 1 : -1;
		this.shoulder = bones.find("wing1_" + side);
		this.elbow = bones.find("wing2_" + side);
		this.wrist = bones.find("wing3_" + side);
		this.thumb = bones.find("thumb_" + side);
		this.flank = bones.find("loin1");
		this.edge = new Vector3f(9.9F * this.side, 7.1F, -8.6F);
		this.seam = new Vector3f(1.35F * this.side, 6.3F, -2.6F);
		this.upper = new Vector3f(bones.rest(this.elbow)).sub(bones.rest(this.shoulder));
		this.fore = new Vector3f(bones.rest(this.wrist)).sub(bones.rest(this.elbow));
		for (int i = 0; i < 4; i++) {
			this.near[i] = bones.find("f" + (i + 1) + "a_" + side);
			this.tips[i] = bones.find("f" + (i + 1) + "b_" + side);
			Vector3f along = new Vector3f(bones.rest(this.tips[i])).sub(bones.rest(this.near[i]));
			this.lies[i] = (float) Math.toDegrees(Math.atan2(-along.z, along.x * this.side));
		}
		for (int i = 0; i < SHEETS; i++) {
			this.sails[i] = bones.find((i < 5 ? "sail" + (i + 1) : "rag4") + "_" + side);
			this.fill[i] = new Weight(2.6F - 0.22F * i, 0.34F);
		}
	}

	/** How far from the shoulder its claw can be put. */
	float reach() {
		return (this.upper.length() + this.fore.length()) * 0.985F;
	}

	int shoulder() {
		return this.shoulder;
	}

	int wrist() {
		return this.wrist;
	}

	/**
	 * Lays it out. {@code chest} is how the chest is turned and {@code flat} how the creature itself faces; {@code to} is where
	 * its claw is held, from its feet, and {@code held} how firmly; {@code airs} is how much of its weight it has the air bear.
	 */
	void lay(final Pose pose, final Laid laid, final Quaternionf chest, final Quaternionf flat, final Vector3f to, final float held, final float airs,
		final double[] origin, final float time, final boolean fit) {
		pose.carry(this.shoulder);
		float s = this.side;
		Quaternionf plane = new Quaternionf(chest).rotateZ(s * laid.raise * RAD).rotateX(laid.twist * RAD);
		Quaternionf armWay = new Quaternionf(plane).rotateY(s * (laid.sweep + laid.fold * UPPER_FOLDS) * RAD);
		Quaternionf foreWay = new Quaternionf(plane).rotateY(s * (laid.sweep + laid.fold * FORE_FOLDS) * RAD);
		Vector3f root = pose.at[this.shoulder];
		Vector3f bend = new Vector3f(this.upper).rotate(armWay).add(root);
		Vector3f end = new Vector3f(this.fore).rotate(foreWay).add(bend);
		if (held > 0.001F) {
			this.stand(root, bend, end, to, held, armWay, foreWay);
		}
		pose.face(this.shoulder, armWay);
		pose.face(this.elbow, foreWay);
		pose.carry(this.wrist);
		this.claw.set(pose.at[this.wrist]);
		// the hand's own plane: the wing's, or upright beside the forearm when it is stood upon
		Quaternionf handPlane = new Quaternionf(plane);
		if (held > 0.001F) {
			handPlane.slerp(new Quaternionf(flat).rotateZ(s * 88.0F * RAD), Math.min(1.0F, held));
		}
		Vector3f up = new Vector3f(0.0F, 1.0F, 0.0F).rotate(handPlane);
		this.air(up, origin, time);
		float spread = 1.0F - laid.fold;
		// the long fingers lie above the haunch when folded, clear of it even as the hip comes up
		float tucked = fit ? Math.clamp((laid.fold - 0.35F) / 0.55F, 0.0F, 1.0F) : 0.0F;
		tucked *= tucked * (3.0F - 2.0F * tucked) * (1.0F - held);
		pose.face(this.wrist, new Quaternionf(handPlane).rotateY(s * (laid.sweep + laid.fold * 74.0F) * (1.0F - held) * RAD).rotateZ(s * this.hand.at * spread * RAD));
		pose.face(this.thumb, new Quaternionf(pose.way[this.wrist]).rotateX(35.0F * held * RAD));
		for (int i = 0; i < 4; i++) {
			float lies = this.lies[0] + (this.lies[i] - this.lies[0]) * (1.0F + laid.fan * 0.35F);
			float open = laid.sweep + lies + (FOLDED[i] - lies) * laid.fold;
			float turned = open + (STOOD[i] - open) * Math.min(1.0F, held) - (6.0F + i * 1.8F) * tucked;
			// the bones bend with the air, the outer half more, and the long ones more than the short
			float bends = (this.finger.at + this.hand.at * 0.4F) * spread * (1.0F - 0.12F * i);
			Quaternionf way = new Quaternionf(handPlane).rotateY(s * turned * RAD).rotateZ(s * bends * RAD).rotateY(-s * this.lies[i] * RAD);
			pose.face(this.near[i], way);
			Quaternionf outer = new Quaternionf(handPlane).rotateY(s * (turned + 4.0F * laid.fold) * RAD).rotateZ(s * bends * 2.3F * RAD).rotateY(-s * this.lies[i] * RAD);
			pose.face(this.tips[i], outer);
		}
		this.skin(pose, up, spread, airs, time, fit);
	}

	/** Bends the two long bones so that the wrist comes to where it is held. */
	private void stand(final Vector3f root, final Vector3f bend, final Vector3f end, final Vector3f to, final float held, final Quaternionf armWay, final Quaternionf foreWay) {
		Vector3f want = new Vector3f(end).lerp(to, Math.min(1.0F, held));
		float upper = this.upper.length();
		float fore = this.fore.length();
		this.a.set(want).sub(root);
		float far = Math.clamp(this.a.length(), Math.abs(upper - fore) + 0.25F, this.reach());
		this.a.normalize();
		// the elbow goes where it was going: out of the line on the side it is already on, and rather up than down
		this.b.set(bend).sub(root).lerp(new Vector3f(0.0F, 2.5F, 0.0F).add(new Vector3f(bend).sub(root).mul(0.4F)), Math.min(1.0F, held) * 0.6F);
		this.b.sub(new Vector3f(this.a).mul(this.b.dot(this.a))).normalize();
		float down = (upper * upper - fore * fore + far * far) / (2.0F * far);
		float out = (float) Math.sqrt(Math.max(0.0F, upper * upper - down * down));
		Vector3f elbow = new Vector3f(root).add(new Vector3f(this.a).mul(down)).add(new Vector3f(this.b).mul(out));
		Vector3f wrist = new Vector3f(root).add(new Vector3f(this.a).mul(far));
		armWay.premul(new Quaternionf().rotationTo(new Vector3f(bend).sub(root), new Vector3f(elbow).sub(root)));
		foreWay.premul(new Quaternionf().rotationTo(new Vector3f(end).sub(bend), new Vector3f(wrist).sub(elbow)));
	}

	/** What the air does to it, from how the wrist goes through it. */
	private void air(final Vector3f up, final double[] origin, final float time) {
		double x = origin[0] + this.claw.x;
		double y = origin[1] + this.claw.y;
		double z = origin[2] + this.claw.z;
		double dx = x - this.was[0];
		double dy = y - this.was[1];
		double dz = z - this.was[2];
		if (!this.begun || Math.abs(dx) + Math.abs(dy) + Math.abs(dz) > 5.0) {
			this.begun = true;
			dx = 0.0;
			dy = 0.0;
			dz = 0.0;
		}
		this.was[0] = x;
		this.was[1] = y;
		this.was[2] = z;
		this.push = Math.clamp((float) ((dx * up.x + dy * up.y + dz * up.z) / time), -30.0F, 30.0F);
		this.hand.at = Math.clamp(this.hand.toward(-this.push * 1.15F, time), -26.0F, 26.0F);
		this.finger.at = Math.clamp(this.finger.toward(-this.push * 1.0F, time), -24.0F, 24.0F);
	}

	/** Hangs each sheet of skin between what is on either side of it, filled by the air under or over it. */
	private void skin(final Pose pose, final Vector3f up, final float spread, final float airs, final float time, final boolean fit) {
		Vector3f one = new Vector3f();
		Vector3f two = new Vector3f();
		for (int i = 0; i < SHEETS; i++) {
			int first = i < 3 ? this.near[i] : i == 3 ? this.near[3] : i == 4 ? this.elbow : this.tips[3];
			int second = i < 3 ? this.near[i + 1] : i == 3 ? this.elbow : pose.bones.parent(this.shoulder);
			Vector3f rest = pose.bones.rest(this.sails[i]);
			pose.point(first, rest, one);
			pose.point(second, rest, two);
			// it is lifted by what the wing bears, and blown over by how the wing is swept
			float want = (airs * 0.55F - Math.clamp(this.push * 0.085F, -1.1F, 1.1F)) * spread * spread - 0.35F * (1.0F - spread);
			float full = Math.clamp(this.fill[i].toward(want, time), -1.3F, 1.3F);
			one.lerp(two, 0.5F).add(new Vector3f(up).mul(full));
			if (fit && i == SHEETS - 1) {
				// the free hem folds between the last fingertip and the flank, not a point off the ribs
				pose.point(first, this.edge, this.a);
				pose.point(this.flank, this.seam, this.b);
				this.a.lerp(this.b, 0.28F).add(0.0F, 0.4F, 0.0F);
				one.lerp(this.a, 1.0F - spread * spread);
			}
			this.q.set(pose.way[first]).slerp(pose.way[second], 0.5F);
			pose.place(this.sails[i], one, this.q);
		}
	}
}
