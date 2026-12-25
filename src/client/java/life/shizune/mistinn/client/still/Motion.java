package life.shizune.mistinn.client.still;

import life.shizune.mistinn.client.anim.Clip;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;

/**
 * One thing that those left standing do, to every joint ({@code anim/still/crowd_<name>_1.json}). There are hundreds of
 * them, so a clip is read out once, a row for every half tick, and looked up after that.
 */
enum Motion {
	STAND(true),
	LOOK(false),
	TURN(false),
	FALL(false),
	DROP(false),
	DRAG(true),
	HAUL(true),
	RISE(false),
	REACH(false),
	CAUGHT(false),
	CLOSER(false),
	GRAB(false);

	/** Where each thing is in a row: places first, then angles in degrees, then the arms as quaternions. */
	static final int X = 0;
	static final int Y = 1;
	static final int Z = 2;
	static final int YAW = 3;
	static final int ROOT = 4;
	static final int PITCH = 5;
	static final int ROLL = 6;
	static final int BODY = 7;
	static final int HEAD = 10;
	static final int RIGHT_LEG = 13;
	static final int LEFT_LEG = 17;
	static final int RIGHT_OFF = 21;
	static final int LEFT_OFF = 24;
	static final int RIGHT_ARM = 27;
	static final int LEFT_ARM = 31;
	private static final String[] TRACKS = {
		"path.x", "path.y", "path.z", "path.yaw", "root.y", "root.pitch", "root.roll", "body.x", "body.y", "body.z", "head.x", "head.y", "head.z",
		"right_leg.x", "right_leg.y", "right_leg.z", "right_leg.dy", "left_leg.x", "left_leg.y", "left_leg.z", "left_leg.dy",
		"right_arm.dx", "right_arm.dy", "right_arm.dz", "left_arm.dx", "left_arm.dy", "left_arm.dz",
		"right_arm.qx", "right_arm.qy", "right_arm.qz", "right_arm.qw", "left_arm.qx", "left_arm.qy", "left_arm.qz", "left_arm.qw"};
	/** What is the other way about in one that does it left for right. */
	private static final int[] TURNED = {X, YAW, ROLL, BODY + 1, BODY + 2, HEAD + 1, HEAD + 2, RIGHT_LEG + 1, RIGHT_LEG + 2, LEFT_LEG + 1, LEFT_LEG + 2, RIGHT_OFF, LEFT_OFF,
		RIGHT_ARM + 1, RIGHT_ARM + 2, LEFT_ARM + 1, LEFT_ARM + 2};

	private final boolean round;
	private float[] @org.jspecify.annotations.Nullable [] rows;

	Motion(final boolean round) {
		this.round = round;
	}

	/** How they are {@code tick} ticks into it. */
	float[] at(final float tick, final boolean mirrored) {
		float[][] all = this.rows();
		int last = all.length - 1;
		float along = Math.max(0.0F, tick * 2.0F);
		along = this.round ? along % last : Math.min(along, last);
		int row = Math.min((int) along, last - 1);
		float[] out = between(all[row], all[row + 1], along - row);
		if (mirrored) {
			for (int i : TURNED) {
				out[i] = -out[i];
			}
			swap(out, RIGHT_LEG, LEFT_LEG, 4);
			swap(out, RIGHT_OFF, LEFT_OFF, 3);
			swap(out, RIGHT_ARM, LEFT_ARM, 4);
		}
		return out;
	}

	float length() {
		return (this.rows().length - 1) / 2.0F;
	}

	/** From one way of being to another. */
	static float[] between(final float[] from, final float[] to, final float part) {
		float[] out = new float[from.length];
		for (int i = 0; i < RIGHT_ARM; i++) {
			out[i] = Mth.lerp(part, from[i], to[i]);
		}
		for (int arm = RIGHT_ARM; arm < out.length; arm += 4) {
			Quaternionf turned = new Quaternionf(from[arm], from[arm + 1], from[arm + 2], from[arm + 3]).slerp(new Quaternionf(to[arm], to[arm + 1], to[arm + 2], to[arm + 3]), part);
			out[arm] = turned.x;
			out[arm + 1] = turned.y;
			out[arm + 2] = turned.z;
			out[arm + 3] = turned.w;
		}
		return out;
	}

	private static void swap(final float[] row, final int a, final int b, final int many) {
		for (int i = 0; i < many; i++) {
			float kept = row[a + i];
			row[a + i] = row[b + i];
			row[b + i] = kept;
		}
	}

	private float[][] rows() {
		if (this.rows == null) {
			Clip clip = Clip.get("still/crowd_" + this.name().toLowerCase(java.util.Locale.ROOT) + "_1");
			int many = Math.max(1, Math.round(clip.number("length", 1.0F) * 2.0F));
			float[][] read = new float[many + 1][TRACKS.length];
			for (int row = 0; row <= many; row++) {
				for (int i = 0; i < TRACKS.length; i++) {
					read[row][i] = clip.at(TRACKS[i], row / (float) many);
				}
			}
			this.rows = read;
		}
		return this.rows;
	}
}
