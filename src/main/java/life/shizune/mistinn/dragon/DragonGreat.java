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
import static life.shizune.mistinn.living.Channel.GO_LEFT;
import static life.shizune.mistinn.living.Channel.GO_TURN;
import static life.shizune.mistinn.living.Channel.GO_UP;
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
import static life.shizune.mistinn.living.Channel.LEFT_CLAW_HELD;
import static life.shizune.mistinn.living.Channel.LEFT_CLAW_X;
import static life.shizune.mistinn.living.Channel.LEFT_CLAW_Y;
import static life.shizune.mistinn.living.Channel.LEFT_CLAW_Z;
import static life.shizune.mistinn.living.Channel.LEFT_FORE_HELD;
import static life.shizune.mistinn.living.Channel.LEFT_FORE_LOOSE;
import static life.shizune.mistinn.living.Channel.LEFT_FORE_X;
import static life.shizune.mistinn.living.Channel.LEFT_FORE_Y;
import static life.shizune.mistinn.living.Channel.LEFT_FORE_Z;
import static life.shizune.mistinn.living.Channel.LEFT_HIND_HELD;
import static life.shizune.mistinn.living.Channel.LEFT_HIND_LOOSE;
import static life.shizune.mistinn.living.Channel.LEFT_HIND_X;
import static life.shizune.mistinn.living.Channel.LEFT_HIND_Y;
import static life.shizune.mistinn.living.Channel.LEFT_HIND_Z;
import static life.shizune.mistinn.living.Channel.LEFT_WING_FAN;
import static life.shizune.mistinn.living.Channel.LEFT_WING_FOLD;
import static life.shizune.mistinn.living.Channel.LEFT_WING_RAISE;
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
import static life.shizune.mistinn.living.Channel.RIGHT_HIND_LOOSE;
import static life.shizune.mistinn.living.Channel.RIGHT_HIND_X;
import static life.shizune.mistinn.living.Channel.RIGHT_HIND_Y;
import static life.shizune.mistinn.living.Channel.RIGHT_HIND_Z;
import static life.shizune.mistinn.living.Channel.RIGHT_WING_FAN;
import static life.shizune.mistinn.living.Channel.RIGHT_WING_FOLD;
import static life.shizune.mistinn.living.Channel.RIGHT_WING_RAISE;
import static life.shizune.mistinn.living.Channel.RISE;
import static life.shizune.mistinn.living.Channel.SAILS;
import static life.shizune.mistinn.living.Channel.SURGE;
import static life.shizune.mistinn.living.Channel.SWAY;
import static life.shizune.mistinn.living.Channel.TAIL_HELD;
import static life.shizune.mistinn.living.Channel.TAIL_PITCH;
import static life.shizune.mistinn.living.Channel.TAIL_YAW;
import static life.shizune.mistinn.living.Channel.THROAT;

import life.shizune.mistinn.living.Clip;

/** What the white dragon does with the whole of itself: its charge, its tail, its wings against the ground, and its fire. */
public final class DragonGreat {
	/** 貼地衝行: hocks gathered under it and the crown laid level, then everything it has along the ground, and the feet dug in. */
	public static final Clip CHARGE = new Clip("charge", 5.0F, false)
		.key(HEAVE, 0, 0, 0.55, -0.5, 1.05, -0.9, 1.35, -0.35, 2.6, -0.3, 3.1, -0.85, 3.7, -0.5, 4.8, 0)
		.key(SURGE, 0, 0, 0.6, -1.1, 1.06, -1.5, 1.4, 0.5, 2.6, 0.2, 3.0, 0.9, 3.5, -0.3, 4.6, 0)
		.key(RISE, 0, 0, 0.6, -0.4, 1.06, -0.7, 1.4, -0.3, 2.7, -0.4, 3.05, -1.0, 3.7, 0.3, 4.6, 0)
		.key(HEAD_Y, 0, 0, 0.55, -2.4, 1.05, -4.6, 1.5, -4.7, 2.7, -4.6, 3.1, -5.2, 3.7, -1.0, 4.8, 0)
		.key(HEAD_Z, 0, 0, 0.55, -1.8, 1.05, -2.6, 1.45, 1.4, 2.7, 1.6, 3.2, 0.4, 3.9, -1.2, 4.8, 0)
		.key(HEAD_PITCH, 0, 0, 0.6, 18, 1.05, 27, 1.5, 22, 2.7, 20, 3.1, 4, 3.8, 10, 4.7, 0)
		.key(BOW_Y, 0, 0, 0.6, 0.7, 1.05, 1.1, 1.5, 0, 3.6, 0.5, 4.6, 0)
		.key(CHEST_PITCH, 0, 0, 0.6, 5, 1.05, 6, 1.5, 1, 3.0, 5, 3.6, -5, 4.6, 0)
		.key(PELVIS_PITCH, 0, 0, 1.0, -4, 1.4, 3, 2.6, 0, 3.1, -7, 3.8, -2, 4.6, 0)
		.key(LEFT_WING_RAISE, 0, 0, 1.0, -5, 1.6, -3, 2.9, 0, 3.2, 26, 3.9, 8, 4.7, 0)
		.key(RIGHT_WING_RAISE, 0, 0, 1.0, -5, 1.6, -3, 2.9, 0, 3.2, 26, 3.9, 8, 4.7, 0)
		.key(LEFT_WING_FOLD, 0, 0, 2.8, 0, 3.15, -0.42, 3.8, -0.2, 4.6, 0)
		.key(RIGHT_WING_FOLD, 0, 0, 2.8, 0, 3.15, -0.42, 3.8, -0.2, 4.6, 0)
		.key(TAIL_PITCH, 0, 0, 1.0, 7, 1.5, 2, 3.1, -5, 3.8, 7, 4.8, 0)
		.key(JAW, 0, 0, 0.8, 7, 1.2, 3, 1.6, 15, 2.8, 12, 3.4, 3, 4.0, 8, 4.8, 0)
		.key(BREATH, 0, 0, 0.8, 1.6, 1.3, 0, 3.2, 0, 3.7, 1.8, 5.0, 0.6)
		.key(LIDS, 0, 0, 1.2, 0.3, 2.8, 0.3, 3.4, 0)
		.key(INTENT, 0, 0, 0.6, 0.8, 1.05, 1, 3.0, 1, 4.0, 0)
		.key(GO_AHEAD, 0, 0, 0.3, 0, 1.02, -0.5, 1.45, 1.8, 2.0, 9.0, 2.6, 18.5, 3.0, 23.2, 3.4, 25.4, 3.8, 26.0, 5.0, 26.0);

