package life.shizune.mistinn.dragon;

import static life.shizune.mistinn.living.Channel.BREATH;
import static life.shizune.mistinn.living.Channel.CAGE;
import static life.shizune.mistinn.living.Channel.CHEST_PITCH;
import static life.shizune.mistinn.living.Channel.CHEST_ROLL;
import static life.shizune.mistinn.living.Channel.CHEST_YAW;
import static life.shizune.mistinn.living.Channel.CURL_PITCH;
import static life.shizune.mistinn.living.Channel.FIRE;
import static life.shizune.mistinn.living.Channel.GO_AHEAD;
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
import static life.shizune.mistinn.living.Channel.LEFT_HIND_LOOSE;
import static life.shizune.mistinn.living.Channel.LEFT_HIND_X;
import static life.shizune.mistinn.living.Channel.LEFT_HIND_Y;
import static life.shizune.mistinn.living.Channel.LEFT_HIND_Z;
import static life.shizune.mistinn.living.Channel.LEFT_WING_FOLD;
import static life.shizune.mistinn.living.Channel.LEFT_WING_RAISE;
import static life.shizune.mistinn.living.Channel.LEFT_WING_SWEEP;
import static life.shizune.mistinn.living.Channel.LIDS;
import static life.shizune.mistinn.living.Channel.PELVIS_PITCH;
import static life.shizune.mistinn.living.Channel.PELVIS_ROLL;
import static life.shizune.mistinn.living.Channel.PELVIS_YAW;
import static life.shizune.mistinn.living.Channel.REAR;
import static life.shizune.mistinn.living.Channel.RIGHT_FORE_LOOSE;
import static life.shizune.mistinn.living.Channel.RIGHT_FORE_Z;
import static life.shizune.mistinn.living.Channel.RIGHT_HIND_LOOSE;
import static life.shizune.mistinn.living.Channel.RIGHT_HIND_Z;
import static life.shizune.mistinn.living.Channel.RIGHT_WING_FOLD;
import static life.shizune.mistinn.living.Channel.RIGHT_WING_RAISE;
import static life.shizune.mistinn.living.Channel.RISE;
import static life.shizune.mistinn.living.Channel.SIT;
import static life.shizune.mistinn.living.Channel.SURGE;
import static life.shizune.mistinn.living.Channel.SWAY;
import static life.shizune.mistinn.living.Channel.TAIL_PITCH;
import static life.shizune.mistinn.living.Channel.TAIL_YAW;
import static life.shizune.mistinn.living.Channel.TOPPLE;

import life.shizune.mistinn.living.Clip;

/** What is done to the white dragon, and what it cannot help doing then. */
public final class DragonFeels {
	/** Struck about the head: snatched back and away from it. */
	public static final Clip FLINCH_HEAD = new Clip("flinch_head", 0.95F, false)
		.key(HEAD_Z, 0, 0, 0.13, -1.9, 0.4, -1.3, 0.9, 0)
		.key(HEAD_Y, 0, 0, 0.13, 1.1, 0.4, 0.6, 0.9, 0)
		.key(HEAD_ROLL, 0, 0, 0.12, 13, 0.32, -9, 0.6, 3, 0.9, 0)
		.key(HEAD_PITCH, 0, 0, 0.13, -14, 0.4, 5, 0.9, 0)
		.key(LIDS, 0, 0, 0.07, 1, 0.3, 0.6, 0.6, 0)
		.key(JAW, 0, 0, 0.14, 16, 0.5, 3, 0.9, 0)
		.key(CHEST_PITCH, 0, 0, 0.19, -5, 0.55, 2.2, 0.92, 0)
		.key(SURGE, 0, 0, 0.2, -0.66, 0.4, -0.4, 0.69, 0.14, 0.92, 0)
		.key(HEAVE, 0, 0, 0.13, 0, 0.32, -0.43, 0.54, -0.18, 0.78, 0.04, 0.93, 0)
		.key(RISE, 0, 0, 0.19, 0.3, 0.35, 0.16, 0.58, -0.22, 0.91, 0)
		.key(LEFT_WING_RAISE, 0, 0, 0.12, -2, 0.34, 10, 0.64, -3, 0.93, 0)
		.key(RIGHT_WING_RAISE, 0, 0, 0.14, -2, 0.38, 8, 0.68, -2, 0.94, 0);
	/** Struck in its left flank: bent round it. */
	public static final Clip FLINCH_LEFT = new Clip("flinch_left", 1.05F, false)
		.key(SWAY, 0, 0, 0.16, -0.7, 0.5, -0.3, 1.0, 0)
		.key(CHEST_ROLL, 0, 0, 0.15, 8, 0.45, -3, 1.0, 0)
		.key(PELVIS_ROLL, 0, 0, 0.18, 6, 0.5, -2, 1.0, 0)
		.key(CHEST_YAW, 0, 0, 0.18, 8, 0.6, 2, 1.0, 0)
		.key(PELVIS_YAW, 0, 0, 0.18, -7, 0.6, -1, 1.0, 0)
		.key(HEAD_X, 0, 0, 0.24, 1.9, 0.6, 0.8, 1.0, 0)
		.key(HEAD_YAW, 0, 0, 0.24, 24, 0.6, 9, 1.0, 0)
		.key(JAW, 0, 0, 0.2, 13, 0.6, 2, 1.0, 0)
		.key(LIDS, 0, 0, 0.1, 0.8, 0.4, 0)
		.key(TAIL_YAW, 0, 0, 0.25, 14, 0.7, -5, 1.0, 0);
	public static final Clip FLINCH_RIGHT = FLINCH_LEFT.mirror("flinch_right");
	/** Struck from behind: the hindquarters tucked, and the tail drawn in. */
	public static final Clip FLINCH_BACK = new Clip("flinch_back", 1.05F, false)
		.key(PELVIS_PITCH, 0, 0, 0.17, -9, 0.55, 2, 1.0, 0)
		.key(SURGE, 0, 0, 0.18, 0.7, 0.6, 0.2, 1.0, 0)
		.key(HEAVE, 0, 0, 0.2, -0.4, 0.6, 0, 1.0, 0)
		.key(TAIL_PITCH, 0, 0, 0.2, -12, 0.6, 6, 1.0, 0)
		.key(CURL_PITCH, 0, 0, 0.25, -2, 0.8, 0)
		.key(HEAD_Y, 0, 0, 0.24, 1.2, 0.6, 0.4, 1.0, 0)
		.key(HEAD_YAW, 0, 0, 0.3, 26, 0.7, 14, 1.0, 0)
		.key(JAW, 0, 0, 0.2, 11, 0.6, 0);

