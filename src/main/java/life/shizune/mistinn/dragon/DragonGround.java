package life.shizune.mistinn.dragon;

import static life.shizune.mistinn.living.Channel.BOW_X;
import static life.shizune.mistinn.living.Channel.BOW_Y;
import static life.shizune.mistinn.living.Channel.BREATH;
import static life.shizune.mistinn.living.Channel.CHEST_PITCH;
import static life.shizune.mistinn.living.Channel.CHEST_ROLL;
import static life.shizune.mistinn.living.Channel.CHEST_YAW;
import static life.shizune.mistinn.living.Channel.GO_AHEAD;
import static life.shizune.mistinn.living.Channel.HEAD_AIM;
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
import static life.shizune.mistinn.living.Channel.LEFT_FORE_X;
import static life.shizune.mistinn.living.Channel.LEFT_FORE_Y;
import static life.shizune.mistinn.living.Channel.LEFT_FORE_Z;
import static life.shizune.mistinn.living.Channel.LEFT_HIND_HELD;
import static life.shizune.mistinn.living.Channel.LEFT_HIND_X;
import static life.shizune.mistinn.living.Channel.LEFT_HIND_Y;
import static life.shizune.mistinn.living.Channel.LEFT_HIND_Z;
import static life.shizune.mistinn.living.Channel.LEFT_WING_FOLD;
import static life.shizune.mistinn.living.Channel.LEFT_WING_RAISE;
import static life.shizune.mistinn.living.Channel.LIDS;
import static life.shizune.mistinn.living.Channel.PELVIS_PITCH;
import static life.shizune.mistinn.living.Channel.PELVIS_ROLL;
import static life.shizune.mistinn.living.Channel.PELVIS_YAW;
import static life.shizune.mistinn.living.Channel.RIGHT_FORE_HELD;
import static life.shizune.mistinn.living.Channel.RIGHT_FORE_X;
import static life.shizune.mistinn.living.Channel.RIGHT_FORE_Y;
import static life.shizune.mistinn.living.Channel.RIGHT_FORE_Z;
import static life.shizune.mistinn.living.Channel.RIGHT_WING_FOLD;
import static life.shizune.mistinn.living.Channel.RIGHT_WING_RAISE;
import static life.shizune.mistinn.living.Channel.RISE;
import static life.shizune.mistinn.living.Channel.SIT;
import static life.shizune.mistinn.living.Channel.SURGE;
import static life.shizune.mistinn.living.Channel.SWAY;
import static life.shizune.mistinn.living.Channel.TAIL_PITCH;
import static life.shizune.mistinn.living.Channel.TAIL_YAW;

import life.shizune.mistinn.living.Clip;

/**
 * What the white dragon does with its teeth, its feet and its weight while it stands on the ground. A body that long is not
 * moved from nothing: it draws back before it goes ahead, sets a foot under whatever it is about to throw, and has to
 * gather in again whatever it has thrown, which is when it can be paid for it.
 */
