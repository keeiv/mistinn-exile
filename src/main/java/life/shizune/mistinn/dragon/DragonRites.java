package life.shizune.mistinn.dragon;

import static life.shizune.mistinn.living.Channel.BOW_X;
import static life.shizune.mistinn.living.Channel.BOW_Y;
import static life.shizune.mistinn.living.Channel.BREATH;
import static life.shizune.mistinn.living.Channel.CAGE;
import static life.shizune.mistinn.living.Channel.CHEST_PITCH;
import static life.shizune.mistinn.living.Channel.CHEST_ROLL;
import static life.shizune.mistinn.living.Channel.CHEST_YAW;
import static life.shizune.mistinn.living.Channel.CURL_PITCH;
import static life.shizune.mistinn.living.Channel.CURL_YAW;
import static life.shizune.mistinn.living.Channel.FIRE;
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
import static life.shizune.mistinn.living.Channel.LEFT_CLAW_HELD;
import static life.shizune.mistinn.living.Channel.LEFT_CLAW_X;
import static life.shizune.mistinn.living.Channel.LEFT_CLAW_Y;
import static life.shizune.mistinn.living.Channel.LEFT_CLAW_Z;
import static life.shizune.mistinn.living.Channel.LEFT_FORE_HELD;
import static life.shizune.mistinn.living.Channel.LEFT_FORE_X;
import static life.shizune.mistinn.living.Channel.LEFT_FORE_Y;
import static life.shizune.mistinn.living.Channel.LEFT_FORE_Z;
import static life.shizune.mistinn.living.Channel.LEFT_HIND_HELD;
import static life.shizune.mistinn.living.Channel.LEFT_HIND_Y;
import static life.shizune.mistinn.living.Channel.LEFT_HIND_Z;
import static life.shizune.mistinn.living.Channel.LEFT_WING_FAN;
import static life.shizune.mistinn.living.Channel.LEFT_WING_FOLD;
import static life.shizune.mistinn.living.Channel.LEFT_WING_RAISE;
import static life.shizune.mistinn.living.Channel.LEFT_WING_SWEEP;
import static life.shizune.mistinn.living.Channel.LEFT_WING_TWIST;
import static life.shizune.mistinn.living.Channel.LIDS;
import static life.shizune.mistinn.living.Channel.PELVIS_PITCH;
import static life.shizune.mistinn.living.Channel.PELVIS_YAW;
import static life.shizune.mistinn.living.Channel.REAR;
import static life.shizune.mistinn.living.Channel.RIGHT_CLAW_HELD;
import static life.shizune.mistinn.living.Channel.RIGHT_CLAW_X;
import static life.shizune.mistinn.living.Channel.RIGHT_CLAW_Y;
import static life.shizune.mistinn.living.Channel.RIGHT_CLAW_Z;
import static life.shizune.mistinn.living.Channel.RIGHT_FORE_HELD;
import static life.shizune.mistinn.living.Channel.RIGHT_FORE_X;
import static life.shizune.mistinn.living.Channel.RIGHT_FORE_Y;
import static life.shizune.mistinn.living.Channel.RIGHT_FORE_Z;
import static life.shizune.mistinn.living.Channel.RIGHT_WING_FAN;
import static life.shizune.mistinn.living.Channel.RIGHT_WING_FOLD;
import static life.shizune.mistinn.living.Channel.RIGHT_WING_RAISE;
import static life.shizune.mistinn.living.Channel.RIGHT_WING_SWEEP;
import static life.shizune.mistinn.living.Channel.RIGHT_WING_TWIST;
import static life.shizune.mistinn.living.Channel.RISE;
import static life.shizune.mistinn.living.Channel.SAILS;
import static life.shizune.mistinn.living.Channel.SURGE;
import static life.shizune.mistinn.living.Channel.SWAY;
import static life.shizune.mistinn.living.Channel.TAIL_BALANCE;
import static life.shizune.mistinn.living.Channel.TAIL_HELD;
import static life.shizune.mistinn.living.Channel.TAIL_PITCH;
import static life.shizune.mistinn.living.Channel.TAIL_YAW;
import static life.shizune.mistinn.living.Channel.THROAT;

import life.shizune.mistinn.living.Clip;