	/** 旋尾: a look over the shoulder, the hind feet set, and the whole of it brought round with the ring at the end of it. */
	public static final Clip TAIL_ROUND_LEFT = new Clip("tail_round_left", 4.2F, false)
		.key(HEAD_X, 0, 0, 0.55, 3.0, 0.95, 4.2, 1.5, 2.2, 2.3, 0.6, 3.6, 0)
		.key(HEAD_Y, 0, 0, 0.55, -2.0, 0.95, -3.4, 1.6, -3.6, 2.6, -2.0, 3.8, 0)
		.key(HEAD_Z, 0, 0, 0.6, -2.4, 0.95, -3.2, 1.5, -1.0, 3.0, 0)
		.key(HEAD_YAW, 0, 0, 0.55, 50, 0.95, 72, 1.5, 34, 2.4, 4, 3.4, 0)
		.key(CHEST_YAW, 0, 0, 0.6, 9, 1.0, 14, 1.6, 10, 2.4, -3, 3.4, 0)
		.key(PELVIS_YAW, 0, 0, 0.6, -6, 0.95, -14, 1.35, 10, 1.9, 6, 2.8, 0)
		.key(CHEST_ROLL, 0, 0, 0.95, 5, 1.4, 11, 2.1, 5, 3.0, 0)
		.key(PELVIS_ROLL, 0, 0, 0.95, 4, 1.4, 9, 2.1, 4, 3.0, 0)
		.key(HEAVE, 0, 0, 0.7, -0.7, 1.3, -1.0, 2.3, -0.7, 3.4, 0)
		.key(SWAY, 0, 0, 0.8, -0.4, 1.5, 0.5, 2.3, 0.2, 3.2, 0)
		.key(TAIL_YAW, 0, 0, 0.5, 14, 0.98, 32, 1.3, 26, 1.75, -40, 2.3, -30, 3.0, 8, 3.8, 0)
		.key(CURL_YAW, 0, 0, 0.98, 4.0, 1.3, 6.5, 1.75, -2.0, 2.3, -4.0, 3.2, 0)
		.key(TAIL_PITCH, 0, 0, 0.6, 5, 1.0, 3, 1.4, -4, 2.2, -2, 3.2, 0)
		.key(TAIL_HELD, 0, 0, 0.7, 0.3, 1.2, 0.5, 2.1, 0.45, 2.8, 0)
		.key(RIGHT_WING_RAISE, 0, 0, 0.9, 6, 1.6, 14, 2.4, 0)
		.key(RIGHT_WING_FOLD, 0, 0, 0.9, -0.05, 1.6, -0.25, 2.6, 0)
		.key(JAW, 0, 0, 1.0, 4, 1.5, 12, 2.3, 0, 2.9, 7, 3.6, 0)
		.key(BREATH, 0, 0, 2.3, 0, 2.8, 1.2, 4.1, 0)
		.key(RIGHT_FORE_Y, 0, 0, 0.98, 0, 1.10, 0.8, 1.24, 0, 1.52, 0, 1.64, 0.8, 1.78, 0, 2.06, 0, 2.19, 0.7, 2.34, 0).hit(RIGHT_FORE_Y, 1.24).hit(RIGHT_FORE_Y, 1.78).hit(RIGHT_FORE_Y, 2.34)
		.key(RIGHT_FORE_X, 0, 0, 0.98, 0, 1.24, 1.0, 1.52, 1.0, 1.78, 1.0, 2.06, 1.0, 2.34, 0.3, 4.2, 0.3)
		.key(RIGHT_FORE_HELD, 0, 0, 0.95, 0, 1.03, 1, 2.44, 1, 2.59, 0)
		.key(LEFT_HIND_Y, 0, 0, 1.08, 0, 1.20, 0.7, 1.34, 0, 1.62, 0, 1.74, 0.7, 1.88, 0, 2.16, 0, 2.29, 0.6, 2.44, 0).hit(LEFT_HIND_Y, 1.34).hit(LEFT_HIND_Y, 1.88).hit(LEFT_HIND_Y, 2.44)
		.key(LEFT_HIND_X, 0, 0, 1.08, 0, 1.34, -1.0, 1.62, -1.0, 1.88, -1.0, 2.16, -1.0, 2.44, -0.3, 4.2, -0.3)
		.key(LEFT_HIND_HELD, 0, 0, 1.05, 0, 1.13, 1, 2.54, 1, 2.69, 0)
		.key(LEFT_FORE_Y, 0, 0, 1.24, 0, 1.36, 0.8, 1.50, 0, 1.78, 0, 1.90, 0.8, 2.04, 0, 2.34, 0, 2.47, 0.6, 2.62, 0).hit(LEFT_FORE_Y, 1.50).hit(LEFT_FORE_Y, 2.04).hit(LEFT_FORE_Y, 2.62)
		.key(LEFT_FORE_X, 0, 0, 1.24, 0, 1.50, 1.0, 1.78, 1.0, 2.04, 0.8, 2.34, 0.8, 2.62, 0.0, 4.2, 0.0)
		.key(LEFT_FORE_HELD, 0, 0, 1.21, 0, 1.29, 1, 2.72, 1, 2.87, 0)
		.key(RIGHT_HIND_Y, 0, 0, 1.34, 0, 1.46, 0.7, 1.60, 0, 1.88, 0, 2.00, 0.7, 2.14, 0, 2.44, 0, 2.56, 0.5, 2.70, 0).hit(RIGHT_HIND_Y, 1.60).hit(RIGHT_HIND_Y, 2.14).hit(RIGHT_HIND_Y, 2.70)
		.key(RIGHT_HIND_X, 0, 0, 1.34, 0, 1.60, -1.0, 1.88, -1.0, 2.14, -0.8, 2.44, -0.8, 2.70, 0.0, 4.2, 0.0)
		.key(RIGHT_HIND_HELD, 0, 0, 1.31, 0, 1.39, 1, 2.80, 1, 2.95, 0)
		.key(INTENT, 0, 0, 0.5, 0.7, 1.9, 0.9, 3.0, 0)
		.key(GO_TURN, 0, 0, 0.7, 0, 1.0, 9, 1.4, 58, 1.85, 122, 2.3, 158, 2.8, 170, 3.1, 170, 4.2, 170);
	public static final Clip TAIL_ROUND_RIGHT = TAIL_ROUND_LEFT.mirror("tail_round_right");

