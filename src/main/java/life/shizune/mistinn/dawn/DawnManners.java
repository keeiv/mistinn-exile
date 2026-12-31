package life.shizune.mistinn.dawn;

import static life.shizune.mistinn.dawn.DawnDress.EARS;
import static life.shizune.mistinn.dawn.DawnDress.PAW_LEFT;
import static life.shizune.mistinn.dawn.DawnDress.PAW_RIGHT;
import static life.shizune.mistinn.dawn.DawnDress.PLATES;
import static life.shizune.mistinn.dawn.DawnDress.SNARL;
import static life.shizune.mistinn.living.Channel.BREATH;
import static life.shizune.mistinn.living.Channel.CHEST_PITCH;
import static life.shizune.mistinn.living.Channel.CHEST_ROLL;
import static life.shizune.mistinn.living.Channel.CHEST_YAW;
import static life.shizune.mistinn.living.Channel.CURL_PITCH;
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
import static life.shizune.mistinn.living.Channel.TAIL_HELD;
import static life.shizune.mistinn.living.Channel.TAIL_PITCH;
import static life.shizune.mistinn.living.Channel.TAIL_YAW;

import life.shizune.mistinn.living.Clip;

/** 習性: what the dawnmane is when nobody has come for it: something that has slept beside others all its life, and goes on leaving room for them. */
public final class DawnManners {
	/** How it lies: on its elbows and its haunches. */
	private static final double LOW = -3.15;
	private static final double FOLD = 0.72;
	/** When it shakes itself, from the head back, in seconds. */
	static final float SHAKES = 0.6F;
	static final float SHAKEN = 2.5F;