	/** 踉蹌: whatever it was about is knocked out of it, and two feet have to be found again. */
	public static final Clip STAGGER = new Clip("stagger", 2.6F, false)
		.key(SURGE, 0, 0, 0.2, -1.1, 0.6, -0.8, 1.1, -0.2, 2.4, 0)
		.key(HEAVE, 0, 0, 0.3, -0.7, 0.9, -1.0, 1.6, -0.5, 2.5, 0)
		.key(CHEST_ROLL, 0, 0, 0.3, 12, 0.8, -9, 1.3, 4, 2.2, 0)
		.key(PELVIS_ROLL, 0, 0, 0.35, 7, 0.9, -8, 1.5, 2, 2.2, 0)
		.key(CHEST_PITCH, 0, 0, 0.22, -9, 0.8, 7, 1.6, 3, 2.4, 0)
		.key(HEAD_Y, 0, 0, 0.22, 1.9, 0.8, -4.0, 1.4, -4.6, 2.4, 0)
		.key(HEAD_X, 0, 0, 0.3, -1.6, 0.9, 1.9, 1.5, -0.6, 2.3, 0)
		.key(HEAD_ROLL, 0, 0, 0.3, -22, 0.9, 20, 1.5, -8, 2.2, 0)
		.key(HEAD_PITCH, 0, 0, 0.22, -20, 0.8, 14, 2.2, 0)
		.key(JAW, 0, 0, 0.2, 30, 0.7, 12, 1.3, 16, 2.2, 0)
		.key(LIDS, 0, 0, 0.1, 1, 0.6, 0.4, 1.5, 0.3, 2.2, 0)
		.key(LEFT_WING_RAISE, 0, 0, 0.4, 24, 1.0, -8, 1.8, 4, 2.4, 0)
		.key(RIGHT_WING_RAISE, 0, 0, 0.45, 12, 0.9, 20, 1.6, -4, 2.4, 0)
		.key(LEFT_WING_FOLD, 0, 0, 0.4, -0.34, 1.2, -0.1, 2.0, 0)
		.key(RIGHT_WING_FOLD, 0, 0, 0.5, -0.4, 1.2, -0.1, 2.0, 0)
		.key(TAIL_YAW, 0, 0, 0.4, 20, 1.0, -16, 1.8, 0)
		.key(BREATH, 0, 0, 0.9, 1.8, 2.5, 0.6)
		.key(INTENT, 0, 0, 0.1, 0.9, 1.6, 0.8, 2.5, 0)
		.key(GO_AHEAD, 0, 0, 0.5, -1.5, 1.0, -2.2, 2.6, -2.2);

