package life.shizune.mistinn.thorn;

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
import static life.shizune.mistinn.living.Channel.HEAD_Z;
import static life.shizune.mistinn.living.Channel.HEAVE;
import static life.shizune.mistinn.living.Channel.INTENT;
import static life.shizune.mistinn.living.Channel.JAW;
import static life.shizune.mistinn.living.Channel.LEFT_FORE_HELD;
import static life.shizune.mistinn.living.Channel.LEFT_FORE_LOOSE;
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
import static life.shizune.mistinn.thorn.ThornDress.BRISTLE;
import static life.shizune.mistinn.thorn.ThornDress.CLOSE_LEFT;
import static life.shizune.mistinn.thorn.ThornDress.CLOSE_RIGHT;
import static life.shizune.mistinn.thorn.ThornDress.OPEN_LEFT;
import static life.shizune.mistinn.thorn.ThornDress.OPEN_RIGHT;
import static life.shizune.mistinn.thorn.ThornDress.SNARL;

import life.shizune.mistinn.living.Clip;

/**
 * What the thorncrown does with its forelegs, its jaws and its crown while it stands. Whatever it puts down hard goes into
 * the ground by the thorns and has to be pulled out again: that is what it costs it, and the only time it stands still.
 */
public final class ThornGround {
	/** 咬: the shoulders let down, and the head put out from between them and shut. The least of what it does, and the quickest. */
	public static final Clip SNAP = new Clip("snap", 2.5F, false)
		.key(HEAD_Z, 0, 0, 0.5, -1.9, 0.62, -1.7, 0.80, 0.9, 1.0, 1.0, 1.7, 0.2, 2.4, 0)
		.key(HEAD_Y, 0, 0, 0.5, -0.7, 0.80, -0.3, 1.1, -0.9, 1.7, -0.7, 2.4, 0)
		.key(HEAD_AIM, 0, 0, 0.55, 0.05, 0.80, 0.85, 0.98, 0.8, 1.4, 0.1, 1.8, 0)
		.key(HEAD_PITCH, 0, 0, 0.5, -9, 0.80, 7, 1.2, 14, 2.2, 0)
		.key(HEAD_ROLL, 0, 0, 0.5, 12, 0.80, -10, 1.0, 14, 1.16, -13, 1.32, 9, 1.6, 0)
		.key(BOW_Y, 0, 0, 0.5, 0.9, 0.82, 0, 1.6, 0.3, 2.3, 0)
		.key(JAW, 0, 0, 0.34, 8, 0.64, 44, 0.76, 42, 0.84, 1, 1.3, 0, 1.6, 9, 2.2, 0)
		.key(SNARL, 0, 0, 0.35, 1, 1.4, 0.8, 2.2, 0)
		.key(CHEST_PITCH, 0, 0, 0.5, -4, 0.80, 7, 1.5, 4, 2.3, 0)
		.key(CHEST_YAW, 0, 0, 0.5, 5, 0.82, -5, 1.4, 0)
		.key(PELVIS_YAW, 0, 0, 0.46, -4, 0.78, 5, 1.4, 0)
		.key(SURGE, 0, 0, 0.46, -0.8, 0.80, 0.8, 1.4, 0.5, 2.3, 0)
		.key(RISE, 0, 0, 0.46, 0.1, 0.80, -0.7, 1.4, -0.5, 2.3, 0)
		.key(OPEN_LEFT, 0, 0, 0.5, -0.1, 0.84, 0.18, 1.6, 0).key(OPEN_RIGHT, 0, 0, 0.5, -0.1, 0.84, 0.18, 1.6, 0)
		.key(LIDS, 0, 0, 0.74, 0, 0.84, 0.8, 1.1, 0.2, 2.0, 0)
		.key(TAIL_YAW, 0, 0, 0.5, 9, 0.95, -12, 1.7, 0)
		.key(INTENT, 0, 0, 0.3, 0.8, 1.4, 1, 2.2, 0)
		.key(GO_AHEAD, 0, 0, 0.42, -0.1, 0.84, 1.9, 1.3, 2.3, 2.5, 2.3);