/** The three great things the white dragon does, what it does with its lamps, and its cries. */
public final class DragonRites {
	/**
	 * 俯首: shoulders let down, both wing claws set in the salt, and the longest two of its horns driven in with the mouth
	 * shut. What comes of it comes out of the ground. Then the ring goes round behind it, and it cannot get its horns out.
	 */
	public static final Clip BOW = new Clip("bow", 9.0F, false)
		.key(HEAVE, 0, 0, 1.0, -0.9, 2.2, -1.2, 2.55, -1.7, 3.8, -1.8, 5.8, -1.6, 6.1, -1.1, 6.35, -1.6, 7.2, -0.7, 8.2, -0.2, 9.0, 0)
		.key(RISE, 0, 0, 1.0, -1.1, 2.0, -0.9, 2.5, -2.0, 3.8, -2.1, 5.8, -2.0, 6.1, -1.3, 6.35, -1.9, 7.15, 0.2, 7.7, -0.2, 9.0, 0)
		.key(SURGE, 0, 0, 1.0, -0.8, 2.1, -1.1, 2.55, 0.7, 3.8, 0.9, 5.8, 0.8, 6.1, -0.2, 6.35, 0.4, 7.15, -1.4, 7.8, -0.5, 9.0, 0)
		.key(CHEST_PITCH, 0, 0, 1.0, 5, 2.0, 0, 2.55, 11, 3.8, 12, 5.8, 11, 6.1, 5, 6.35, 9, 7.15, -8, 7.8, 0)
		.key(PELVIS_PITCH, 0, 0, 1.0, -2, 2.55, 5, 5.8, 5, 7.0, 0)
		.key(KNEEL, 0, 0, 1.4, 0.15, 2.6, 0.4, 5.8, 0.4, 7.0, 0)
		.key(HEAD_Y, 0, 0, 0.9, -1.6, 2.05, 4.6, 2.3, 3.0, 2.52, -3.2, 3.8, -3.6, 5.8, -3.5, 6.1, -3.1, 6.35, -3.6, 6.8, -3.3, 7.05, -0.6, 7.35, 1.6, 8.0, -0.6, 9.0, 0)
		.key(HEAD_Z, 0, 0, 0.9, -1.0, 2.05, -3.0, 2.3, -1.6, 2.52, -0.2, 3.8, -0.4, 5.8, -0.4, 6.35, -0.4, 7.05, -1.6, 7.4, -2.2, 9.0, 0)
		.key(HEAD_PITCH, 0, 0, 0.9, 20, 2.05, 44, 2.3, 84, 2.52, 142, 2.62, 150, 3.8, 152, 5.8, 151, 6.1, 145, 6.35, 152, 6.8, 150, 7.05, 116, 7.4, 4, 8.0, 12, 9.0, 0)
		.key(HEAD_ROLL, 0, 0, 5.7, 0, 5.95, -9, 6.15, 10, 6.4, 0, 6.8, 8, 7.05, -10, 7.4, 6, 8.0, 0)
		.key(HEAD_YAW, 0, 0, 5.7, 0, 5.95, 7, 6.2, -7, 6.45, 0, 7.4, 0, 7.65, -9, 7.9, 8, 8.2, 0)
		.key(BOW_Y, 0, 0, 1.0, 0.6, 2.05, 1.4, 2.55, 1.2, 5.8, 1.1, 7.4, -0.4, 8.2, 0)
		.key(JAW, 0, 0, 2.0, -1, 7.1, -1, 7.4, 22, 7.9, 6, 8.4, 11, 9.0, 0)
		.key(LIDS, 0, 0, 1.6, 0, 2.3, 0.6, 2.6, 1, 3.7, 1, 4.0, 0.2, 5.8, 0.5, 7.2, 0.8, 7.6, 0)
		.key(CAGE, 0, 0, 1.2, 0.2, 3.7, 0.9, 4.2, 0.4, 6.0, 0.5, 8.0, 0)
		.key(FIRE, 0, 0, 1.2, 0.5, 3.75, 2.2, 4.3, 0.6, 6.0, -0.3, 9.0, 0)
		.key(SAILS, 0, 0, 1.4, 0.2, 3.75, 1.3, 4.6, 0.3, 6.5, 0)
		.key(THROAT, 0, 1, 1.4, 1, 2.6, 0.45, 3.8, 0, 9.0, 0)
		.key(LEFT_CLAW_X, 0, 4.6, 0.9, 5.0, 9.0, 5.0)
		.key(LEFT_CLAW_Y, 0, 3.0, 0.8, 2.6, 1.15, 0, 9.0, 0)
		.key(LEFT_CLAW_Z, 0, 2.0, 0.9, 5.4, 9.0, 5.4)
		.key(LEFT_CLAW_HELD, 0, 0, 0.4, 0, 1.1, 1, 7.3, 1, 7.9, 0)
		.key(RIGHT_CLAW_X, 0, -4.6, 0.9, -5.2, 9.0, -5.2)
		.key(RIGHT_CLAW_Y, 0, 3.0, 1.0, 2.6, 1.4, 0, 9.0, 0)
		.key(RIGHT_CLAW_Z, 0, 2.0, 1.1, 4.8, 9.0, 4.8)
		.key(RIGHT_CLAW_HELD, 0, 0, 0.6, 0, 1.35, 1, 7.2, 1, 7.8, 0)
		.key(LEFT_WING_FOLD, 0, 0, 1.1, -0.3, 7.0, -0.3, 8.0, 0)
		.key(RIGHT_WING_FOLD, 0, 0, 1.3, -0.3, 7.0, -0.3, 8.0, 0)
		.key(TAIL_YAW, 0, 0, 1.4, 5, 3.6, 12, 4.55, 38, 4.9, 34, 5.35, -40, 5.8, -26, 6.6, -6, 7.6, 0)
		.key(CURL_YAW, 0, 0, 3.6, 0.8, 4.6, 6.0, 4.92, 5.0, 5.35, -4.5, 5.9, -2.0, 7.0, 0)
		.key(TAIL_PITCH, 0, 0, 2.4, 4, 4.5, 5, 5.0, -3, 5.6, 0, 7.1, 8, 7.8, 0)
		.key(TAIL_HELD, 0, 0, 3.8, 0.15, 4.5, 0.5, 5.4, 0.45, 6.2, 0)
		.key(BREATH, 0, 0, 1.4, 2.0, 2.5, 3.0, 3.8, -0.5, 5.0, 1.2, 8.0, 1.8, 9.0, 0.5)
		.key(LEFT_HIND_Z, 0, 0, 6.55, 0, 6.95, -1.5, 9.0, -1.5)
		.key(LEFT_HIND_Y, 0, 0, 6.55, 0, 6.76, 0.7, 6.98, 0).hit(LEFT_HIND_Y, 6.98)
		.key(LEFT_HIND_HELD, 0, 0, 6.5, 0, 6.65, 1, 8.6, 1, 8.75, 0)
		.key(LEFT_FORE_Z, 0, 0, 2.10, 0, 2.50, 2.5, 6.90, 2.5, 7.35, 0)
		.key(LEFT_FORE_X, 0, 0, 2.10, 0, 2.50, 0.5, 6.90, 0.5, 7.35, 0)
		.key(LEFT_FORE_Y, 0, 0, 2.10, 0, 2.30, 0.55, 2.50, 0, 6.90, 0, 7.12, 0.8, 7.35, 0).hit(LEFT_FORE_Y, 2.50).hit(LEFT_FORE_Y, 7.35)
		.key(LEFT_FORE_HELD, 0, 0, 2.05, 0, 2.17, 1, 7.45, 1, 7.65, 0)
		.key(RIGHT_FORE_Z, 0, 0, 2.17, 0, 2.57, 2.5, 6.97, 2.5, 7.42, 0)
		.key(RIGHT_FORE_X, 0, 0, 2.17, 0, 2.57, -0.45, 6.97, -0.45, 7.42, 0)
		.key(RIGHT_FORE_Y, 0, 0, 2.17, 0, 2.37, 0.55, 2.57, 0, 6.97, 0, 7.19, 0.8, 7.42, 0).hit(RIGHT_FORE_Y, 2.57).hit(RIGHT_FORE_Y, 7.42)
		.key(RIGHT_FORE_HELD, 0, 0, 2.12, 0, 2.24, 1, 7.52, 1, 7.72, 0)
		.key(INTENT, 0, 0, 0.5, 0.2, 2.0, 0.6, 2.5, 1, 7.2, 1, 8.4, 0)
		.key(GO_AHEAD, 0, 0, 6.6, 0, 7.2, -1.7, 9.0, -1.7);

