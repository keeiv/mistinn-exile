package life.shizune.mistinn.dawn;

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
import static life.shizune.mistinn.living.Channel.HEAD_PITCH;
import static life.shizune.mistinn.living.Channel.HEAD_ROLL;
import static life.shizune.mistinn.living.Channel.HEAD_X;
import static life.shizune.mistinn.living.Channel.HEAD_Y;
import static life.shizune.mistinn.living.Channel.HEAD_YAW;
import static life.shizune.mistinn.living.Channel.HEAVE;
import static life.shizune.mistinn.living.Channel.INTENT;
import static life.shizune.mistinn.living.Channel.JAW;
import static life.shizune.mistinn.living.Channel.KNEEL;
import static life.shizune.mistinn.living.Channel.LEFT_FORE_LOOSE;
import static life.shizune.mistinn.living.Channel.LEFT_FORE_Z;
import static life.shizune.mistinn.living.Channel.LEFT_HIND_LOOSE;
import static life.shizune.mistinn.living.Channel.LEFT_HIND_Z;
import static life.shizune.mistinn.living.Channel.LIDS;
import static life.shizune.mistinn.living.Channel.PELVIS_PITCH;
import static life.shizune.mistinn.living.Channel.REAR;
import static life.shizune.mistinn.living.Channel.RIGHT_FORE_LOOSE;
import static life.shizune.mistinn.living.Channel.RIGHT_FORE_Z;
import static life.shizune.mistinn.living.Channel.RIGHT_HIND_LOOSE;
import static life.shizune.mistinn.living.Channel.RIGHT_HIND_Z;
import static life.shizune.mistinn.living.Channel.RISE;
import static life.shizune.mistinn.living.Channel.SIT;
import static life.shizune.mistinn.living.Channel.SURGE;
import static life.shizune.mistinn.living.Channel.SWAY;
import static life.shizune.mistinn.living.Channel.TAIL_HELD;
import static life.shizune.mistinn.living.Channel.TAIL_PITCH;
import static life.shizune.mistinn.living.Channel.TAIL_YAW;
import static life.shizune.mistinn.living.Channel.TOPPLE;

import life.shizune.mistinn.living.Clip;

