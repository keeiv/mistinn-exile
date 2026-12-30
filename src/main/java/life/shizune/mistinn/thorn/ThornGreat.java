package life.shizune.mistinn.thorn;

import static life.shizune.mistinn.living.Channel.BREATH;
import static life.shizune.mistinn.living.Channel.CHEST_PITCH;
import static life.shizune.mistinn.living.Channel.CHEST_ROLL;
import static life.shizune.mistinn.living.Channel.CHEST_YAW;
import static life.shizune.mistinn.living.Channel.CURL_PITCH;
import static life.shizune.mistinn.living.Channel.CURL_YAW;
import static life.shizune.mistinn.living.Channel.GO_AHEAD;
import static life.shizune.mistinn.living.Channel.GO_LEFT;
import static life.shizune.mistinn.living.Channel.GO_TURN;
import static life.shizune.mistinn.living.Channel.GO_UP;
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
import static life.shizune.mistinn.living.Channel.LEFT_FORE_LOOSE;
import static life.shizune.mistinn.living.Channel.LEFT_FORE_X;
import static life.shizune.mistinn.living.Channel.LEFT_FORE_Y;
import static life.shizune.mistinn.living.Channel.LEFT_FORE_Z;
import static life.shizune.mistinn.living.Channel.LEFT_HIND_HELD;
import static life.shizune.mistinn.living.Channel.LEFT_HIND_X;
import static life.shizune.mistinn.living.Channel.LEFT_HIND_Y;
import static life.shizune.mistinn.living.Channel.LIDS;
import static life.shizune.mistinn.living.Channel.PELVIS_PITCH;
import static life.shizune.mistinn.living.Channel.PELVIS_ROLL;
import static life.shizune.mistinn.living.Channel.PELVIS_YAW;
import static life.shizune.mistinn.living.Channel.REAR;
import static life.shizune.mistinn.living.Channel.RIGHT_FORE_HELD;
import static life.shizune.mistinn.living.Channel.RIGHT_FORE_LOOSE;
import static life.shizune.mistinn.living.Channel.RIGHT_FORE_X;
import static life.shizune.mistinn.living.Channel.RIGHT_FORE_Y;
import static life.shizune.mistinn.living.Channel.RIGHT_FORE_Z;
import static life.shizune.mistinn.living.Channel.RIGHT_HIND_HELD;
import static life.shizune.mistinn.living.Channel.RIGHT_HIND_X;
import static life.shizune.mistinn.living.Channel.RIGHT_HIND_Y;
import static life.shizune.mistinn.living.Channel.RISE;
import static life.shizune.mistinn.living.Channel.SIT;
import static life.shizune.mistinn.living.Channel.SURGE;
import static life.shizune.mistinn.living.Channel.SWAY;
import static life.shizune.mistinn.living.Channel.TAIL_HELD;
import static life.shizune.mistinn.living.Channel.TAIL_PITCH;
import static life.shizune.mistinn.living.Channel.TAIL_YAW;
import static life.shizune.mistinn.thorn.ThornDress.BRISTLE;
import static life.shizune.mistinn.thorn.ThornDress.CLOSE_LEFT;
import static life.shizune.mistinn.thorn.ThornDress.CLOSE_RIGHT;
import static life.shizune.mistinn.thorn.ThornDress.OPEN_LEFT;
import static life.shizune.mistinn.thorn.ThornDress.OPEN_RIGHT;
import static life.shizune.mistinn.thorn.ThornDress.SNARL;

import life.shizune.mistinn.living.Clip;