	/** 破角: the horn goes, on its left, and its head goes after it. */
	public static final Clip HORN_LEFT = new Clip("horn_left", 3.4F, false)
		.key(HEAD_X, 0, 0, 0.18, -3.4, 0.6, -2.6, 1.2, 1.4, 2.0, -0.6, 3.2, 0)
		.key(HEAD_Y, 0, 0, 0.18, -1.0, 0.7, -5.4, 1.3, -5.8, 2.2, -4.6, 3.3, 0)
		.key(HEAD_ROLL, 0, 0, 0.16, -40, 0.7, -26, 1.2, 18, 1.5, -20, 1.8, 14, 2.4, 0)
		.key(HEAD_PITCH, 0, 0, 0.2, -16, 0.8, 22, 2.2, 18, 3.2, 0)
		.key(CHEST_YAW, 0, 0, 0.3, -11, 1.0, -4, 2.2, 0)
		.key(CHEST_ROLL, 0, 0, 0.3, -9, 1.1, 4, 2.4, 0)
		.key(CHEST_PITCH, 0, 0, 0.7, 7, 2.2, 4, 3.2, 0)
		.key(RISE, 0, 0, 0.7, -1.4, 2.0, -1.2, 3.2, 0)
		.key(SURGE, 0, 0, 0.25, -0.9, 1.2, -0.5, 3.0, 0)
		.key(JAW, 0, 0, 0.15, 38, 0.6, 26, 1.0, 34, 1.7, 8, 2.4, 14, 3.2, 0)
		.key(LIDS, 0, 0, 0.1, 1, 1.4, 0.8, 2.2, 0.2, 3.2, 0)
		.key(LEFT_FORE_Y, 0, 0, 1.0, 0, 1.3, 2.4, 1.6, 2.6, 1.9, 2.4, 2.3, 0).hit(LEFT_FORE_Y, 2.3)
		.key(LEFT_FORE_Z, 0, 0, 1.0, 0, 1.3, 1.5, 1.6, 2.2, 1.9, 1.5, 2.3, 0, 3.4, 0)
		.key(LEFT_FORE_HELD, 0, 0, 0.95, 0, 1.1, 1, 2.5, 1, 2.6, 0)
		.key(TAIL_YAW, 0, 0, 0.3, 20, 1.0, -16, 2.0, 0)
		.key(BREATH, 0, 0, 1.0, 2.0, 3.4, 0.6)
		.key(INTENT, 0, 0, 0.1, 1, 2.2, 1, 3.2, 0);
	public static final Clip HORN_RIGHT = HORN_LEFT.mirror("horn_right");

	/** 破翼: the left wing lets go at the root, trails, and is gathered up again piece by piece. */
	public static final Clip WING_LEFT = new Clip("wing_left", 3.6F, false)
		.key(LEFT_WING_FOLD, 0, 0, 0.2, -0.75, 1.0, -0.85, 1.7, -0.6, 2.1, -0.66, 2.9, -0.2, 3.5, 0)
		.key(LEFT_WING_RAISE, 0, 0, 0.18, 40, 0.6, -46, 1.6, -54, 2.0, -34, 2.3, -44, 3.0, 8, 3.5, 0)
		.key(LEFT_WING_SWEEP, 0, 0, 0.2, 24, 1.0, 14, 2.2, 4, 3.2, 0)
		.key(CHEST_ROLL, 0, 0, 0.25, 13, 0.7, -10, 1.8, -8, 3.0, 0)
		.key(PELVIS_ROLL, 0, 0, 0.7, -5, 1.8, -4, 3.0, 0)
		.key(SWAY, 0, 0, 0.25, -0.8, 0.8, 0.5, 2.8, 0)
		.key(RISE, 0, 0, 0.7, -1.2, 1.9, -1.0, 3.2, 0)
		.key(HEAD_X, 0, 0, 0.25, -1.6, 0.9, 3.0, 1.9, 3.2, 3.2, 0)
		.key(HEAD_YAW, 0, 0, 0.25, -16, 0.9, 70, 1.9, 76, 3.0, 0)
		.key(HEAD_Y, 0, 0, 0.25, 1.6, 0.9, -2.6, 2.0, -3.0, 3.3, 0)
		.key(HEAD_Z, 0, 0, 0.9, -3.0, 2.0, -3.0, 3.2, 0)
		.key(JAW, 0, 0, 0.16, 36, 0.8, 16, 1.4, 22, 2.0, 4, 3.0, 0)
		.key(LIDS, 0, 0, 0.1, 1, 0.6, 0.2, 2.8, 0)
		.key(TAIL_YAW, 0, 0, 0.4, -18, 1.2, 14, 2.6, 0)
		.key(BREATH, 0, 0, 1.0, 1.8, 3.6, 0.5)
		.key(INTENT, 0, 0, 0.1, 1, 2.4, 1, 3.4, 0);
	public static final Clip WING_RIGHT = WING_LEFT.mirror("wing_right");