public final class DragonGround {
	/** 連咬: drawn back and thrown, twice, the second farther than the first; and the chin left on the salt after it. */
	public static final Clip BITES = new Clip("bites", 4.4F, false)
		.key(HEAD_AIM, 0, 0, 0.52, 0.1, 0.80, 1, 0.92, 1, 1.24, 0.34, 1.38, 0.36, 1.62, 1, 2.9, 1, 3.7, 0.2, 4.3, 0)
		.key(HEAD_Z, 0, 0, 0.5, -2.6, 0.8, 0, 1.28, -1.7, 1.62, 0, 4.4, 0)
		.key(HEAD_Y, 0, 0, 0.5, -1.2, 0.8, 0, 1.28, -1.6, 1.62, 0, 3.6, -1.5, 4.4, 0)
		.key(HEAD_X, 0, 0, 0.5, -0.5, 0.8, 0, 1.28, 0.9, 1.62, 0, 4.4, 0)
		.key(HEAD_ROLL, 0, 0, 0.55, 9, 0.84, -7, 1.3, -12, 1.64, 8, 2.2, 3, 4.0, 0)
		.key(BOW_Y, 0, 0, 0.5, 1.5, 0.82, 0.2, 1.28, 1.1, 1.64, 0.1, 3.0, 0.4, 4.4, 0)
		.key(BOW_X, 0, 0, 0.5, 0.7, 0.86, -0.4, 1.28, -0.9, 1.66, 0.4, 2.4, 0)
		.key(JAW, 0, 0, 0.36, 8, 0.66, 36, 0.76, 34, 0.84, 1, 1.0, 0, 1.2, 14, 1.46, 40, 1.57, 38, 1.66, 1, 1.85, 6, 2.2, 12, 2.6, 5, 3.0, 11, 3.4, 4, 4.2, 0)
		.key(CHEST_PITCH, 0, 0, 0.48, -4, 0.82, 5, 1.26, -2, 1.64, 8, 2.8, 6, 3.8, 0)
		.key(CHEST_YAW, 0, 0, 0.5, 5, 0.82, -5, 1.28, -6, 1.64, 5, 2.8, 2, 3.8, 0)
		.key(PELVIS_YAW, 0, 0, 0.46, -3, 0.74, 4, 1.24, 4, 1.56, -4, 2.8, 0)
		.key(SURGE, 0, 0, 0.46, -0.6, 0.78, 0.55, 1.24, 0.0, 1.58, 0.8, 2.8, 0.55, 3.9, 0)
		.key(RISE, 0, 0, 0.46, 0.2, 0.8, -0.45, 1.24, -0.1, 1.62, -0.95, 2.8, -0.8, 3.9, 0)
		.key(HEAVE, 0, 0, 0.44, -0.2, 0.8, -0.1, 1.6, -0.3, 2.8, -0.25, 3.9, 0)
		.key(BREATH, 0, 0, 1.7, 0, 2.0, 1.4, 3.4, 1.2, 4.3, 0)
		.key(LIDS, 0, 0, 0.72, 0, 0.8, 0.75, 1.0, 0.2, 1.52, 0.1, 1.6, 0.8, 1.9, 0.25, 3.4, 0.15, 4.2, 0)
		.key(TAIL_YAW, 0, 0, 0.5, 7, 0.95, -9, 1.7, 8, 2.6, 0)
		.key(INTENT, 0, 0, 0.4, 0.7, 0.7, 1, 2.9, 1, 3.8, 0)
		.key(GO_AHEAD, 0, 0, 0.30, 0, 0.84, 1.15, 1.18, 1.25, 1.66, 2.7, 4.4, 2.7);

	/** 折頸側咬: the head carried out to its left, and the bite brought in across from there. */
	public static final Clip SIDE_BITE_LEFT = new Clip("side_bite_left", 3.7F, false)
		.key(HEAD_X, 0, 0, 0.72, 5.0, 1.04, 0.6, 1.36, -1.6, 2.4, -0.7, 3.4, 0)
		.key(HEAD_Y, 0, 0, 0.72, -4.4, 1.04, -1, 1.5, -5.6, 2.3, -5.2, 3.5, 0)
		.key(HEAD_Z, 0, 0, 0.72, -1.4, 1.04, 0.4, 1.5, 0.8, 2.4, 0.6, 3.4, 0)
		.key(HEAD_AIM, 0, 0, 0.72, 0, 1.03, 1, 1.12, 0.9, 1.5, 0.15, 1.9, 0)
		.key(HEAD_YAW, 0, 0, 0.72, -42, 1.02, -18, 1.36, 16, 2.2, 6, 3.2, 0)
		.key(HEAD_ROLL, 0, 0, 0.72, 24, 1.02, 34, 1.4, -12, 2.4, -3, 3.2, 0)
		.key(HEAD_PITCH, 0, 0, 0.7, 6, 1.1, 0, 1.5, 10, 2.3, 8, 3.2, 0)
		.key(BOW_X, 0, 0, 0.72, 2.3, 1.06, 1.1, 1.4, -1.2, 2.4, 0)
		.key(BOW_Y, 0, 0, 0.72, 0.9, 1.3, 0.2, 3.0, 0)
		.key(JAW, 0, 0, 0.5, 6, 0.86, 40, 0.98, 38, 1.08, 1, 1.5, 0, 1.8, 10, 2.2, 4, 2.6, 9, 3.2, 0)
		.key(CHEST_YAW, 0, 0, 0.68, 13, 1.02, -11, 1.4, -8, 2.8, 0)
		.key(CHEST_ROLL, 0, 0, 0.68, -5, 1.02, 6, 1.7, 2, 2.8, 0)
		.key(PELVIS_YAW, 0, 0, 0.6, -4, 0.96, 7, 1.6, 3, 2.8, 0)
		.key(SWAY, 0, 0, 0.66, 0.55, 1.02, -0.5, 1.5, -0.3, 2.8, 0)
		.key(SURGE, 0, 0, 0.64, -0.35, 1.0, 0.5, 1.7, 0.3, 2.9, 0)
		.key(RISE, 0, 0, 0.66, -0.5, 1.02, -0.8, 2.2, -0.6, 3.1, 0)
		.key(LIDS, 0, 0, 0.95, 0, 1.04, 0.8, 1.4, 0.2, 2.6, 0)
		.key(TAIL_YAW, 0, 0, 0.7, -11, 1.2, 14, 2.2, 0)
		.key(BREATH, 0, 0, 1.3, 0, 1.7, 1.1, 3.4, 0)
		.key(INTENT, 0, 0, 0.45, 0.8, 0.8, 1, 2.2, 1, 3.1, 0)
		.key(GO_AHEAD, 0, 0, 0.55, 0, 1.06, 0.9, 3.7, 0.9);
	public static final Clip SIDE_BITE_RIGHT = SIDE_BITE_LEFT.mirror("side_bite_right");