	/** 俯首 with its horns broken off: the claws of both wings go in instead, and the head goes down between them. */
	public static final Clip BOW_CLAWS = new Clip("bow_claws", 8.0F, false)
		.key(HEAVE, 0, 0, 1.0, -0.6, 2.0, 0.1, 2.5, -1.6, 3.8, -1.7, 5.7, -1.5, 6.5, -0.5, 8.0, 0)
		.key(RISE, 0, 0, 1.0, -0.6, 2.0, 0.1, 2.5, -1.8, 3.8, -2.0, 5.7, -1.8, 6.6, -0.2, 8.0, 0)
		.key(SURGE, 0, 0, 1.2, -1.0, 2.0, -1.2, 2.5, 0.7, 5.7, 0.6, 6.5, -0.6, 8.0, 0)
		.key(CHEST_PITCH, 0, 0, 2.0, -5, 2.5, 10, 5.7, 9, 6.6, -3, 7.6, 0)
		.key(KNEEL, 0, 0, 2.0, 0, 2.6, 0.35, 5.7, 0.35, 6.6, 0)
		.key(HEAD_Y, 0, 0, 1.0, -1.6, 2.0, 0.9, 2.55, -6.0, 3.8, -6.6, 5.7, -6.2, 6.6, -2.0, 8.0, 0)
		.key(HEAD_Z, 0, 0, 2.0, -1.5, 2.55, 0.2, 5.7, 0, 8.0, 0)
		.key(HEAD_PITCH, 0, 0, 2.0, 0, 2.6, 42, 3.8, 50, 5.7, 44, 6.7, 8, 8.0, 0)
		.key(BOW_Y, 0, 0, 2.0, 0.8, 2.6, 0.2, 7.0, 0)
		.key(JAW, 0, 0, 1.8, 2, 2.2, 14, 2.6, -1, 5.8, 0, 6.6, 16, 7.4, 4, 8.0, 0)
		.key(LIDS, 0, 0, 2.4, 0, 2.7, 0.9, 3.8, 0.8, 4.4, 0.1, 6.0, 0)
		.key(CAGE, 0, 0, 1.2, 0.2, 3.7, 1, 4.2, 0.5, 7.0, 0)
		.key(FIRE, 0, 0, 1.2, 0.5, 3.75, 2.2, 4.3, 0.6, 6.0, -0.3, 8.0, 0)
		.key(SAILS, 0, 0, 1.4, 0.4, 3.75, 1.5, 4.8, 0.3, 6.5, 0)
		.key(THROAT, 0, 1, 1.4, 1, 2.6, 0.45, 3.8, 0, 8.0, 0)
		.key(LEFT_CLAW_X, 0, 6.0, 2.0, 7.4, 2.45, 5.2, 8.0, 5.2)
		.key(LEFT_CLAW_Y, 0, 4.0, 2.0, 8.0, 2.45, 0, 8.0, 0)
		.key(LEFT_CLAW_Z, 0, 1.0, 2.0, 2.4, 2.45, 6.6, 8.0, 6.6)
		.key(LEFT_CLAW_HELD, 0, 0, 0.8, 0, 1.6, 1, 5.8, 1, 6.4, 0)
		.key(RIGHT_CLAW_X, 0, -6.0, 2.05, -7.4, 2.5, -5.2, 8.0, -5.2)
		.key(RIGHT_CLAW_Y, 0, 4.0, 2.05, 8.0, 2.5, 0, 8.0, 0)
		.key(RIGHT_CLAW_Z, 0, 1.0, 2.05, 2.4, 2.5, 6.6, 8.0, 6.6)
		.key(RIGHT_CLAW_HELD, 0, 0, 0.8, 0, 1.6, 1, 6.0, 1, 6.6, 0)
		.key(LEFT_WING_FOLD, 0, 0, 1.8, -0.6, 2.6, -0.3, 6.0, -0.3, 7.0, 0)
		.key(RIGHT_WING_FOLD, 0, 0, 1.8, -0.6, 2.6, -0.3, 6.2, -0.3, 7.2, 0)
		.key(TAIL_YAW, 0, 0, 3.6, 12, 4.55, 38, 4.9, 34, 5.35, -40, 5.8, -26, 6.6, -6, 7.6, 0)
		.key(CURL_YAW, 0, 0, 3.6, 0.8, 4.6, 6.0, 4.92, 5.0, 5.35, -4.5, 5.9, -2.0, 7.0, 0)
		.key(TAIL_HELD, 0, 0, 3.8, 0.15, 4.5, 0.5, 5.4, 0.45, 6.2, 0)
		.key(BREATH, 0, 0, 1.6, 2.6, 2.5, 3.0, 3.8, -0.5, 5.0, 1.4, 8.0, 0.4)
		.key(LEFT_FORE_Z, 0, 0, 1.96, 0, 2.34, 2.5, 6.00, 2.5, 6.45, 0)
		.key(LEFT_FORE_X, 0, 0, 1.96, 0, 2.34, 0.5, 6.00, 0.5, 6.45, 0)
		.key(LEFT_FORE_Y, 0, 0, 1.96, 0, 2.15, 0.55, 2.34, 0, 6.00, 0, 6.22, 0.8, 6.45, 0).hit(LEFT_FORE_Y, 2.34).hit(LEFT_FORE_Y, 6.45)
		.key(LEFT_FORE_HELD, 0, 0, 1.91, 0, 2.03, 1, 6.55, 1, 6.75, 0)
		.key(RIGHT_FORE_Z, 0, 0, 2.03, 0, 2.41, 2.5, 6.07, 2.5, 6.52, 0)
		.key(RIGHT_FORE_X, 0, 0, 2.03, 0, 2.41, -0.45, 6.07, -0.45, 6.52, 0)
		.key(RIGHT_FORE_Y, 0, 0, 2.03, 0, 2.22, 0.55, 2.41, 0, 6.07, 0, 6.29, 0.8, 6.52, 0).hit(RIGHT_FORE_Y, 2.41).hit(RIGHT_FORE_Y, 6.52)
		.key(RIGHT_FORE_HELD, 0, 0, 1.98, 0, 2.10, 1, 6.62, 1, 6.82, 0)
		.key(INTENT, 0, 0, 0.5, 0.2, 2.0, 0.7, 2.5, 1, 5.8, 1, 7.4, 0);