	/** 破胸: the salt over its breast goes, and what is behind it is laid bare. It covers it with its own neck. */
	public static final Clip CHEST = new Clip("chest_broken", 4.0F, false)
		.key(CAGE, 0, 0, 0.2, 1, 1.0, 0.7, 2.4, 0.5, 3.8, 0)
		.key(FIRE, 0, 0, 0.2, 2.2, 0.9, 0.4, 1.5, 1.2, 2.4, 0.3, 4.0, 0)
		.key(SURGE, 0, 0, 0.22, -1.1, 0.9, -1.1, 2.2, -0.8, 3.8, 0)
		.key(REAR, 0, 0, 0.35, 6, 0.8, 1, 1.4, 0)
		.key(HEAVE, 0, 0, 0.3, -0.5, 1.0, -1.0, 2.4, -0.9, 3.8, 0)
		.key(CHEST_PITCH, 0, 0, 0.3, -7, 1.0, 8, 2.4, 6, 3.8, 0)
		.key(HEAD_Y, 0, 0, 0.25, 2.4, 1.1, -5.6, 2.5, -5.8, 3.8, 0)
		.key(HEAD_Z, 0, 0, 0.25, -1.8, 1.1, -4.4, 2.5, -4.6, 3.8, 0)
		.key(HEAD_PITCH, 0, 0, 0.25, -26, 1.1, 62, 2.5, 66, 3.7, 0)
		.key(JAW, 0, 0, 0.18, 44, 0.8, 24, 1.4, 6, 2.2, 14, 3.0, 4, 3.8, 0)
		.key(LIDS, 0, 0, 0.1, 1, 1.0, 0.5, 2.6, 0.7, 3.6, 0)
		.key(LEFT_WING_FOLD, 0, 0, 0.3, -0.5, 1.2, -0.26, 2.6, -0.2, 3.8, 0)
		.key(RIGHT_WING_FOLD, 0, 0, 0.3, -0.5, 1.2, -0.26, 2.6, -0.2, 3.8, 0)
		.key(LEFT_WING_RAISE, 0, 0, 0.3, 28, 1.2, -30, 2.6, -26, 3.8, 0)
		.key(RIGHT_WING_RAISE, 0, 0, 0.3, 28, 1.2, -30, 2.6, -26, 3.8, 0)
		.key(TAIL_PITCH, 0, 0, 0.4, 16, 1.2, -4, 2.4, 0)
		.key(BREATH, 0, 0, 0.6, 2.6, 2.5, 2.8, 4.0, 1.0)
		.key(INTENT, 0, 0, 0.1, 1, 2.8, 1, 3.8, 0);

	/** 斷尾: the end of its tail is off, and it goes over its own feet for want of it. */
	public static final Clip TAIL = new Clip("tail_broken", 3.8F, false)
		.key(TAIL_PITCH, 0, 0, 0.25, 26, 0.8, -8, 1.4, 14, 2.4, 0)
		.key(TAIL_YAW, 0, 0, 0.3, -30, 0.7, 30, 1.1, -26, 1.6, 18, 2.4, 0)
		.key(CURL_PITCH, 0, 0, 0.3, 4, 1.0, -1, 2.0, 0)
		.key(PELVIS_PITCH, 0, 0, 0.3, 11, 0.9, -8, 2.2, 0)
		.key(PELVIS_YAW, 0, 0, 0.4, 12, 1.0, -9, 2.0, 0)
		.key(SURGE, 0, 0, 0.3, 1.4, 1.0, 1.0, 2.6, 0)
		.key(CHEST_PITCH, 0, 0, 0.6, 9, 1.4, 7, 2.8, 0)
		.key(RISE, 0, 0, 0.6, -1.5, 1.5, -1.4, 3.0, 0)
		.key(HEAD_Y, 0, 0, 0.3, 1.4, 0.8, -4.8, 1.6, -5.2, 2.6, -2.6, 3.6, 0)
		.key(HEAD_YAW, 0, 0, 1.6, 0, 2.2, 52, 3.0, 46, 3.7, 0)
		.key(HEAD_X, 0, 0, 1.6, 0, 2.2, 2.6, 3.0, 2.4, 3.7, 0)
		.key(JAW, 0, 0, 0.18, 40, 0.9, 14, 1.4, 22, 2.2, 3, 3.4, 0)
		.key(LIDS, 0, 0, 0.1, 1, 0.8, 0.3, 1.8, 0)
		.key(BREATH, 0, 0, 1.0, 2.0, 3.8, 0.6)
		.key(INTENT, 0, 0, 0.1, 1, 2.8, 0.9, 3.7, 0)
		.key(GO_AHEAD, 0, 0, 0.4, 1.0, 1.0, 3.0, 1.5, 3.4, 3.8, 3.4);

	/** 破前腳: the left foreleg will not have its weight, and it goes down on that knee. */
	public static final Clip LEG_LEFT = new Clip("leg_left", 4.2F, false)
		.key(RISE, 0, 0, 0.35, -1.8, 0.7, -2.5, 2.2, -2.4, 3.0, -1.0, 4.0, 0)
		.key(CHEST_ROLL, 0, 0, 0.35, -11, 0.8, -15, 2.2, -14, 3.1, -4, 4.0, 0)
		.key(CHEST_PITCH, 0, 0, 0.4, 8, 2.2, 9, 3.2, 0)
		.key(SWAY, 0, 0, 0.4, 0.7, 2.2, 0.6, 3.2, 0)
		.key(KNEEL, 0, 0, 0.5, 0.5, 2.2, 0.55, 3.2, 0)
		.key(HEAD_Y, 0, 0, 0.3, 0.6, 0.8, -5.2, 2.2, -5.4, 3.2, -2.2, 4.0, 0)
		.key(HEAD_X, 0, 0, 0.8, 1.7, 2.2, 1.9, 3.4, 0)
		.key(HEAD_ROLL, 0, 0, 0.8, -15, 1.4, 6, 2.2, -8, 3.2, 0)
		.key(JAW, 0, 0, 0.18, 32, 0.9, 8, 1.5, 17, 2.2, 7, 2.7, 18, 3.4, 0)
		.key(LIDS, 0, 0, 0.1, 1, 0.8, 0.3, 3.0, 0)
		.key(RIGHT_WING_RAISE, 0, 0, 0.5, 28, 1.2, 12, 2.4, 18, 3.4, 0)
		.key(RIGHT_WING_FOLD, 0, 0, 0.5, -0.5, 1.4, -0.24, 2.4, -0.4, 3.4, 0)
		.key(LEFT_WING_RAISE, 0, 0, 0.6, -40, 2.3, -36, 3.2, 0)
		.key(LEFT_WING_FOLD, 0, 0, 0.6, -0.4, 2.3, -0.4, 3.2, 0)
		.key(TAIL_YAW, 0, 0, 0.6, -16, 1.6, 6, 2.6, 0)
		.key(BREATH, 0, 0, 0.8, 2.0, 2.4, 2.2, 4.2, 0.6)
		.key(INTENT, 0, 0, 0.1, 1, 2.6, 1, 3.8, 0);
	public static final Clip LEG_RIGHT = LEG_LEFT.mirror("leg_right");