	/** 單爪橫掃: the weight goes over onto its right feet, and the left forefoot is dragged across before it. */
	public static final Clip CLAW_LEFT = new Clip("claw_left", 3.5F, false)
		.key(SWAY, 0, 0, 0.62, -0.7, 1.0, -0.55, 1.3, -0.2, 2.4, 0)
		.key(CHEST_ROLL, 0, 0, 0.66, 11, 0.98, -3, 1.3, -7, 2.4, 0)
		.key(PELVIS_ROLL, 0, 0, 0.66, 4, 1.1, -2, 2.2, 0)
		.key(CHEST_YAW, 0, 0, 0.68, 17, 0.98, -13, 1.2, -18, 2.6, 0)
		.key(PELVIS_YAW, 0, 0, 0.58, 6, 0.9, -8, 1.3, -5, 2.6, 0)
		.key(CHEST_PITCH, 0, 0, 0.66, -5, 0.98, 6, 1.6, 4, 2.7, 0)
		.key(RISE, 0, 0, 0.66, 0.35, 0.98, -0.95, 1.5, -0.8, 2.7, 0)
		.key(SURGE, 0, 0, 0.6, -0.5, 0.96, 0.55, 1.5, 0.35, 2.8, 0)
		.key(HEAD_X, 0, 0, 0.66, -1.2, 1.1, 1.1, 2.6, 0)
		.key(HEAD_Y, 0, 0, 0.66, -1.6, 1.1, -4.4, 2.0, -4.6, 3.3, 0)
		.key(HEAD_Z, 0, 0, 0.66, -1.5, 1.1, -0.4, 3.0, 0)
		.key(HEAD_YAW, 0, 0, 0.7, 12, 1.15, -14, 2.5, 0)
		.key(HEAD_ROLL, 0, 0, 0.7, -8, 1.15, 9, 2.4, 0)
		.key(JAW, 0, 0, 0.6, 6, 0.95, 18, 1.4, 4, 2.0, 8, 2.8, 0)
		.key(BOW_Y, 0, 0, 0.66, 0.8, 1.2, 0, 2.6, 0)
		.key(LEFT_FORE_X, 0, 0, 0.26, 0, 0.66, 2.3, 0.80, 1.7, 0.92, -0.3, 1.04, -2.3, 1.2, -2.7, 1.46, -1.7, 3.5, -1.7)
		.key(LEFT_FORE_Y, 0, 0, 0.26, 0, 0.62, 2.7, 0.76, 2.0, 0.90, 0.35, 1.04, 0.3, 1.2, 0.9, 1.46, 0).hit(LEFT_FORE_Y, 1.46)
		.key(LEFT_FORE_Z, 0, 0, 0.26, 0, 0.62, 0.8, 0.80, 2.3, 0.92, 3.3, 1.04, 3.0, 1.2, 2.1, 1.46, 1.3, 3.5, 1.3)
		.key(LEFT_FORE_HELD, 0, 0, 0.24, 0, 0.42, 1, 1.9, 1, 2.0, 0)
		.key(TAIL_YAW, 0, 0, 0.66, 14, 1.1, -17, 2.1, 0)
		.key(BREATH, 0, 0, 1.4, 0.9, 3.2, 0)
		.key(INTENT, 0, 0, 0.4, 0.5, 0.8, 0.8, 2.0, 0.6, 3.0, 0)
		.key(GO_AHEAD, 0, 0, 0.55, 0, 1.05, 1.0, 3.5, 1.0);
	public static final Clip CLAW_RIGHT = CLAW_LEFT.mirror("claw_right");

