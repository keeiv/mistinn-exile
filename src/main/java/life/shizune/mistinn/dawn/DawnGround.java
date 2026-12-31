package life.shizune.mistinn.dawn;

import static life.shizune.mistinn.dawn.DawnDress.BURNS;
import static life.shizune.mistinn.dawn.DawnDress.EARS;
import static life.shizune.mistinn.dawn.DawnDress.PLATES;
import static life.shizune.mistinn.dawn.DawnDress.SNARL;
import static life.shizune.mistinn.living.Channel.BREATH;
import static life.shizune.mistinn.living.Channel.CHEST_PITCH;
import static life.shizune.mistinn.living.Channel.CHEST_ROLL;
import static life.shizune.mistinn.living.Channel.CHEST_YAW;
import static life.shizune.mistinn.living.Channel.GO_AHEAD;
import static life.shizune.mistinn.living.Channel.GO_TURN;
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
import static life.shizune.mistinn.living.Channel.LEFT_FORE_HELD;
import static life.shizune.mistinn.living.Channel.LEFT_FORE_X;
import static life.shizune.mistinn.living.Channel.LEFT_FORE_Y;
import static life.shizune.mistinn.living.Channel.LEFT_FORE_Z;
import static life.shizune.mistinn.living.Channel.LIDS;
import static life.shizune.mistinn.living.Channel.PELVIS_PITCH;
import static life.shizune.mistinn.living.Channel.PELVIS_YAW;
import static life.shizune.mistinn.living.Channel.REAR;
import static life.shizune.mistinn.living.Channel.RIGHT_FORE_HELD;
import static life.shizune.mistinn.living.Channel.RIGHT_FORE_X;
import static life.shizune.mistinn.living.Channel.RIGHT_FORE_Y;
import static life.shizune.mistinn.living.Channel.RIGHT_FORE_Z;
import static life.shizune.mistinn.living.Channel.RISE;
import static life.shizune.mistinn.living.Channel.SURGE;
import static life.shizune.mistinn.living.Channel.SWAY;
import static life.shizune.mistinn.living.Channel.TAIL_PITCH;
import static life.shizune.mistinn.living.Channel.TAIL_YAW;

import life.shizune.mistinn.living.Clip;

/**
 * What the dawnmane does with its jaws, its claws and its horns while it is in front of somebody. None of it is done standing:
 * each carries it on a pace or two, so that what misses has at least taken ground.
 */