/** What the thorncrown does with the whole of itself: it runs things down, leaps on them, and turns its tail on whoever goes round behind. */
public final class ThornGreat {
	/** 衝: down on its elbows, the crown half brought round, and everything it has along the ground. */
	public static final Clip CHARGE = new Clip("charge", 4.6F, false)
		.key(HEAVE, 0, 0, 0.5, -0.5, 0.95, -0.8, 1.2, -0.3, 2.4, -0.3, 2.8, -0.8, 3.4, -0.4, 4.4, 0)
		.key(SURGE, 0, 0, 0.55, -1.0, 0.96, -1.5, 1.25, 0.6, 2.4, 0.2, 2.75, 1.0, 3.2, -0.3, 4.3, 0)
		.key(RISE, 0, 0, 0.55, -0.6, 0.96, -0.9, 1.25, -0.2, 2.4, -0.3, 2.75, -0.8, 3.4, 0.3, 4.3, 0)
		.key(HEAD_Y, 0, 0, 0.55, -0.5, 0.96, -0.8, 1.3, -0.7, 2.5, -0.6, 2.9, 0.4, 3.6, 0.2, 4.4, 0)
		.key(HEAD_Z, 0, 0, 0.55, -1.5, 0.96, -1.9, 1.3, -0.2, 2.5, 0, 3.0, -0.8, 4.4, 0)
		.key(HEAD_PITCH, 0, 0, 0.6, 14, 0.96, 22, 1.3, 18, 2.5, 16, 2.9, -14, 3.6, 4, 4.4, 0)
		.key(CHEST_PITCH, 0, 0, 0.55, 5, 0.96, 6, 1.3, 1, 2.7, 6, 3.3, -6, 4.3, 0)
		.key(PELVIS_PITCH, 0, 0, 0.9, -5, 1.25, 4, 2.4, 0, 2.85, -9, 3.5, -2, 4.3, 0)
		.key(PELVIS_YAW, 0, 0, 0.35, 5, 0.6, -5, 0.85, 4, 1.1, 0)
		.key(CLOSE_LEFT, 0, 0, 0.7, 0.1, 1.2, 0.42, 2.6, 0.46, 3.0, 0.1, 3.8, 0).key(CLOSE_RIGHT, 0, 0, 0.7, 0.1, 1.2, 0.42, 2.6, 0.46, 3.0, 0.1, 3.8, 0)
		.key(OPEN_LEFT, 0, 0, 0.6, 0.3, 1.2, 0.4, 2.6, 0.4, 3.0, 0.7, 4.2, 0).key(OPEN_RIGHT, 0, 0, 0.6, 0.3, 1.2, 0.4, 2.6, 0.4, 3.0, 0.7, 4.2, 0)
		.key(TAIL_PITCH, 0, 0, 0.9, 6, 1.4, 1, 2.8, -6, 3.5, 6, 4.4, 0)
		.key(JAW, 0, 0, 0.7, 8, 1.1, 4, 1.6, 22, 2.5, 20, 3.0, 36, 3.6, 6, 4.4, 0)
		.key(SNARL, 0, 0, 0.5, 1, 3.2, 1, 4.2, 0)
		.key(BREATH, 0, 0, 0.8, 1.6, 1.2, 0, 3.0, 0, 3.5, 1.8, 4.6, 0.5)
		.key(INTENT, 0, 0, 0.5, 0.8, 0.95, 1, 2.8, 1, 3.8, 0)
		.key(GO_AHEAD, 0, 0, 0.3, 0, 0.94, -0.5, 1.3, 1.6, 1.8, 9.0, 2.35, 19.0, 2.7, 23.6, 3.1, 25.6, 3.5, 26.0, 4.6, 26.0);