	/** 倒地: over on its left side, the ground shaken; {@link #DOWN_LEFT} goes on from it for as long as it lies. */
	public static final Clip FALL_LEFT = new Clip("fall_left", 2.4F, false)
		.key(TOPPLE, 0, 0, 0.3, -7, 0.65, 12, 1.05, 66, 1.25, 80, 1.5, 74, 2.4, 76)
		.key(HEAVE, 0, 0, 0.3, 0.2, 0.7, -0.8, 1.2, -3.2, 1.5, -2.8, 2.4, -2.9)
		.key(SWAY, 0, 0, 0.3, -0.6, 0.8, 0.8, 1.3, 0.4, 2.4, 0.4)
		.key(KNEEL, 0, 0, 0.7, 0.1, 1.3, 0.35, 2.4, 0.35)
		.key(SIT, 0, 0, 0.7, 0.1, 1.3, 0.3, 2.4, 0.3)
		.key(HEAD_Y, 0, 0, 0.3, 1.8, 0.9, 1.4, 1.35, -4.6, 1.6, -5.4, 1.8, -5.0, 2.1, -5.8, 2.4, -5.8)
		.key(HEAD_X, 0, 0, 0.3, -1.6, 1.0, -1.8, 1.5, 0.8, 2.4, 0.8)
		.key(HEAD_ROLL, 0, 0, 0.35, 17, 1.0, 14, 1.5, -30, 2.0, -38, 2.4, -38)
		.key(JAW, 0, 0, 0.2, 30, 0.9, 20, 1.4, 34, 1.9, 6, 2.4, 9)
		.key(LIDS, 0, 0, 0.12, 0.9, 0.6, 0, 1.3, 1, 1.8, 0.4, 2.4, 0.4)
		.key(LEFT_WING_RAISE, 0, 0, 0.5, 10, 1.2, 0, 2.4, 0)
		.key(RIGHT_WING_RAISE, 0, 0, 0.5, 40, 1.1, 34, 1.5, 6, 2.4, 0)
		.key(RIGHT_WING_FOLD, 0, 0, 0.5, -0.6, 1.2, -0.7, 1.7, -0.3, 2.4, 0)
		.key(LEFT_HIND_LOOSE, 0, 0, 0.8, 0, 1.2, 1, 2.4, 1)
		.key(RIGHT_HIND_LOOSE, 0, 0, 0.6, 0, 1.0, 1, 2.4, 1)
		.key(LEFT_FORE_LOOSE, 0, 0, 0.8, 0, 1.2, 1, 2.4, 1)
		.key(RIGHT_FORE_LOOSE, 0, 0, 0.6, 0, 1.0, 1, 2.4, 1)
		.key(TAIL_YAW, 0, 0, 0.5, -20, 1.2, 14, 2.0, 0)
		.key(BREATH, 0, 0, 1.2, 0, 1.9, 2.4, 2.4, 2.2)
		.key(INTENT, 0, 0, 0.1, 1, 2.4, 1);
	public static final Clip FALL_RIGHT = FALL_LEFT.mirror("fall_right");