	/** 照海: the head carried high and stopped in three places, its throat a lamp; what it has looked on burns after it looks away. */
	public static final Clip LIGHT_LEFT = new Clip("light_left", 8.2F, false)
		.key(HEAD_YAW, 0, 0, 0.9, 40, 1.1, 42, 2.3, 42, 2.8, -40, 4.0, -40, 4.5, 2, 5.7, 2, 6.4, 0)
		.key(HEAD_X, 0, 0, 0.9, 2.6, 2.3, 2.6, 2.8, -2.6, 4.0, -2.6, 4.5, 0, 6.4, 0)
		.key(HEAD_Y, 0, 0, 0.35, -1.5, 0.95, 6.6, 2.3, 6.0, 2.55, 7.0, 2.85, 6.2, 4.0, 5.8, 4.25, 6.9, 4.55, 5.8, 5.7, 5.2, 6.4, -3.0, 7.4, -2.6, 8.2, 0)
		.key(HEAD_Z, 0, 0, 0.9, -1.8, 5.7, -1.4, 6.4, 0, 8.2, 0)
		.key(HEAD_PITCH, 0, 0, 0.9, 16, 1.1, 20, 2.3, 26, 2.55, 6, 2.8, 20, 4.0, 26, 4.25, 6, 4.5, 20, 5.7, 28, 6.4, 8, 7.8, 0)
		.key(HEAD_ROLL, 0, 0, 0.9, -7, 2.3, -6, 2.8, 7, 4.0, 6, 4.5, 0)
		.key(CHEST_YAW, 0, 0, 1.0, 9, 2.3, 9, 2.9, -9, 4.0, -9, 4.6, 0)
		.key(CHEST_PITCH, 0, 0, 1.0, -5, 5.7, -5, 6.6, 3, 7.8, 0)
		.key(RISE, 0, 0, 1.0, 0, 5.7, 0, 6.5, -0.7, 7.9, 0)
		.key(SURGE, 0, 0, 1.0, -0.6, 5.7, -0.5, 6.5, 0.2, 7.9, 0)
		.key(BOW_X, 0, 0, 2.5, -0.5, 2.8, 0.6, 4.2, 0.5, 4.5, 0, 6.0, 0)
		.key(JAW, 0, 0, 0.8, 5, 1.05, 32, 2.25, 30, 2.5, 12, 2.8, 32, 3.95, 30, 4.2, 12, 4.5, 34, 5.7, 32, 6.1, 4, 6.8, 13, 7.8, 0)
		.key(THROAT, 0, 0, 1.0, 1, 5.7, 1, 6.1, 0)
		.key(FIRE, 0, 0, 1.0, 1.4, 5.7, 1.2, 6.3, -0.4, 8.2, 0)
		.key(CAGE, 0, 0, 1.0, 0.5, 5.7, 0.4, 6.6, 0)
		.key(SAILS, 0, 0, 1.0, 0.6, 5.7, 0.4, 6.6, 0)
		.key(BREATH, 0, 0, 0.9, 2.2, 5.6, -1.0, 6.5, 2.0, 8.0, 0.3)
		.key(LEFT_WING_RAISE, 0, 0, 1.0, 12, 5.7, 10, 6.6, -4, 7.8, 0)
		.key(RIGHT_WING_RAISE, 0, 0, 1.0, 12, 5.7, 10, 6.6, -4, 7.8, 0)
		.key(LEFT_WING_FOLD, 0, 0, 1.0, -0.14, 5.7, -0.12, 6.6, 0)
		.key(RIGHT_WING_FOLD, 0, 0, 1.0, -0.14, 5.7, -0.12, 6.6, 0)
		.key(TAIL_YAW, 0, 0, 1.0, 12, 2.4, 12, 3.0, -12, 4.0, -12, 4.7, 0)
		.key(INTENT, 0, 0, 0.7, 1, 5.8, 1, 7.0, 0);
	public static final Clip LIGHT_RIGHT = LIGHT_LEFT.mirror("light_right");