	/** 撲: gathered back on its hocks, thrown up and out, and down on both arms with the crown open behind it. */
	public static final Clip POUNCE = new Clip("pounce", 4.0F, false)
		.key(HEAVE, 0, 0, 0.4, -0.8, 0.82, -1.5, 1.0, 0.3, 1.3, 0.2, 1.76, -0.6, 2.4, -0.4, 3.4, 0)
		.key(SIT, 0, 0, 0.4, 0.2, 0.82, 0.45, 1.02, 0, 4.0, 0)
		.key(SURGE, 0, 0, 0.4, -0.6, 0.82, -1.3, 1.05, 0.4, 1.7, 0.2, 2.0, 0.9, 2.8, 0.4, 3.7, 0)
		.key(RISE, 0, 0, 0.45, -0.4, 0.82, -0.5, 1.0, 0.8, 1.4, 0.3, 1.74, -0.4, 2.0, -0.6, 2.7, -0.3, 3.5, 0)
		.key(CHEST_PITCH, 0, 0, 0.82, 4, 1.05, -20, 1.4, -2, 1.74, 12, 2.3, 4, 3.4, 0)
		.key(PELVIS_PITCH, 0, 0, 0.82, 2, 1.05, -16, 1.4, 4, 1.74, 10, 2.2, -4, 3.2, 0)
		.key(HEAD_Y, 0, 0, 0.82, -0.8, 1.1, 0.6, 1.74, 0.0, 2.2, -0.2, 3.5, 0)
		.key(HEAD_Z, 0, 0, 0.82, -1.6, 1.1, 0.3, 1.74, 0.4, 2.4, -0.4, 3.6, 0)
		.key(HEAD_PITCH, 0, 0, 0.82, 10, 1.1, -10, 1.5, 12, 1.8, 14, 3.0, 0)
		.key(JAW, 0, 0, 0.7, 6, 1.1, 14, 1.6, 40, 1.82, 30, 2.3, 6, 2.8, 12, 3.6, 0)
		.key(SNARL, 0, 0, 0.5, 0.8, 2.6, 1, 3.6, 0)
		.key(OPEN_LEFT, 0, 0, 0.8, -0.1, 1.15, 0.7, 1.55, 1.0, 1.85, 0.3, 2.6, 0.2, 3.6, 0).key(OPEN_RIGHT, 0, 0, 0.8, -0.1, 1.15, 0.7, 1.55, 1.0, 1.85, 0.3, 2.6, 0.2, 3.6, 0)
		.key(BRISTLE, 0, 0, 0.8, 0.1, 1.4, 0.7, 2.2, 0.2, 3.4, 0)
		.key(LEFT_FORE_Y, 0, 0, 0.84, 0, 0.98, 1.2, 1.2, 2.4, 1.55, 3.0, 1.75, -0.1, 2.5, -0.1, 2.72, 0.6, 2.95, 0).hit(LEFT_FORE_Y, 1.75).hit(LEFT_FORE_Y, 2.95)
		.key(RIGHT_FORE_Y, 0, 0, 0.86, 0, 1.0, 1.1, 1.2, 2.2, 1.55, 2.8, 1.78, -0.1, 2.7, -0.1, 2.92, 0.6, 3.15, 0).hit(RIGHT_FORE_Y, 1.78).hit(RIGHT_FORE_Y, 3.15)
		.key(LEFT_FORE_Z, 0, 0, 0.94, 0, 1.3, 1.2, 1.75, 2.3, 2.5, 2.3, 2.95, 0.8, 4.0, 0.8).key(RIGHT_FORE_Z, 0, 0, 0.94, 0, 1.3, 1.0, 1.78, 2.0, 2.7, 2.0, 3.15, 0.8, 4.0, 0.8)
		.key(LEFT_FORE_HELD, 0, 0, 1.5, 0, 1.62, 1, 3.1, 1, 3.2, 0).key(RIGHT_FORE_HELD, 0, 0, 1.5, 0, 1.64, 1, 3.3, 1, 3.4, 0)
		.key(TAIL_PITCH, 0, 0, 0.8, 8, 1.1, -14, 1.6, 6, 2.0, 12, 2.9, 0)
		.key(BREATH, 0, 0, 0.8, 1.8, 1.7, 0, 2.3, 1.8, 3.8, 0)
		.key(INTENT, 0, 0, 0.4, 0.9, 1.9, 1, 3.2, 0)
		.key(LEFT_FORE_LOOSE, 0, 0, 0.8, 0, 0.94, 1, 1.2, 1, 1.4, 0).key(RIGHT_FORE_LOOSE, 0, 0, 0.82, 0, 0.96, 1, 1.2, 1, 1.42, 0)
		.key(GO_UP, 0, 0, 0.92, 0, 1.12, 2.0, 1.36, 3.6, 1.56, 2.9, 1.78, 0, 4.0, 0).hit(GO_UP, 1.78)
		.key(GO_AHEAD, 0, 0, 0.5, -0.3, 0.9, -0.4, 1.1, 2.6, 1.78, 13.4, 2.1, 14.6, 2.5, 15.0, 4.0, 15.0);

