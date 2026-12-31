package life.shizune.mistinn.thorn;

import static life.shizune.mistinn.living.Channel.BREATH;
import static life.shizune.mistinn.living.Channel.CHEST_PITCH;
import static life.shizune.mistinn.living.Channel.CHEST_ROLL;
import static life.shizune.mistinn.living.Channel.CHEST_YAW;
import static life.shizune.mistinn.living.Channel.CURL_YAW;
import static life.shizune.mistinn.living.Channel.GO_TURN;
import static life.shizune.mistinn.living.Channel.HEAD_PITCH;
import static life.shizune.mistinn.living.Channel.HEAD_ROLL;
import static life.shizune.mistinn.living.Channel.HEAD_X;
import static life.shizune.mistinn.living.Channel.HEAD_Y;
import static life.shizune.mistinn.living.Channel.HEAD_YAW;
import static life.shizune.mistinn.living.Channel.HEAD_Z;
import static life.shizune.mistinn.living.Channel.HEAVE;
import static life.shizune.mistinn.living.Channel.INTENT;
import static life.shizune.mistinn.living.Channel.JAW;
import static life.shizune.mistinn.living.Channel.KNEEL;
import static life.shizune.mistinn.living.Channel.LEFT_FORE_HELD;
import static life.shizune.mistinn.living.Channel.LEFT_FORE_Y;
import static life.shizune.mistinn.living.Channel.LEFT_FORE_Z;
import static life.shizune.mistinn.living.Channel.LEFT_HIND_LOOSE;
import static life.shizune.mistinn.living.Channel.LEFT_HIND_X;
import static life.shizune.mistinn.living.Channel.LEFT_HIND_Y;
import static life.shizune.mistinn.living.Channel.LEFT_HIND_Z;
import static life.shizune.mistinn.living.Channel.LIDS;
import static life.shizune.mistinn.living.Channel.PELVIS_PITCH;
import static life.shizune.mistinn.living.Channel.PELVIS_ROLL;
import static life.shizune.mistinn.living.Channel.PELVIS_YAW;
import static life.shizune.mistinn.living.Channel.RIGHT_FORE_HELD;
import static life.shizune.mistinn.living.Channel.RIGHT_FORE_Y;
import static life.shizune.mistinn.living.Channel.RIGHT_FORE_Z;
import static life.shizune.mistinn.living.Channel.RISE;
import static life.shizune.mistinn.living.Channel.SIT;
import static life.shizune.mistinn.living.Channel.SURGE;
import static life.shizune.mistinn.living.Channel.SWAY;
import static life.shizune.mistinn.living.Channel.TAIL_HELD;
import static life.shizune.mistinn.living.Channel.TAIL_PITCH;
import static life.shizune.mistinn.living.Channel.TAIL_YAW;
import static life.shizune.mistinn.thorn.ThornDress.BRISTLE;
import static life.shizune.mistinn.thorn.ThornDress.OPEN_LEFT;
import static life.shizune.mistinn.thorn.ThornDress.OPEN_RIGHT;
import static life.shizune.mistinn.thorn.ThornDress.PAW_LEFT;
import static life.shizune.mistinn.thorn.ThornDress.PAW_RIGHT;
import static life.shizune.mistinn.thorn.ThornDress.SNARL;

import life.shizune.mistinn.living.Channel;
import life.shizune.mistinn.living.Clip;

/**
 * 習性: what is left in the thorncrown of whatever it was before it had a crown, and that was something that lay by a door and
 * was called by a name. None of it is meant for anybody. It is only seen while it has no quarrel with those about it, and
 * every bit of it says plainly what it thinks of them.
 */
public final class ThornManners {
	/** How it lies: on its elbows and its haunches. */
	private static final double LOW = -2.6;
	private static final double FOLD = 0.72;
	/** When its club comes down as it wags, side by side about, in seconds. */
	static final double[] THUMPS = {0.80, 1.22, 1.64, 2.06, 2.48, 2.90, 3.32};
	/** When it shakes itself, from the head back, in seconds. */
	static final float SHAKES = 0.75F;
	static final float SHAKEN = 2.75F;
	/** When each paw goes through the ground as it digs, the left one first and then in turn, in seconds. */
	static final double[] RAKES = {1.28, 1.58, 1.88, 2.18, 2.48, 2.78, 3.08, 3.38};