	/** 趴下: round on the place once and a half with its nose to it, and down, and the tail laid about it. */
	public static final Clip LIES_DOWN = new Clip("lies_down", 8.4F, false)
		.key(GO_TURN, 0, 0, 0.4, 0, 1.6, 66, 4.6, 268, 6.2, 330, 8.4, 330).key(CHEST_YAW, 0, 0, 0.8, 13, 4.6, 14, 6.3, 0, 8.4, 0).key(PELVIS_YAW, 0, 0, 1.0, -8, 4.6, -9, 6.4, 0, 8.4, 0)
		.key(HEAD_X, 0, 0, 0.7, 1.6, 4.6, 1.7, 6.2, 0, 8.4, 0).key(HEAD_YAW, 0, 0, 0.7, 36, 4.6, 38, 6.2, 0, 8.4, 0)
		.key(HEAD_Y, 0, 0, 0.6, -1.3, 1.3, -1.1, 2.1, -1.4, 3.0, -1.1, 3.9, -1.4, 4.8, -1.1, 6.2, -0.4, 7.2, 0.8, 8.2, 1.4).key(HEAD_PITCH, 0, 0, 0.6, 18, 4.8, 18, 6.4, 8, 8.0, 0)
		.key(HEAVE, 0, 0, 0.6, -0.3, 6.0, -0.4, 6.8, -1.6, 7.4, -3.4, 7.75, -3.05, 8.2, LOW).hit(HEAVE, 7.4).key(KNEEL, 0, 0, 6.0, 0, 6.85, 0.66, 7.5, FOLD)
		.key(SIT, 0, 0, 6.6, 0, 7.4, 0.78, 7.8, FOLD)
		.key(CHEST_PITCH, 0, 0, 6.1, 3, 6.9, 9, 7.6, -4, 8.2, -3).key(TAIL_YAW, 0, 0, 1.3, 18, 4.6, 20, 6.6, 0, 8.2, 26).key(CURL_YAW, 0, 0, 6.6, 0, 8.2, 4.0)
		.key(TAIL_PITCH, 0, 0, 6.2, 0, 7.5, -30, 8.2, -34)
		.key(CURL_PITCH, 0, 0, 6.4, 0, 7.8, -4.0, 8.2, -4.2).key(EARS, 0, 0, 0.8, -0.2, 6.0, -0.2, 7.4, 0.8, 8.0, 0.1).key(PLATES, 0, 0, 7.3, 0, 7.46, 0.6, 7.9, -0.1, 8.4, -0.1)
		.key(LIDS, 0, 0, 0.7, 0.3, 6.0, 0.2, 7.4, 0.9, 8.0, 0.4).key(BREATH, 0, 0, 0.7, 0.5, 7.0, 1.4, 7.7, -0.4, 8.4, 0.2).key(INTENT, 0, 0, 0.4, 1, 6.3, 1, 7.4, 0);
	/** 趴著: with its head up, and an ear for whatever there is. Once round. */
	public static final Clip REST = lying("rest", 12.0F, true)
		.key(HEAVE, 0, LOW, 6.0, LOW - 0.06, 12.0, LOW).key(HEAD_Y, 0, 1.4, 4.0, 1.5, 8.0, 1.2, 12.0, 1.4).key(HEAD_ROLL, 0, 0, 7.0, 0, 7.6, 7, 9.0, 7, 9.6, 0, 12.0, 0)
		.key(EARS, 0, 0.1, 2.4, 0.1, 2.6, -0.6, 3.6, -0.6, 3.9, 0.1, 7.0, 0.1, 7.2, -0.5, 9.0, -0.5, 9.3, 0.1, 12.0, 0.1).key(TAIL_YAW, 0, 26, 5.0, 28, 5.3, 34, 5.8, 26, 12.0, 26)
		.key(LIDS, 0, 0.4, 5.0, 0.4, 5.2, 1, 5.5, 0.4, 12.0, 0.4).key(BREATH, 0, 0.2, 12.0, 0.2);
	/** 睡: its chin on its own paw, and its tail over that. Once round. */
	public static final Clip SLEEPS = lying("sleeps", 10.0F, true)
		.key(HEAVE, 0, LOW - 0.15, 5.0, LOW - 0.1, 10.0, LOW - 0.15).key(HEAD_Y, 0, -1.3, 5.0, -1.25, 10.0, -1.3).key(HEAD_X, 0, 1.3, 10.0, 1.3).key(HEAD_YAW, 0, 40, 10.0, 40)
		.key(HEAD_ROLL, 0, 9, 10.0, 9)
		.key(HEAD_PITCH, 0, 5, 10.0, 5).key(EARS, 0, 0.3, 4.0, 0.3, 4.15, -0.2, 4.4, 0.3, 10.0, 0.3).key(TAIL_YAW, 0, 34, 10.0, 34).key(LIDS, 0, 1, 10.0, 1)
		.key(BREATH, 0, 0.7, 5.0, 0.9, 10.0, 0.7).key(INTENT, 0, 1, 10.0, 1);
	/** 起身: the hips first, its forelegs out as far as they go, a yawn on top of that, and then the rest of it. */
	public static final Clip GETS_UP = new Clip("gets_up", 4.6F, false)
		.key(SIT, 0, FOLD, 0.7, 0.12, 1.1, 0, 4.6, 0).key(KNEEL, 0, FOLD, 0.6, 0.8, 2.4, 0.74, 3.1, 0.1, 3.5, 0).key(HEAVE, 0, LOW, 0.8, -1.6, 1.4, -1.6, 2.4, -1.6, 3.2, -0.2, 4.6, 0)
		.key(RISE, 0, 0, 0.8, -1.2, 1.5, -1.6, 2.4, -1.5, 3.2, 0.3, 4.6, 0).key(SURGE, 0, 0, 0.8, -0.7, 1.6, -1.5, 2.4, -1.4, 3.3, 0.9, 4.6, 0)
		.key(CHEST_PITCH, 0, -3, 0.8, 5, 1.6, 9, 2.4, 8, 3.2, -5, 4.6, 0).key(PELVIS_PITCH, 0, 0, 0.8, 9, 1.6, 13, 2.4, 12, 3.3, -7, 4.6, 0)
		.key(LEFT_FORE_Z, 0, 0, 0.4, 0, 0.9, 1.3, 1.5, 1.7, 2.8, 1.7, 3.2, 0, 4.6, 0).key(LEFT_FORE_Y, 0, 0, 0.4, 0, 0.62, 0.4, 0.9, 0, 2.9, 0, 3.05, 0.4, 3.22, 0)
		.key(LEFT_FORE_HELD, 0, 0, 0.32, 0, 0.46, 1, 3.2, 1, 3.4, 0)
		.key(RIGHT_FORE_Z, 0, 0, 0.6, 0, 1.1, 1.3, 1.7, 1.8, 3.0, 1.8, 3.4, 0, 4.6, 0).key(RIGHT_FORE_Y, 0, 0, 0.6, 0, 0.82, 0.4, 1.1, 0, 3.1, 0, 3.25, 0.4, 3.42, 0)
		.key(RIGHT_FORE_HELD, 0, 0, 0.52, 0, 0.66, 1, 3.4, 1, 3.6, 0)
		.key(PAW_LEFT, 0, 0, 1.1, 0.8, 2.4, 0.9, 3.1, 0).key(PAW_RIGHT, 0, 0, 1.3, 0.8, 2.4, 0.9, 3.3, 0).key(HEAD_Y, 0, 1.4, 0.8, 0.8, 1.6, 1.5, 2.3, 1.3, 3.1, 0.5, 4.6, 0)
		.key(HEAD_Z, 0, 0, 1.6, 0.2, 3.3, 0)
		.key(HEAD_PITCH, 0, 0, 0.8, -4, 1.6, -24, 2.2, -20, 2.9, 6, 4.0, 0).key(HEAD_ROLL, 0, 0, 1.3, 0, 1.8, 7, 2.3, -4, 2.9, 0)
		.key(JAW, 0, 0, 0.9, 4, 1.62, 45, 2.15, 43, 2.5, 2, 2.7, 7, 2.95, 0)
		.key(SNARL, 0, 0, 1.1, 0.3, 1.6, 0.9, 2.2, 0.7, 2.9, 0).key(EARS, 0, 0.1, 1.2, 0.9, 2.4, 0.8, 3.0, 0, 4.6, 0).key(LIDS, 0, 0.4, 1.0, 0.8, 1.5, 1, 2.4, 1, 2.9, 0.2, 4.6, 0)
		.key(PLATES, 0, -0.1, 1.4, 0, 1.9, 0.8, 2.5, 0.5, 3.4, 0).key(TAIL_PITCH, 0, -34, 0.9, -8, 1.7, 14, 2.4, 14, 3.4, 0).key(CURL_PITCH, 0, -4.2, 1.2, 0, 4.6, 0)
		.key(TAIL_YAW, 0, 26, 1.2, 4, 1.9, -4, 2.6, 0, 4.6, 0)
		.key(CURL_YAW, 0, 4.0, 1.2, 0, 4.6, 0).key(BREATH, 0, 0.2, 1.5, 3.4, 2.3, 2.4, 2.8, -0.5, 4.6, 0.2).key(INTENT, 0, 0, 0.4, 1, 2.9, 1, 4.0, 0);
	/** 抖: from the nose to the sickle, and all of its plate with it. */
	public static final Clip SHAKE = shake();
	/** 嗅印: its nose to the ground, along it, and a good while over one place. */
	public static final Clip SNIFFS = new Clip("sniffs", 5.2F, false)
		.key(HEAD_Y, 0, 0, 0.7, -1.4, 1.3, -1.2, 1.9, -1.5, 3.6, -1.5, 4.2, -0.4, 5.0, 0).key(HEAD_Z, 0, 0, 0.8, 0, 1.6, -0.5, 3.6, -0.3, 5.0, 0)
		.key(HEAD_X, 0, 0, 0.8, -0.8, 1.6, 0.9, 2.2, 0.5, 3.6, 0.5, 4.6, 0)
		.key(HEAD_YAW, 0, 0, 0.8, -16, 1.6, 18, 2.2, 8, 3.6, 8, 4.4, 0).key(HEAD_PITCH, 0, 0, 0.7, 18, 3.6, 22, 4.3, -6, 5.0, 0).key(HEAVE, 0, 0, 0.9, -0.4, 3.6, -0.5, 4.8, 0)
		.key(RISE, 0, 0, 0.9, -0.5, 3.6, -0.6, 4.6, 0)
		.key(EARS, 0, 0, 0.8, -0.3, 2.4, -0.5, 3.7, -0.5, 3.9, -0.7, 4.8, 0).key(LIDS, 0, 0, 2.2, 0.4, 3.4, 0.6, 3.8, 0, 5.2, 0)
		.key(TAIL_PITCH, 0, 0, 1.2, -8, 3.6, -10, 4.4, 4, 5.1, 0).key(JAW, 0, 0, 3.7, 0, 4.1, 5, 4.9, 0)
		.key(BREATH, 0, 0, 0.6, 1.2, 0.9, 0, 1.2, 1.2, 1.5, 0, 1.8, 1.2, 2.1, 0, 2.6, 1.4, 3.2, -0.2, 4.0, 1.6, 5.2, 0.2).key(INTENT, 0, 0, 0.5, 1, 3.8, 1, 4.8, 0);
	/** 歪頭: the one ear and then the other, at something it has not seen anybody do before. */
	public static final Clip TILT = new Clip("tilt", 3.8F, false)
		.key(HEAD_Y, 0, 0, 0.4, 0.8, 1.5, 0.7, 1.8, 1.0, 2.1, 0.7, 3.0, 0.7, 3.7, 0)
		.key(HEAD_ROLL, 0, 0, 0.26, -3, 0.56, 26, 0.72, 23, 1.5, 24, 1.92, -25, 2.1, -22, 2.9, -23, 3.5, 0).key(HEAD_PITCH, 0, 0, 0.46, 5, 3.0, 5, 3.6, 0)
		.key(HEAD_X, 0, 0, 0.56, -0.4, 1.5, -0.4, 1.92, 0.4, 2.9, 0.4, 3.5, 0).key(CHEST_YAW, 0, 0, 0.6, 4, 1.5, 4, 2.0, -4, 2.9, -4, 3.6, 0).key(EARS, 0, 0, 0.3, -0.7, 3.0, -0.7, 3.6, 0)
		.key(LIDS, 0, 0, 1.1, 0, 1.2, 1, 1.32, 0, 3.8, 0).key(JAW, 0, 0, 1.6, 0, 2.0, 4, 2.9, 3, 3.5, 0).key(TAIL_YAW, 0, 0, 0.8, 8, 1.8, -10, 3.0, 6, 3.8, 0)
		.key(BREATH, 0, 0, 0.46, -0.4, 1.4, -0.3, 2.2, 0.6, 3.8, 0.2)
		.key(INTENT, 0, 0, 0.4, 0.3, 3.0, 0.3, 3.6, 0);