	/** 單臂砸: the left arm drawn up beside its own head, let hang there, and put through the ground; and then it has to be got out. */
	public static final Clip SLAM_LEFT = new Clip("slam_left", 3.9F, false)
		.key(SWAY, 0, 0, 0.6, -0.8, 1.0, -0.75, 1.26, 0.35, 2.3, 0.3, 2.9, 0)
		.key(SURGE, 0, 0, 0.6, -0.8, 1.0, -0.8, 1.27, 1.0, 2.1, 0.8, 2.5, 0.3, 3.4, 0)
		.key(RISE, 0, 0, 0.6, -0.05, 1.0, -0.35, 1.27, -0.6, 1.45, -0.35, 2.1, -0.5, 2.5, 0.2, 3.2, 0)
		.key(CHEST_ROLL, 0, 0, 0.62, 10, 1.02, 11, 1.27, -6, 1.5, -3, 2.2, -4, 2.6, 4, 3.3, 0)
		.key(CHEST_YAW, 0, 0, 0.62, 12, 1.02, 15, 1.27, -12, 2.2, -8, 2.9, 0)
		.key(CHEST_PITCH, 0, 0, 0.62, -7, 1.02, -8, 1.27, 9, 1.5, 6, 2.2, 7, 2.6, -4, 3.3, 0)
		.key(REAR, 0, 0, 0.62, 2, 1.02, 2.5, 1.2, 0, 3.9, 0)
		.key(PELVIS_YAW, 0, 0, 0.5, 6, 0.95, 7, 1.2, -8, 2.2, -4, 3.0, 0)
		.key(PELVIS_PITCH, 0, 0, 0.6, -5, 1.0, -6, 1.27, 6, 2.2, 3, 3.0, 0)
		.key(HEAD_X, 0, 0, 0.62, -1.3, 1.02, -1.5, 1.3, 0.5, 2.2, 0.8, 3.2, 0)
		.key(HEAD_Y, 0, 0, 0.62, 0.3, 1.02, 0.6, 1.32, -1.1, 2.2, -0.8, 2.6, 0.2, 3.4, 0)
		.key(HEAD_Z, 0, 0, 0.62, -1.4, 1.02, -1.5, 1.32, -0.2, 2.2, -0.4, 3.2, 0)
		.key(HEAD_ROLL, 0, 0, 0.62, -12, 1.02, -14, 1.32, 8, 2.1, 5, 2.5, -9, 3.2, 0)
		.key(JAW, 0, 0, 0.8, 6, 1.14, 10, 1.3, 34, 1.7, 6, 2.2, 10, 2.45, 26, 3.0, 0)
		.key(SNARL, 0, 0, 0.5, 0.9, 2.6, 1, 3.3, 0)
		.key(LEFT_FORE_Y, 0, 0, 0.22, 0, 0.62, 3.0, 1.02, 3.7, 1.12, 3.5, 1.27, -0.12, 1.42, -0.12, 2.22, -0.12, 2.44, 0.5, 2.62, 1.1, 2.9, 0).hit(LEFT_FORE_Y, 1.27).hit(LEFT_FORE_Y, 2.9)
		.key(LEFT_FORE_Z, 0, 0, 0.22, 0, 0.62, 0.4, 1.02, 0.7, 1.27, 2.9, 2.22, 2.9, 2.62, 2.0, 2.9, 0.8, 3.9, 0.8)
		.key(LEFT_FORE_X, 0, 0, 0.22, 0, 0.62, 1.0, 1.02, 1.1, 1.27, -0.9, 2.22, -0.9, 2.9, 0, 3.9, 0)
		.key(LEFT_FORE_HELD, 0, 0, 0.2, 0, 0.36, 1, 3.05, 1, 3.15, 0)
		.key(LEFT_FORE_LOOSE, 0, 0, 0.24, 0, 0.6, 1, 1.08, 1, 1.22, 0)
		.key(OPEN_LEFT, 0, 0, 0.7, 0.35, 1.04, 0.4, 1.3, -0.05, 2.2, 0.05, 2.7, 0.2, 3.5, 0)
		.key(OPEN_RIGHT, 0, 0, 0.7, 0.2, 1.04, 0.2, 1.32, 0.4, 2.2, 0.1, 3.3, 0)
		.key(BRISTLE, 0, 0, 0.7, 0.3, 1.27, 0.5, 2.6, 0.1, 3.4, 0)
		.key(TAIL_YAW, 0, 0, 0.7, 15, 1.05, 17, 1.4, -14, 2.2, -4, 3.0, 0)
		.key(TAIL_PITCH, 0, 0, 0.8, 4, 1.4, -5, 2.2, 0)
		.key(LIDS, 0, 0, 1.2, 0, 1.28, 0.9, 1.6, 0.2, 2.8, 0)
		.key(BREATH, 0, 0, 1.4, 0, 1.9, 1.5, 3.6, 0)
		.key(INTENT, 0, 0, 0.4, 0.8, 1.1, 1, 2.4, 0.9, 3.4, 0)
		.key(GO_AHEAD, 0, 0, 0.7, -0.3, 1.02, -0.2, 1.3, 1.6, 1.6, 2.0, 3.9, 2.0);
	public static final Clip SLAM_RIGHT = SLAM_LEFT.mirror("slam_right");