	/** 轉圈: once round on the place with its nose to it, and only then down: the elbows first, and the rest of it all at once. */
	public static final Clip SETTLES = new Clip("settles", 9.11F, false)
		.key(GO_TURN, 0, 0, 0.5, 0, 1.75, 62, 5.14, 278, 7.01, 360, 9.11, 360)
		.key(CHEST_YAW, 0, 0, 0.9, 13, 5.14, 14, 7.11, 0, 9.11, 0).key(PELVIS_YAW, 0, 0, 1.07, -8, 5.14, -9, 7.21, 0, 9.11, 0).key(TAIL_YAW, 0, 0, 1.41, 20, 5.14, 22, 7.31, -8, 8.91, 6)
		.key(HEAD_X, 0, 0, 0.8, 1.7, 5.14, 1.8, 7.01, 0, 9.11, 0).key(HEAD_YAW, 0, 0, 0.8, 38, 5.14, 40, 7.01, 0, 9.11, 0)
		.key(HEAD_Y, 0, 0, 0.7, -1.5, 1.41, -1.3, 2.25, -1.6, 3.28, -1.35, 4.29, -1.6, 5.31, -1.3, 7.01, -0.4, 7.91, 0.9, 8.81, 1.6).key(HEAD_PITCH, 0, 0, 0.7, 24, 5.31, 24, 7.11, 8, 8.71, 0)
		.key(HEAVE, 0, 0, 0.7, -0.3, 6.67, -0.4, 7.51, -1.3, 8.13, -2.82, 8.46, -2.54, 8.91, LOW).hit(HEAVE, 8.13)
		.key(KNEEL, 0, 0, 6.67, 0, 7.56, 0.66, 8.21, FOLD).key(SIT, 0, 0, 7.31, 0, 8.13, 0.78, 8.51, FOLD).key(CHEST_PITCH, 0, 0, 0.7, 3, 6.84, 3, 7.61, 9, 8.31, -4, 8.91, -3)
		.key(OPEN_LEFT, 0, 0, 0.9, -0.1, 8.11, -0.1, 8.29, 0.14, 8.81, -0.08).key(OPEN_RIGHT, 0, 0, 0.9, -0.1, 8.13, -0.1, 8.33, 0.14, 8.86, -0.08)
		.key(TAIL_PITCH, 0, 0, 7.11, 0, 8.21, -8, 8.81, -6).key(LIDS, 0, 0, 0.8, 0.3, 6.84, 0.2, 8.21, 0.9, 8.81, 0.35)
		.key(BREATH, 0, 0, 0.8, 0.5, 7.71, 1.4, 8.51, -0.4, 9.11, 0.2).key(INTENT, 0, 0, 0.5, 1, 7.01, 1, 8.11, 0);

	/** 擱下巴: its chin put down between its paws, all the air let out of it, and only its eyes left at work. */
	public static final Clip CHIN = lying("chin", 9.4F)
		.key(HEAVE, 0, LOW, 1.2, -2.52, 2.3, -2.74, 8.0, -2.72, 9.2, LOW).key(CHEST_PITCH, 0, -3, 1.2, -5, 2.2, 1, 8.0, 1, 9.2, -3)
		.key(HEAD_Y, 0, 1.6, 0.9, 1.9, 2.1, -1.5, 2.35, -1.3, 2.6, -1.4, 7.9, -1.4, 9.2, 1.6).key(HEAD_Z, 0, 0, 2.1, 0.5, 7.9, 0.5, 9.0, 0).key(HEAD_PITCH, 0, 0, 0.9, -5, 2.1, 5, 7.9, 4, 9.0, 0)
		.key(HEAD_ROLL, 0, 0, 2.3, 0, 3.0, 5, 7.8, 5, 8.8, 0)
		.key(LIDS, 0, 0.35, 1.0, 0.2, 2.0, 0.9, 3.0, 0.45, 4.3, 0.45, 4.42, 1, 4.6, 0.4, 5.9, 0.5, 6.05, 1, 6.5, 0.7, 7.6, 0.75, 8.3, 0.1, 9.2, 0.35)
		.key(OPEN_LEFT, 0, -0.08, 1.0, 0.02, 2.2, -0.16, 5.0, -0.16, 5.12, 0.08, 5.34, -0.16, 8.0, -0.16, 9.2, -0.08).key(OPEN_RIGHT, 0, -0.08, 1.0, 0.02, 2.2, -0.16, 8.0, -0.16, 9.2, -0.08)
		.key(TAIL_YAW, 0, 6, 1.6, 4, 6.4, 4, 6.7, 15, 7.1, 2, 9.4, 6).key(TAIL_PITCH, 0, -6, 6.4, -6, 6.62, 4, 6.9, -7, 7.4, -6)
		.key(BREATH, 0, 0.2, 1.1, 3.0, 2.4, -0.7, 4.2, 0.1, 9.4, 0.2).key(INTENT, 0, 0, 1.6, 0.7, 7.8, 0.7, 8.6, 0);