	private DawnManners() {
	}

	/** Something it does without getting up: it begins and ends as it lies there, its tail about it. */
	private static Clip lying(final String name, final float length, final boolean round) {
		return new Clip(name, length, round).key(KNEEL, 0, FOLD, length, FOLD).key(SIT, 0, FOLD, length, FOLD).key(CHEST_PITCH, 0, -3, length, -3).key(TAIL_PITCH, 0, -34, length, -34)
			.key(CURL_PITCH, 0, -4.2, length, -4.2).key(CURL_YAW, 0, 4.0, length, 4.0).key(PLATES, 0, -0.1, length, -0.1);
	}

	/** To and fro about nothing from one moment to another, taking up and dying away. */
	private static double[] swings(final double from, final double until, final double each, final double much, final double end) {
		int count = (int) Math.round((until - from) / each * 2.0);
		double[] pairs = new double[(count + 3) * 2];
		int n = 2;
		pairs[n] = from;
		n += 2;
		for (int i = 1; i < count; i++) {
			double along = i / (double) count;
			pairs[n++] = from + i * each * 0.5;
			pairs[n++] = (i % 2 == 1 ? much : -much) * Math.min(1.0, Math.min(along * 4.0, (1.0 - along) * 3.0));
		}
		pairs[n] = until;
		pairs[n + 2] = end;
		return pairs;
	}