	/** 尾砸: the tail lifted over it until the ring hangs above whoever is behind, let hang there, and brought down. */
	public static final Clip TAIL_DOWN = new Clip("tail_down", 4.4F, false)
		.key(TAIL_PITCH, 0, 0, 0.4, -6, 1.0, 42, 1.3, 48, 1.5, -30, 1.72, -20, 2.1, -14, 3.0, -5, 4.0, 0)
		.key(CURL_PITCH, 0, 0, 0.4, -2, 1.0, 4.5, 1.3, 6.5, 1.5, -6.0, 1.76, -1.6, 2.4, -0.6, 3.4, 0)
		.key(TAIL_HELD, 0, 0, 0.5, 0.35, 1.3, 0.54, 1.72, 0.54, 2.0, 0.2, 2.6, 0.05, 3.4, 0)
		.key(PELVIS_PITCH, 0, 0, 0.5, 5, 1.05, -9, 1.3, -11, 1.52, 9, 2.0, 5, 3.4, 0)
		.key(HEAVE, 0, 0, 0.5, -0.4, 1.1, 0.25, 1.3, 0.3, 1.52, -0.65, 2.2, -0.4, 3.4, 0)
		.key(CHEST_PITCH, 0, 0, 0.6, -4, 1.2, 7, 1.52, -4, 2.4, 0)
		.key(RISE, 0, 0, 0.6, 0.3, 1.2, -0.7, 1.55, 0.3, 2.6, 0)
		.key(SURGE, 0, 0, 0.6, 0.4, 1.2, 0.8, 1.52, -0.4, 2.6, 0)
		.key(HEAD_X, 0, 0, 0.6, 2.2, 1.2, 2.8, 2.0, 1.6, 3.4, 0)
		.key(HEAD_YAW, 0, 0, 0.6, 46, 1.2, 62, 2.0, 34, 3.2, 0)
		.key(HEAD_Y, 0, 0, 1.2, -2.6, 1.6, -1.0, 3.2, 0)
		.key(BOW_X, 0, 0, 0.8, 0.9, 1.6, 0.6, 2.8, 0)
		.key(JAW, 0, 0, 1.3, 2, 1.55, 18, 2.1, 3, 2.8, 0)
		.key(BREATH, 0, 0, 1.6, 0, 2.1, 1.3, 4.0, 0)
		.key(INTENT, 0, 0, 0.5, 0.7, 1.9, 0.8, 3.0, 0);