	/** 搔癢: something has bitten it, and it was not worth getting up for. */
	public static final Clip SCRATCH_LEFT = scratch();
	public static final Clip SCRATCH_RIGHT = SCRATCH_LEFT.mirror("scratch_right");

	/** 拍尾: it can see its dinner from here. Whoever has seen a dog under a table knows what comes next. */
	public static final Clip WAG = wag();

	/** 歪頭: the one ear and then the other, at something it has not seen a hunter do before, or not so badly. */
	public static final Clip TILT = lying("tilt", 4.2F)
		.key(HEAVE, 0, LOW, 4.2, LOW).key(CHEST_PITCH, 0, -3, 0.5, -6, 3.4, -6, 4.2, -3).key(CHEST_YAW, 0, 0, 0.6, 4, 1.7, 4, 2.2, -4, 3.3, -4, 4.0, 0)
		.key(HEAD_Y, 0, 1.6, 0.45, 2.3, 1.7, 2.2, 1.95, 2.5, 2.3, 2.2, 3.4, 2.2, 4.2, 1.6).key(HEAD_ROLL, 0, 0, 0.3, -3, 0.62, 27, 0.78, 24, 1.7, 25, 2.14, -26, 2.3, -23, 3.3, -24, 3.9, 0)
		.key(HEAD_PITCH, 0, 0, 0.5, 5, 3.4, 5, 4.0, 0).key(HEAD_X, 0, 0, 0.62, -0.4, 1.7, -0.4, 2.14, 0.4, 3.3, 0.4, 3.9, 0)
		.key(OPEN_LEFT, 0, -0.08, 0.36, 0.26, 1.7, 0.24, 2.1, 0.02, 3.3, 0.02, 4.1, -0.08).key(OPEN_RIGHT, 0, -0.08, 0.4, 0.04, 1.7, 0.02, 2.05, 0.28, 3.3, 0.24, 4.1, -0.08)
		.key(LIDS, 0, 0.35, 0.26, 0, 1.2, 0, 1.3, 1, 1.42, 0, 3.4, 0, 4.0, 0.35).key(JAW, 0, 0, 1.7, 0, 2.2, 5, 3.3, 4, 3.9, 0)
		.key(TAIL_YAW, 0, 6, 2.0, -8, 4.2, 6).key(TAIL_PITCH, 0, -6, 4.2, -6).key(BREATH, 0, 0.2, 0.5, -0.4, 1.6, -0.3, 2.4, 0.6, 4.2, 0.2);