	/** 關門: up on its hocks with both wings out, and the two of them brought together before its breast like leaves of a gate. */
	public static final Clip GATE = new Clip("gate", 5.4F, false)
		.key(HEAVE, 0, 0, 0.4, -0.7, 1.0, 0.2, 2.2, 0.2, 2.9, -0.6, 4.2, 0)
		.key(REAR, 0, 0, 0.35, -3, 1.0, 40, 1.4, 48, 1.9, 22, 2.36, 11.5, 3.05, -3, 3.5, 0)
		.key(SURGE, 0, 0, 0.4, -0.4, 1.0, -1.1, 1.4, -1.2, 2.2, 0.2, 2.95, 1.0, 4.4, 0)
		.key(CHEST_PITCH, 0, 0, 1.0, -7, 1.4, -9, 2.15, 10, 2.9, 4, 4.0, 0)
		.key(RISE, 0, 0, 2.2, 0, 2.95, -1.2, 3.6, -0.7, 4.6, 0)
		.key(LEFT_WING_FOLD, 0, 0, 0.45, -0.2, 1.05, -0.92, 1.4, -0.92, 1.65, -0.94, 1.9, -0.94, 2.2, -0.84, 2.36, -0.67, 3.1, -0.5, 4.0, 0)
		.key(RIGHT_WING_FOLD, 0, 0, 0.45, -0.2, 1.05, -0.92, 1.4, -0.92, 1.65, -0.94, 1.9, -0.94, 2.2, -0.84, 2.36, -0.67, 3.1, -0.5, 4.0, 0)
		.key(LEFT_WING_RAISE, 0, 0, 0.6, -30, 1.1, -50, 1.4, -52, 1.65, -110, 2.36, -110, 3.0, -10, 3.8, 0)
		.key(RIGHT_WING_RAISE, 0, 0, 0.6, -30, 1.1, -50, 1.4, -52, 1.65, -110, 2.36, -110, 3.0, -10, 3.8, 0)
		.key(LEFT_WING_SWEEP, 0, 0, 0.6, 18, 1.1, 25, 1.4, 26, 1.65, 4, 1.9, -25.5, 2.2, -80, 2.36, -91, 2.9, -40, 3.8, 0)
		.key(RIGHT_WING_SWEEP, 0, 0, 0.6, 18, 1.1, 25, 1.4, 26, 1.65, 4, 1.9, -25.5, 2.2, -80, 2.36, -91, 2.9, -40, 3.8, 0)
		.key(LEFT_WING_TWIST, 0, 0, 1.0, 10, 1.4, 14, 1.65, -15, 1.9, 25, 2.2, 39, 2.36, 29.5, 3.1, 10, 3.8, 0)
		.key(RIGHT_WING_TWIST, 0, 0, 1.0, 10, 1.4, 14, 1.65, -15, 1.9, 25, 2.2, 39, 2.36, 29.5, 3.1, 10, 3.8, 0)
		.key(LEFT_WING_FAN, 0, 0, 1.0, 0.8, 1.4, 0.7, 1.65, 0.44, 1.9, 0, 2.2, 0.44, 2.36, 0.94, 3.1, 0.2, 3.8, 0)
		.key(RIGHT_WING_FAN, 0, 0, 1.0, 0.8, 1.4, 0.7, 1.65, 0.44, 1.9, 0, 2.2, 0.44, 2.36, 0.94, 3.1, 0.2, 3.8, 0)
		.key(SAILS, 0, 0, 0.6, 0.3, 1.35, 1.5, 2.2, 1.2, 3.0, 0)
		.key(CAGE, 0, 0, 1.35, 0.7, 2.2, 0.3, 3.0, 0)
		.key(FIRE, 0, 0, 1.35, 1.2, 2.2, 0.8, 3.2, 0)
		.key(HEAD_Y, 0, 0, 0.4, -2.0, 1.1, 0.6, 1.5, 0.8, 2.2, -2.4, 3.0, -5.2, 3.8, -4.2, 5.2, 0)
		.key(HEAD_Z, 0, 0, 1.4, -1.0, 2.2, -0.6, 3.0, 0, 5.0, 0)
		.key(HEAD_PITCH, 0, 0, 1.4, 34, 2.2, 44, 3.0, 8, 4.4, 0)
		.key(JAW, 0, 0, 0.9, 4, 1.4, 26, 2.1, 22, 2.6, 3, 3.2, 12, 4.2, 0)
		.key(TAIL_PITCH, 0, 0, 1.2, -6, 2.8, 7, 3.6, 0)
		.key(BREATH, 0, 0, 1.2, 2.6, 2.2, 0, 3.4, 1.8, 5.2, 0.2)
		.key(LEFT_FORE_HELD, 0, 0, 2.5, 0, 2.7, 1, 3.8, 1, 4.0, 0)
		.key(RIGHT_FORE_HELD, 0, 0, 2.5, 0, 2.7, 1, 4.1, 1, 4.3, 0)
		.key(LEFT_FORE_Z, 0, 0, 2.4, 0.7, 5.4, 0.7)
		.key(RIGHT_FORE_Z, 0, 0, 2.4, 0.3, 5.4, 0.3)
		.key(INTENT, 0, 0, 0.7, 0.8, 2.2, 1, 3.0, 0.4, 4.4, 0)
		.key(GO_AHEAD, 0, 0, 2.2, 0, 2.95, 2.0, 5.4, 2.0);