	/** 單翼拂地: one wing let out along the ground behind, and brought round to the front with the claw in the salt. */
	public static final Clip WING_DRAG_LEFT = new Clip("wing_drag_left", 4.2F, false)
		.key(LEFT_WING_FOLD, 0, 0, 0.55, -0.35, 1.0, -0.78, 1.9, -0.8, 2.5, -0.45, 3.4, 0)
		.key(LEFT_WING_RAISE, 0, 0, 0.5, 34, 0.95, 26, 1.15, 0, 2.0, 0, 2.6, 22, 3.6, 0)
		.key(LEFT_WING_FAN, 0, 0, 1.0, 0.5, 1.9, 0.75, 2.6, 0.1, 3.4, 0)
		.key(LEFT_CLAW_X, 0, 4.0, 0.6, 5.0, 1.1, 5.6, 1.4, 6.2, 1.7, 3.8, 1.95, -0.4, 4.2, -0.4)
		.key(LEFT_CLAW_Z, 0, -5.0, 0.6, -7.0, 1.1, -6.6, 1.4, -0.5, 1.7, 5.0, 1.95, 6.6, 4.2, 6.6)
		.key(LEFT_CLAW_Y, 0, 2.5, 0.7, 2.4, 1.1, 0.25, 1.95, 0.25, 2.2, 2.0, 4.2, 2.0)
		.key(LEFT_CLAW_HELD, 0, 0, 0.55, 0, 1.0, 1, 1.95, 1, 2.45, 0)
		.key(CHEST_YAW, 0, 0, 0.8, 13, 1.1, 12, 1.7, -15, 2.1, -17, 3.2, 0)
		.key(PELVIS_YAW, 0, 0, 0.8, 5, 1.3, -4, 1.9, -7, 3.0, 0)
		.key(CHEST_ROLL, 0, 0, 0.6, 6, 1.15, -13, 1.9, -12, 2.6, -3, 3.4, 0)
		.key(PELVIS_ROLL, 0, 0, 1.15, -4, 1.9, -5, 2.8, 0)
		.key(RISE, 0, 0, 0.6, 0.25, 1.15, -0.9, 1.9, -1.0, 2.8, -0.2, 3.6, 0)
		.key(SWAY, 0, 0, 0.6, -0.5, 1.2, 0.45, 1.9, -0.2, 3.0, 0)
		.key(SURGE, 0, 0, 0.8, -0.5, 1.7, 0.5, 2.8, 0)
		.key(HEAD_X, 0, 0, 0.8, -1.6, 1.4, -2.0, 2.0, 1.0, 3.2, 0)
		.key(HEAD_Y, 0, 0, 0.8, -1.8, 1.5, -3.6, 2.2, -4.2, 3.6, 0)
		.key(HEAD_YAW, 0, 0, 0.8, 22, 1.5, 16, 2.1, -16, 3.2, 0)
		.key(BOW_X, 0, 0, 0.9, -0.8, 1.9, 0.7, 3.0, 0)
		.key(SAILS, 0, 0, 0.6, 0.2, 1.1, 0.8, 1.9, 0.6, 3.0, 0)
		.key(TAIL_YAW, 0, 0, 0.9, -13, 1.8, 18, 3.0, 0)
		.key(JAW, 0, 0, 0.9, 6, 1.4, 14, 2.2, 2, 3.0, 0)
		.key(LEFT_FORE_X, 0, 0, 0.35, 0, 0.8, -0.35, 4.2, -0.35)
		.key(LEFT_FORE_Y, 0, 0, 0.35, 0, 0.58, 0.8, 0.82, 0).hit(LEFT_FORE_Y, 0.82)
		.key(LEFT_FORE_HELD, 0, 0, 0.32, 0, 0.45, 1, 2.2, 1, 2.3, 0)
		.key(BREATH, 0, 0, 2.2, 0, 2.7, 1.1, 4.1, 0)
		.key(INTENT, 0, 0, 0.5, 0.5, 1.9, 0.8, 3.0, 0);
	public static final Clip WING_DRAG_RIGHT = WING_DRAG_LEFT.mirror("wing_drag_right");