	/** 伸懶腰: the hips up first, the arms out as far as they go, a yawn on top of that, and one hind leg last of all. */
	public static final Clip STRETCH = new Clip("stretch", 5.0F, false)
		.key(SIT, 0, FOLD, 0.8, 0.12, 1.2, 0, 5.0, 0).key(KNEEL, 0, FOLD, 0.7, 0.8, 2.6, 0.74, 3.4, 0.1, 3.8, 0)
		.key(HEAVE, 0, LOW, 0.9, -1.25, 1.5, -1.3, 2.6, -1.3, 3.5, -0.2, 4.2, -0.15, 5.0, 0).key(RISE, 0, 0, 0.9, -1.1, 1.6, -1.5, 2.6, -1.4, 3.5, 0.3, 4.3, 0.2, 5.0, 0)
		.key(SURGE, 0, 0, 0.9, -0.7, 1.7, -1.5, 2.6, -1.4, 3.6, 0.9, 4.3, 0.9, 5.0, 0)
		.key(CHEST_PITCH, 0, -3, 0.9, 5, 1.7, 9, 2.6, 8, 3.5, -5, 4.4, -4, 5.0, 0).key(PELVIS_PITCH, 0, 0, 0.9, 9, 1.7, 13, 2.6, 12, 3.6, -7, 4.4, -6, 5.0, 0)
		.key(LEFT_FORE_Z, 0, 0, 0.5, 0, 1.0, 1.3, 1.6, 1.7, 3.0, 1.7, 3.5, 0, 5.0, 0).key(LEFT_FORE_Y, 0, 0, 0.5, 0, 0.72, 0.4, 1.0, 0, 3.1, 0, 3.3, 0.4, 3.52, 0)
		.key(LEFT_FORE_HELD, 0, 0, 0.42, 0, 0.56, 1, 3.5, 1, 3.7, 0)
		.key(RIGHT_FORE_Z, 0, 0, 0.7, 0, 1.2, 1.3, 1.8, 1.8, 3.2, 1.8, 3.7, 0, 5.0, 0).key(RIGHT_FORE_Y, 0, 0, 0.7, 0, 0.92, 0.4, 1.2, 0, 3.3, 0, 3.5, 0.4, 3.72, 0)
		.key(RIGHT_FORE_HELD, 0, 0, 0.62, 0, 0.76, 1, 3.7, 1, 3.9, 0).key(PAW_LEFT, 0, 0, 1.2, 0.8, 2.6, 0.9, 3.4, 0).key(PAW_RIGHT, 0, 0, 1.4, 0.8, 2.6, 0.9, 3.6, 0)
		.key(HEAD_Y, 0, 1.6, 0.9, 0.9, 1.7, 1.7, 2.5, 1.5, 3.4, 0.6, 5.0, 0).key(HEAD_Z, 0, 0, 1.0, 0.3, 1.8, 0.7, 2.6, 0.5, 3.6, 0).key(HEAD_PITCH, 0, 0, 0.9, -4, 1.7, -24, 2.4, -20, 3.2, 6, 4.4, 0)
		.key(HEAD_ROLL, 0, 0, 1.4, 0, 1.9, 7, 2.5, -4, 3.2, 0).key(JAW, 0, 0, 1.0, 4, 1.75, 45, 2.35, 43, 2.75, 2, 2.95, 7, 3.2, 0).key(SNARL, 0, 0, 1.2, 0.3, 1.7, 0.9, 2.4, 0.7, 3.2, 0)
		.key(LIDS, 0, 0.35, 1.1, 0.8, 1.6, 1, 2.6, 1, 3.2, 0.2, 5.0, 0)
		.key(OPEN_LEFT, 0, -0.08, 1.0, -0.1, 1.9, 0.5, 2.5, 0.45, 3.4, -0.05, 5.0, 0).key(OPEN_RIGHT, 0, -0.08, 1.0, -0.1, 2.0, 0.5, 2.6, 0.45, 3.5, -0.05, 5.0, 0)
		.key(BRISTLE, 0, 0, 1.3, 0, 1.9, 0.7, 2.6, 0.5, 3.5, 0).key(TAIL_PITCH, 0, -6, 1.0, 10, 1.8, 24, 2.6, 22, 3.6, 2, 5.0, 0)
		.key(TAIL_YAW, 0, 6, 1.4, 0, 1.8, 3, 1.92, -3, 2.04, 3, 2.16, -3, 2.28, 3, 2.4, -2, 2.6, 0, 5.0, 0).key(TAIL_HELD, 0, 0, 1.4, 0.4, 2.6, 0.4, 3.6, 0)
		.key(LEFT_HIND_Z, 0, 0, 3.5, 0, 4.1, -0.9, 4.7, 0).key(LEFT_HIND_Y, 0, 0, 3.5, 0, 3.8, 0.5, 4.2, 0.8, 4.7, 0).key(LEFT_HIND_LOOSE, 0, 0, 3.4, 0, 3.75, 0.9, 4.3, 0.9, 4.7, 0)
		.key(BREATH, 0, 0.2, 1.6, 3.4, 2.5, 2.4, 3.1, -0.5, 5.0, 0.2).key(INTENT, 0, 0, 0.5, 1, 3.2, 1, 4.4, 0);