	/** 雙臂砸: up on its hocks with both arms over it and the crown thrown open, held a moment too long, and down. */
	public static final Clip SLAMS = new Clip("slams", 4.9F, false)
		.key(HEAVE, 0, 0, 0.45, -0.7, 1.0, 0.25, 1.5, 0.3, 1.78, -0.3, 2.7, -0.3, 3.6, 0)
		.key(SURGE, 0, 0, 0.45, -0.4, 1.1, -1.3, 1.5, -1.0, 1.78, 1.2, 2.9, 0.9, 3.4, 0.2, 4.4, 0)
		.key(REAR, 0, 0, 0.42, -4, 1.05, 40, 1.52, 46, 1.79, -4, 2.1, -1, 2.9, -2, 3.3, 3, 3.9, 0)
		.key(RISE, 0, 0, 0.42, -0.5, 1.0, 0.3, 1.8, -0.5, 2.1, -0.3, 2.9, -0.5, 3.4, 0.1, 4.2, 0)
		.key(CHEST_PITCH, 0, 0, 0.45, 6, 1.1, -6, 1.52, -3, 1.8, 6, 2.4, 4, 3.4, -3, 4.2, 0)
		.key(HEAD_Y, 0, 0, 0.42, -0.8, 1.1, 0.4, 1.55, 0.9, 1.85, -1.0, 2.9, -0.7, 3.4, 0.4, 4.4, 0)
		.key(HEAD_Z, 0, 0, 1.1, -0.7, 1.5, -0.3, 1.85, 0.4, 2.9, 0, 4.4, 0)
		.key(HEAD_PITCH, 0, 0, 0.45, 10, 1.1, 22, 1.55, 32, 1.85, 8, 2.9, 12, 4.2, 0)
		.key(JAW, 0, 0, 0.9, 6, 1.4, 20, 1.6, 26, 1.8, 40, 2.3, 8, 3.0, 12, 3.3, 28, 3.9, 0)
		.key(SNARL, 0, 0, 0.6, 1, 3.4, 1, 4.2, 0)
		.key(LEFT_FORE_Y, 0, 0, 0.7, 1.4, 1.2, 4.6, 1.52, 5.6, 1.64, 5.2, 1.79, -0.1, 2.98, -0.1, 3.22, 0.7, 3.5, 0).hit(LEFT_FORE_Y, 1.79).hit(LEFT_FORE_Y, 3.5)
		.key(RIGHT_FORE_Y, 0, 0, 0.7, 1.4, 1.2, 4.4, 1.52, 5.5, 1.65, 5.1, 1.80, -0.1, 3.18, -0.1, 3.42, 0.7, 3.7, 0).hit(RIGHT_FORE_Y, 1.80).hit(RIGHT_FORE_Y, 3.7)
		.key(LEFT_FORE_Z, 0, 0, 0.7, 0.2, 1.2, 0.2, 1.52, 0.5, 1.79, 2.7, 2.98, 2.7, 3.5, 1.0, 4.9, 1.0)
		.key(RIGHT_FORE_Z, 0, 0, 0.7, 0.2, 1.2, 0.2, 1.52, 0.5, 1.80, 2.6, 3.18, 2.6, 3.7, 1.0, 4.9, 1.0)
		.key(LEFT_FORE_X, 0, 0, 1.2, 1.4, 1.52, 1.5, 1.79, -0.5, 2.98, -0.5, 3.5, 0, 4.9, 0)
		.key(RIGHT_FORE_X, 0, 0, 1.2, -1.4, 1.52, -1.5, 1.80, 0.5, 3.18, 0.5, 3.7, 0, 4.9, 0)
		.key(LEFT_FORE_HELD, 0, 0, 1.55, 0, 1.68, 1, 3.65, 1, 3.75, 0)
		.key(RIGHT_FORE_HELD, 0, 0, 1.55, 0, 1.68, 1, 3.85, 1, 3.95, 0)
		.key(OPEN_LEFT, 0, 0, 0.45, -0.1, 1.2, 0.95, 1.54, 1.05, 1.84, 0.1, 2.9, 0.1, 3.4, 0.35, 4.4, 0)
		.key(OPEN_RIGHT, 0, 0, 0.45, -0.1, 1.2, 0.95, 1.54, 1.05, 1.84, 0.1, 2.9, 0.1, 3.4, 0.35, 4.4, 0)
		.key(BRISTLE, 0, 0, 0.6, 0.2, 1.5, 0.8, 2.0, 0.3, 3.4, 0.4, 4.4, 0)
		.key(TAIL_PITCH, 0, 0, 0.5, 7, 1.3, -6, 1.85, 12, 2.7, 0)
		.key(BREATH, 0, 0, 1.3, 2.2, 1.79, 0, 2.4, 2.0, 4.6, 0)
		.key(LIDS, 0, 0, 1.74, 0, 1.82, 0.9, 2.3, 0.2, 3.6, 0)
		.key(INTENT, 0, 0, 0.7, 0.9, 1.9, 1, 3.4, 0.6, 4.4, 0)
		.key(GO_AHEAD, 0, 0, 1.1, 0, 1.5, 0.4, 1.82, 2.8, 2.2, 3.1, 4.9, 3.1);

