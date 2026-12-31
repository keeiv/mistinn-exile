package life.shizune.mistinn.dawn;

import static life.shizune.mistinn.dawn.DawnDress.BURNS;
import static life.shizune.mistinn.dawn.DawnDress.EARS;
import static life.shizune.mistinn.dawn.DawnDress.PLATES;
import static life.shizune.mistinn.dawn.DawnDress.SNARL;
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
import static life.shizune.mistinn.living.Channel.HEAD_X;
import static life.shizune.mistinn.living.Channel.HEAD_Y;
import static life.shizune.mistinn.living.Channel.HEAD_YAW;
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
import static life.shizune.mistinn.living.Channel.PELVIS_ROLL;
import static life.shizune.mistinn.living.Channel.PELVIS_YAW;
import static life.shizune.mistinn.living.Channel.RIGHT_FORE_HELD;
import static life.shizune.mistinn.living.Channel.RIGHT_FORE_LOOSE;
import static life.shizune.mistinn.living.Channel.RIGHT_FORE_Y;
import static life.shizune.mistinn.living.Channel.RIGHT_FORE_Z;
import static life.shizune.mistinn.living.Channel.RISE;
import static life.shizune.mistinn.living.Channel.SIT;
import static life.shizune.mistinn.living.Channel.SURGE;
import static life.shizune.mistinn.living.Channel.SWAY;
import static life.shizune.mistinn.living.Channel.TAIL_HELD;
import static life.shizune.mistinn.living.Channel.TAIL_PITCH;
import static life.shizune.mistinn.living.Channel.TAIL_YAW;

import life.shizune.mistinn.living.Clip;

/**
 * What the dawnmane does with the whole of itself, and it does most things so. It is never where it was a moment ago: it goes
 * by somebody and comes round behind them, goes through them, and lets the sickle on the end of its tail say the rest.
 */