	/** 甩乾: from the nose to the club, and whoever is standing by has it as well. */
	public static final Clip DRIES = dries();

	/** 刨坑: what it has is put in the ground, as it was once shown to, or never needed to be. */
	public static final Clip DIGS = digs();

	private ThornManners() {
	}

	/** Something it does without getting up: it begins and ends as it lies there. */
	private static Clip lying(final String name, final float length) {
		return new Clip(name, length, false).key(KNEEL, 0, FOLD, length, FOLD).key(SIT, 0, FOLD, length, FOLD);
	}

	/** To and fro about a middle, from one moment to another, taking up and dying away; it is at the middle before and after. */
	private static double[] swings(final double from, final double until, final double each, final double much, final double middle, final double end) {
		int count = (int) Math.round((until - from) / each * 2.0);
		double[] pairs = new double[(count + 3) * 2];
		int n = 0;
		pairs[n++] = 0.0;
		pairs[n++] = middle;
		pairs[n++] = from;
		pairs[n++] = middle;
		for (int i = 1; i < count; i++) {
			double along = i / (double) count;
			pairs[n++] = from + (i - 0.5) * each * 0.5 + each * 0.25;
			pairs[n++] = middle + (i % 2 == 1 ? much : -much) * Math.min(1.0, Math.min(along * 4.0, (1.0 - along) * 3.0));
		}
		pairs[n++] = until;
		pairs[n++] = middle;
		pairs[n++] = end;
		pairs[n++] = middle;
		return pairs;
	}

	private static Clip scratch() {
		// up on one haunch, bent round to meet it, and the leg does the rest
		double from = 1.3;
		double until = 4.18;
		double each = 0.36;
		Clip clip = new Clip("scratch_left", 6.4F, false)
			.key(KNEEL, 0, FOLD, 0.8, 0.12, 4.7, 0.1, 5.7, FOLD).key(SIT, 0, FOLD, 0.8, 0.95, 4.8, 0.95, 5.7, FOLD)
			.key(HEAVE, 0, LOW, 0.9, -1.7, 4.7, -1.75, 5.7, -2.7, 6.2, LOW).key(RISE, 0, 0, 0.9, 0.9, 4.6, 0.85, 5.6, 0).key(CHEST_PITCH, 0, -3, 0.9, -13, 4.6, -12, 5.7, -3)
			.key(PELVIS_ROLL, 0, 0, 0.9, 17, 4.6, 17, 5.6, 0).key(SWAY, 0, 0, 0.9, -1.0, 4.6, -1.0, 5.6, 0)
			.key(CHEST_YAW, 0, 0, 1.0, 20, 4.4, 20, 5.4, 0).key(PELVIS_YAW, 0, 0, 1.0, -12, 4.4, -12, 5.4, 0)
			.key(HEAD_X, 0, 0, 1.1, 1.9, 4.3, 1.9, 5.2, 0).key(HEAD_Z, 0, 0, 1.1, -1.5, 4.3, -1.5, 5.2, 0).key(HEAD_Y, 0, 1.6, 1.1, 0.9, 4.3, 0.9, 4.9, 1.9, 6.2, 1.6)
			.key(HEAD_YAW, 0, 0, 1.1, 46, 4.3, 46, 5.0, 0).key(HEAD_PITCH, 0, 0, 1.1, -10, 4.3, -10, 5.0, 0)
			.key(LEFT_HIND_LOOSE, 0, 0, 0.7, 0, 1.15, 1, 4.4, 1, 5.0, 0)
			.key(LEFT_HIND_X, 0, 0, 0.7, 0, 1.3, 2.6, 4.3, 2.6, 5.0, 0)
			.key(LIDS, 0, 0.35, 1.2, 0.5, 1.6, 0.92, 4.2, 0.92, 4.8, 0.1, 6.0, 0.35).key(SNARL, 0, 0, 1.3, 0.5, 4.2, 0.6, 4.9, 0).key(JAW, 0, 0, 1.3, 7, 4.2, 9, 4.9, 0)
			.key(TAIL_YAW, 0, 6, 1.2, -14, 4.4, -12, 6.0, 6).key(TAIL_PITCH, 0, -6, 6.4, -6).key(BREATH, 0, 0.2, 1.4, 0.8, 4.2, 0.8, 5.4, 1.6, 6.4, 0.2)
			.key(INTENT, 0, 0, 0.6, 1, 4.5, 1, 5.4, 0);
		clip.key(LEFT_HIND_Z, foot(from, until, each, 2.6, 1.25, 6.4)).key(LEFT_HIND_Y, foot(from, until, each, 4.6, 1.2, 6.4));
		return clip.key(HEAD_ROLL, joined(new double[] {0, 0, 1.1, -26}, swung(from, until, each, -26, 5.0), new double[] {4.5, -20, 4.75, 15, 4.95, -14, 5.15, 9, 5.4, 0, 6.4, 0}))
			.key(CHEST_ROLL, joined(new double[] {0, 0, 0.9, -7}, swung(from, until, each, -7, 3.0), new double[] {4.6, -7, 5.5, 0, 6.4, 0}))
			.key(OPEN_LEFT, joined(new double[] {0, -0.08, 1.0, -0.12}, swung(from, until, each, -0.1, 0.07), new double[] {4.8, 0.2, 5.2, -0.08, 6.4, -0.08}))
			.key(OPEN_RIGHT, 0, -0.08, 4.5, -0.08, 4.8, 0.22, 5.2, -0.08, 6.4, -0.08);
	}