public final class DawnGround {
	/** 咬: a low feint of the head to one side, and the jaws from the other; whatever they have is worried. */
	public static final Clip BITE = new Clip("bite", 2.3F, false)
		.key(HEAD_X, 0, 0, 0.40, -1.3, 0.66, 0.2, 1.1, 0, 2.2, 0).key(HEAD_Z, 0, 0, 0.42, -1.7, 0.54, -1.5, 0.72, 0.7, 0.92, 0.7, 1.5, 0.1, 2.2, 0)
		.key(HEAD_Y, 0, 0, 0.42, -0.6, 0.72, -0.4, 1.0, -0.9, 1.6, -0.6, 2.2, 0).key(HEAD_AIM, 0, 0, 0.46, 0.05, 0.71, 0.85, 0.88, 0.8, 1.3, 0.1, 1.7, 0)
		.key(HEAD_PITCH, 0, 0, 0.42, -6, 0.72, 6, 1.1, 12, 2.0, 0).key(HEAD_YAW, 0, 0, 0.40, 14, 0.70, 0, 2.2, 0)
		.key(HEAD_ROLL, 0, 0, 0.42, -17, 0.70, 14, 0.88, -19, 1.04, 17, 1.20, -11, 1.5, 0)
		.key(JAW, 0, 0, 0.30, 9, 0.56, 46, 0.66, 44, 0.75, 1, 1.2, 0, 1.5, 9, 2.1, 0).key(SNARL, 0, 0, 0.28, 1, 1.3, 0.9, 2.1, 0).key(EARS, 0, 0, 0.22, 1, 1.5, 0.8, 2.2, 0)
		.key(CHEST_PITCH, 0, 0, 0.42, -4, 0.72, 8, 1.4, 4, 2.1, 0).key(CHEST_YAW, 0, 0, 0.42, -8, 0.74, 7, 1.3, 0).key(PELVIS_YAW, 0, 0, 0.40, 6, 0.70, -6, 1.2, 0)
		.key(SURGE, 0, 0, 0.42, -1.0, 0.72, 1.0, 1.3, 0.5, 2.1, 0).key(RISE, 0, 0, 0.42, 0.1, 0.72, -0.9, 1.3, -0.6, 2.1, 0)
		.key(TAIL_YAW, 0, 0, 0.45, -10, 0.86, 15, 1.5, 0).key(TAIL_PITCH, 0, 0, 0.42, -8, 0.80, 7, 1.5, 0).key(LIDS, 0, 0, 0.66, 0, 0.76, 0.8, 1.0, 0.2, 1.8, 0)
		.key(INTENT, 0, 0, 0.26, 0.8, 1.2, 1, 2.0, 0).key(GO_AHEAD, 0, 0, 0.36, -0.2, 0.75, 2.7, 1.15, 3.1, 2.3, 3.1);
	/** 撕: it takes hold ahead of its left paw, sets its feet, and takes the whole of whatever that is round to its left with it. */
	public static final Clip TEAR_LEFT = new Clip("tear_left", 3.2F, false)
		.key(HEAD_X, 0, 0, 0.46, -1.8, 0.76, 0.4, 0.96, -0.4, 1.34, 2.6, 1.8, 2.0, 2.8, 0).key(HEAD_Z, 0, 0, 0.46, -1.4, 0.78, 0.8, 1.0, 0.3, 1.34, -0.6, 2.8, 0)
		.key(HEAD_Y, 0, 0, 0.46, 0.4, 0.78, -0.9, 1.0, -1.1, 1.36, 0.9, 1.9, 0.1, 2.9, 0).key(HEAD_AIM, 0, 0, 0.5, 0.05, 0.77, 0.8, 0.94, 0.5, 1.1, 0, 3.2, 0)
		.key(HEAD_YAW, 0, 0, 0.46, -20, 0.78, 0, 1.0, -8, 1.34, 48, 1.9, 34, 2.9, 0).key(HEAD_ROLL, 0, 0, 0.5, 26, 0.80, 34, 1.02, 20, 1.36, -36, 2.0, -12, 2.8, 0)
		.key(JAW, 0, 0, 0.34, 10, 0.62, 48, 0.72, 46, 0.80, 2, 1.30, 2, 1.44, 30, 1.9, 6, 2.7, 0).key(SNARL, 0, 0, 0.3, 1, 1.9, 1, 2.9, 0).key(EARS, 0, 0, 0.24, 1, 1.9, 0.9, 3.0, 0)
		.key(CHEST_YAW, 0, 0, 0.46, -14, 0.80, 2, 1.02, -12, 1.36, 26, 1.9, 16, 2.8, 0).key(CHEST_ROLL, 0, 0, 0.5, 6, 1.0, 8, 1.36, -12, 2.0, -4, 2.8, 0)
		.key(CHEST_PITCH, 0, 0, 0.46, -5, 0.80, 9, 1.05, 11, 1.40, -4, 2.2, 0).key(PELVIS_YAW, 0, 0, 0.46, 8, 0.82, -4, 1.02, 6, 1.36, -13, 2.2, 0)
		.key(HEAVE, 0, 0, 0.9, -0.5, 1.05, -0.7, 1.5, -0.3, 2.6, 0).key(SURGE, 0, 0, 0.46, -0.9, 0.80, 1.0, 1.05, -0.4, 1.6, -0.3, 2.8, 0).key(SWAY, 0, 0, 1.02, -0.5, 1.38, 0.7, 2.4, 0)
		.key(RISE, 0, 0, 0.5, 0.2, 0.82, -0.9, 1.1, -0.9, 1.5, 0, 2.8, 0)
		.key(TAIL_YAW, 0, 0, 0.5, 14, 1.0, 20, 1.4, -26, 2.1, -6, 3.0, 0).key(PLATES, 0, 0, 1.0, 0.1, 1.36, 0.6, 2.4, 0).key(BREATH, 0, 0, 1.6, 0, 2.1, 1.3, 3.2, 0.2)
		.key(INTENT, 0, 0, 0.3, 0.8, 1.6, 1, 2.8, 0).key(GO_AHEAD, 0, 0, 0.4, -0.3, 0.80, 3.0, 1.05, 3.4, 3.2, 3.4).key(GO_TURN, 0, 0, 1.02, 0, 1.36, 26, 1.9, 42, 3.2, 42);
	public static final Clip TEAR_RIGHT = TEAR_LEFT.mirror("tear_right");
	/** 爪: the left paw snatched up and hooked across the front of it, and set down where that has taken it. */
	public static final Clip CLAW_LEFT = new Clip("claw_left", 2.3F, false)
		.key(SWAY, 0, 0, 0.42, -0.8, 0.66, -0.2, 1.3, 0).key(SURGE, 0, 0, 0.42, -0.7, 0.68, 0.7, 1.2, 0.4, 2.0, 0).key(RISE, 0, 0, 0.42, 0.4, 0.70, -0.7, 1.3, -0.4, 2.0, 0)
		.key(CHEST_YAW, 0, 0, 0.44, 18, 0.72, -18, 1.2, -9, 1.9, 0).key(CHEST_ROLL, 0, 0, 0.44, 12, 0.72, -9, 1.3, -4, 2.0, 0).key(CHEST_PITCH, 0, 0, 0.44, -6, 0.72, 8, 1.3, 3, 2.0, 0)
		.key(PELVIS_YAW, 0, 0, 0.40, 8, 0.68, -9, 1.3, 0).key(HEAD_X, 0, 0, 0.44, -1.2, 0.76, 0.9, 1.6, 0).key(HEAD_Y, 0, 0, 0.44, 0.3, 0.74, -0.8, 1.4, -0.5, 2.2, 0)
		.key(HEAD_Z, 0, 0, 0.44, -1.0, 0.76, -0.2, 1.8, 0).key(HEAD_ROLL, 0, 0, 0.46, -13, 0.74, 12, 1.5, 0)
		.key(JAW, 0, 0, 0.42, 8, 0.66, 28, 1.1, 5, 1.8, 0).key(SNARL, 0, 0, 0.3, 1, 1.2, 0.8, 2.1, 0).key(EARS, 0, 0, 0.22, 1, 1.3, 0.8, 2.2, 0)
		.key(LEFT_FORE_X, 0, 0, 0.16, 0, 0.44, 2.5, 0.54, 2.1, 0.66, -0.4, 0.78, -2.6, 0.90, -2.8, 1.06, -1.5, 2.3, -1.5)
		.key(LEFT_FORE_Y, 0, 0, 0.16, 0, 0.42, 3.4, 0.53, 2.9, 0.66, 1.1, 0.78, 0.7, 0.90, 1.0, 1.06, 0).hit(LEFT_FORE_Y, 1.06)
		.key(LEFT_FORE_Z, 0, 0, 0.16, 0, 0.44, 0.7, 0.55, 2.4, 0.66, 3.6, 0.78, 3.1, 1.06, 1.4, 2.3, 1.4).key(LEFT_FORE_HELD, 0, 0, 0.14, 0, 0.27, 1, 1.30, 1, 1.42, 0)
		.key(TAIL_YAW, 0, 0, 0.45, 16, 0.82, -20, 1.6, 0).key(PLATES, 0, 0, 0.5, 0.25, 0.9, 0.1, 1.7, 0).key(BREATH, 0, 0, 1.0, 0.8, 2.2, 0)
		.key(INTENT, 0, 0, 0.3, 0.7, 1.1, 0.8, 2.0, 0).key(GO_AHEAD, 0, 0, 0.36, 0, 0.76, 2.4, 1.06, 2.8, 2.3, 2.8);
	public static final Clip CLAW_RIGHT = CLAW_LEFT.mirror("claw_right");
	/** 連爪: three of them on end, left, right and left, each from a pace nearer; and then it has to get its breath and its feet again. */
	public static final Clip CLAWS_LEFT = new Clip("claws_left", 4.3F, false)
		.key(SWAY, 0, 0, 0.50, -0.8, 0.76, 0.2, 1.02, 0.8, 1.28, -0.2, 1.52, -0.8, 1.80, 0.3, 2.6, 0).key(SURGE, 0, 0, 0.50, -0.9, 0.78, 0.8, 1.3, 0.8, 1.84, 1.2, 2.6, 0.7, 3.8, 0)
		.key(RISE, 0, 0, 0.50, 0.4, 0.78, -0.5, 1.02, 0.4, 1.30, -0.5, 1.54, 0.5, 1.84, -1.1, 2.6, -0.9, 3.8, 0)
		.key(CHEST_YAW, 0, 0, 0.50, 20, 0.80, -18, 1.04, -20, 1.32, 18, 1.56, 22, 1.86, -20, 2.7, -8, 3.8, 0)
		.key(CHEST_ROLL, 0, 0, 0.50, 12, 0.80, -9, 1.04, -12, 1.32, 9, 1.56, 13, 1.86, -8, 2.8, 0)
		.key(CHEST_PITCH, 0, 0, 0.50, -6, 0.80, 6, 1.04, -4, 1.32, 6, 1.56, -7, 1.86, 11, 2.7, 9, 3.8, 0)
		.key(PELVIS_YAW, 0, 0, 0.46, 8, 0.76, -8, 1.02, -9, 1.28, 9, 1.52, 9, 1.82, -10, 2.8, 0)
		.key(HEAD_X, 0, 0, 0.50, -1.2, 0.82, 0.8, 1.06, 1.2, 1.34, -0.8, 1.58, -1.2, 1.90, 0.8, 2.8, 0)
		.key(HEAD_Y, 0, 0, 0.50, 0.3, 0.80, -0.6, 1.06, 0.1, 1.34, -0.6, 1.58, 0.4, 1.90, -1.2, 2.8, -0.9, 4.0, 0)
		.key(HEAD_Z, 0, 0, 0.50, -1.1, 1.9, -0.3, 3.4, 0).key(HEAD_ROLL, 0, 0, 0.52, -12, 0.80, 11, 1.06, 13, 1.32, -11, 1.58, -14, 1.88, 12, 2.6, 0)
		.key(JAW, 0, 0, 0.48, 8, 0.72, 26, 1.0, 8, 1.26, 28, 1.5, 9, 1.78, 38, 2.2, 14, 2.7, 24, 3.2, 14, 3.7, 20, 4.2, 0).key(SNARL, 0, 0, 0.3, 1, 2.2, 1, 3.4, 0)
		.key(EARS, 0, 0, 0.22, 1, 2.2, 0.9, 3.4, 0)
		.key(LEFT_FORE_X, 0, 0, 0.20, 0, 0.50, 2.5, 0.60, 2.1, 0.74, -0.4, 0.86, -2.4, 1.00, -1.0, 1.30, 0, 1.40, 1.6, 1.58, 2.7, 1.68, 2.2, 1.82, -0.6, 1.94, -2.8, 2.10, -1.6, 3.4, -1.6)
		.key(LEFT_FORE_Y, 0, 0, 0.20, 0, 0.48, 3.4, 0.59, 2.9, 0.74, 1.0, 0.86, 0.7, 1.00, 0, 1.28, 0, 1.40, 2.0, 1.57, 4.2, 1.67, 3.6, 1.82, 1.0, 1.94, 0.6, 2.10, 0)
		.hit(LEFT_FORE_Y, 1.00).hit(LEFT_FORE_Y, 2.10)
		.key(LEFT_FORE_Z, 0, 0, 0.20, 0, 0.50, 0.7, 0.62, 2.4, 0.74, 3.6, 0.86, 2.9, 1.00, 1.6, 1.30, 0, 1.58, 0.8, 1.70, 2.6, 1.82, 4.0, 1.94, 3.3, 2.10, 1.8, 3.4, 1.8)
		.key(LEFT_FORE_HELD, 0, 0, 0.18, 0, 0.32, 1, 2.9, 1, 3.05, 0)
		.key(RIGHT_FORE_X, 0, 0, 0.76, 0, 1.04, -2.5, 1.14, -2.1, 1.28, 0.4, 1.40, 2.4, 1.54, 1.0, 1.90, 0.6, 4.3, 0.6)
		.key(RIGHT_FORE_Y, 0, 0, 0.76, 0, 1.02, 3.4, 1.13, 2.9, 1.28, 1.0, 1.40, 0.7, 1.54, 0).hit(RIGHT_FORE_Y, 1.54)
		.key(RIGHT_FORE_Z, 0, 0, 0.76, 0, 1.04, 0.6, 1.16, 2.4, 1.28, 3.6, 1.40, 2.9, 1.54, 1.6, 1.90, 0.8, 4.3, 0.8).key(RIGHT_FORE_HELD, 0, 0, 0.74, 0, 0.88, 1, 2.6, 1, 2.75, 0)
		.key(TAIL_YAW, 0, 0, 0.5, 15, 0.86, -16, 1.12, -14, 1.4, 16, 1.62, 16, 1.95, -22, 2.8, 0).key(PLATES, 0, 0, 0.6, 0.2, 1.8, 0.5, 2.4, 0.1, 3.4, 0)
		.key(BREATH, 0, 0, 1.9, 0, 2.4, 2.0, 4.2, 0.6)
		.key(INTENT, 0, 0, 0.3, 0.7, 2.0, 0.9, 3.2, 0).key(GO_AHEAD, 0, 0, 0.42, 0, 0.84, 2.3, 1.10, 2.7, 1.38, 5.0, 1.62, 5.4, 1.94, 8.4, 2.3, 9.0, 4.3, 9.0);
	public static final Clip CLAWS_RIGHT = CLAWS_LEFT.mirror("claws_right");
	/** 雙掌: up off the ground with the whole front of it, plate standing, and down with both paws through whatever is there. */
	public static final Clip SMASH = new Clip("smash", 4.1F, false)
		.key(HEAVE, 0, 0, 0.38, -0.8, 0.86, 0.3, 1.16, 0.4, 1.42, -0.6, 2.3, -0.5, 3.2, 0).key(SURGE, 0, 0, 0.38, -0.6, 0.90, -1.1, 1.16, -0.6, 1.42, 1.3, 2.4, 1.0, 3.0, 0.2, 3.8, 0)
		.key(REAR, 0, 0, 0.36, -4, 0.88, 38, 1.18, 44, 1.42, -4, 1.7, -1, 2.4, -2, 2.8, 2, 3.4, 0).key(RISE, 0, 0, 0.36, -0.6, 0.86, 0.3, 1.42, -0.7, 2.4, -0.6, 3.6, 0)
		.key(CHEST_PITCH, 0, 0, 0.38, 6, 0.92, -6, 1.18, -2, 1.44, 8, 2.2, 5, 3.4, 0).key(HEAD_Y, 0, 0, 0.36, -0.8, 0.92, 0.4, 1.2, 0.8, 1.48, -1.0, 2.5, -0.7, 3.7, 0)
		.key(HEAD_Z, 0, 0, 0.92, -0.6, 1.48, 0.3, 2.5, 0, 3.7, 0).key(HEAD_PITCH, 0, 0, 0.38, 10, 0.92, 20, 1.2, 30, 1.48, 8, 2.5, 12, 3.6, 0)
		.key(JAW, 0, 0, 0.7, 6, 1.06, 26, 1.42, 42, 1.9, 8, 2.6, 16, 3.4, 0).key(SNARL, 0, 0, 0.4, 1, 2.6, 0.9, 3.6, 0).key(EARS, 0, 0, 0.3, 1, 2.2, 1, 3.4, 0)
		.key(LEFT_FORE_Y, 0, 0, 0.56, 1.4, 0.96, 4.6, 1.18, 5.4, 1.28, 4.9, 1.42, -0.1, 2.4, -0.1, 2.62, 0.7, 2.9, 0).hit(LEFT_FORE_Y, 1.42).hit(LEFT_FORE_Y, 2.9)
		.key(RIGHT_FORE_Y, 0, 0, 0.56, 1.4, 0.96, 4.5, 1.18, 5.3, 1.28, 4.8, 1.43, -0.1, 2.6, -0.1, 2.82, 0.7, 3.1, 0).hit(RIGHT_FORE_Y, 1.43).hit(RIGHT_FORE_Y, 3.1)
		.key(LEFT_FORE_Z, 0, 0, 0.96, 0.3, 1.18, 0.6, 1.42, 2.6, 2.4, 2.6, 2.9, 1.0, 4.1, 1.0).key(RIGHT_FORE_Z, 0, 0, 0.96, 0.3, 1.18, 0.6, 1.43, 2.6, 2.6, 2.6, 3.1, 1.0, 4.1, 1.0)
		.key(LEFT_FORE_X, 0, 0, 0.96, 1.2, 1.18, 1.3, 1.42, -0.7, 2.4, -0.7, 2.9, 0, 4.1, 0).key(RIGHT_FORE_X, 0, 0, 0.96, -1.2, 1.18, -1.3, 1.43, 0.7, 2.6, 0.7, 3.1, 0, 4.1, 0)
		.key(LEFT_FORE_HELD, 0, 0, 1.20, 0, 1.32, 1, 3.05, 1, 3.15, 0).key(RIGHT_FORE_HELD, 0, 0, 1.20, 0, 1.32, 1, 3.25, 1, 3.35, 0)
		.key(PLATES, 0, 0, 0.5, 0.1, 1.16, 1.0, 1.46, 0, 1.6, 0.4, 2.4, 0).key(BURNS, 0, 0, 0.8, 0.3, 1.36, 0.9, 1.7, 0.2, 2.6, 0)
		.key(TAIL_PITCH, 0, 0, 0.4, -12, 1.1, 8, 1.5, -16, 2.2, 0).key(LIDS, 0, 0, 1.36, 0, 1.44, 0.9, 1.9, 0.2, 3.0, 0).key(BREATH, 0, 0, 1.0, 2.0, 1.42, 0, 2.0, 1.8, 3.9, 0)
		.key(INTENT, 0, 0, 0.6, 0.9, 1.6, 1, 2.8, 0.5, 3.7, 0).key(GO_AHEAD, 0, 0, 0.9, 0, 1.18, 0.6, 1.44, 3.2, 1.8, 3.6, 4.1, 3.6);
	/** 角挑: its head laid along the ground with the ring of its horns foremost, a shove off both hind feet, and everything on that ring thrown up over its back. */
	public static final Clip HOOK = new Clip("hook", 3.1F, false)
		.key(HEAVE, 0, 0, 0.46, -0.7, 0.84, -1.0, 1.10, -0.3, 1.9, 0).key(RISE, 0, 0, 0.46, -0.8, 0.86, -1.4, 1.02, -1.0, 1.26, 1.0, 1.7, 0.4, 2.6, 0)
		.key(CHEST_PITCH, 0, 0, 0.46, 8, 0.88, 16, 1.02, 14, 1.26, -17, 1.8, -5, 2.6, 0).key(PELVIS_PITCH, 0, 0, 0.86, -6, 1.04, 2, 1.28, 8, 2.0, 0)
		.key(SURGE, 0, 0, 0.46, -0.8, 0.86, -1.4, 1.04, 0.9, 1.4, 0.8, 2.4, 0).key(HEAD_Y, 0, 0, 0.46, -1.1, 0.88, -1.6, 1.02, -1.2, 1.28, 2.1, 1.8, 0.7, 2.8, 0)
		.key(HEAD_Z, 0, 0, 0.5, -1.0, 0.88, -1.2, 1.08, 0.1, 1.3, -0.4, 2.6, 0).key(HEAD_PITCH, 0, 0, 0.5, 30, 0.88, 48, 1.02, 44, 1.28, -34, 1.8, -10, 2.7, 0)
		.key(HEAD_ROLL, 0, 0, 0.9, 0, 1.30, 9, 1.8, 0).key(JAW, 0, 0, 0.8, 3, 1.12, 4, 1.32, 30, 1.9, 6, 2.6, 0).key(SNARL, 0, 0, 0.5, 1, 1.9, 0.8, 2.8, 0)
		.key(EARS, 0, 0, 0.3, 1, 1.8, 0.9, 2.8, 0)
		.key(PLATES, 0, 0, 0.8, 0.3, 1.26, 0.8, 1.9, 0.1, 2.6, 0).key(BURNS, 0, 0, 0.6, 0.5, 1.2, 1, 1.9, 0)
		.key(TAIL_PITCH, 0, 0, 0.8, 10, 1.1, -14, 1.5, 9, 2.2, 0).key(LIDS, 0, 0, 0.96, 0, 1.04, 0.8, 1.3, 0, 2.6, 0).key(BREATH, 0, 0, 0.8, 1.4, 1.1, 0, 1.8, 1.4, 3.0, 0)
		.key(INTENT, 0, 0, 0.4, 0.9, 1.5, 1, 2.5, 0).key(GO_AHEAD, 0, 0, 0.5, -0.4, 0.88, -0.7, 1.06, 2.2, 1.3, 4.2, 1.7, 4.8, 3.1, 4.8);

	private DawnGround() {
	}
}