	/** Lying there: its feet go, its head comes up a little way and is let down. Once round. */
	public static final Clip DOWN_LEFT = new Clip("down_left", 2.6F, true)
		.key(TOPPLE, 0, 76, 0.7, 72, 1.5, 78, 2.6, 76)
		.key(HEAVE, 0, -2.9, 0.8, -2.8, 1.6, -3.0, 2.6, -2.9)
		.key(SWAY, 0, 0.4, 2.6, 0.4)
		.key(KNEEL, 0, 0.35, 0.6, 0.6, 1.3, 0.2, 2.6, 0.35)
		.key(SIT, 0, 0.3, 0.8, 0.1, 1.5, 0.5, 2.6, 0.3)
		.key(HEAD_Y, 0, -5.8, 0.8, -3.4, 1.1, -3.3, 1.55, -5.9, 2.6, -5.8)
		.key(HEAD_X, 0, 0.8, 0.9, -0.2, 1.6, 0.9, 2.6, 0.8)
		.key(HEAD_ROLL, 0, -38, 0.9, -16, 1.6, -40, 2.6, -38)
		.key(JAW, 0, 9, 0.7, 24, 1.2, 14, 1.6, 4, 2.2, 13, 2.6, 9)
		.key(LIDS, 0, 0.4, 0.8, 0.1, 1.5, 0.8, 2.6, 0.4)
		.key(LEFT_HIND_LOOSE, 0, 1, 2.6, 1).key(RIGHT_HIND_LOOSE, 0, 1, 2.6, 1)
		.key(LEFT_FORE_LOOSE, 0, 1, 2.6, 1).key(RIGHT_FORE_LOOSE, 0, 1, 2.6, 1)
		.key(LEFT_FORE_Z, 0, 0, 0.5, 1.2, 1.1, -0.9, 1.8, 0.4, 2.6, 0)
		.key(RIGHT_FORE_Z, 0, 0, 0.6, -1.0, 1.2, 1.3, 1.9, -0.3, 2.6, 0)
		.key(LEFT_HIND_Z, 0, 0, 0.7, -1.0, 1.4, 0.9, 2.6, 0)
		.key(RIGHT_HIND_Z, 0, 0, 0.5, 1.2, 1.2, -1.2, 2.0, 0.4, 2.6, 0)
		.key(RIGHT_WING_RAISE, 0, 0, 0.7, 16, 1.4, -4, 2.6, 0)
		.key(RIGHT_WING_FOLD, 0, 0, 0.7, -0.24, 1.5, 0, 2.6, 0)
		.key(TAIL_YAW, 0, 0, 0.7, 12, 1.5, -10, 2.6, 0)
		.key(BREATH, 0, 2.2, 1.3, 2.8, 2.6, 2.2)
		.key(INTENT, 0, 1, 2.6, 1);
	public static final Clip DOWN_RIGHT = DOWN_LEFT.mirror("down_right");

	/** Up again from its left side: rolled onto its breast, the forelegs out, the hocks under, and a shake of the head. */
	public static final Clip UP_LEFT = new Clip("up_left", 3.4F, false)
		.key(TOPPLE, 0, 76, 0.4, 82, 0.95, 24, 1.3, 2, 1.6, -4, 2.2, 0)
		.key(HEAVE, 0, -2.9, 0.5, -3.0, 1.1, -3.0, 1.5, -2.8, 2.3, -0.5, 2.8, -0.2, 3.3, 0)
		.key(SWAY, 0, 0.4, 1.2, 0, 3.4, 0)
		.key(KNEEL, 0, 0.35, 1.1, 0.7, 1.6, 0.5, 2.3, 0)
		.key(SIT, 0, 0.3, 1.1, 0.7, 1.7, 0.6, 2.4, 0)
		.key(CHEST_PITCH, 0, 0, 1.5, -6, 2.1, 5, 2.9, 0)
		.key(HEAD_Y, 0, -5.8, 0.7, -2.6, 1.3, -3.6, 2.0, -4.4, 2.6, -1.4, 3.4, 0)
		.key(HEAD_X, 0, 0.8, 0.8, -1.6, 1.6, 0, 3.4, 0)
		.key(HEAD_ROLL, 0, -38, 0.8, 9, 1.6, 0, 2.4, 0, 2.55, 14, 2.75, -13, 2.95, 7, 3.2, 0)
		.key(JAW, 0, 9, 0.8, 20, 1.6, 6, 2.3, 16, 2.9, 0)
		.key(LIDS, 0, 0.4, 0.8, 0, 2.5, 0.8, 2.9, 0)
		.key(LEFT_HIND_LOOSE, 0, 1, 0.8, 1, 1.15, 0, 3.4, 0).key(RIGHT_HIND_LOOSE, 0, 1, 0.9, 1, 1.25, 0, 3.4, 0)
		.key(LEFT_FORE_LOOSE, 0, 1, 0.7, 1, 1.05, 0, 3.4, 0).key(RIGHT_FORE_LOOSE, 0, 1, 0.8, 1, 1.15, 0, 3.4, 0)
		.key(LEFT_WING_RAISE, 0, 0, 0.9, 22, 1.5, -24, 2.4, 6, 3.0, 0)
		.key(RIGHT_WING_RAISE, 0, 0, 0.7, 34, 1.4, -20, 2.4, 6, 3.0, 0)
		.key(LEFT_WING_FOLD, 0, 0, 1.0, -0.4, 1.9, -0.3, 2.8, 0)
		.key(RIGHT_WING_FOLD, 0, 0, 0.7, -0.6, 1.8, -0.3, 2.8, 0)
		.key(BREATH, 0, 2.2, 1.8, 1.6, 3.4, 0.8)
		.key(INTENT, 0, 1, 1.8, 1, 2.8, 0);
	public static final Clip UP_RIGHT = UP_LEFT.mirror("up_right");