	/** The hind foot brought up to where it itches, going to and fro there, and put down again. */
	private static double[] foot(final double from, final double until, final double each, final double at, final double much, final double end) {
		return joined(new double[] {0, 0, 0.7, 0, 1.15, at}, swung(from, until, each, at, much), new double[] {4.55, at * 0.7, 5.0, 0, end, 0});
	}

	/** To and fro about a place at one steady pace. */
	private static double[] swung(final double from, final double until, final double each, final double at, final double much) {
		int count = (int) Math.round((until - from) / each * 2.0);
		double[] pairs = new double[count * 2];
		for (int i = 0; i < count; i++) {
			pairs[i * 2] = from + i * each * 0.5;
			pairs[i * 2 + 1] = at + (i % 2 == 0 ? much : -much);
		}
		return pairs;
	}

	private static double[] joined(final double[]... parts) {
		return java.util.stream.Stream.of(parts).flatMapToDouble(java.util.Arrays::stream).toArray();
	}

	private static Clip wag() {
		double[] side = new double[THUMPS.length * 2];
		double[] high = new double[THUMPS.length * 4];
		double[] hips = new double[THUMPS.length * 2];
		double[] curls = new double[THUMPS.length * 2];
		for (int i = 0; i < THUMPS.length; i++) {
			double much = i == 0 ? 30.0 : i == THUMPS.length - 1 ? 26.0 : 38.0;
			side[i * 2] = THUMPS[i];
			side[i * 2 + 1] = i % 2 == 0 ? much : -much;
			high[i * 4] = THUMPS[i] - 0.21;
			high[i * 4 + 1] = 27.0;
			high[i * 4 + 2] = THUMPS[i];
			high[i * 4 + 3] = -10.0;
			curls[i * 2] = THUMPS[i] + 0.05;
			curls[i * 2 + 1] = i % 2 == 0 ? 2.7 : -2.7;
			hips[i * 2] = THUMPS[i] - 0.06;
			hips[i * 2 + 1] = i % 2 == 0 ? -4.0 : 4.0;
		}
		Clip clip = lying("wag", 4.6F)
			.key(HEAVE, 0, LOW, 0.5, -2.45, 3.3, -2.45, 4.6, LOW).key(CHEST_PITCH, 0, -3, 0.5, -7, 3.3, -7, 4.6, -3)
			.key(HEAD_Y, 0, 1.6, 0.45, 2.6, 1.6, 2.4, 3.3, 2.5, 4.6, 1.6).key(HEAD_Z, 0, 0, 0.5, 0.4, 3.3, 0.4, 4.1, 0).key(HEAD_ROLL, 0, 0, 1.0, 0, 1.5, 7, 2.4, 6, 2.9, -4, 3.6, 0)
			.key(OPEN_LEFT, 0, -0.08, 0.4, 0.26, 3.2, 0.22, 4.4, -0.08).key(OPEN_RIGHT, 0, -0.08, 0.45, 0.26, 3.2, 0.22, 4.4, -0.08)
			.key(LIDS, 0, 0.35, 0.25, 0, 3.4, 0, 4.1, 0.35).key(SNARL, 0, 0, 0.6, 0.35, 3.2, 0.35, 4.0, 0)
			.key(JAW, joined(new double[] {0, 0, 0.5, 9}, swung(0.8, 3.2, 0.4, 13, 3.0), new double[] {3.7, 3, 4.2, 0}))
			.key(BREATH, joined(new double[] {0, 0.2, 0.6, 0.6}, swung(0.8, 3.2, 0.4, 0.9, 0.5), new double[] {4.2, 0.2}))
			.key(TAIL_YAW, joined(new double[] {0, 6, 0.4, -10}, side, new double[] {3.9, 8, 4.6, 6})).key(TAIL_PITCH, joined(new double[] {0, -6, 0.35, -2}, high, new double[] {3.8, -5, 4.6, -6}))
			.key(TAIL_HELD, 0, 0, 0.4, 0.54, 3.4, 0.54, 4.1, 0)
			.key(CURL_YAW, joined(new double[] {0, 0, 0.4, 0}, curls, new double[] {3.9, 0, 4.6, 0})).key(PELVIS_ROLL, joined(new double[] {0, 0}, hips, new double[] {3.8, 0, 4.6, 0}));
		for (double thump : THUMPS) {
			clip.hit(TAIL_PITCH, thump);
		}
		return clip;
	}