	/** 橫掃: the arm let out to its left and brought round low across the front of it, the thorns behind the wrist first. */
	public static final Clip RAKE_LEFT = new Clip("rake_left", 3.1F, false)
		.key(SWAY, 0, 0, 0.55, -0.8, 0.9, -0.6, 1.2, -0.1, 2.2, 0)
		.key(SURGE, 0, 0, 0.55, -0.6, 0.9, 0.5, 1.4, 0.4, 2.6, 0)
		.key(RISE, 0, 0, 0.55, 0.2, 0.9, -1.0, 1.4, -0.8, 2.5, 0)
		.key(CHEST_YAW, 0, 0, 0.58, 21, 0.9, -12, 1.12, -22, 1.6, -12, 2.5, 0)
		.key(CHEST_ROLL, 0, 0, 0.58, 10, 0.9, -5, 1.2, -9, 2.3, 0)
		.key(CHEST_PITCH, 0, 0, 0.58, -4, 0.92, 7, 1.5, 4, 2.4, 0)
		.key(PELVIS_YAW, 0, 0, 0.5, 9, 0.84, -9, 1.2, -7, 2.3, 0)
		.key(HEAD_X, 0, 0, 0.58, -1.1, 1.05, 1.0, 2.2, 0)
		.key(HEAD_Y, 0, 0, 0.58, -0.4, 1.0, -1.1, 1.8, -0.9, 2.8, 0)
		.key(HEAD_Z, 0, 0, 0.58, -1.2, 1.05, -0.4, 2.5, 0)
		.key(HEAD_ROLL, 0, 0, 0.6, -10, 1.05, 13, 2.2, 0)
		.key(JAW, 0, 0, 0.6, 8, 0.9, 26, 1.4, 5, 2.4, 0)
		.key(SNARL, 0, 0, 0.45, 1, 1.6, 0.8, 2.6, 0)
		.key(LEFT_FORE_X, 0, 0, 0.2, 0, 0.58, 2.6, 0.72, 2.2, 0.86, 0.1, 0.98, -2.4, 1.12, -3.1, 1.42, -1.6, 3.1, -1.6)
		.key(LEFT_FORE_Y, 0, 0, 0.2, 0, 0.54, 2.2, 0.70, 1.5, 0.84, 0.3, 0.98, 0.35, 1.14, 1.2, 1.42, 0).hit(LEFT_FORE_Y, 1.42)
		.key(LEFT_FORE_Z, 0, 0, 0.2, 0, 0.56, 0.2, 0.72, 1.9, 0.86, 3.2, 0.98, 2.9, 1.12, 1.9, 1.42, 1.2, 3.1, 1.2)
		.key(LEFT_FORE_HELD, 0, 0, 0.18, 0, 0.34, 1, 1.7, 1, 1.8, 0)
		.key(OPEN_LEFT, 0, 0, 0.6, 0.4, 1.0, -0.1, 1.8, 0).key(OPEN_RIGHT, 0, 0, 0.6, 0.1, 1.05, 0.4, 2.2, 0)
		.key(BRISTLE, 0, 0, 0.6, 0.3, 1.5, 0.2, 2.5, 0)
		.key(TAIL_YAW, 0, 0, 0.6, 18, 1.05, -22, 1.9, 0)
		.key(BREATH, 0, 0, 1.3, 0.9, 2.8, 0)
		.key(INTENT, 0, 0, 0.4, 0.7, 1.4, 0.8, 2.5, 0)
		.key(GO_AHEAD, 0, 0, 0.5, 0, 0.98, 1.6, 1.4, 1.9, 3.1, 1.9);
	public static final Clip RAKE_RIGHT = RAKE_LEFT.mirror("rake_right");