	/** 掃尾: one look over its shoulder, the arms set, and the club brought round at the height of a man's ribs. */
	public static final Clip TAIL_ROUND_LEFT = new Clip("tail_round_left", 3.7F, false)
		.key(HEAD_X, 0, 0, 0.5, 1.5, 0.85, 2.0, 1.4, 1.0, 2.3, 0)
		.key(HEAD_YAW, 0, 0, 0.5, 44, 0.85, 58, 1.35, 26, 2.2, 0)
		.key(HEAD_Y, 0, 0, 0.6, -0.4, 1.3, -0.8, 2.4, 0)
		.key(CHEST_YAW, 0, 0, 0.55, 9, 0.9, 14, 1.5, 8, 2.4, 0)
		.key(PELVIS_YAW, 0, 0, 0.55, -8, 0.85, -16, 1.22, 13, 1.7, 7, 2.6, 0)
		.key(CHEST_ROLL, 0, 0, 0.85, 3, 1.3, 4, 2.0, 0).key(PELVIS_ROLL, 0, 0, 0.85, 5, 1.3, 9, 2.0, 0)
		.key(HEAVE, 0, 0, 0.6, -0.7, 1.2, -1.1, 2.1, -0.5, 3.2, 0)
		.key(TAIL_YAW, 0, 0, 0.5, 16, 0.92, 34, 1.2, 28, 1.62, -42, 2.1, -30, 2.8, 6, 3.5, 0)
		.key(CURL_YAW, 0, 0, 0.92, 4.0, 1.2, 6.5, 1.62, -2.5, 2.1, -4.0, 3.0, 0)
		.key(TAIL_PITCH, 0, 0, 0.6, 2, 1.0, 1, 1.4, -2, 2.2, 0)
		.key(TAIL_HELD, 0, 0, 0.6, 0.35, 1.1, 0.6, 1.9, 0.5, 2.6, 0)
		.key(OPEN_RIGHT, 0, 0, 0.9, 0.1, 1.5, 0.45, 2.6, 0).key(OPEN_LEFT, 0, 0, 0.9, 0.3, 1.5, 0, 2.6, 0)
		.key(JAW, 0, 0, 0.9, 5, 1.4, 20, 2.2, 3, 2.8, 8, 3.4, 0)
		.key(SNARL, 0, 0, 0.5, 0.8, 2.0, 0.8, 3.2, 0)
		.key(BREATH, 0, 0, 2.0, 0, 2.6, 1.2, 3.6, 0)
		.key(INTENT, 0, 0, 0.4, 0.7, 1.7, 0.9, 2.7, 0)
		.key(GO_TURN, 0, 0, 0.6, 0, 0.9, 10, 1.3, 62, 1.7, 124, 2.1, 156, 2.6, 168, 3.7, 170);
	public static final Clip TAIL_ROUND_RIGHT = TAIL_ROUND_LEFT.mirror("tail_round_right");

	/** 尾錘: the club hung over its own back a moment, and let come down on whoever is behind. */
	public static final Clip TAIL_DOWN = new Clip("tail_down", 3.8F, false)
		.key(TAIL_PITCH, 0, 0, 0.35, -6, 0.9, 46, 1.2, 52, 1.4, -26, 1.6, -18, 2.4, -12, 2.7, 6, 3.5, 0)
		.key(CURL_PITCH, 0, 0, 0.35, -2, 0.9, 5, 1.2, 7, 1.4, -5, 1.65, -1.5, 2.4, -0.6, 3.2, 0)
		.key(TAIL_HELD, 0, 0, 0.45, 0.4, 1.2, 0.62, 1.6, 0.6, 2.4, 0.4, 2.8, 0.1, 3.4, 0)
		.key(PELVIS_PITCH, 0, 0, 0.45, 5, 0.95, -10, 1.2, -12, 1.42, 10, 1.9, 5, 3.0, 0)
		.key(HEAVE, 0, 0, 0.45, -0.4, 1.0, 0.25, 1.42, -0.6, 2.2, -0.3, 3.2, 0)
		.key(CHEST_PITCH, 0, 0, 0.5, -4, 1.1, 7, 1.42, -4, 2.3, 0)
		.key(HEAD_X, 0, 0, 0.55, 1.4, 1.1, 1.8, 2.0, 0.8, 3.0, 0)
		.key(HEAD_YAW, 0, 0, 0.55, 42, 1.1, 54, 2.0, 26, 3.0, 0)
		.key(JAW, 0, 0, 1.2, 2, 1.45, 26, 2.0, 3, 2.6, 14, 3.2, 0)
		.key(SNARL, 0, 0, 0.5, 0.8, 2.6, 0.8, 3.4, 0)
		.key(BRISTLE, 0, 0, 1.0, 0.5, 1.8, 0.1, 2.6, 0)
		.key(INTENT, 0, 0, 0.4, 0.7, 1.7, 0.9, 2.8, 0);