	/** 直線吐息: the light goes up the rings of its throat one by one; the jaw comes open late, and what comes out has weight. */
	public static final Clip BREATH_LINE = new Clip("breath_line", 5.6F, false)
		.key(BREATH, 0, 0, 0.9, 2.6, 1.5, 3.2, 1.9, 1.4, 3.3, -0.8, 4.2, 1.4, 5.5, 0)
		.key(CAGE, 0, 0, 0.7, 0.35, 1.5, 0.8, 1.9, 0.55, 3.3, 0.15, 4.4, 0)
		.key(FIRE, 0, 0, 0.8, 0.8, 1.6, 1.4, 3.2, 1.2, 4.0, -0.4, 5.4, 0)
		.key(THROAT, 0, 0, 0.45, 0, 1.55, 1, 3.3, 1, 3.7, 0)
		.key(HEAD_Z, 0, 0, 0.9, -3.0, 1.45, -3.6, 1.72, -0.6, 3.2, 0.2, 4.0, -0.4, 5.2, 0)
		.key(HEAD_Y, 0, 0, 0.9, 0.5, 1.45, 0.9, 1.72, -2.0, 3.2, -2.4, 4.2, -4.0, 5.4, 0)
		.key(HEAD_AIM, 0, 0, 1.5, 0, 1.74, 0.1, 3.2, 0.1, 3.8, 0)
		.key(HEAD_PITCH, 0, 0, 0.9, -10, 1.45, -16, 1.74, 13, 2.4, 9, 3.2, -6, 3.8, 6, 5.0, 0)
		.key(BOW_Y, 0, 0, 0.9, 0.9, 1.45, 1.3, 1.75, -0.4, 3.2, -0.2, 4.2, 0.6, 5.2, 0)
		.key(CHEST_PITCH, 0, 0, 0.9, -5, 1.45, -6, 1.75, 6, 3.2, 3, 4.2, 0)
		.key(RISE, 0, 0, 0.9, 0.2, 1.45, 0.25, 1.75, -0.7, 3.2, -0.5, 4.6, 0)
		.key(SURGE, 0, 0, 0.9, -0.8, 1.45, -1.0, 1.75, 0.35, 1.95, -0.1, 3.2, -0.35, 4.4, 0)
		.key(HEAVE, 0, 0, 1.4, -0.15, 1.75, -0.5, 3.3, -0.4, 4.4, 0)
		.key(JAW, 0, 0, 1.42, 0, 1.62, 9, 1.76, 44, 3.2, 40, 3.5, 12, 3.9, 20, 4.8, 4, 5.4, 0)
		.key(LIDS, 0, 0, 1.6, 0.35, 3.2, 0.45, 3.7, 0.1, 4.6, 0)
		.key(LEFT_WING_RAISE, 0, 0, 1.4, 10, 1.8, -4, 3.2, 4, 4.4, 0)
		.key(RIGHT_WING_RAISE, 0, 0, 1.4, 10, 1.8, -4, 3.2, 4, 4.4, 0)
		.key(LEFT_WING_FOLD, 0, 0, 1.4, -0.10, 1.8, -0.02, 4.4, 0)
		.key(RIGHT_WING_FOLD, 0, 0, 1.4, -0.10, 1.8, -0.02, 4.4, 0)
		.key(TAIL_PITCH, 0, 0, 1.3, 9, 1.8, -5, 3.0, 2, 4.0, 0)
		.key(LEFT_FORE_Z, 0, 0, 0.5, 0, 1.0, -0.7, 5.6, -0.7)
		.key(LEFT_FORE_Y, 0, 0, 0.5, 0, 0.76, 0.7, 1.02, 0).hit(LEFT_FORE_Y, 1.02)
		.key(LEFT_FORE_HELD, 0, 0, 0.47, 0, 0.6, 1, 3.4, 1, 3.5, 0)
		.key(INTENT, 0, 0, 0.6, 0.6, 1.5, 1, 3.3, 1, 4.4, 0);

	/** 倒身壓: up on its hocks as high as a mast, and then no longer held up. */
	public static final Clip REAR_FALL = new Clip("rear_fall", 5.6F, false)
		.key(HEAVE, 0, 0, 0.55, -0.7, 1.3, 0.3, 1.8, 0.35, 2.15, -0.6, 3.0, -0.4, 4.4, 0)
		.key(SURGE, 0, 0, 0.55, -0.5, 1.3, -1.3, 1.75, -1.1, 2.15, 1.3, 3.2, 0.9, 4.6, 0)
		.key(REAR, 0, 0, 0.5, -3, 1.35, 46, 1.75, 50, 2.16, -5, 2.5, -2, 3.2, 0)
		.key(RISE, 0, 0, 0.5, -0.8, 1.2, 0.4, 2.18, -1.7, 2.6, -1.3, 3.6, -1.1, 4.7, 0)
		.key(CHEST_PITCH, 0, 0, 0.55, 5, 1.3, -6, 1.8, 2, 2.18, 8, 2.8, 4, 4.4, 0)
		.key(HEAD_Y, 0, 0, 0.5, -2.4, 1.4, 0.4, 1.9, 0.8, 2.3, -5.2, 2.9, -5.0, 3.8, -4.2, 5.2, 0)
		.key(HEAD_Z, 0, 0, 1.4, -0.8, 1.8, 0.2, 2.3, 0.6, 3.8, 0, 5.0, 0)
		.key(HEAD_PITCH, 0, 0, 0.6, 14, 1.4, 30, 1.8, 42, 2.25, 4, 3.2, 14, 4.8, 0)
		.key(JAW, 0, 0, 1.2, 3, 1.8, 20, 2.2, 30, 2.7, 5, 3.3, 15, 4.2, 3, 5.0, 0)
		.key(LEFT_WING_RAISE, 0, 0, 0.6, -6, 1.4, 30, 1.8, 34, 2.2, -8, 3.4, 0)
		.key(RIGHT_WING_RAISE, 0, 0, 0.6, -6, 1.4, 30, 1.8, 34, 2.2, -8, 3.4, 0)
		.key(LEFT_WING_FOLD, 0, 0, 0.8, 0, 1.5, -0.38, 1.9, -0.42, 2.4, -0.1, 3.4, 0)
		.key(RIGHT_WING_FOLD, 0, 0, 0.8, 0, 1.5, -0.38, 1.9, -0.42, 2.4, -0.1, 3.4, 0)
		.key(TAIL_PITCH, 0, 0, 0.6, 6, 1.5, -6, 2.2, 12, 3.0, 0)
		.key(BREATH, 0, 0, 1.4, 2.4, 2.1, 0, 2.7, 2.2, 5.0, 0.4)
		.key(LIDS, 0, 0, 2.1, 0, 2.2, 0.9, 2.6, 0.3, 4.0, 0)
		.key(LEFT_FORE_Z, 0, 0, 1.4, 0.8, 2.12, 2.9, 5.6, 2.9)
		.key(RIGHT_FORE_Z, 0, 0, 1.4, 0.6, 2.16, 2.5, 5.6, 2.5)
		.key(LEFT_FORE_HELD, 0, 0, 1.7, 0, 1.9, 1, 3.6, 1, 3.8, 0)
		.key(RIGHT_FORE_HELD, 0, 0, 1.7, 0, 1.9, 1, 3.9, 1, 4.1, 0)
		.key(INTENT, 0, 0, 1.0, 0.9, 2.3, 1, 3.6, 0.2, 5.0, 0)
		.key(GO_AHEAD, 0, 0, 1.4, 0, 2.16, 3.6, 5.6, 3.6);