	/** 踏鹽換腳: left, right and left again, each foot drawn up as the last comes down, faster as it goes. */
	public static final Clip STAMP_LEFT = new Clip("stamp_left", 3.8F, false)
		.key(SWAY, 0, 0, 0.6, -0.7, 0.88, -0.15, 1.24, 0.7, 1.48, 0.1, 1.78, -0.65, 1.98, 0, 3.0, 0)
		.key(CHEST_ROLL, 0, 0, 0.6, 10, 0.9, -4, 1.24, -10, 1.5, 4, 1.78, 9, 2.0, -5, 2.8, 0)
		.key(PELVIS_ROLL, 0, 0, 0.7, 4, 1.3, -4, 1.85, 3, 2.6, 0)
		.key(RISE, 0, 0, 0.62, 0.55, 0.90, -0.6, 1.2, 0.35, 1.50, -0.65, 1.76, 0.4, 2.0, -0.95, 2.7, -0.6, 3.5, 0)
		.key(CHEST_PITCH, 0, 0, 0.62, -6, 0.92, 4, 1.22, -4, 1.52, 5, 1.76, -5, 2.02, 8, 2.8, 4, 3.6, 0)
		.key(HEAD_Y, 0, 0, 0.6, -0.8, 1.0, -3.4, 1.3, -2.6, 1.6, -4.0, 1.8, -3.2, 2.15, -5.8, 2.9, -5.0, 3.7, 0)
		.key(HEAD_X, 0, 0, 0.7, -0.8, 1.3, 0.8, 1.9, -0.7, 2.7, 0)
		.key(HEAD_PITCH, 0, 0, 0.7, 10, 1.0, 20, 1.6, 22, 2.1, 26, 3.4, 0)
		.key(JAW, 0, 0, 0.8, 2, 0.95, 12, 1.3, 3, 1.52, 13, 1.8, 3, 2.02, 22, 2.6, 4, 3.4, 0)
		.key(LEFT_FORE_Y, 0, 0, 0.22, 0, 0.64, 2.3, 0.74, 2.3, 0.90, 0, 1.52, 0, 1.76, 1.7, 1.84, 1.7, 2.0, 0).hit(LEFT_FORE_Y, 0.90).hit(LEFT_FORE_Y, 2.0)
		.key(LEFT_FORE_Z, 0, 0, 0.22, 0, 0.90, 1.0, 1.52, 1.0, 2.0, 1.7, 3.8, 1.7)
		.key(LEFT_FORE_X, 0, 0, 0.22, 0, 0.90, 0.2, 3.8, 0.2)
		.key(LEFT_FORE_HELD, 0, 0, 0.2, 0, 0.4, 1, 2.6, 1, 2.7, 0)
		.key(RIGHT_FORE_Y, 0, 0, 0.90, 0, 1.22, 1.9, 1.32, 1.9, 1.50, 0).hit(RIGHT_FORE_Y, 1.50)
		.key(RIGHT_FORE_Z, 0, 0, 0.90, 0, 1.50, 1.4, 3.8, 1.4)
		.key(RIGHT_FORE_X, 0, 0, 0.90, 0, 1.50, -0.2, 3.8, -0.2)
		.key(RIGHT_FORE_HELD, 0, 0, 0.86, 0, 1.0, 1, 2.8, 1, 2.9, 0)
		.key(TAIL_YAW, 0, 0, 0.7, 6, 1.3, -6, 1.9, 5, 2.6, 0)
		.key(BREATH, 0, 0, 2.0, 0, 2.4, 1.2, 3.7, 0)
		.key(INTENT, 0, 0, 0.5, 0.4, 2.4, 0.4, 3.2, 0)
		.key(GO_AHEAD, 0, 0, 0.5, 0, 0.9, 0.5, 1.5, 1.1, 2.0, 1.7, 3.8, 1.7);
	public static final Clip STAMP_RIGHT = STAMP_LEFT.mirror("stamp_right");