public final class DawnRun {
	/** 掠: off its hind feet and past whoever is there, close enough to have the left paw along them; down beyond, and round to face them before it has stopped. */
	public static final Clip PASS_LEFT = pass();
	public static final Clip PASS_RIGHT = PASS_LEFT.mirror("pass_right");
	/** 撲: gathered under itself, and straight at them, and down on both paws. */
	public static final Clip POUNCE = new Clip("pounce", 3.5F, false)
		.key(HEAVE, 0, 0, 0.36, -1.0, 0.72, -1.7, 0.90, 0.3, 1.2, 0.2, 1.62, -0.8, 2.2, -0.5, 3.1, 0).key(SIT, 0, 0, 0.36, 0.25, 0.72, 0.5, 0.92, 0, 3.5, 0)
		.key(SURGE, 0, 0, 0.36, -0.7, 0.72, -1.4, 0.94, 0.5, 1.6, 0.3, 1.9, 1.0, 2.6, 0.4, 3.3, 0)
		.key(RISE, 0, 0, 0.4, -0.5, 0.72, -0.7, 0.90, 0.9, 1.3, 0.3, 1.62, -0.6, 1.9, -0.8, 2.5, -0.3, 3.2, 0)
		.key(CHEST_PITCH, 0, 0, 0.72, 5, 0.94, -20, 1.28, -2, 1.60, 14, 2.1, 5, 3.0, 0).key(PELVIS_PITCH, 0, 0, 0.72, 2, 0.94, -17, 1.28, 5, 1.60, 12, 2.0, -4, 2.9, 0)
		.key(PELVIS_YAW, 0, 0, 0.30, 4, 0.44, -4, 0.58, 4, 0.72, 0).key(HEAD_Y, 0, 0, 0.72, -0.7, 0.98, 0.6, 1.60, 0.1, 2.0, -0.5, 3.1, 0)
		.key(HEAD_Z, 0, 0, 0.72, -1.4, 0.98, 0.2, 1.60, 0.2, 2.2, -0.5, 3.2, 0).key(HEAD_PITCH, 0, 0, 0.72, 12, 0.98, -8, 1.4, 14, 1.66, 16, 2.7, 0)
		.key(JAW, 0, 0, 0.6, 5, 0.98, 16, 1.46, 44, 1.68, 30, 2.1, 6, 2.5, 14, 3.2, 0).key(SNARL, 0, 0, 0.4, 0.9, 2.3, 1, 3.2, 0).key(EARS, 0, 0, 0.3, 1, 2.2, 1, 3.2, 0)
		.key(PLATES, 0, 0, 0.72, -0.1, 1.05, 0.5, 1.4, 0.8, 1.66, 0, 1.8, 0.35, 2.6, 0).key(BURNS, 0, 0, 0.7, 0.4, 1.2, 0.8, 1.9, 0.1, 2.8, 0)
		.key(LEFT_FORE_Y, 0, 0, 0.74, 0, 0.88, 1.3, 1.08, 2.6, 1.40, 3.2, 1.60, -0.1, 2.2, -0.1, 2.42, 0.6, 2.62, 0).hit(LEFT_FORE_Y, 1.60).hit(LEFT_FORE_Y, 2.62)
		.key(RIGHT_FORE_Y, 0, 0, 0.76, 0, 0.90, 1.2, 1.08, 2.4, 1.40, 3.0, 1.62, -0.1, 2.4, -0.1, 2.62, 0.6, 2.84, 0).hit(RIGHT_FORE_Y, 1.62).hit(RIGHT_FORE_Y, 2.84)
		.key(LEFT_FORE_Z, 0, 0, 0.84, 0, 1.18, 1.3, 1.60, 2.4, 2.2, 2.4, 2.62, 0.8, 3.5, 0.8).key(RIGHT_FORE_Z, 0, 0, 0.84, 0, 1.18, 1.1, 1.62, 2.2, 2.4, 2.2, 2.84, 0.8, 3.5, 0.8)
		.key(LEFT_FORE_HELD, 0, 0, 1.36, 0, 1.48, 1, 2.75, 1, 2.86, 0).key(RIGHT_FORE_HELD, 0, 0, 1.36, 0, 1.50, 1, 2.96, 1, 3.06, 0)
		.key(LEFT_FORE_LOOSE, 0, 0, 0.72, 0, 0.84, 1, 1.08, 1, 1.28, 0).key(RIGHT_FORE_LOOSE, 0, 0, 0.74, 0, 0.86, 1, 1.08, 1, 1.30, 0)
		.key(TAIL_PITCH, 0, 0, 0.7, 6, 0.98, -24, 1.5, 4, 1.9, 10, 2.7, 0).key(BREATH, 0, 0, 0.7, 1.8, 1.56, 0, 2.1, 1.8, 3.4, 0).key(INTENT, 0, 0, 0.36, 0.9, 1.7, 1, 2.8, 0)
		.key(GO_UP, 0, 0, 0.80, 0, 1.00, 2.1, 1.22, 3.5, 1.42, 2.8, 1.62, 0, 3.5, 0).hit(GO_UP, 1.62)
		.key(GO_AHEAD, 0, 0, 0.44, -0.4, 0.78, -0.5, 0.98, 2.8, 1.62, 15.0, 1.94, 16.2, 2.3, 16.6, 3.5, 16.6);
	/** 奔: three bounds of it, flat along the ground and horns first, and then broadside on its own claws with the sickle coming round after it. */
	public static final Clip RUSH = rush();
	/** 鐮掃: round on its forefeet with the tail let down behind it, and what is on the end of that at the height of a man's ribs all the way. */
	public static final Clip SICKLE_LEFT = new Clip("sickle_left", 3.6F, false)
		.key(HEAD_X, 0, 0, 0.44, 1.5, 0.78, 2.0, 1.3, 1.0, 2.1, 0).key(HEAD_YAW, 0, 0, 0.44, 42, 0.78, 56, 1.25, 24, 2.0, 0).key(HEAD_Y, 0, 0, 0.5, -0.4, 1.2, -0.9, 2.2, 0)
		.key(CHEST_YAW, 0, 0, 0.48, 9, 0.82, 15, 1.4, 8, 2.2, 0).key(PELVIS_YAW, 0, 0, 0.48, -9, 0.78, -17, 1.14, 14, 1.6, 8, 2.4, 0)
		.key(CHEST_ROLL, 0, 0, 0.78, 4, 1.2, 6, 1.9, 0).key(PELVIS_ROLL, 0, 0, 0.78, 5, 1.2, 10, 1.9, 0).key(HEAVE, 0, 0, 0.5, -0.8, 1.1, -1.3, 1.9, -0.6, 2.9, 0)
		.key(TAIL_PITCH, 0, 0, 0.40, 6, 0.86, -44, 1.6, -47, 2.0, -36, 2.7, 0).key(CURL_PITCH, 0, 0, 0.40, 1.0, 0.86, -5.6, 1.6, -6.0, 2.0, -4.6, 2.7, 0)
		.key(TAIL_YAW, 0, 0, 0.46, 18, 0.86, 38, 1.12, 32, 1.54, -44, 2.0, -30, 2.6, 6, 3.3, 0).key(CURL_YAW, 0, 0, 0.86, 3.6, 1.12, 6.0, 1.54, -3.0, 2.0, -4.0, 2.8, 0)
		.key(TAIL_HELD, 0, 0, 0.5, 0.45, 1.0, 0.54, 1.8, 0.5, 2.6, 0).key(JAW, 0, 0, 0.8, 5, 1.3, 22, 2.0, 3, 2.6, 8, 3.2, 0).key(SNARL, 0, 0, 0.4, 0.8, 1.9, 0.8, 3.0, 0)
		.key(EARS, 0, 0, 0.3, 0.7, 2.0, 0.8, 3.0, 0).key(PLATES, 0, 0, 0.8, 0.2, 1.4, 0.5, 2.3, 0).key(BURNS, 0, 0, 0.7, 0.5, 1.5, 0.8, 2.2, 0).key(BREATH, 0, 0, 1.9, 0, 2.5, 1.2, 3.5, 0)
		.key(INTENT, 0, 0, 0.36, 0.7, 1.6, 0.9, 2.5, 0).key(GO_TURN, 0, 0, 0.52, 0, 0.82, 12, 1.2, 68, 1.6, 138, 2.0, 172, 2.5, 184, 3.6, 186);
	public static final Clip SICKLE_RIGHT = SICKLE_LEFT.mirror("sickle_right");
	/** 摔鐮: one look back, the tail drawn right forward over its own shoulders, and the whole length of it brought down on whoever is behind. */
	public static final Clip SICKLE_DOWN = new Clip("sickle_down", 3.7F, false)
		.key(TAIL_PITCH, 0, 0, 0.30, -8, 0.86, 34, 1.06, 40, 1.27, -50, 1.44, -44, 2.2, -40, 2.6, -10, 3.3, 0)
		.key(CURL_PITCH, 0, 0, 0.30, -1.0, 0.86, 3.4, 1.06, 4.4, 1.27, -6.4, 1.44, -5.2, 2.2, -4.8, 2.7, -1.0, 3.3, 0)
		.key(TAIL_HELD, 0, 0, 0.40, 0.4, 1.06, 0.54, 1.5, 0.54, 2.3, 0.4, 2.8, 0.1, 3.4, 0).key(PELVIS_PITCH, 0, 0, 0.40, 5, 0.88, 13, 1.08, 14, 1.28, -13, 1.8, -6, 2.8, 0)
		.key(HEAVE, 0, 0, 0.40, -0.5, 0.92, 0.3, 1.28, -0.9, 2.1, -0.5, 3.0, 0).key(CHEST_PITCH, 0, 0, 0.45, -4, 1.0, -7, 1.28, 6, 2.2, 0)
		.key(HEAD_X, 0, 0, 0.45, 1.5, 1.0, 2.0, 1.9, 0.8, 2.8, 0).key(HEAD_YAW, 0, 0, 0.45, 44, 1.0, 58, 1.9, 28, 2.8, 0).key(HEAD_Y, 0, 0, 0.5, 0.2, 1.25, -0.6, 2.4, 0)
		.key(JAW, 0, 0, 1.08, 2, 1.31, 28, 1.9, 3, 2.5, 14, 3.1, 0).key(SNARL, 0, 0, 0.4, 0.8, 2.4, 0.9, 3.3, 0).key(EARS, 0, 0, 0.3, 0.7, 2.2, 0.9, 3.2, 0)
		.key(PLATES, 0, 0, 0.8, 0.5, 1.3, 0.2, 1.5, 0.6, 2.4, 0).key(BURNS, 0, 0, 0.7, 0.5, 1.24, 1, 1.9, 0.1, 2.6, 0).key(BREATH, 0, 0, 1.0, 1.3, 1.3, 0, 2.2, 1.4, 3.5, 0)
		.key(INTENT, 0, 0, 0.36, 0.7, 1.6, 0.9, 2.7, 0);
	/** 煌震: every plate on it drawn down tight, and then all of them thrown open at once with what was under them. */
	public static final Clip FLARE = new Clip("flare", 3.1F, false)
		.key(HEAVE, 0, 0, 0.5, -0.9, 0.98, -1.4, 1.14, 0.4, 1.5, 0.1, 2.4, 0).key(CHEST_PITCH, 0, 0, 0.5, 6, 0.98, 8, 1.16, -9, 1.6, -4, 2.5, 0)
		.key(PELVIS_PITCH, 0, 0, 0.98, -5, 1.16, 5, 1.9, 0)
		.key(HEAD_Y, 0, 0, 0.5, -0.8, 0.98, -1.2, 1.18, 1.3, 1.7, 0.7, 2.6, 0).key(HEAD_Z, 0, 0, 0.98, -1.6, 1.18, -0.3, 2.4, 0)
		.key(HEAD_PITCH, 0, 0, 0.98, 28, 1.18, -22, 1.7, -10, 2.5, 0)
		.key(PLATES, 0, 0, 0.4, -0.2, 1.02, -0.2, 1.16, 1.25, 1.7, 0.9, 2.6, 0).key(BURNS, 0, 0, 0.6, 0.35, 1.04, 0.5, 1.15, 1, 1.7, 0.6, 2.6, 0)
		.key(TAIL_PITCH, 0, 0, 0.98, -10, 1.2, 14, 1.9, 0).key(TAIL_HELD, 0, 0, 0.8, 0.4, 1.5, 0.3, 2.2, 0).key(JAW, 0, 0, 1.0, 2, 1.20, 40, 1.7, 14, 2.4, 0)
		.key(SNARL, 0, 0, 0.6, 1, 1.9, 0.9, 2.8, 0)
		.key(EARS, 0, 0, 0.3, 1, 1.8, 0.8, 2.8, 0).key(LIDS, 0, 0, 0.8, 0.6, 1.1, 0, 2.6, 0).key(BREATH, 0, 0, 0.9, 2.4, 1.2, -0.4, 2.0, 1.4, 3.0, 0)
		.key(INTENT, 0, 0, 0.4, 0.9, 1.6, 0.9, 2.5, 0);
	/** 後躍: off all four feet at once and out of reach, with its face still to them. */
	public static final Clip SPRING_BACK = new Clip("spring_back", 1.6F, false)
		.key(HEAVE, 0, 0, 0.22, -0.9, 0.42, 0.4, 0.86, -0.8, 1.4, 0).key(SURGE, 0, 0, 0.22, 0.7, 0.46, -0.8, 0.95, -0.7, 1.5, 0).key(RISE, 0, 0, 0.22, -0.9, 0.42, 0.9, 0.82, -0.6, 1.3, 0)
		.key(CHEST_PITCH, 0, 0, 0.22, 6, 0.46, -13, 0.84, 7, 1.3, 0).key(HEAD_Y, 0, 0, 0.26, -0.5, 0.85, -0.7, 1.5, 0).key(JAW, 0, 0, 0.36, 10, 0.72, 22, 1.3, 0)
		.key(SNARL, 0, 0, 0.18, 1, 1.1, 0.9, 1.6, 0).key(EARS, 0, 0, 0.18, 1, 1.0, 0.8, 1.5, 0).key(PLATES, 0, 0, 0.4, 0.5, 0.9, 0.1, 1.5, 0)
		.key(TAIL_PITCH, 0, 0, 0.40, 14, 0.85, -8, 1.4, 0).key(INTENT, 0, 0, 0.2, 0.4, 1.1, 0.3, 1.6, 0).key(GO_UP, 0, 0, 0.27, 0, 0.52, 1.3, 0.80, 0, 1.6, 0).hit(GO_UP, 0.80)
		.key(GO_AHEAD, 0, 0, 0.24, 0.1, 0.52, -5.0, 0.82, -10.6, 1.05, -11.6, 1.6, -11.6);
	/** 側閃: one spring to its left, low, and no more of a mark left where it was than a print. */
	public static final Clip SLIP_LEFT = new Clip("slip_left", 1.35F, false)
		.key(HEAVE, 0, 0, 0.18, -0.9, 0.38, 0.2, 0.70, -0.9, 1.2, 0).key(SWAY, 0, 0, 0.18, -0.7, 0.42, 0.6, 0.74, 0.7, 1.25, 0)
		.key(CHEST_ROLL, 0, 0, 0.20, -9, 0.46, 11, 0.80, 4, 1.25, 0).key(PELVIS_ROLL, 0, 0, 0.20, -6, 0.46, 9, 0.80, 3, 1.25, 0).key(CHEST_YAW, 0, 0, 0.30, -8, 0.66, -11, 1.2, 0)
		.key(HEAD_Y, 0, 0, 0.30, -0.5, 0.70, -0.9, 1.25, 0).key(SNARL, 0, 0, 0.24, 0.8, 1.0, 0.4, 1.3, 0).key(EARS, 0, 0, 0.2, 0.8, 1.2, 0).key(PLATES, 0, 0, 0.34, 0.4, 0.8, 0, 1.3, 0)
		.key(TAIL_YAW, 0, 0, 0.38, -22, 0.84, 12, 1.3, 0).key(INTENT, 0, 0, 0.2, 0.3, 0.9, 0.3, 1.3, 0).key(GO_UP, 0, 0, 0.24, 0, 0.44, 0.9, 0.66, 0, 1.35, 0).hit(GO_UP, 0.66)
		.key(GO_LEFT, 0, 0, 0.16, -0.1, 0.44, 4.4, 0.68, 8.4, 0.92, 9.3, 1.35, 9.3);
	public static final Clip SLIP_RIGHT = SLIP_LEFT.mirror("slip_right");