	/** 吼: the forelegs braced, drawn back like a bow, and the neck let go forward along the salt. The bell in it breaks off once. */
	public static final Clip ROAR = new Clip("roar", 7.2F, false)
		.key(SURGE, 0, 0, 0.56, -0.72, 0.84, -1.22, 1.23, 1.02, 1.75, -0.15, 2.38, 0.43, 3.48, 0.28, 3.85, -0.22, 4.16, 0.83, 4.65, 0.25, 5.42, 0.4, 6.6, 0)
		.key(HEAVE, 0, 0, 0.45, -0.35, 0.84, -0.12, 1.2, -0.96, 1.8, -0.60, 2.45, -0.84, 3.65, -0.72, 4.15, -0.96, 4.75, -0.72, 5.4, -0.81, 6.6, 0)
		.key(RISE, 0, 0, 0.8, 0.38, 1.18, -1.34, 1.72, -0.65, 2.55, -1.03, 3.65, -0.94, 3.95, -0.68, 4.22, -1.3, 4.8, -0.9, 5.4, -1.05, 6.6, 0)
		.key(CHEST_PITCH, 0, 0, 0.8, -7, 1.22, 9, 1.65, 2.4, 2.3, 6, 3.7, 5.2, 3.94, 1, 4.17, 9, 4.63, 4, 5.4, 6, 6.6, 0)
		.key(HEAD_Y, 0, 0, 0.8, 0.8, 1.25, -4.4, 3.7, -4.0, 3.9, -3.4, 4.2, -5.2, 5.4, -4.8, 6.8, 0)
		.key(HEAD_Z, 0, 0, 0.8, -3.0, 1.26, 1.5, 1.77, -0.1, 2.3, 0.85, 3.7, 0.9, 3.93, -0.3, 4.24, 1.5, 4.78, 0.45, 5.4, 0.94, 6.8, 0)
		.key(HEAD_PITCH, 0, 0, 0.8, 34, 1.2, -5, 3.7, -9, 4.2, 0, 5.4, 4, 6.6, 0)
		.key(HEAD_YAW, 0, 0, 1.3, -6, 2.4, 8, 3.7, -4, 4.4, 5, 5.4, 0)
		.key(BOW_Y, 0, 0, 0.8, 1.3, 1.25, -0.3, 5.4, 0, 6.6, 0)
		.key(JAW, 0, 0, 0.8, 0, 1.12, 30, 1.4, 44, 3.6, 40, 3.86, 9, 4.05, 46, 5.3, 34, 5.7, 5, 6.4, 0)
		.key(LIDS, 0, 0, 0.7, 0.9, 1.2, 0.3, 3.6, 0.5, 5.4, 0.2, 6.4, 0)
		.key(CAGE, 0, 0, 0.8, 0.6, 1.3, 1, 5.3, 0.9, 6.5, 0)
		.key(FIRE, 0, 0, 0.8, 0.6, 1.3, 1.6, 3.7, 1.4, 3.9, -0.5, 4.1, 1.8, 5.4, 1.0, 6.8, 0)
		.key(THROAT, 0, 0, 0.8, 0.2, 1.2, 1, 5.3, 1, 5.7, 0)
		.key(SAILS, 0, 0, 0.8, 0.2, 1.3, 1, 5.3, 0.8, 6.4, 0)
		.key(BREATH, 0, 0, 0.8, 3.4, 5.4, -1.6, 6.4, 1.6, 7.2, 0.4)
		.key(LEFT_WING_RAISE, 0, 0, 0.8, -6, 1.38, 30, 1.97, 17, 2.52, 24, 3.84, 17, 4.33, 27, 4.87, 16, 5.42, 18, 6.62, 0)
		.key(RIGHT_WING_RAISE, 0, 0, 0.82, -5, 1.47, 28, 2.08, 16, 2.65, 23, 3.9, 16, 4.24, 26, 4.8, 17, 5.5, 19, 6.74, 0)
		.key(LEFT_WING_FOLD, 0, 0, 0.88, 0.03, 1.48, -0.39, 2.05, -0.26, 2.68, -0.3, 3.8, -0.24, 4.39, -0.37, 5.25, -0.25, 6.68, 0)
		.key(RIGHT_WING_FOLD, 0, 0, 0.88, 0.03, 1.58, -0.38, 2.17, -0.25, 2.8, -0.29, 3.91, -0.24, 4.32, -0.36, 5.3, -0.26, 6.76, 0)
		.key(TAIL_PITCH, 0, 2.1, 0.88, 1.4, 1.64, 3.1, 2.3, 7.2, 3.6, 0.8, 4.2, 0)
		.key(CURL_PITCH, 0, 0, 0.95, -0.1, 2.0, 0.06, 3.2, 0)
		.key(LEFT_FORE_X, 0, 0, 0.4, 0, 0.9, 0.5, 7.2, 0.5)
		.key(LEFT_FORE_Y, 0, 0, 0.4, 0, 0.66, 0.6, 0.92, 0).hit(LEFT_FORE_Y, 0.92)
		.key(LEFT_FORE_Z, 0, 0, 0.4, 0, 0.9, 0.8, 7.2, 0.8)
		.key(LEFT_FORE_HELD, 0, 0, 0.36, 0, 0.5, 1, 5.8, 1, 5.95, 0)
		.key(CHEST_ROLL, 0, 0, 0.7, -3, 1.06, 3.8, 1.4, -1.5, 2, 0.8, 3.7, 0, 4.15, -2.5, 4.85, 0.8, 5.6, 0)
		.key(TAIL_BALANCE, 0, 0.96, 5.8, 0.96, 7.2, 0)
		.key(TAIL_YAW, 0, 0, 0.92, -4.0, 1.85, 6.2, 3.25, 2, 4.8, -2.0, 6.6, 0)
		.key(INTENT, 0, 0, 0.7, 0.8, 5.4, 0.9, 6.6, 0);