	/** 空燈: not one light left to it. It lies down over the place where they were, and its ribs stand open. */
	public static final Clip EMPTY = new Clip("empty", 8.4F, false)
		.key(HEAVE, 0, 0, 0.5, -0.6, 1.4, -2.9, 6.4, -2.9, 7.4, -0.8, 8.3, 0)
		.key(KNEEL, 0, 0, 0.5, 0.1, 1.4, 0.75, 6.4, 0.75, 7.4, 0)
		.key(SIT, 0, 0, 0.7, 0.1, 1.5, 0.75, 6.5, 0.75, 7.5, 0)
		.key(CAGE, 0, 0, 0.8, 0.7, 1.6, 1, 6.2, 1, 7.0, 0.2, 8.2, 0)
		.key(FIRE, 0, 0, 0.6, -0.9, 6.0, -1, 6.6, 2.2, 7.4, 0.6, 8.4, 0)
		.key(HEAD_Y, 0, 0, 0.5, 1.0, 1.3, -4.6, 1.8, -6.9, 3.0, -6.6, 4.2, -7.0, 5.6, -6.6, 6.3, -4.6, 6.9, 0.8, 8.2, 0)
		.key(HEAD_X, 0, 0, 1.8, 1.2, 3.4, -1.8, 5.0, 1.0, 6.4, 0)
		.key(HEAD_YAW, 0, 0, 1.8, 12, 2.6, 34, 3.6, -36, 5.0, 16, 6.4, 0)
		.key(HEAD_PITCH, 0, 0, 1.8, 4, 5.8, 6, 6.8, -16, 8.0, 0)
		.key(JAW, 0, 0, 0.4, 24, 1.4, 6, 2.2, 14, 3.0, 5, 3.9, 14, 4.8, 5, 5.6, 14, 6.4, 3, 6.8, 30, 7.6, 0)
		.key(LIDS, 0, 0, 1.2, 0.5, 5.8, 0.6, 6.4, 0, 8.0, 0)
		.key(LEFT_WING_RAISE, 0, 0, 0.6, 14, 1.8, -52, 6.2, -52, 6.9, 14, 8.0, 0)
		.key(RIGHT_WING_RAISE, 0, 0, 0.6, 14, 1.9, -50, 6.2, -50, 6.9, 14, 8.0, 0)
		.key(LEFT_WING_FOLD, 0, 0, 0.7, -0.2, 1.9, -0.45, 6.2, -0.45, 7.2, -0.2, 8.0, 0)
		.key(RIGHT_WING_FOLD, 0, 0, 0.7, -0.2, 2.0, -0.4, 6.2, -0.4, 7.2, -0.2, 8.0, 0)
		.key(TAIL_PITCH, 0, 0, 1.4, 8, 2.4, 0)
		.key(BREATH, 0, 0, 1.4, 2.8, 5.8, 3.2, 6.6, 0, 8.4, 0.8)
		.key(INTENT, 0, 0, 0.4, 1, 6.2, 1, 7.4, 0);

	/** The second time in one stage: only the legs go, and only for a moment. */
	public static final Clip GUTTER = new Clip("gutter", 2.6F, false)
		.key(HEAVE, 0, 0, 0.35, -1.6, 1.3, -1.5, 2.4, 0)
		.key(CAGE, 0, 0, 0.3, 0.9, 1.4, 0.7, 2.2, 0)
		.key(FIRE, 0, 0, 0.25, -0.9, 1.3, -0.8, 1.7, 1.6, 2.6, 0)
		.key(HEAD_Y, 0, 0, 0.4, -5.0, 1.3, -5.2, 1.8, 0.5, 2.5, 0)
		.key(HEAD_X, 0, 0, 0.5, 1.2, 1.1, -1.1, 1.8, 0)
		.key(CHEST_PITCH, 0, 0, 0.4, 7, 1.3, 6, 2.2, 0)
		.key(JAW, 0, 0, 0.3, 20, 1.1, 9, 1.7, 26, 2.3, 0)
		.key(LIDS, 0, 0, 0.2, 0.9, 1.3, 0.4, 1.7, 0)
		.key(BREATH, 0, 0, 0.6, 2.4, 1.4, 2.6, 2.6, 0.6)
		.key(LEFT_WING_RAISE, 0, 0, 0.5, -24, 1.4, -20, 1.9, 12, 2.5, 0)
		.key(RIGHT_WING_RAISE, 0, 0, 0.5, -24, 1.4, -20, 1.9, 12, 2.5, 0)
		.key(INTENT, 0, 0, 0.2, 1, 1.5, 1, 2.3, 0);