	private DawnRun() {
	}

	private static Clip pass() {
		Clip clip = new Clip("pass_left", 3.0F, false)
			.key(HEAVE, 0, 0, 0.32, -0.9, 0.56, -1.4, 0.74, 0.2, 1.10, -0.8, 1.6, -1.0, 2.4, 0).key(SIT, 0, 0, 0.30, 0.2, 0.56, 0.45, 0.76, 0, 3.0, 0)
			.key(SWAY, 0, 0, 0.56, -0.9, 0.84, 0.6, 1.2, 0.2, 2.0, 0).key(SURGE, 0, 0, 0.56, -1.2, 0.80, 0.8, 1.3, 0.2, 2.2, 0)
			.key(RISE, 0, 0, 0.56, -0.7, 0.78, 0.5, 1.12, -0.7, 1.7, -0.9, 2.5, 0).key(CHEST_PITCH, 0, 0, 0.56, 4, 0.78, -12, 1.10, 8, 1.8, 4, 2.6, 0)
			.key(CHEST_ROLL, 0, 0, 0.56, -10, 0.88, 17, 1.2, 6, 1.6, -11, 2.4, 0).key(PELVIS_ROLL, 0, 0, 0.56, -6, 0.88, 13, 1.25, 4, 1.65, -12, 2.4, 0)
			.key(CHEST_YAW, 0, 0, 0.56, -9, 0.86, 15, 1.2, 12, 1.7, 16, 2.4, 0).key(PELVIS_YAW, 0, 0, 0.56, 7, 0.88, -9, 1.3, -14, 1.8, -8, 2.4, 0)
			.key(HEAD_X, 0, 0, 0.56, -0.8, 0.86, 1.5, 1.4, 1.8, 2.3, 0).key(HEAD_YAW, 0, 0, 0.6, -8, 0.90, 36, 1.4, 48, 2.0, 16, 2.6, 0)
			.key(HEAD_Y, 0, 0, 0.56, -0.7, 0.86, 0.1, 1.3, -0.6, 2.4, 0)
			.key(JAW, 0, 0, 0.5, 6, 0.84, 34, 1.2, 10, 1.8, 0).key(SNARL, 0, 0, 0.3, 1, 1.9, 0.9, 2.8, 0).key(EARS, 0, 0, 0.24, 1, 1.9, 0.9, 2.8, 0)
			.key(LEFT_FORE_X, 0, 0, 0.60, 0, 0.78, 2.6, 0.92, 2.9, 1.06, 1.2, 1.20, 0.2, 3.0, 0.2).key(LEFT_FORE_Y, 0, 0, 0.60, 0, 0.76, 2.4, 0.92, 1.5, 1.04, 1.0, 1.20, 0)
			.hit(LEFT_FORE_Y, 1.20)
			.key(LEFT_FORE_Z, 0, 0, 0.60, 0, 0.78, 2.7, 0.92, 1.8, 1.06, 0.4, 1.20, 1.2, 3.0, 1.2).key(LEFT_FORE_HELD, 0, 0, 0.58, 0, 0.70, 1, 1.5, 1, 1.62, 0)
			.key(RIGHT_FORE_LOOSE, 0, 0, 0.58, 0, 0.72, 1, 0.94, 1, 1.08, 0).key(PLATES, 0, 0, 0.56, -0.1, 0.84, 0.7, 1.4, 0.4, 2.2, 0)
			.key(BURNS, 0, 0, 0.5, 0.4, 0.88, 0.9, 1.6, 0.3, 2.4, 0)
			.key(TAIL_YAW, 0, 0, 0.56, -12, 0.90, 20, 1.3, 30, 1.8, 14, 2.6, 0).key(TAIL_PITCH, 0, 0, 0.6, 6, 0.86, -18, 1.4, -8, 2.2, 0)
			.key(BREATH, 0, 0, 0.5, 1.4, 1.1, 0, 1.8, 1.4, 2.9, 0).key(INTENT, 0, 0, 0.3, 0.8, 1.3, 1, 2.3, 0)
			.key(GO_UP, 0, 0, 0.62, 0, 0.84, 1.8, 1.12, 0, 3.0, 0).hit(GO_UP, 1.12);
		// by them on its left, and then round to its left on its own feet with half of what it had still under it
		return Drift.along(clip, new double[] {0, 0, 1.06, 0, 1.30, 46, 1.62, 132, 1.92, 166, 2.2, 172, 3.0, 172},
			new double[] {0, 0, 0.34, -0.4, 0.60, -0.5, 0.80, 4.6, 1.12, 14.6, 1.40, 19.6, 1.72, 22.4, 2.05, 23.4, 3.0, 23.4}, new double[] {0, 0, 0.60, 0, 1.12, -4.4, 1.6, -5.2, 3.0, -5.2});
	}