	private static Clip shake() {
		double each = 0.28;
		double end = 3.4;
		return new Clip("shake", 3.4F, false)
			.key(HEAVE, 0, 0, 0.5, -0.7, 2.1, -0.6, 2.7, 0.1, 3.2, 0).key(HEAD_Y, 0, 0, 0.5, -0.8, 1.8, -0.6, 2.6, 0.5, 3.3, 0)
			.key(HEAD_PITCH, 0, 0, 0.5, 10, 1.8, 8, 2.65, -9, 2.9, 5, 3.3, 0)
			.key(HEAD_ROLL, swings(0.55, 1.8, each, 22.0, end)).key(CHEST_ROLL, swings(0.75, 2.1, each, 10.0, end)).key(PELVIS_ROLL, swings(1.0, 2.4, each, 11.0, end))
			.key(TAIL_YAW, swings(1.3, 2.8, each, 17.0, end))
			.key(TAIL_HELD, 0, 0, 1.1, 0.35, 2.6, 0.35, 3.0, 0).key(PLATES, swings(0.7, 2.6, each, 0.55, end)).key(EARS, swings(0.55, 1.9, each, 0.6, end))
			.key(LIDS, 0, 0, 0.45, 0.2, 0.6, 1, 2.2, 1, 2.6, 0)
			.key(JAW, 0, 0, 0.7, 7, 1.8, 9, 2.3, 0, 2.66, 0, 2.74, 9, 2.9, 0).key(SNARL, 0, 0, 0.7, 0.5, 2.0, 0.5, 2.6, 0).key(BREATH, 0, 0, 0.5, 1.8, 2.3, 1.2, 2.75, -0.9, 3.4, 0)
			.key(INTENT, 0, 0, 0.36, 1, 2.5, 1, 3.1, 0);
	}
}