	/** 葬儀: every thorn on it black, one breath, and then as high as it can throw itself; the crown thrown wide over them, and all of it down at once. */
	public static final Clip FUNERAL = new Clip("funeral", 9.2F, false)
		.key(HEAVE, 0, 0, 0.6, 0.2, 1.5, 0.1, 2.2, -1.3, 2.75, -1.7, 2.95, 0.4, 4.4, 0, 4.86, -1.2, 5.1, -1.0, 7.4, -1.1, 8.3, -0.4, 9.1, 0)
		.key(SIT, 0, 0, 1.6, 0, 2.7, 0.55, 2.95, 0, 4.82, 0, 5.0, 0.45, 7.4, 0.5, 8.2, 0)
		.key(KNEEL, 0, 0, 4.84, 0, 5.02, 0.5, 7.4, 0.55, 8.3, 0)
		.key(REAR, 0, 0, 0.7, 18, 1.5, 20, 2.1, -2, 2.8, -4, 3.0, 8, 4.3, 0, 9.2, 0)
		.key(CHEST_PITCH, 0, 0, 0.7, -8, 1.5, -10, 2.4, 6, 2.95, -22, 3.7, -4, 4.4, 26, 4.86, 3, 5.4, -3, 7.6, -3, 8.6, 0)
		.key(PELVIS_PITCH, 0, 0, 2.7, 0, 2.95, -16, 3.7, 0, 4.4, 22, 4.86, 4, 6.0, 0)
		.key(HEAD_Y, 0, 0, 0.7, 1.4, 1.5, 1.8, 2.3, -0.7, 2.9, 0.2, 4.4, 0.6, 4.95, 0.3, 5.6, 0.2, 7.4, 0.1, 8.4, 0.2, 9.1, 0)
		.key(HEAD_PITCH, 0, 0, 0.7, -26, 1.5, -34, 2.3, 10, 3.0, -8, 4.3, 24, 5.0, 14, 7.4, 20, 8.5, 0)
		.key(HEAD_ROLL, 0, 0, 5.4, 0, 6.2, 9, 7.2, -6, 8.0, 0)
		.key(JAW, 0, 0, 0.45, 14, 0.75, 46, 1.6, 44, 2.0, 8, 3.0, 10, 4.3, 36, 4.9, 30, 5.4, 8, 6.0, 18, 6.6, 9, 7.2, 19, 7.8, 8, 8.8, 0)
		.key(SNARL, 0, 0, 0.5, 1, 5.0, 1, 6.0, 0.3, 8.8, 0)
		.key(OPEN_LEFT, 0, 0, 0.8, 0.8, 1.6, 0.9, 2.5, -0.1, 3.1, 0.6, 3.9, 1.15, 4.6, 1.1, 5.0, 0.35, 5.5, 0.5, 7.5, 0.55, 8.6, 0)
		.key(OPEN_RIGHT, 0, 0, 0.8, 0.8, 1.6, 0.9, 2.5, -0.1, 3.1, 0.6, 3.9, 1.15, 4.6, 1.1, 5.0, 0.35, 5.5, 0.5, 7.5, 0.55, 8.6, 0)
		.key(CLOSE_LEFT, 0, 0, 4.3, 0, 4.86, 0.5, 5.4, 0.2, 7.4, 0.2, 8.4, 0).key(CLOSE_RIGHT, 0, 0, 4.3, 0, 4.86, 0.5, 5.4, 0.2, 7.4, 0.2, 8.4, 0)
		.key(BRISTLE, 0, 0, 0.8, 1.2, 4.6, 1.3, 5.0, 0.2, 6.0, 0, 9.2, 0)
		.key(LEFT_FORE_Z, 0, 0, 4.3, 0.6, 4.86, 2.2, 7.6, 2.2, 8.2, 0.6, 9.2, 0.6).key(RIGHT_FORE_Z, 0, 0, 4.3, 0.6, 4.88, 2.0, 7.9, 2.0, 8.5, 0.6, 9.2, 0.6)
		.key(LEFT_FORE_HELD, 0, 0, 4.6, 0, 4.74, 1, 8.4, 1, 8.5, 0).key(RIGHT_FORE_HELD, 0, 0, 4.6, 0, 4.74, 1, 8.7, 1, 8.8, 0)
		.key(TAIL_PITCH, 0, 0, 0.8, -6, 2.6, 10, 3.0, -18, 4.3, 26, 4.9, 6, 5.6, -2, 7.0, 0)
		.key(BREATH, 0, 0, 0.6, 2.6, 1.7, -0.4, 2.6, 2.2, 3.4, 0, 5.2, 0, 5.9, 2.8, 7.6, 2.6, 9.1, 0.6)
		.key(LIDS, 0, 0, 0.6, 0.3, 1.6, 0.2, 2.2, 0, 4.86, 1, 5.4, 0.5, 7.4, 0.4, 8.2, 0)
		.key(INTENT, 0, 0, 0.4, 0.8, 1.6, 0.3, 2.4, 1, 5.0, 1, 7.6, 1, 8.6, 0)
		.key(LEFT_FORE_LOOSE, 0, 0, 0.18, 0, 0.32, 1, 1.9, 1, 2.1, 0, 2.7, 0, 2.86, 1, 3.3, 1, 3.7, 0).key(RIGHT_FORE_LOOSE, 0, 0, 0.2, 0, 0.36, 1, 1.86, 1, 2.05, 0, 2.72, 0, 2.88, 1, 3.3, 1, 3.7, 0)
		.key(GO_UP, 0, 0, 2.84, 0, 3.2, 7.0, 3.7, 12.6, 4.2, 13.4, 4.5, 10.0, 4.86, 0, 9.2, 0).hit(GO_UP, 4.86)
		.key(GO_AHEAD, 0, 0, 2.84, 0, 3.4, 3.0, 4.4, 9.0, 4.86, 12.0, 5.2, 12.6, 9.2, 12.6);