	/** 側移護燈: two quick feet to its left, and the side with the lamps on it turned away. */
	public static final Clip SIDESTEP_LEFT = new Clip("sidestep_left", 1.7F, false)
		.key(HEAVE, 0, 0, 0.26, -0.55, 0.6, 0.15, 0.95, -0.5, 1.5, 0)
		.key(SWAY, 0, 0, 0.26, -0.6, 0.6, 0.5, 1.0, 0.5, 1.6, 0)
		.key(CHEST_ROLL, 0, 0, 0.3, -6, 0.65, 8, 1.1, 3, 1.6, 0)
		.key(PELVIS_ROLL, 0, 0, 0.3, -4, 0.65, 6, 1.1, 2, 1.6, 0)
		.key(CHEST_YAW, 0, 0, 0.4, -6, 0.9, -9, 1.5, 0)
		.key(HEAD_X, 0, 0, 0.35, -1.0, 0.8, -1.8, 1.5, 0)
		.key(HEAD_Y, 0, 0, 0.4, -1.4, 0.9, -2.0, 1.6, 0)
		.key(LEFT_WING_RAISE, 0, 0, 0.5, 13, 1.0, -4, 1.5, 0)
		.key(RIGHT_WING_RAISE, 0, 0, 0.5, 16, 1.0, -4, 1.5, 0)
		.key(TAIL_YAW, 0, 0, 0.5, -16, 1.1, 8, 1.7, 0)
		.key(LEFT_FORE_Y, 0, 0, 0.24, 0, 0.38, 0.7, 0.54, 0, 0.72, 0, 0.85, 0.6, 1.00, 0).hit(LEFT_FORE_Y, 0.54).hit(LEFT_FORE_Y, 1.00)
		.key(LEFT_FORE_X, 0, 0, 0.24, 0, 0.54, 1.3, 0.72, 1.3, 1.00, 0.6, 1.7, 0.6)
		.key(LEFT_FORE_HELD, 0, 0, 0.21, 0, 0.29, 1, 1.10, 1, 1.25, 0)
		.key(LEFT_HIND_Y, 0, 0, 0.30, 0, 0.43, 0.6, 0.60, 0, 0.78, 0, 0.91, 0.5, 1.06, 0).hit(LEFT_HIND_Y, 0.60).hit(LEFT_HIND_Y, 1.06)
		.key(LEFT_HIND_X, 0, 0, 0.30, 0, 0.60, 1.3, 0.78, 1.3, 1.06, 0.6, 1.7, 0.6)
		.key(LEFT_HIND_HELD, 0, 0, 0.27, 0, 0.35, 1, 1.16, 1, 1.31, 0)
		.key(RIGHT_FORE_Y, 0, 0, 0.46, 0, 0.59, 0.7, 0.76, 0, 0.94, 0, 1.07, 0.5, 1.22, 0).hit(RIGHT_FORE_Y, 0.76).hit(RIGHT_FORE_Y, 1.22)
		.key(RIGHT_FORE_X, 0, 0, 0.46, 0, 0.76, 0.9, 0.94, 0.9, 1.22, 0, 1.7, 0)
		.key(RIGHT_FORE_HELD, 0, 0, 0.43, 0, 0.51, 1, 1.32, 1, 1.47, 0)
		.key(RIGHT_HIND_Y, 0, 0, 0.52, 0, 0.66, 0.6, 0.82, 0, 1.00, 0, 1.13, 0.5, 1.28, 0).hit(RIGHT_HIND_Y, 0.82).hit(RIGHT_HIND_Y, 1.28)
		.key(RIGHT_HIND_X, 0, 0, 0.52, 0, 0.82, 0.9, 1.00, 0.9, 1.28, 0, 1.7, 0)
		.key(RIGHT_HIND_HELD, 0, 0, 0.49, 0, 0.57, 1, 1.38, 1, 1.53, 0)
		.key(INTENT, 0, 0, 0.3, 0.3, 1.0, 0.3, 1.6, 0)
		.key(GO_LEFT, 0, 0, 0.2, -0.1, 0.55, 2.6, 0.9, 5.4, 1.2, 6.0, 1.7, 6.0);
	public static final Clip SIDESTEP_RIGHT = SIDESTEP_LEFT.mirror("sidestep_right");