	/** 吼 in the thick of it: shorter, thrown out over one shoulder. */
	public static final Clip CRY = new Clip("cry", 2.6F, false)
		.key(HEAD_Y, 0, 0, 0.4, -1.4, 0.75, 0.5, 1.7, 0.1, 2.5, 0)
		.key(HEAD_Z, 0, 0, 0.4, -1.8, 0.75, 0.7, 1.7, 0.4, 2.5, 0)
		.key(HEAD_PITCH, 0, 0, 0.4, 22, 0.75, -16, 1.7, -10, 2.5, 0)
		.key(HEAD_ROLL, 0, 0, 0.7, 11, 1.7, 5, 2.4, 0)
		.key(CHEST_PITCH, 0, 0, 0.4, 4, 0.75, -5, 1.7, -2, 2.4, 0)
		.key(SURGE, 0, 0, 0.4, -0.5, 0.75, 0.3, 2.3, 0)
		.key(JAW, 0, 0, 0.5, 2, 0.74, 38, 1.6, 30, 1.9, 4, 2.4, 0)
		.key(CAGE, 0, 0, 0.7, 0.7, 1.7, 0.4, 2.4, 0)
		.key(FIRE, 0, 0, 0.7, 1.1, 1.7, 0.6, 2.5, 0)
		.key(THROAT, 0, 0, 0.7, 0.8, 1.6, 0.6, 2.0, 0)
		.key(SAILS, 0, 0, 0.7, 0.6, 2.2, 0)
		.key(LEFT_WING_RAISE, 0, 0, 0.7, 14, 1.7, 8, 2.4, 0)
		.key(RIGHT_WING_RAISE, 0, 0, 0.7, 14, 1.7, 8, 2.4, 0)
		.key(BREATH, 0, 0, 0.5, 2.0, 1.6, -0.6, 2.2, 1.4, 2.6, 0.5)
		.key(TAIL_PITCH, 0, 0, 0.8, 9, 1.8, 2, 2.4, 0)
		.key(INTENT, 0, 0, 0.5, 0.6, 1.8, 0.5, 2.5, 0);

	/** 撿燈: the head put down to a lost lamp, turned over on its side to get under it, and the lamp taken up with great care. */
	public static final Clip TAKE_LAMP = new Clip("take_lamp", 2.4F, false)
		.key(HEAD_AIM, 0, 0, 0.75, 0.94, 1.15, 0.96, 1.5, 0.3, 1.9, 0)
		.key(HEAD_Y, 0, 0, 0.75, -0.4, 1.15, -0.5, 1.6, -3.0, 2.3, 0)
		.key(HEAD_ROLL, 0, 0, 0.75, 26, 1.1, 30, 1.6, 6, 2.2, 0)
		.key(HEAD_PITCH, 0, 0, 0.8, 8, 1.5, -6, 2.2, 0)
		.key(RISE, 0, 0, 0.75, -1.1, 1.15, -1.2, 1.8, -0.3, 2.4, 0)
		.key(CHEST_PITCH, 0, 0, 0.75, 6, 1.15, 6, 1.8, 0)
		.key(JAW, 0, 0, 0.6, 14, 0.95, 20, 1.12, 5, 1.8, 6, 2.4, 6)
		.key(LIDS, 0, 0, 0.7, 0.4, 1.2, 0.5, 1.7, 0)
		.key(FIRE, 0, 0, 1.1, 0.4, 1.8, 0.6, 2.4, 0)
		.key(INTENT, 0, 0, 0.5, 1, 1.3, 1, 2.0, 0.2, 2.4, 0);

	/** 銜燈橫甩: with the lamp in its teeth, wound back to its left and let go across. */
	public static final Clip SLING_LEFT = new Clip("sling_left", 2.9F, false)
		.key(HEAD_X, 0, 0, 0.62, 5.2, 0.84, 4.6, 1.12, -3.0, 1.5, -3.6, 2.6, 0)
		.key(HEAD_Y, 0, 0, 0.62, -2.6, 0.84, -2.8, 1.12, -2.4, 1.7, -4.0, 2.7, 0)
		.key(HEAD_Z, 0, 0, 0.62, -2.6, 0.84, -1.6, 1.12, 1.0, 1.6, 0, 2.7, 0)
		.key(HEAD_YAW, 0, 0, 0.62, 74, 0.84, 62, 1.12, -44, 1.5, -40, 2.4, 0)
		.key(HEAD_ROLL, 0, 0, 0.62, -20, 0.9, -10, 1.15, 24, 1.8, 4, 2.4, 0)
		.key(BOW_X, 0, 0, 0.62, 1.7, 0.95, 1.2, 1.2, -1.4, 2.2, 0)
		.key(CHEST_YAW, 0, 0, 0.62, 15, 0.9, 6, 1.15, -13, 2.2, 0)
		.key(PELVIS_YAW, 0, 0, 0.6, -5, 1.0, 6, 2.0, 0)
		.key(CHEST_ROLL, 0, 0, 0.62, -5, 1.12, 7, 2.0, 0)
		.key(SWAY, 0, 0, 0.62, 0.5, 1.12, -0.6, 2.2, 0)
		.key(JAW, 0, 6, 0.8, 5, 1.0, 4, 1.10, 28, 1.5, 6, 2.2, 0)
		.key(FIRE, 0, 0.4, 0.8, 1.1, 1.2, 0, 2.6, 0)
		.key(LIDS, 0, 0, 1.0, 0.6, 1.3, 0, 2.6, 0)
		.key(TAIL_YAW, 0, 0, 0.7, -14, 1.2, 20, 2.2, 0)
		.key(INTENT, 0, 0, 0.4, 0.8, 1.4, 1, 2.4, 0);
	public static final Clip SLING_RIGHT = SLING_LEFT.mirror("sling_right");