	/** 甩首: the crown of horns laid along the salt and thrown up. */
	public static final Clip TOSS = new Clip("toss", 3.3F, false)
		.key(HEAD_Y, 0, 0, 0.62, -7.6, 0.82, -7.9, 1.0, -4.2, 1.18, 2.4, 1.5, 1.6, 2.6, -0.6, 3.2, 0)
		.key(HEAD_Z, 0, 0, 0.62, 1.2, 0.84, 2.4, 1.06, 2.2, 1.24, -0.6, 1.7, -1.6, 3.0, 0)
		.key(HEAD_X, 0, 0, 0.62, -1.4, 0.84, -0.9, 1.1, 1.0, 1.4, 1.2, 2.6, 0)
		.key(HEAD_PITCH, 0, 0, 0.62, 44, 0.84, 38, 1.04, -20, 1.2, -52, 1.6, -30, 2.7, 0)
		.key(HEAD_ROLL, 0, 0, 0.62, 10, 1.1, -14, 1.7, -4, 2.6, 0)
		.key(BOW_Y, 0, 0, 0.62, 1.0, 0.9, -0.6, 1.2, -1.5, 1.7, 0.6, 2.6, 0)
		.key(CHEST_PITCH, 0, 0, 0.62, 9, 0.84, 9, 1.08, -9, 1.5, -5, 2.6, 0)
		.key(RISE, 0, 0, 0.6, -1.3, 0.84, -1.3, 1.1, 0.4, 1.5, 0.1, 2.6, 0)
		.key(SURGE, 0, 0, 0.55, -0.5, 0.96, 0.7, 1.5, 0.2, 2.6, 0)
		.key(PELVIS_PITCH, 0, 0, 0.6, -2, 1.0, 4, 1.8, 0)
		.key(JAW, 0, 0, 0.9, 0, 1.2, 14, 1.7, 3, 2.4, 0)
		.key(LIDS, 0, 0, 0.7, 0.6, 1.1, 0.6, 1.5, 0)
		.key(TAIL_PITCH, 0, 0, 0.7, 7, 1.2, -8, 2.0, 0)
		.key(INTENT, 0, 0, 0.4, 0.9, 1.4, 1, 2.6, 0)
		.key(GO_AHEAD, 0, 0, 0.6, 0, 1.12, 1.3, 3.3, 1.3);

	/** 後腿蹬: the weight comes off the left hind leg, which is drawn up and driven out behind. */
	public static final Clip KICK_LEFT = new Clip("kick_left", 2.7F, false)
		.key(SWAY, 0, 0, 0.55, -0.6, 1.05, -0.5, 2.2, 0)
		.key(SURGE, 0, 0, 0.55, 0.45, 0.96, 0.65, 2.2, 0)
		.key(PELVIS_ROLL, 0, 0, 0.55, 7, 0.94, 11, 1.35, 4, 2.2, 0)
		.key(PELVIS_PITCH, 0, 0, 0.6, 3, 0.94, 8, 1.4, 1, 2.2, 0)
		.key(PELVIS_YAW, 0, 0, 0.62, 5, 0.94, -9, 1.5, -2, 2.2, 0)
		.key(HEAD_YAW, 0, 0, 0.5, 40, 1.0, 34, 1.8, 0)
		.key(HEAD_X, 0, 0, 0.5, 2.4, 1.0, 2.0, 1.9, 0)
		.key(HEAD_Y, 0, 0, 0.5, -1.4, 0.94, -2.4, 1.9, 0)
		.key(TAIL_YAW, 0, 0, 0.6, -16, 1.0, -22, 1.9, 0)
		.key(TAIL_PITCH, 0, 0, 0.7, 6, 1.4, 0)
		.key(LEFT_HIND_Y, 0, 0, 0.24, 0, 0.60, 1.7, 0.76, 1.8, 0.94, 1.7, 1.2, 1.1, 1.62, 0).hit(LEFT_HIND_Y, 1.62)
		.key(LEFT_HIND_Z, 0, 0, 0.24, 0, 0.68, 1.5, 0.94, -3.0, 1.2, -1.4, 1.62, -0.2, 2.7, -0.2)
		.key(LEFT_HIND_X, 0, 0, 0.24, 0, 0.94, 0.6, 1.62, 0.1, 2.7, 0.1)
		.key(LEFT_HIND_HELD, 0, 0, 0.22, 0, 0.4, 1, 1.9, 1, 2.0, 0);
	public static final Clip KICK_RIGHT = KICK_LEFT.mirror("kick_right");