	/** 短撤步: out of reach and no farther, the head still on you. */
	public static final Clip BACKSTEP = new Clip("backstep", 1.6F, false)
		.key(SURGE, 0, 0, 0.25, 0.4, 0.7, -0.8, 1.5, 0)
		.key(HEAVE, 0, 0, 0.25, -0.5, 0.6, 0.1, 0.95, -0.4, 1.5, 0)
		.key(HEAD_Z, 0, 0, 0.4, 0.8, 0.8, -1.6, 1.5, 0)
		.key(HEAD_Y, 0, 0, 0.6, -2.4, 1.1, -2.0, 1.6, 0)
		.key(CHEST_PITCH, 0, 0, 0.3, 4, 0.7, -5, 1.4, 0)
		.key(JAW, 0, 0, 0.5, 6, 0.9, 12, 1.4, 0)
		.key(TAIL_PITCH, 0, 0, 0.5, 8, 1.0, -3, 1.5, 0)
		.key(LEFT_HIND_Y, 0, 0, 0.22, 0, 0.35, 0.6, 0.50, 0, 0.70, 0, 0.83, 0.5, 0.98, 0).hit(LEFT_HIND_Y, 0.50).hit(LEFT_HIND_Y, 0.98)
		.key(LEFT_HIND_Z, 0, 0, 0.22, 0, 0.50, -1.3, 0.70, -1.3, 0.98, -0.4, 1.6, -0.4)
		.key(LEFT_HIND_HELD, 0, 0, 0.19, 0, 0.27, 1, 1.08, 1, 1.23, 0)
		.key(RIGHT_HIND_Y, 0, 0, 0.28, 0, 0.41, 0.6, 0.56, 0, 0.78, 0, 0.91, 0.5, 1.06, 0).hit(RIGHT_HIND_Y, 0.56).hit(RIGHT_HIND_Y, 1.06)
		.key(RIGHT_HIND_Z, 0, 0, 0.28, 0, 0.56, -1.3, 0.78, -1.3, 1.06, -0.2, 1.6, -0.2)
		.key(RIGHT_HIND_HELD, 0, 0, 0.25, 0, 0.33, 1, 1.16, 1, 1.31, 0)
		.key(LEFT_FORE_Y, 0, 0, 0.40, 0, 0.53, 0.6, 0.68, 0, 0.90, 0, 1.03, 0.5, 1.18, 0).hit(LEFT_FORE_Y, 0.68).hit(LEFT_FORE_Y, 1.18)
		.key(LEFT_FORE_Z, 0, 0, 0.40, 0, 0.68, -1.0, 0.90, -1.0, 1.18, 0, 1.6, 0)
		.key(LEFT_FORE_HELD, 0, 0, 0.37, 0, 0.45, 1, 1.28, 1, 1.43, 0)
		.key(RIGHT_FORE_Y, 0, 0, 0.46, 0, 0.59, 0.6, 0.74, 0, 0.98, 0, 1.11, 0.5, 1.26, 0).hit(RIGHT_FORE_Y, 0.74).hit(RIGHT_FORE_Y, 1.26)
		.key(RIGHT_FORE_Z, 0, 0, 0.46, 0, 0.74, -1.0, 0.98, -1.0, 1.26, 0, 1.6, 0)
		.key(RIGHT_FORE_HELD, 0, 0, 0.43, 0, 0.51, 1, 1.36, 1, 1.51, 0)
		.key(INTENT, 0, 0, 0.3, 0.5, 1.1, 0.5, 1.6, 0)
		.key(GO_AHEAD, 0, 0, 0.18, 0.1, 0.5, -1.7, 0.85, -4.0, 1.15, -4.6, 1.6, -4.6);