	/** 側移: two quick steps to its left with the crown laid flat, so that what was coming goes by. */
	public static final Clip SIDESTEP_LEFT = new Clip("sidestep_left", 1.5F, false)
		.key(HEAVE, 0, 0, 0.22, -0.6, 0.52, 0.1, 0.84, -0.5, 1.4, 0).key(SWAY, 0, 0, 0.22, -0.6, 0.52, 0.5, 0.9, 0.5, 1.45, 0)
		.key(CHEST_ROLL, 0, 0, 0.26, -8, 0.58, 9, 1.0, 3, 1.45, 0).key(PELVIS_ROLL, 0, 0, 0.26, -5, 0.58, 7, 1.0, 2, 1.45, 0)
		.key(CHEST_YAW, 0, 0, 0.36, -7, 0.8, -9, 1.4, 0).key(HEAD_Y, 0, 0, 0.36, -0.5, 0.8, -0.8, 1.45, 0)
		.key(OPEN_LEFT, 0, 0, 0.4, -0.12, 0.9, 0.2, 1.4, 0).key(OPEN_RIGHT, 0, 0, 0.4, -0.12, 0.9, 0.2, 1.4, 0)
		.key(SNARL, 0, 0, 0.3, 0.8, 1.2, 0.4, 1.5, 0).key(TAIL_YAW, 0, 0, 0.45, -18, 1.0, 9, 1.5, 0)
		.key(LEFT_FORE_Y, 0, 0, 0.18, 0, 0.32, 0.7, 0.47, 0, 0.64, 0, 0.77, 0.6, 0.91, 0).hit(LEFT_FORE_Y, 0.47).hit(LEFT_FORE_Y, 0.91)
		.key(LEFT_FORE_X, 0, 0, 0.18, 0, 0.47, 1.4, 0.64, 1.4, 0.91, 0.5, 1.5, 0.5).key(LEFT_FORE_HELD, 0, 0, 0.15, 0, 0.23, 1, 1.0, 1, 1.12, 0)
		.key(LEFT_HIND_Y, 0, 0, 0.24, 0, 0.37, 0.6, 0.53, 0, 0.70, 0, 0.83, 0.5, 0.97, 0).hit(LEFT_HIND_Y, 0.53).hit(LEFT_HIND_Y, 0.97)
		.key(LEFT_HIND_X, 0, 0, 0.24, 0, 0.53, 1.4, 0.70, 1.4, 0.97, 0.5, 1.5, 0.5).key(LEFT_HIND_HELD, 0, 0, 0.21, 0, 0.29, 1, 1.06, 1, 1.18, 0)
		.key(RIGHT_FORE_Y, 0, 0, 0.40, 0, 0.53, 0.7, 0.68, 0, 0.86, 0, 0.98, 0.5, 1.12, 0).hit(RIGHT_FORE_Y, 0.68).hit(RIGHT_FORE_Y, 1.12)
		.key(RIGHT_FORE_X, 0, 0, 0.40, 0, 0.68, 0.9, 0.86, 0.9, 1.12, 0, 1.5, 0).key(RIGHT_FORE_HELD, 0, 0, 0.37, 0, 0.45, 1, 1.2, 1, 1.32, 0)
		.key(RIGHT_HIND_Y, 0, 0, 0.46, 0, 0.59, 0.6, 0.74, 0, 0.92, 0, 1.04, 0.5, 1.18, 0).hit(RIGHT_HIND_Y, 0.74).hit(RIGHT_HIND_Y, 1.18)
		.key(RIGHT_HIND_X, 0, 0, 0.46, 0, 0.74, 0.9, 0.92, 0.9, 1.18, 0, 1.5, 0).key(RIGHT_HIND_HELD, 0, 0, 0.43, 0, 0.51, 1, 1.26, 1, 1.38, 0)
		.key(INTENT, 0, 0, 0.25, 0.3, 1.0, 0.3, 1.45, 0)
		.key(GO_LEFT, 0, 0, 0.16, -0.1, 0.48, 2.9, 0.8, 6.0, 1.08, 6.8, 1.5, 6.8);
	public static final Clip SIDESTEP_RIGHT = SIDESTEP_LEFT.mirror("sidestep_right");