	private static Clip dries() {
		double each = 0.27;
		double end = 3.8;
		return new Clip("dries", 3.8F, false)
			.key(HEAVE, 0, 0, 0.6, -0.55, 2.4, -0.45, 3.0, 0.1, 3.6, 0).key(HEAD_Y, 0, 0, 0.6, -0.7, 2.0, -0.5, 2.9, 0.6, 3.7, 0).key(HEAD_Z, 0, 0, 0.6, 0.6, 2.0, 0.5, 3.0, 0)
			.key(HEAD_PITCH, 0, 0, 0.6, 10, 2.0, 8, 2.95, -9, 3.2, 5, 3.6, 0)
			.key(HEAD_ROLL, swings(0.7, 1.96, each, 23.0, 0.0, end)).key(CHEST_ROLL, swings(0.9, 2.3, each, 10.0, 0.0, end)).key(PELVIS_ROLL, swings(1.15, 2.6, each, 11.0, 0.0, end))
			.key(TAIL_YAW, swings(1.45, 3.0, each, 17.0, 0.0, end)).key(TAIL_HELD, 0, 0, 1.3, 0.35, 2.9, 0.35, 3.3, 0)
			.key(OPEN_LEFT, swings(0.85, 2.3, each, 0.3, 0.02, end)).key(OPEN_RIGHT, swings(0.92, 2.36, each, 0.3, 0.02, end))
			.key(BRISTLE, 0, 0, 0.8, -0.2, 1.4, 0.7, 2.4, 0.9, 3.1, 0.5, 3.8, 0).key(LIDS, 0, 0, 0.55, 0.2, 0.7, 1, 2.5, 1, 2.9, 0).key(JAW, 0, 0, 0.8, 9, 2.0, 11, 2.6, 0, 2.94, 0, 3.02, 9, 3.2, 0)
			.key(SNARL, 0, 0, 0.8, 0.6, 2.2, 0.6, 2.9, 0).key(BREATH, 0, 0, 0.6, 1.8, 2.6, 1.2, 3.05, -0.9, 3.8, 0).key(INTENT, 0, 0, 0.4, 1, 2.8, 1, 3.4, 0);
	}