	/** 後躍: all four from the ground at once with one clap of the wings, and down again well out of it, low. */
	public static final Clip LEAP_BACK = new Clip("leap_back", 3.0F, false)
		.key(HEAVE, 0, 0, 0.45, -1.3, 0.72, 0.3, 1.55, 0, 1.75, -1.2, 2.2, -0.6, 2.9, 0)
		.key(SURGE, 0, 0, 0.45, 0.7, 0.8, -0.4, 1.6, 0, 2.6, 0)
		.key(LEFT_WING_RAISE, 0, 0, 0.42, 30, 0.6, 56, 0.86, -22, 1.2, 14, 1.7, 20, 2.3, 4, 2.9, 0)
		.key(RIGHT_WING_RAISE, 0, 0, 0.42, 30, 0.6, 56, 0.86, -22, 1.2, 14, 1.7, 20, 2.3, 4, 2.9, 0)
		.key(LEFT_WING_FOLD, 0, 0, 0.3, -0.2, 0.55, -0.72, 0.9, -0.75, 1.5, -0.6, 2.0, -0.3, 2.7, 0)
		.key(RIGHT_WING_FOLD, 0, 0, 0.3, -0.2, 0.55, -0.72, 0.9, -0.75, 1.5, -0.6, 2.0, -0.3, 2.7, 0)
		.key(LEFT_WING_FAN, 0, 0, 0.6, 0.6, 1.4, 0.5, 2.2, 0)
		.key(RIGHT_WING_FAN, 0, 0, 0.6, 0.6, 1.4, 0.5, 2.2, 0)
		.key(CHEST_PITCH, 0, 0, 0.45, 5, 0.85, -8, 1.5, -3, 1.8, 5, 2.5, 0)
		.key(HEAD_Y, 0, 0, 0.45, -2.0, 0.9, 0.6, 1.5, 0, 1.85, -3.8, 2.4, -2.6, 3.0, 0)
		.key(HEAD_Z, 0, 0, 0.45, -1.0, 0.9, 1.0, 1.8, -0.5, 2.8, 0)
		.key(JAW, 0, 0, 0.6, 5, 0.9, 15, 1.4, 3, 1.85, 10, 2.5, 0)
		.key(TAIL_PITCH, 0, 0, 0.5, 6, 0.9, -12, 1.6, 8, 2.3, 0)
		.key(LEFT_FORE_LOOSE, 0, 0, 0.62, 0, 0.78, 1, 1.42, 1, 1.62, 0)
		.key(RIGHT_FORE_LOOSE, 0, 0, 0.62, 0, 0.78, 1, 1.46, 1, 1.66, 0)
		.key(LEFT_HIND_LOOSE, 0, 0, 0.72, 0, 0.88, 1, 1.36, 1, 1.55, 0)
		.key(RIGHT_HIND_LOOSE, 0, 0, 0.72, 0, 0.88, 1, 1.38, 1, 1.57, 0)
		.key(BREATH, 0, 0, 1.8, 0.4, 2.9, 0)
		.key(INTENT, 0, 0, 0.4, 0.5, 1.8, 0.4, 2.8, 0)
		.key(GO_UP, 0, 0, 0.62, 0, 0.9, 1.5, 1.15, 1.9, 1.4, 1.2, 1.62, 0, 3.0, 0)
		.key(GO_AHEAD, 0, 0, 0.55, 0, 0.8, -2.8, 1.2, -8.2, 1.6, -12.4, 1.85, -13.4, 2.2, -13.6, 3.0, -13.6);

	/** 抖鹽: shaken off from the head back, and everything standing under it salted. */
	public static final Clip SHAKE = new Clip("shake", 3.4F, false)
		.key(HEAVE, 0, 0, 0.5, -0.45, 1.6, -0.35, 2.6, 0)
		.key(HEAD_ROLL, 0, 0, 0.55, 16, 0.75, -26, 0.95, 26, 1.15, -24, 1.35, 20, 1.6, -9, 2.0, 0)
		.key(HEAD_YAW, 0, 0, 0.55, -10, 0.75, 14, 0.95, -14, 1.15, 12, 1.35, -9, 1.7, 0)
		.key(CHEST_ROLL, 0, 0, 0.72, 0, 0.92, -11, 1.12, 12, 1.32, -12, 1.52, 10, 1.75, -5, 2.1, 0)
		.key(PELVIS_ROLL, 0, 0, 0.95, 0, 1.15, -9, 1.35, 10, 1.55, -10, 1.75, 8, 1.95, -4, 2.3, 0)
		.key(TAIL_YAW, 0, 0, 1.2, 0, 1.4, 20, 1.6, -22, 1.8, 20, 2.0, -13, 2.4, 0)
		.key(LEFT_WING_RAISE, 0, 0, 0.8, 10, 1.0, -4, 1.2, 14, 1.4, -4, 1.6, 12, 1.9, 0)
		.key(RIGHT_WING_RAISE, 0, 0, 0.8, 0, 1.0, 13, 1.2, -4, 1.4, 14, 1.6, -3, 1.9, 0)
		.key(LEFT_WING_FOLD, 0, 0, 0.9, -0.16, 1.7, -0.12, 2.3, 0)
		.key(RIGHT_WING_FOLD, 0, 0, 0.9, -0.16, 1.7, -0.12, 2.3, 0)
		.key(HEAD_Y, 0, 0, 0.5, -2.8, 1.6, -2.2, 2.6, 0.4, 3.3, 0)
		.key(HEAD_PITCH, 0, 0, 0.5, 14, 1.7, 8, 2.4, -6, 3.2, 0)
		.key(JAW, 0, 0, 0.6, 8, 1.5, 6, 2.2, 0, 2.5, 11, 3.0, 0)
		.key(LIDS, 0, 0, 0.55, 1, 1.5, 1, 1.9, 0)
		.key(BREATH, 0, 0, 0.5, 1.8, 2.2, 0, 2.6, 1.6, 3.3, 0)
		.key(INTENT, 0, 0, 0.5, 0.8, 1.7, 0.7, 2.6, 0);

	private DragonGreat() {
	}
}