	/** 合冕: both halves of the crown brought round before its face like a trap, and shut on what stands there; and lifted. */
	public static final Clip GORE = new Clip("gore", 4.3F, false)
		.key(CLOSE_LEFT, 0, 0, 0.5, 0.04, 0.98, 0.42, 1.18, 0.5, 1.36, 1.05, 2.2, 1.0, 2.9, 0.4, 3.7, 0)
		.key(CLOSE_RIGHT, 0, 0, 0.5, 0.04, 0.98, 0.42, 1.18, 0.5, 1.36, 1.05, 2.2, 1.0, 2.9, 0.4, 3.7, 0)
		.key(OPEN_LEFT, 0, 0, 0.55, 0.95, 1.18, 1.05, 1.4, 0.2, 2.4, 0.2, 3.6, 0)
		.key(OPEN_RIGHT, 0, 0, 0.55, 0.95, 1.18, 1.05, 1.4, 0.2, 2.4, 0.2, 3.6, 0)
		.key(RISE, 0, 0, 0.5, -0.5, 1.1, -1.2, 1.36, -1.3, 1.72, 0.7, 2.2, 0.3, 3.3, 0)
		.key(CHEST_PITCH, 0, 0, 0.5, 5, 1.12, 13, 1.36, 14, 1.72, -13, 2.3, -5, 3.3, 0)
		.key(SURGE, 0, 0, 0.5, -0.7, 1.1, -1.2, 1.36, 1.0, 1.8, 0.6, 3.0, 0)
		.key(PELVIS_PITCH, 0, 0, 1.1, -5, 1.36, 2, 1.8, 6, 2.8, 0)
		.key(HEAD_Y, 0, 0, 0.5, -0.7, 1.12, -1.1, 1.36, -1.1, 1.74, 1.4, 2.4, 0.4, 3.5, 0)
		.key(HEAD_Z, 0, 0, 0.6, -1.8, 1.14, -2.2, 1.4, -1.4, 1.9, -0.8, 3.4, 0)
		.key(HEAD_PITCH, 0, 0, 0.6, 16, 1.14, 26, 1.4, 20, 1.74, -20, 2.4, -6, 3.4, 0)
		.key(JAW, 0, 0, 1.2, 4, 1.45, 3, 1.74, 34, 2.4, 8, 3.2, 0)
		.key(SNARL, 0, 0, 0.6, 1, 2.6, 0.8, 3.6, 0)
		.key(BRISTLE, 0, 0, 0.6, 0.6, 1.4, 0.8, 2.6, 0.2, 3.6, 0)
		.key(TAIL_PITCH, 0, 0, 0.8, 5, 1.4, 1, 1.8, -8, 2.7, 0)
		.key(LIDS, 0, 0, 1.28, 0, 1.38, 0.8, 1.7, 0, 3.0, 0)
		.key(BREATH, 0, 0, 1.0, 1.4, 1.36, 0, 2.2, 1.5, 4.0, 0)
		.key(INTENT, 0, 0, 0.5, 0.9, 1.8, 1, 3.2, 0)
		.key(GO_AHEAD, 0, 0, 0.6, -0.4, 1.12, -0.6, 1.38, 3.0, 1.7, 4.0, 2.2, 4.3, 4.3, 4.3);

	private ThornGround() {
	}
}