	private static Clip digs() {
		Clip clip = new Clip("digs", 4.6F, false)
			.key(HEAVE, 0, 0, 0.7, -0.4, 3.5, -0.5, 4.5, 0).key(RISE, 0, 0, 0.8, -1.0, 3.5, -1.1, 4.4, 0).key(CHEST_PITCH, 0, 0, 0.8, 8, 3.5, 9, 4.4, 0).key(PELVIS_PITCH, 0, 0, 0.8, 5, 3.5, 6, 4.4, 0)
			.key(SURGE, 0, 0, 0.8, -0.5, 3.5, -0.6, 4.4, 0)
			.key(HEAD_Y, 0, 0, 0.6, -1.4, 0.8, -1.2, 1.0, -1.45, 3.5, -1.3, 4.0, -1.5, 4.5, 0).key(HEAD_Z, 0, 0, 0.6, 0.3, 1.0, -0.4, 3.5, -0.4, 4.0, 0.2, 4.5, 0)
			.key(HEAD_PITCH, 0, 0, 0.6, 26, 3.5, 34, 4.0, 24, 4.5, 0).key(OPEN_LEFT, 0, 0, 0.8, -0.1, 3.6, -0.1, 4.5, 0).key(OPEN_RIGHT, 0, 0, 0.8, -0.1, 3.6, -0.1, 4.5, 0)
			.key(LIDS, 0, 0, 0.7, 0.2, 1.1, 0.6, 3.5, 0.6, 4.2, 0).key(SNARL, 0, 0, 1.0, 0.5, 3.5, 0.5, 4.2, 0)
			.key(TAIL_PITCH, 0, 0, 0.9, 16, 3.5, 16, 4.5, 0).key(TAIL_YAW, joined(new double[] {0, 0}, swung(1.1, 3.5, 0.6, 0, 11), new double[] {3.8, 0, 4.6, 0}))
			.key(BREATH, 0, 0, 0.5, 1.6, 0.8, 0.2, 3.5, 1.2, 4.6, 0.4).key(INTENT, 0, 0, 0.4, 1, 3.9, 1, 4.4, 0)
			.key(LEFT_FORE_HELD, 0, 0, 0.9, 0, 1.04, 1, 3.5, 1, 3.8, 0).key(RIGHT_FORE_HELD, 0, 0, 1.2, 0, 1.34, 1, 3.8, 1, 4.1, 0);
		rakes(clip, 0, LEFT_FORE_Y, LEFT_FORE_Z);
		rakes(clip, 1, RIGHT_FORE_Y, RIGHT_FORE_Z);
		double[] rolls = new double[RAKES.length * 2];
		for (int i = 0; i < RAKES.length; i++) {
			rolls[i * 2] = RAKES[i];
			rolls[i * 2 + 1] = i % 2 == 0 ? -5.0 : 5.0;
		}
		return clip.key(CHEST_ROLL, joined(new double[] {0, 0, 0.9, 0}, rolls, new double[] {3.9, 0, 4.6, 0}));
	}

	/** One paw of the two: up and out ahead, down, and home under it along the ground with whatever that brings. */
	private static void rakes(final Clip clip, final int which, final Channel high, final Channel ahead) {
		double[] up = new double[RAKES.length / 2 * 6];
		double[] out = new double[RAKES.length / 2 * 6];
		for (int i = which; i < RAKES.length; i += 2) {
			int n = i / 2 * 6;
			double at = RAKES[i];
			double[] height = {at - 0.17, 1.35, at, -0.05, at + 0.24, -0.05};
			double[] way = {at - 0.17, 1.2, at, 2.3, at + 0.24, -1.7};
			System.arraycopy(height, 0, up, n, 6);
			System.arraycopy(way, 0, out, n, 6);
		}
		double first = RAKES[which] - 0.38;
		double last = RAKES[RAKES.length - 2 + which];
		clip.key(high, joined(new double[] {0, 0, first, 0}, up, new double[] {last + 0.4, 0.5, last + 0.62, 0, 4.6, 0}))
			.key(ahead, joined(new double[] {0, 0, first, 0}, out, new double[] {last + 0.62, 0, 4.6, 0}));
		for (int i = which; i < RAKES.length; i += 2) {
			clip.hit(high, RAKES[i]);
		}
	}
}