	/** 吸燈: the breast opened and the whole of its breath drawn in, and whatever burns on the ground drawn with it. */
	public static final Clip DRAW_IN = new Clip("draw_in", 5.0F, false)
		.key(CAGE, 0, 0, 0.9, 1, 3.3, 1, 3.8, 0.1, 4.6, 0)
		.key(FIRE, 0, 0, 1.0, -0.4, 3.2, 1.6, 3.7, 0.8, 5.0, 0)
		.key(THROAT, 0, 0, 1.0, 1, 3.3, 0, 5.0, 0)
		.key(BREATH, 0, 0, 0.9, 1.0, 3.3, 3.8, 3.9, -0.8, 4.8, 0.4)
		.key(HEAD_Y, 0, 0, 0.9, -3.6, 3.2, -2.8, 3.8, 0.4, 4.8, 0)
		.key(HEAD_Z, 0, 0, 0.9, 0.9, 3.2, -0.8, 3.8, -1.4, 4.8, 0)
		.key(HEAD_YAW, 0, 0, 1.0, -16, 2.1, 18, 3.2, -8, 4.0, 0)
		.key(HEAD_PITCH, 0, 0, 0.9, 6, 3.2, 10, 3.8, 34, 4.8, 0)
		.key(JAW, 0, 0, 0.9, 22, 3.2, 18, 3.5, -1, 4.3, 4, 5.0, 0)
		.key(RISE, 0, 0, 0.9, -0.8, 3.2, -0.2, 3.8, 0.2, 4.8, 0)
		.key(CHEST_PITCH, 0, 0, 0.9, -3, 3.2, -8, 3.9, 0)
		.key(LEFT_WING_RAISE, 0, 0, 0.9, 18, 3.2, 24, 3.9, -4, 4.8, 0)
		.key(RIGHT_WING_RAISE, 0, 0, 0.9, 18, 3.2, 24, 3.9, -4, 4.8, 0)
		.key(LEFT_WING_FOLD, 0, 0, 0.9, -0.3, 3.2, -0.36, 4.0, 0)
		.key(RIGHT_WING_FOLD, 0, 0, 0.9, -0.3, 3.2, -0.36, 4.0, 0)
		.key(LIDS, 0, 0, 1.2, 0.5, 3.2, 0.7, 3.6, 0)
		.key(INTENT, 0, 0, 0.7, 0.7, 3.4, 0.7, 4.5, 0);

	/** 吹燈: bent down to a light that is not its own, and one small breath over it. */
	public static final Clip BLOW_OUT = new Clip("blow_out", 3.4F, false)
		.key(HEAD_AIM, 0, 0, 0.9, 0.72, 2.0, 0.74, 2.7, 0)
		.key(HEAD_Y, 0, 0, 0.9, 0.7, 1.4, 0.9, 2.0, 0.6, 3.2, 0)
		.key(HEAD_ROLL, 0, 0, 1.0, -9, 2.2, -6, 3.0, 0)
		.key(BREATH, 0, 0, 1.3, 2.4, 1.9, -0.8, 3.2, 0)
		.key(JAW, 0, 0, 1.4, 1, 1.6, 9, 2.0, 7, 2.3, 0)
		.key(LIDS, 0, 0, 1.0, 0.3, 1.7, 0.6, 2.3, 0)
		.key(RISE, 0, 0, 0.9, -0.7, 2.0, -0.8, 3.0, 0)
		.key(CHEST_PITCH, 0, 0, 0.9, 4, 2.0, 5, 3.0, 0)
		.key(FIRE, 0, 0, 1.4, 0.3, 2.0, -0.2, 3.4, 0)
		.key(INTENT, 0, 0, 0.6, 1, 2.2, 1, 3.0, 0);

	/** 送燈: a turn of the head after whichever lamp is let go, and a breath to send it on. It may be going, or biting, meanwhile. */
	public static final Clip SEND_LEFT = new Clip("send_left", 1.7F, false)
		.key(HEAD_YAW, 0, 0, 0.45, 26, 0.8, 20, 1.05, -8, 1.6, 0)
		.key(HEAD_ROLL, 0, 0, 0.5, -12, 1.05, 8, 1.6, 0)
		.key(HEAD_Y, 0, 0, 0.5, 0.5, 1.05, -1.0, 1.6, 0)
		.key(CHEST_ROLL, 0, 0, 0.5, 4, 1.05, -4, 1.6, 0)
		.key(LEFT_WING_RAISE, 0, 0, 0.55, 14, 1.0, -8, 1.5, 0)
		.key(LEFT_WING_FOLD, 0, 0, 0.55, -0.16, 1.1, 0)
		.key(SAILS, 0, 0, 0.6, 0.7, 1.2, 0)
		.key(JAW, 0, 0, 0.7, 4, 1.0, 12, 1.5, 0)
		.key(INTENT, 0, 0, 0.5, 0.4, 1.0, 0.4, 1.6, 0);
	public static final Clip SEND_RIGHT = SEND_LEFT.mirror("send_right");

	private DragonRites() {
	}
}