/** What being hurt does to the dawnmane. It is made of plate, and gives only where there is none; but where it gives it gives with the whole of its weight. */
public final class DawnFeels {
	/** 吃痛: struck from its left, it gives to the right and comes back at once. */
	public static final Clip FLINCH_LEFT = new Clip("flinch_left", 1.0F, false)
		.key(CHEST_YAW, 0, 0, 0.13, -9, 0.46, 3, 0.9, 0).key(CHEST_ROLL, 0, 0, 0.13, 7, 0.50, -3, 0.9, 0).key(SWAY, 0, 0, 0.15, -0.5, 0.55, 0.1, 0.9, 0)
		.key(HEAD_X, 0, 0, 0.15, -1.1, 0.55, 0.3, 0.9, 0).key(HEAD_Y, 0, 0, 0.15, 0.7, 0.46, -0.6, 0.9, 0).key(HEAD_ROLL, 0, 0, 0.15, 16, 0.46, -8, 0.9, 0)
		.key(JAW, 0, 0, 0.12, 30, 0.46, 9, 0.9, 0).key(SNARL, 0, 0, 0.1, 1, 0.7, 0.8, 1.0, 0).key(EARS, 0, 0, 0.1, 1, 0.7, 0.8, 1.0, 0).key(LIDS, 0, 0, 0.08, 1, 0.28, 0.2, 0.6, 0)
		.key(PLATES, 0, 0, 0.16, 0.6, 0.5, 0.1, 0.9, 0).key(INTENT, 0, 0, 0.1, 0.8, 0.6, 0.4, 0.9, 0);
	public static final Clip FLINCH_RIGHT = FLINCH_LEFT.mirror("flinch_right");
	/** 踉蹌: driven back off its line, down on one wrist. */
	public static final Clip STAGGER = new Clip("stagger", 2.6F, false)
		.key(SURGE, 0, 0, 0.20, -1.2, 0.75, -0.5, 1.7, -0.2, 2.5, 0).key(HEAVE, 0, 0, 0.28, -0.6, 0.95, -1.1, 1.6, -0.8, 2.5, 0).key(RISE, 0, 0, 0.22, 0.6, 0.66, -0.9, 1.5, -0.8, 2.4, 0)
		.key(CHEST_PITCH, 0, 0, 0.20, -12, 0.66, 8, 1.5, 7, 2.4, 0).key(CHEST_ROLL, 0, 0, 0.33, -9, 0.85, 7, 1.6, 3, 2.4, 0).key(SWAY, 0, 0, 0.33, -0.6, 0.85, 0.7, 1.5, 0.2, 2.4, 0)
		.key(HEAD_Y, 0, 0, 0.18, 1.3, 0.66, -0.9, 1.5, -0.9, 2.5, 0).key(HEAD_ROLL, 0, 0, 0.22, 18, 0.66, -14, 1.2, 11, 1.46, -10, 1.7, 7, 2.1, 0)
		.key(HEAD_PITCH, 0, 0, 0.18, -22, 0.75, 16, 1.6, 12, 2.4, 0)
		.key(JAW, 0, 0, 0.15, 40, 0.75, 10, 1.3, 20, 1.9, 5, 2.5, 0).key(LIDS, 0, 0, 0.1, 1, 0.66, 0.5, 1.4, 0.2, 2.3, 0).key(EARS, 0, 0, 0.15, 1, 1.6, 0.8, 2.4, 0)
		.key(PLATES, 0, 0, 0.24, 1.0, 0.7, 0.1, 1.5, 0.2, 2.4, 0).key(TAIL_PITCH, 0, 0, 0.28, 14, 0.85, -14, 1.7, 0).key(BREATH, 0, 0, 0.75, 1.8, 2.5, 0.4)
		.key(INTENT, 0, 0, 0.1, 1, 1.6, 1, 2.4, 0)
		.key(GO_AHEAD, 0, 0, 0.28, -1.5, 0.85, -3.0, 2.6, -3.0);
	/** 撲空: there is nothing there to come out at, and it comes out all the same: over its own shoulder, along the ground on its side, and a good while finding its feet. */
	public static final Clip TRIP = new Clip("trip", 5.0F, false)
		.key(TOPPLE, 0, 0, 0.10, 14, 0.42, 60, 0.62, 74, 0.90, 64, 2.6, 66, 2.9, 70, 3.36, 20, 3.66, 1, 3.95, -4, 4.4, 0)
		.key(HEAVE, 0, 0, 0.14, -0.7, 0.46, -2.5, 0.70, -2.0, 1.0, -2.3, 2.6, -2.3, 3.0, -2.4, 3.6, -2.4, 4.3, -0.4, 4.9, 0)
		.key(SWAY, 0, 0, 0.4, 0.8, 1.0, 0.4, 3.0, 0.4, 3.6, 0, 5.0, 0).key(KNEEL, 0, 0, 0.4, 0.3, 2.6, 0.35, 3.5, 0.6, 4.0, 0.3, 4.4, 0)
		.key(SIT, 0, 0, 0.4, 0.3, 2.6, 0.3, 3.5, 0.6, 4.2, 0.4, 4.7, 0)
		.key(HEAD_Y, 0, 0, 0.3, 0.9, 0.66, -0.9, 1.2, -1.1, 2.4, -0.9, 3.0, 0.1, 3.7, -0.5, 4.5, 0.2, 5.0, 0)
		.key(HEAD_ROLL, 0, 0, 0.3, 16, 0.8, -26, 2.6, -28, 3.1, 8, 3.8, 0, 4.3, 0, 4.44, 14, 4.6, -13, 4.76, 6, 4.95, 0)
		.key(HEAD_X, 0, 0, 0.5, -0.9, 1.0, 0.4, 2.8, 0.4, 3.3, -0.8, 4.0, 0, 5.0, 0).key(JAW, 0, 0, 0.12, 38, 0.66, 30, 1.2, 9, 2.0, 16, 2.6, 8, 3.1, 26, 3.8, 8, 4.4, 22, 4.9, 0)
		.key(LIDS, 0, 0, 0.1, 0.9, 0.6, 1, 1.4, 0.7, 2.2, 0.5, 2.8, 0, 4.9, 0).key(EARS, 0, 0, 0.2, 1, 1.4, 0.3, 2.8, 0.8, 4.6, 0.8, 5.0, 0)
		.key(SNARL, 0, 0, 0.1, 1, 1.0, 0.4, 3.0, 0.8, 4.6, 0.9, 5.0, 0)
		.key(LEFT_HIND_LOOSE, 0, 0, 0.1, 0.6, 0.36, 1, 3.2, 1, 3.5, 0, 5.0, 0).key(RIGHT_HIND_LOOSE, 0, 0, 0.1, 0.8, 0.30, 1, 3.3, 1, 3.6, 0, 5.0, 0)
		.key(LEFT_FORE_LOOSE, 0, 0, 0.1, 0.8, 0.30, 1, 3.1, 1, 3.4, 0, 5.0, 0)
		.key(RIGHT_FORE_LOOSE, 0, 0, 0.08, 0.8, 0.26, 1, 3.2, 1, 3.5, 0, 5.0, 0).key(LEFT_FORE_Z, 0, 0, 1.4, 0, 1.9, 1.0, 2.4, -0.7, 2.9, 0, 5.0, 0)
		.key(RIGHT_HIND_Z, 0, 0, 1.3, 0, 1.8, 1.0, 2.3, -0.9, 2.9, 0, 5.0, 0)
		.key(TAIL_YAW, 0, 0, 0.3, -26, 0.8, 18, 1.4, 0, 2.0, 10, 2.6, -8, 3.4, 0, 5.0, 0).key(PLATES, 0, 0, 0.4, 1.0, 0.9, 0.2, 2.8, 0, 4.4, 0.6, 5.0, 0)
		.key(BREATH, 0, 0, 0.8, 0, 1.4, 2.4, 3.0, 2.2, 5.0, 0.6)
		.key(INTENT, 0, 1, 3.6, 1, 4.6, 0).key(GO_AHEAD, 0, 0, 0.4, 6.4, 0.9, 10.6, 1.4, 11.6, 5.0, 11.6);
	/** 折環: a horn has gone from the ring over its head, and it goes down on that side as if the weight had not left it yet. */
	public static final Clip HORN_LEFT = new Clip("horn_left", 3.4F, false)
		.key(CHEST_ROLL, 0, 0, 0.28, 9, 0.85, -10, 1.7, -8, 2.6, 3, 3.3, 0).key(SWAY, 0, 0, 0.28, -0.5, 0.85, 0.7, 1.8, 0.5, 3.0, 0)
		.key(RISE, 0, 0, 0.28, 0.2, 0.8, -1.0, 1.8, -0.9, 3.0, 0)
		.key(CHEST_YAW, 0, 0, 0.33, -12, 0.95, 9, 1.9, 7, 3.0, 0).key(CHEST_PITCH, 0, 0, 0.28, -9, 0.85, 8, 1.9, 6, 3.0, 0).key(HEAVE, 0, 0, 0.75, -0.8, 1.9, -0.6, 3.0, 0)
		.key(HEAD_X, 0, 0, 0.28, -1.4, 1.0, 1.6, 1.9, 1.7, 3.1, 0).key(HEAD_Y, 0, 0, 0.28, 1.5, 0.85, -1.2, 1.4, -0.8, 2.1, 0.4, 3.1, 0)
		.key(HEAD_ROLL, 0, 0, 0.28, 24, 0.85, -26, 1.5, -20, 1.64, -30, 1.78, -14, 1.92, -24, 2.1, -8, 2.8, 0)
		.key(HEAD_PITCH, 0, 0, 0.28, -26, 0.9, 24, 1.6, 20, 2.4, -6, 3.2, 0).key(JAW, 0, 0, 0.15, 46, 1.0, 38, 1.5, 8, 2.1, 16, 3.0, 0).key(SNARL, 0, 0, 0.2, 1, 2.6, 1, 3.3, 0)
		.key(EARS, 0, 0, 0.15, 1, 2.6, 1, 3.3, 0)
		.key(PLATES, 0, 0, 0.28, 1.1, 1.0, 0.3, 2.4, 0.3, 3.3, 0).key(LIDS, 0, 0, 0.1, 1, 0.46, 0.2, 1.0, 0.9, 1.6, 0.8, 2.0, 0, 3.0, 0).key(BREATH, 0, 0, 1.1, 2.4, 3.3, 0.6)
		.key(INTENT, 0, 0, 0.1, 1, 2.3, 1, 3.2, 0).key(GO_AHEAD, 0, 0, 0.36, -1.1, 1.0, -2.0, 3.4, -2.0);
	public static final Clip HORN_RIGHT = HORN_LEFT.mirror("horn_right");
	/** 失鐮: the end of its tail is gone, and it goes forward over its own paws for want of the weight. */
	public static final Clip TAIL_LOST = new Clip("tail_lost", 3.5F, false)
		.key(TAIL_PITCH, 0, 0, 0.24, 28, 0.76, -20, 1.3, 14, 2.3, 0).key(TAIL_YAW, 0, 0, 0.28, -32, 0.66, 30, 1.04, -24, 1.5, 16, 2.3, 0)
		.key(PELVIS_PITCH, 0, 0, 0.28, 12, 0.85, -9, 2.1, 0)
		.key(SURGE, 0, 0, 0.28, 1.3, 0.95, 0.9, 2.5, 0).key(CHEST_PITCH, 0, 0, 0.56, 10, 1.3, 7, 2.6, 0).key(RISE, 0, 0, 0.56, -1.0, 1.4, -0.8, 2.8, 0)
		.key(HEAD_Y, 0, 0, 0.28, 1.1, 0.85, -0.7, 1.5, -0.7, 2.3, 0.3, 3.4, 0).key(HEAD_YAW, 0, 0, 1.4, 0, 2.1, 54, 2.8, 46, 3.4, 0).key(HEAD_X, 0, 0, 1.4, 0, 2.1, 1.7, 2.8, 1.5, 3.4, 0)
		.key(JAW, 0, 0, 0.17, 44, 0.85, 16, 1.3, 26, 2.1, 5, 3.2, 0).key(SNARL, 0, 0, 0.2, 1, 2.8, 0.8, 3.4, 0).key(EARS, 0, 0, 0.2, 1, 1.6, 0.8, 2.1, -0.4, 2.8, 0.6, 3.4, 0)
		.key(PLATES, 0, 0, 0.3, 0.9, 1.1, 0.2, 2.8, 0).key(BREATH, 0, 0, 0.95, 2.0, 3.5, 0.6).key(INTENT, 0, 0, 0.1, 1, 2.6, 0.9, 3.4, 0)
		.key(GO_AHEAD, 0, 0, 0.38, 1.0, 0.95, 3.0, 1.4, 3.4, 3.5, 3.4);
	/** 倒地: its paws go from under it, and it is over on its left side with a noise like a wall coming down. */
	public static final Clip FALL_LEFT = new Clip("fall_left", 2.1F, false)
		.key(TOPPLE, 0, 0, 0.26, -7, 0.56, 12, 0.92, 60, 1.10, 70, 1.34, 64, 2.1, 66).key(HEAVE, 0, 0, 0.28, 0.2, 0.60, -0.8, 1.04, -2.5, 1.34, -2.15, 2.1, -2.3)
		.key(SWAY, 0, 0, 0.28, -0.6, 0.75, 0.8, 1.14, 0.4, 2.1, 0.4).key(KNEEL, 0, 0, 0.66, 0.1, 1.14, 0.35, 2.1, 0.35).key(SIT, 0, 0, 0.66, 0.1, 1.14, 0.3, 2.1, 0.3)
		.key(HEAD_Y, 0, 0, 0.28, 1.2, 0.80, 0.9, 1.18, -0.5, 1.42, -1.0, 1.6, -0.9, 2.1, -1.1).key(HEAD_X, 0, 0, 0.28, -1.0, 0.85, -1.2, 1.34, 0.4, 2.1, 0.4)
		.key(HEAD_ROLL, 0, 0, 0.30, 15, 0.85, 12, 1.34, -24, 2.1, -28)
		.key(JAW, 0, 0, 0.18, 38, 0.75, 24, 1.24, 40, 1.7, 8, 2.1, 11).key(LIDS, 0, 0, 0.12, 0.9, 0.56, 0, 1.14, 1, 1.6, 0.4, 2.1, 0.4)
		.key(EARS, 0, 0, 0.2, 1, 1.1, 0.9, 1.6, 0.3, 2.1, 0.3)
		.key(PLATES, 0, 0, 0.4, 0.4, 1.06, 0.3, 1.14, 1.1, 1.4, 0.2, 2.1, 0.1).key(LEFT_HIND_LOOSE, 0, 0, 0.70, 0, 1.04, 1, 2.1, 1).key(RIGHT_HIND_LOOSE, 0, 0, 0.50, 0, 0.90, 1, 2.1, 1)
		.key(LEFT_FORE_LOOSE, 0, 0, 0.70, 0, 1.04, 1, 2.1, 1).key(RIGHT_FORE_LOOSE, 0, 0, 0.50, 0, 0.90, 1, 2.1, 1).key(TAIL_YAW, 0, 0, 0.46, -22, 1.04, 14, 1.7, 0)
		.key(TAIL_PITCH, 0, 0, 0.9, -14, 1.4, -20, 2.1, -18)
		.key(BREATH, 0, 0, 1.04, 0, 1.7, 2.4, 2.1, 2.2).key(INTENT, 0, 0, 0.1, 1, 2.1, 1);
	public static final Clip FALL_RIGHT = FALL_LEFT.mirror("fall_right");
	/** Lying there, all four paws going. Once round. */
	public static final Clip DOWN_LEFT = new Clip("down_left", 2.2F, true)
		.key(TOPPLE, 0, 66, 0.6, 61, 1.3, 68, 2.2, 66).key(HEAVE, 0, -2.3, 0.65, -2.2, 1.4, -2.35, 2.2, -2.3).key(SWAY, 0, 0.4, 2.2, 0.4).key(KNEEL, 0, 0.35, 0.5, 0.6, 1.1, 0.2, 2.2, 0.35)
		.key(SIT, 0, 0.3, 0.7, 0.1, 1.3, 0.5, 2.2, 0.3).key(HEAD_Y, 0, -1.1, 0.65, -0.2, 0.95, -0.2, 1.3, -1.2, 2.2, -1.1).key(HEAD_X, 0, 0.4, 0.75, -0.4, 1.4, 0.5, 2.2, 0.4)
		.key(HEAD_ROLL, 0, -28, 0.75, -8, 1.4, -30, 2.2, -28).key(JAW, 0, 11, 0.55, 32, 1.0, 16, 1.4, 5, 1.85, 16, 2.2, 11).key(LIDS, 0, 0.4, 0.65, 0.05, 1.3, 0.8, 2.2, 0.4)
		.key(SNARL, 0, 0.8, 2.2, 0.8)
		.key(EARS, 0, 0.3, 0.6, 1, 1.4, 0.4, 2.2, 0.3).key(PLATES, 0, 0.1, 0.65, 0.4, 1.3, 0, 2.2, 0.1).key(LEFT_HIND_LOOSE, 0, 1, 2.2, 1).key(RIGHT_HIND_LOOSE, 0, 1, 2.2, 1)
		.key(LEFT_FORE_LOOSE, 0, 1, 2.2, 1)
		.key(RIGHT_FORE_LOOSE, 0, 1, 2.2, 1).key(LEFT_FORE_Z, 0, 0, 0.42, 1.2, 0.95, -0.9, 1.6, 0.4, 2.2, 0).key(RIGHT_FORE_Z, 0, 0, 0.50, -1.0, 1.0, 1.3, 1.65, -0.3, 2.2, 0)
		.key(LEFT_HIND_Z, 0, 0, 0.6, -1.0, 1.2, 0.9, 2.2, 0).key(RIGHT_HIND_Z, 0, 0, 0.42, 1.2, 1.0, -1.2, 1.65, 0.4, 2.2, 0).key(TAIL_YAW, 0, 0, 0.55, 14, 1.3, -12, 2.2, 0)
		.key(TAIL_PITCH, 0, -18, 2.2, -18)
		.key(BREATH, 0, 2.2, 1.1, 2.8, 2.2, 2.2).key(INTENT, 0, 1, 2.2, 1);
	public static final Clip DOWN_RIGHT = DOWN_LEFT.mirror("down_right");
	/** Up again from its left side, the forepaws put out first and the rest hauled after them. */
	public static final Clip UP_LEFT = new Clip("up_left", 2.6F, false)
		.key(TOPPLE, 0, 66, 0.30, 72, 0.75, 20, 1.02, 1, 1.3, -4, 1.8, 0).key(HEAVE, 0, -2.3, 0.42, -2.5, 0.88, -2.5, 1.2, -2.5, 1.8, -0.5, 2.15, -0.2, 2.5, 0)
		.key(SWAY, 0, 0.4, 0.95, 0, 2.6, 0)
		.key(KNEEL, 0, 0.35, 0.88, 0.6, 1.3, 0.4, 1.8, 0).key(SIT, 0, 0.3, 0.88, 0.6, 1.4, 0.5, 2.0, 0).key(CHEST_PITCH, 0, 0, 1.2, -6, 1.7, 5, 2.2, 0)
		.key(HEAD_Y, 0, -1.1, 0.56, 0.1, 1.1, -0.4, 1.6, -0.6, 2.05, 0.2, 2.6, 0).key(HEAD_X, 0, 0.4, 0.66, -1.0, 1.3, 0, 2.6, 0)
		.key(HEAD_ROLL, 0, -28, 0.66, 8, 1.2, 0, 1.8, 0, 1.93, 13, 2.08, -12, 2.24, 6, 2.42, 0)
		.key(JAW, 0, 11, 0.66, 26, 1.3, 8, 1.9, 24, 2.3, 0).key(SNARL, 0, 0.8, 2.05, 1, 2.6, 0).key(EARS, 0, 0.3, 0.5, 1, 2.0, 1, 2.6, 0).key(LIDS, 0, 0.4, 0.66, 0, 1.95, 0.8, 2.2, 0)
		.key(PLATES, 0, 0.1, 1.5, 0.1, 1.95, 1.0, 2.6, 0).key(LEFT_HIND_LOOSE, 0, 1, 0.60, 1, 0.88, 0, 2.6, 0).key(RIGHT_HIND_LOOSE, 0, 1, 0.70, 1, 0.98, 0, 2.6, 0)
		.key(LEFT_FORE_LOOSE, 0, 1, 0.50, 1, 0.80, 0, 2.6, 0).key(RIGHT_FORE_LOOSE, 0, 1, 0.60, 1, 0.88, 0, 2.6, 0).key(TAIL_PITCH, 0, -18, 0.8, -10, 1.8, 6, 2.6, 0)
		.key(BREATH, 0, 2.2, 1.4, 1.6, 2.6, 0.8).key(INTENT, 0, 1, 1.4, 1, 2.15, 0);
	public static final Clip UP_RIGHT = UP_LEFT.mirror("up_right");
	/**
	 * 倒下: it stands; it calls, and has not the breath for all of it; it looks round to either side of it, where there is nobody;
	 * and then it lies down as it would to sleep, with room left beside it.
	 */
	public static final Clip DIES = new Clip("dies", 15.0F, false)
		.key(HEAVE, 0, 0, 0.6, -0.7, 1.6, -0.4, 4.6, -0.4, 6.6, -0.8, 8.0, -2.4, 8.6, -3.1, 9.2, -2.95, 15.0, -3.1).key(KNEEL, 0, 0, 6.6, 0.1, 7.8, 0.6, 8.6, 0.72, 15.0, 0.72)
		.key(SIT, 0, 0, 7.0, 0.1, 8.2, 0.6, 8.8, 0.74, 15.0, 0.74)
		.key(REAR, 0, 0, 1.8, 0, 2.6, 7, 3.8, 5, 4.6, 0, 15.0, 0).key(CHEST_PITCH, 0, 0, 0.4, -9, 1.2, 5, 2.6, -7, 3.8, -4, 5.0, 3, 7.4, 4, 9.0, 0, 15.0, 0)
		.key(CHEST_ROLL, 0, 0, 0.8, 6, 1.8, -3, 5.0, 3, 7.6, 0, 15.0, 0)
		.key(HEAD_Y, 0, 0, 0.4, 1.6, 1.3, -0.7, 2.5, 1.7, 3.3, 1.9, 4.2, 0.7, 5.2, 0.3, 7.2, -0.2, 8.6, 0.3, 10.4, -0.9, 11.0, -1.1, 15.0, -1.2)
		.key(HEAD_X, 0, 0, 4.6, 0, 5.4, 1.4, 6.2, 1.4, 7.0, -1.3, 7.8, -1.2, 9.0, 0, 10.4, 1.2, 15.0, 1.3)
		.key(HEAD_YAW, 0, 0, 4.6, 0, 5.4, 46, 6.2, 46, 7.0, -44, 7.8, -40, 8.8, 0, 10.4, 40, 15.0, 44)
		.key(HEAD_PITCH, 0, 0, 0.4, -22, 1.3, 16, 2.5, -38, 3.3, -44, 4.2, -4, 5.0, 8, 8.4, 4, 10.4, 12, 15.0, 12)
		.key(HEAD_ROLL, 0, 0, 0.4, 14, 1.2, -9, 2.4, 0, 5.4, 6, 7.0, -6, 8.6, 0, 10.6, 14, 15.0, 16)
		.key(JAW, 0, 0, 0.3, 40, 1.2, 10, 2.1, 6, 2.6, 24, 3.4, 20, 3.7, 6, 5.0, 12, 7.8, 8, 8.7, 18, 9.6, 9, 11.0, 4, 15.0, 3)
		.key(EARS, 0, 0, 0.3, 1, 1.6, 0.6, 3.0, 0.9, 4.4, 0.4, 5.2, -0.6, 7.6, -0.6, 8.6, 0.2, 11.0, 0.5, 15.0, 0.6).key(SNARL, 0, 0, 0.3, 1, 1.4, 0.4, 2.2, 0, 15.0, 0)
		.key(LIDS, 0, 0, 0.2, 1, 0.8, 0.2, 2.5, 0.8, 3.6, 0.7, 4.4, 0.2, 7.8, 0.3, 9.4, 0.6, 10.6, 0.5, 12.4, 1, 15.0, 1)
		.key(PLATES, 0, 0, 0.4, 1.0, 1.4, 0.2, 3.0, 0.4, 4.4, 0, 9.0, -0.1, 15.0, -0.2)
		.key(TAIL_PITCH, 0, 0, 0.5, 14, 1.8, -8, 5.0, -14, 8.6, -34, 15.0, -36).key(CURL_PITCH, 0, 0, 6.0, -1.0, 8.8, -4.0, 15.0, -4.2)
		.key(TAIL_YAW, 0, 0, 1.0, 12, 2.4, -10, 4.4, 0, 9.0, 0, 11.4, 34, 15.0, 36)
		.key(CURL_YAW, 0, 0, 9.0, 0, 11.6, 5.0, 15.0, 5.2).key(TAIL_HELD, 0, 0, 7.0, -0.1, 9.2, -0.2, 11.0, 0.1, 15.0, -0.2)
		.key(BREATH, 0, 0, 1.0, 2.6, 2.4, 2.8, 3.6, -0.6, 4.6, 2.2, 7.0, 1.8, 9.2, 2.2, 11.2, 0.4, 12.4, -0.6, 13.0, -1, 15.0, -1).key(INTENT, 0, 0, 0.2, 1, 15.0, 1)
		.key(GO_AHEAD, 0, 0, 0.5, -1.2, 1.5, -2.0, 15.0, -2.0);

	private DawnFeels() {
	}
}