	/** 撞牆: brought up short by something that does not give, with all its way on. */
	public static final Clip WALL = new Clip("wall", 3.6F, false)
		.key(SURGE, 0, 0, 0.12, 1.2, 0.5, -0.5, 1.4, -0.6, 3.2, 0)
		.key(HEAD_Z, 0, 0, 0.12, -3.4, 0.6, -2.2, 1.6, -1.0, 3.2, 0)
		.key(HEAD_Y, 0, 0, 0.12, 0.4, 0.5, 1.6, 1.2, -4.8, 2.4, -5.0, 3.4, 0)
		.key(HEAD_ROLL, 0, 0, 0.12, 18, 0.6, -14, 1.4, 12, 1.7, -16, 2.0, 14, 2.3, -7, 2.7, 0)
		.key(HEAD_PITCH, 0, 0, 0.14, -24, 0.7, -10, 1.4, 18, 3.0, 0)
		.key(CHEST_PITCH, 0, 0, 0.14, 8, 0.5, -10, 1.4, 5, 3.0, 0)
		.key(HEAVE, 0, 0, 0.2, 0.1, 0.7, -0.9, 1.4, -1.3, 2.4, -1.0, 3.4, 0)
		.key(PELVIS_PITCH, 0, 0, 0.16, 9, 0.7, -5, 1.8, 0)
		.key(LEFT_WING_RAISE, 0, 0, 0.3, 40, 0.9, -10, 1.8, -20, 3.0, 0)
		.key(RIGHT_WING_RAISE, 0, 0, 0.3, 36, 0.9, -10, 1.8, -20, 3.0, 0)
		.key(LEFT_WING_FOLD, 0, 0, 0.3, -0.6, 1.2, -0.3, 3.0, 0)
		.key(RIGHT_WING_FOLD, 0, 0, 0.3, -0.6, 1.2, -0.3, 3.0, 0)
		.key(JAW, 0, 0, 0.12, 6, 0.4, 32, 1.2, 7, 1.9, 15, 2.8, 0)
		.key(LIDS, 0, 0, 0.08, 1, 1.0, 0.7, 2.4, 0.4, 3.2, 0)
		.key(TAIL_PITCH, 0, 0, 0.25, 22, 0.8, -6, 1.6, 0)
		.key(BREATH, 0, 0, 1.2, 2.0, 3.6, 0.8)
		.key(INTENT, 0, 0, 0.08, 1, 2.4, 1, 3.4, 0)
		.key(GO_AHEAD, 0, 0, 0.3, -0.3, 0.9, -2.3, 1.5, -3.2, 3.6, -3.2);

	/** 滑倒: its left feet go out from under it on the bare salt. */
	public static final Clip SLIP_LEFT = new Clip("slip_left", 3.2F, false)
		.key(SWAY, 0, 0, 0.4, 0.9, 1.4, 0.7, 2.8, 0)
		.key(CHEST_ROLL, 0, 0, 0.4, -17, 1.4, -15, 2.2, 5, 2.9, 0)
		.key(PELVIS_ROLL, 0, 0, 0.5, -15, 1.4, -13, 2.3, 4, 2.9, 0)
		.key(HEAVE, 0, 0, 0.5, -2.2, 1.4, -2.0, 2.6, -0.3, 3.1, 0)
		.key(LEFT_FORE_X, 0, 0, 0.45, 1.7, 1.7, 1.7, 2.1, 0, 3.2, 0)
		.key(LEFT_FORE_Y, 0, 0, 0.2, 0.3, 0.45, 0, 1.7, 0, 1.9, 0.6, 2.1, 0)
		.key(LEFT_FORE_HELD, 0, 0, 0.12, 1, 2.3, 1, 2.45, 0)
		.key(LEFT_HIND_X, 0, 0, 0.5, 1.4, 1.9, 1.4, 2.3, 0, 3.2, 0)
		.key(LEFT_HIND_Y, 0, 0, 0.25, 0.3, 0.5, 0, 1.9, 0, 2.1, 0.6, 2.3, 0)
		.key(LEFT_HIND_HELD, 0, 0, 0.16, 1, 2.5, 1, 2.65, 0)
		.key(HEAD_Y, 0, 0, 0.4, 1.6, 1.0, -2.2, 1.8, -1.6, 3.0, 0)
		.key(HEAD_X, 0, 0, 0.4, -2.2, 1.2, 0.8, 2.6, 0)
		.key(HEAD_ROLL, 0, 0, 0.45, 18, 1.4, -8, 2.6, 0)
		.key(LEFT_WING_RAISE, 0, 0, 0.5, -46, 1.6, -40, 2.5, 0)
		.key(LEFT_WING_FOLD, 0, 0, 0.5, -0.6, 1.6, -0.5, 2.6, 0)
		.key(RIGHT_WING_RAISE, 0, 0, 0.45, 32, 1.4, 14, 2.5, 0)
		.key(RIGHT_WING_FOLD, 0, 0, 0.45, -0.5, 1.6, -0.2, 2.5, 0)
		.key(JAW, 0, 0, 0.3, 22, 1.2, 5, 2.2, 10, 3.0, 0)
		.key(TAIL_YAW, 0, 0, 0.5, 26, 1.3, -14, 2.4, 0)
		.key(BREATH, 0, 0, 1.4, 1.6, 3.2, 0.5)
		.key(INTENT, 0, 0, 0.1, 1, 2.0, 0.9, 3.0, 0);
	public static final Clip SLIP_RIGHT = SLIP_LEFT.mirror("slip_right");

	private DragonFeels() {
	}
}