	private static Clip rush() {
		Clip clip = new Clip("rush", 4.6F, false)
			.key(HEAVE, 0, 0, 0.42, -0.6, 0.78, -1.0, 1.0, -0.4, 2.2, -0.4, 2.6, -1.1, 3.3, -0.7, 4.3, 0)
			.key(SURGE, 0, 0, 0.45, -1.1, 0.80, -1.6, 1.05, 0.7, 2.2, 0.3, 2.7, 0.4, 3.4, -0.2, 4.3, 0)
			.key(RISE, 0, 0, 0.45, -0.7, 0.80, -1.1, 1.05, -0.4, 2.2, -0.5, 2.7, -0.8, 3.6, 0).key(HEAD_Y, 0, 0, 0.45, -0.6, 0.80, -0.9, 1.1, -0.8, 2.3, -0.7, 2.8, 0.2, 3.6, 0)
			.key(HEAD_Z, 0, 0, 0.45, -1.0, 0.80, -1.2, 1.15, -0.1, 2.3, 0, 2.8, -0.7, 4.2, 0).key(HEAD_PITCH, 0, 0, 0.5, 16, 0.80, 28, 1.1, 24, 2.2, 20, 2.7, -10, 3.4, 0)
			.key(CHEST_PITCH, 0, 0, 0.45, 5, 0.80, 7, 1.1, 1, 2.3, 3, 2.8, -4, 3.8, 0).key(PELVIS_PITCH, 0, 0, 0.75, -6, 1.05, 4, 2.2, 0, 2.7, -7, 3.4, 0)
			.key(PELVIS_YAW, 0, 0, 0.30, 5, 0.50, -5, 0.70, 4, 0.9, 0, 2.3, 0, 2.7, -14, 3.2, -6, 3.9, 0).key(CHEST_YAW, 0, 0, 2.2, 0, 2.6, 16, 3.1, 12, 3.8, 0)
			.key(CHEST_ROLL, 0, 0, 2.2, 0, 2.6, -13, 3.1, -8, 3.8, 0).key(PELVIS_ROLL, 0, 0, 2.2, 0, 2.6, -14, 3.1, -7, 3.8, 0)
			.key(TAIL_PITCH, 0, 0, 0.75, 8, 1.2, -12, 2.2, -10, 2.55, -42, 3.1, -44, 3.6, -20, 4.3, 0).key(CURL_PITCH, 0, 0, 1.2, -1.5, 2.2, -2.0, 2.55, -5.4, 3.1, -5.6, 3.6, -2.0, 4.3, 0)
			.key(TAIL_YAW, 0, 0, 2.2, 0, 2.5, 34, 2.72, 26, 3.10, -38, 3.5, -20, 4.2, 0).key(CURL_YAW, 0, 0, 2.3, 0, 2.6, 5.0, 3.10, -3.0, 3.6, -2.0, 4.3, 0)
			.key(TAIL_HELD, 0, 0, 2.2, 0.2, 2.6, 0.5, 3.3, 0.5, 4.0, 0)
			.key(JAW, 0, 0, 0.6, 7, 0.9, 4, 1.4, 20, 2.3, 18, 2.8, 32, 3.4, 6, 4.2, 0).key(SNARL, 0, 0, 0.4, 1, 3.0, 1, 4.0, 0).key(EARS, 0, 0, 0.3, 1, 3.0, 1, 4.0, 0)
			.key(PLATES, 0, 0, 0.7, -0.1, 1.1, 0.4, 2.3, 0.5, 2.9, 0.8, 3.6, 0).key(BURNS, 0, 0, 0.6, 0.4, 1.2, 0.9, 2.8, 1, 3.6, 0)
			.key(BREATH, 0, 0, 0.7, 1.6, 1.0, 0, 2.8, 0, 3.3, 1.8, 4.5, 0.5).key(INTENT, 0, 0, 0.4, 0.8, 0.8, 1, 2.6, 1, 3.6, 0);
		return Drift.along(clip, new double[] {0, 0, 2.15, 0, 2.45, 38, 2.85, 104, 3.2, 128, 3.6, 134, 4.6, 134},
			new double[] {0, 0, 0.30, 0, 0.80, -0.6, 1.05, 1.0, 1.5, 9.5, 2.0, 21.0, 2.3, 27.6, 2.7, 33.2, 3.1, 36.0, 3.5, 36.8, 4.6, 36.8}, new double[] {0, 0, 4.6, 0});
	}
}