	/** 回首咬: the neck carried back along its own left flank after whoever has gone round behind. */
	public static final Clip LOOK_BACK_LEFT = new Clip("look_back_left", 3.9F, false)
		.key(HEAD_X, 0, 0, 0.45, 4.6, 0.86, 7.4, 1.2, 7.0, 1.6, 6.8, 2.4, 6.0, 3.6, 0)
		.key(HEAD_Y, 0, 0, 0.45, -1.8, 0.86, -4.6, 1.2, -6.5, 2.4, -6.0, 3.6, 0)
		.key(HEAD_Z, 0, 0, 0.45, -3.0, 0.86, -7.6, 1.2, -10.0, 1.7, -9.0, 2.4, -7.6, 3.6, 0)
		.key(HEAD_YAW, 0, 0, 0.45, 40, 0.86, 105, 1.2, 60, 1.7, 90, 2.4, 80, 3.4, 0)
		.key(HEAD_AIM, 0, 0, 0.86, 0, 1.18, 1, 1.3, 1, 1.7, 0.2, 2.2, 0)
		.key(HEAD_ROLL, 0, 0, 0.8, -14, 1.2, 12, 2.0, 0)
		.key(BOW_X, 0, 0, 0.6, 2.0, 1.2, 1.8, 2.4, 1.0, 3.4, 0)
		.key(CHEST_YAW, 0, 0, 0.7, 20, 1.18, 27, 2.2, 16, 3.4, 0)
		.key(CHEST_ROLL, 0, 0, 0.7, 5, 1.18, -6, 2.4, 0)
		.key(PELVIS_YAW, 0, 0, 0.7, -10, 1.18, -14, 2.2, -6, 3.2, 0)
		.key(SWAY, 0, 0, 0.7, -0.5, 1.18, 0.4, 2.4, 0)
		.key(RISE, 0, 0, 0.8, -0.3, 1.2, -0.6, 2.4, -0.3, 3.4, 0)
		.key(JAW, 0, 0, 0.7, 10, 1.02, 38, 1.12, 36, 1.22, 1, 1.7, 0, 2.1, 9, 2.7, 0)
		.key(LIDS, 0, 0, 1.1, 0, 1.2, 0.8, 1.6, 0)
		.key(TAIL_YAW, 0, 0, 0.8, 20, 1.4, 14, 2.8, 0)
		.key(INTENT, 0, 0, 0.4, 0.8, 2.4, 1, 3.4, 0);
	public static final Clip LOOK_BACK_RIGHT = LOOK_BACK_LEFT.mirror("look_back_right");

	/** 伏腹: up on its toes for a moment, and then all of it let down at once on whoever is under it. */
	public static final Clip BELLY = new Clip("belly", 4.2F, false)
		.key(HEAVE, 0, 0, 0.55, 0.3, 0.96, 0.42, 1.24, -2.9, 1.45, -2.65, 2.3, -2.75, 3.4, -0.3, 4.0, 0)
		.key(SIT, 0, 0, 0.98, 0, 1.24, 0.7, 2.3, 0.7, 3.3, 0)
		.key(KNEEL, 0, 0, 0.98, 0, 1.24, 0.7, 2.3, 0.7, 3.2, 0)
		.key(CHEST_PITCH, 0, 0, 0.7, -3, 1.24, 3, 1.6, 0, 3.4, -2, 4.0, 0)
		.key(HEAD_Y, 0, 0, 0.7, 1.4, 1.05, 1.8, 1.4, -2.6, 2.3, -3.0, 3.4, -0.6, 4.1, 0)
		.key(HEAD_PITCH, 0, 0, 0.8, 24, 1.3, 6, 2.4, 12, 3.6, 0)
		.key(JAW, 0, 0, 1.0, 4, 1.26, 26, 1.7, 6, 2.2, 13, 3.0, 0)
		.key(LEFT_WING_RAISE, 0, 0, 0.9, 16, 1.3, -14, 2.4, 0)
		.key(RIGHT_WING_RAISE, 0, 0, 0.9, 16, 1.3, -14, 2.4, 0)
		.key(LEFT_WING_FOLD, 0, 0, 0.9, -0.12, 1.5, 0)
		.key(RIGHT_WING_FOLD, 0, 0, 0.9, -0.12, 1.5, 0)
		.key(TAIL_PITCH, 0, 0, 0.9, 6, 1.3, 10, 2.0, 0)
		.key(BREATH, 0, 0, 0.8, 1.6, 1.24, 0, 1.8, 1.6, 4.0, 0)
		.key(LIDS, 0, 0, 1.2, 0, 1.28, 1, 1.7, 0.3, 3.0, 0)
		.key(INTENT, 0, 0, 0.5, 0.5, 2.4, 0.6, 3.6, 0);

	private DragonGround() {
	}
}