	/** 後撤: off both arms at once and out of reach, with its face still to them. */
	public static final Clip BACKSTEP = new Clip("backstep", 1.7F, false)
		.key(HEAVE, 0, 0, 0.26, -0.8, 0.46, 0.3, 0.9, -0.7, 1.5, 0).key(SURGE, 0, 0, 0.26, 0.6, 0.5, -0.7, 1.0, -0.6, 1.6, 0)
		.key(RISE, 0, 0, 0.26, -0.8, 0.46, 0.8, 0.86, -0.5, 1.4, 0).key(CHEST_PITCH, 0, 0, 0.26, 5, 0.5, -12, 0.88, 6, 1.4, 0)
		.key(HEAD_Y, 0, 0, 0.3, -0.5, 0.9, -0.6, 1.6, 0).key(JAW, 0, 0, 0.4, 10, 0.8, 22, 1.4, 0).key(SNARL, 0, 0, 0.2, 1, 1.2, 0.8, 1.7, 0)
		.key(OPEN_LEFT, 0, 0, 0.5, 0.5, 1.1, 0.1, 1.6, 0).key(OPEN_RIGHT, 0, 0, 0.5, 0.5, 1.1, 0.1, 1.6, 0)
		.key(TAIL_PITCH, 0, 0, 0.45, 12, 0.9, -6, 1.5, 0).key(INTENT, 0, 0, 0.2, 0.4, 1.2, 0.3, 1.7, 0)
		.key(GO_UP, 0, 0, 0.32, 0, 0.56, 0.9, 0.82, 0, 1.7, 0).hit(GO_UP, 0.82)
		.key(GO_AHEAD, 0, 0, 0.28, 0.1, 0.56, -4.0, 0.84, -8.2, 1.1, -9.0, 1.7, -9.0);

	private ThornGreat() {
	}
}
