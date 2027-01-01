package life.shizune.mistinn.rouge;

import static life.shizune.mistinn.living.Channel.BOW_Y;
import static life.shizune.mistinn.living.Channel.BREATH;
import static life.shizune.mistinn.living.Channel.CHEST_PITCH;
import static life.shizune.mistinn.living.Channel.CHEST_ROLL;
import static life.shizune.mistinn.living.Channel.CHEST_YAW;
import static life.shizune.mistinn.living.Channel.CURL_YAW;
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
import static life.shizune.mistinn.rouge.RougeDress.FANS;
import static life.shizune.mistinn.rouge.RougeDress.LIPS;
import static life.shizune.mistinn.rouge.RougeDress.OPENS;

import life.shizune.mistinn.living.Clip;

/** What being hurt does to the rougeveil. There is not much of it under what it wears, and it goes a long way for little. */
public final class RougeFeels {
	/** 吃痛: away from it with the whole of the neck, and back. */
	public static final Clip FLINCH_LEFT = new Clip("flinch_left", 1.05F, false)
		.key(CHEST_YAW, 0, 0, 0.13, -10, 0.46, 3, 0.95, 0).key(CHEST_ROLL, 0, 0, 0.13, 7, 0.5, -3, 0.95, 0).key(SWAY, 0, 0, 0.15, -0.6, 0.55, 0.1, 0.95, 0)
		.key(HEAD_X, 0, 0, 0.15, -1.8, 0.55, 0.5, 0.95, 0).key(HEAD_Y, 0, 0, 0.15, 0.6, 0.46, -1.2, 0.95, 0).key(HEAD_ROLL, 0, 0, 0.15, 18, 0.46, -9, 0.95, 0)
		.key(JAW, 0, 0, 0.12, 24, 0.46, 7, 0.95, 0).key(LIPS, 0, 0, 0.1, 1, 0.7, 0.7, 1.05, 0).key(OPENS, 0, 0, 0.16, 0.5, 0.5, 0, 0.95, 0).key(LIDS, 0, 0, 0.08, 1, 0.28, 0.2, 0.6, 0)
		.key(INTENT, 0, 0, 0.1, 0.8, 0.6, 0.4, 0.95, 0);
	public static final Clip FLINCH_RIGHT = FLINCH_LEFT.mirror("flinch_right");
	/** 踉蹌: back off its line with its neck thrown up. */
	public static final Clip STAGGER = new Clip("stagger", 2.5F, false)
		.key(SURGE, 0, 0, 0.2, -1.3, 0.75, -0.5, 1.7, -0.2, 2.4, 0).key(HEAVE, 0, 0, 0.28, -0.4, 0.95, -0.7, 1.6, -0.5, 2.4, 0)
		.key(RISE, 0, 0, 0.22, 0.7, 0.66, -0.9, 1.5, -0.7, 2.3, 0).key(CHEST_PITCH, 0, 0, 0.2, -13, 0.66, 8, 1.5, 6, 2.3, 0).key(CHEST_ROLL, 0, 0, 0.33, -9, 0.85, 7, 1.6, 3, 2.3, 0)
		.key(SWAY, 0, 0, 0.33, -0.7, 0.85, 0.8, 1.5, 0.2, 2.3, 0).key(HEAD_Y, 0, 0, 0.18, 0.8, 0.7, -3.6, 1.5, -3, 2.4, 0).key(HEAD_Z, 0, 0, 0.18, -1.4, 0.7, 0.2, 2.3, 0)
		.key(HEAD_ROLL, 0, 0, 0.22, 20, 0.7, -15, 1.2, 11, 1.46, -10, 1.7, 7, 2.1, 0).key(HEAD_PITCH, 0, 0, 0.18, -24, 0.75, 16, 1.6, 10, 2.3, 0)
		.key(JAW, 0, 0, 0.15, 34, 0.75, 9, 1.3, 16, 1.9, 4, 2.4, 0).key(LIPS, 0, 0, 0.1, 1, 1.8, 0.8, 2.4, 0).key(OPENS, 0, 0, 0.22, 0.9, 0.7, 0.1, 2.3, 0)
		.key(LIDS, 0, 0, 0.1, 1, 0.66, 0.5, 1.4, 0.2, 2.2, 0).key(TAIL_PITCH, 0, 0, 0.28, 16, 0.85, -8, 1.7, 0).key(BREATH, 0, 0, 0.75, 1.8, 2.4, 0.4)
		.key(INTENT, 0, 0, 0.1, 1, 1.6, 1, 2.3, 0).key(GO_AHEAD, 0, 0, 0.28, -1.7, 0.85, -3.4, 2.5, -3.4);
	/** 看破: caught at it. Everything on it that was for show comes down at once, and there is only the animal, a good deal smaller than it had let them think. */
	public static final Clip SEEN = new Clip("seen", 4.4F, false)
		.key(SURGE, 0, 0, 0.2, -1.6, 0.7, -1.1, 3, -0.6, 4.2, 0).key(BOW_Y, 0, 0, 0.6, 0, 1.2, 0.7, 2.9, 0.7, 3.7, 0, 4.4, 0)
		.key(HEAVE, 0, 0, 0.25, 0.3, 0.8, -1.1, 1.3, -1.3, 3.1, -1.3, 3.8, -0.3, 4.3, 0).key(KNEEL, 0, 0, 0.5, 0.2, 1.1, 0.5, 3, 0.5, 3.7, 0, 4.4, 0)
		.key(RISE, 0, 0, 0.2, 0.8, 0.7, -0.5, 3, -0.2, 4, 0).key(CHEST_PITCH, 0, 0, 0.2, -15, 0.7, 9, 1.4, 5, 3, 5, 4, 0)
		.key(HEAD_Y, 0, 0, 0.18, 1, 0.8, -4.8, 1.4, -5.2, 2.9, -4.9, 3.7, -0.8, 4.3, 0).key(HEAD_Z, 0, 0, 0.18, -2, 0.8, 0.4, 2.9, 0.4, 4.1, 0)
		.key(HEAD_X, 0, 0, 0.9, 0, 1.4, -1.2, 2, 1.2, 2.6, -0.8, 3.3, 0).key(HEAD_ROLL, 0, 0, 0.2, 22, 0.8, -16, 1.5, 12, 2.1, -12, 2.7, 8, 3.3, 0)
		.key(HEAD_PITCH, 0, 0, 0.18, -28, 0.85, 18, 2.9, 14, 3.7, -6, 4.3, 0).key(JAW, 0, 0, 0.14, 36, 0.8, 8, 1.6, 14, 2.3, 7, 3, 13, 3.8, 3, 4.3, 0)
		.key(LIPS, 0, 0, 0.1, 1, 0.9, 0.3, 3.4, 0.8, 4.3, 0).key(OPENS, 0, 0, 0.16, 1.1, 0.6, -0.1, 3.4, -0.1, 4.2, 0)
		.key(LIDS, 0, 0, 0.1, 1, 0.5, 0, 0.9, 0.7, 2.9, 0.6, 3.4, 0, 4.4, 0).key(TAIL_PITCH, 0, 0, 0.28, 20, 0.9, -10, 3, -10, 3.9, 0)
		.key(FANS, 0, 0, 0.2, 1, 0.7, -0.1, 3.4, -0.1, 4.2, 0).key(BREATH, 0, 0, 0.8, 2.2, 1.5, 1, 2.2, 2.2, 3, 1, 4.2, 0.4).key(INTENT, 0, 0, 0.1, 1, 3, 1, 4, 0)
		.key(GO_AHEAD, 0, 0, 0.25, -2.2, 0.9, -4.6, 4.4, -4.6);
	/** 折花: part of the flower behind its head has gone, and it puts its head down and keeps it there. */
	public static final Clip CREST_LOST = new Clip("crest_lost", 3.4F, false)
		.key(CHEST_ROLL, 0, 0, 0.28, 9, 0.85, -9, 1.7, -7, 2.6, 3, 3.3, 0).key(SWAY, 0, 0, 0.28, -0.6, 0.85, 0.8, 1.8, 0.5, 3, 0)
		.key(CHEST_PITCH, 0, 0, 0.28, -10, 0.85, 9, 1.9, 6, 3, 0).key(HEAVE, 0, 0, 0.75, -0.8, 1.9, -0.6, 3, 0).key(HEAD_X, 0, 0, 0.28, -1.8, 1, 1.8, 1.9, 1.7, 3.1, 0)
		.key(HEAD_Y, 0, 0, 0.28, 1, 0.9, -4.4, 1.9, -4, 2.5, -0.6, 3.2, 0).key(HEAD_ROLL, 0, 0, 0.28, 26, 0.85, -28, 1.5, -20, 1.64, -30, 1.78, -12, 1.92, -24, 2.1, -8, 2.8, 0)
		.key(HEAD_PITCH, 0, 0, 0.28, -28, 0.9, 24, 1.8, 18, 2.5, -6, 3.3, 0).key(JAW, 0, 0, 0.15, 38, 1, 30, 1.5, 6, 2.1, 14, 3, 0).key(LIPS, 0, 0, 0.2, 1, 2.6, 0.8, 3.3, 0)
		.key(OPENS, 0, 0, 0.2, 1, 0.8, 0, 3.3, 0).key(LIDS, 0, 0, 0.1, 1, 0.46, 0.2, 1, 0.9, 1.6, 0.8, 2, 0, 3, 0).key(BREATH, 0, 0, 1.1, 2.2, 3.3, 0.5)
		.key(INTENT, 0, 0, 0.1, 1, 2.3, 1, 3.2, 0).key(GO_AHEAD, 0, 0, 0.36, -1.3, 1, -2.4, 3.4, -2.4);
	/** 斷尾: some of them lie on the ground, and it has to look. */
	public static final Clip TAIL_LOST = new Clip("tail_lost", 3.4F, false)
		.key(TAIL_PITCH, 0, 0, 0.24, 30, 0.76, -8, 1.3, 12, 2.3, 0).key(TAIL_YAW, 0, 0, 0.28, -34, 0.66, 32, 1.04, -24, 1.5, 16, 2.3, 0)
		.key(FANS, 0, 0, 0.2, 1.1, 0.7, 0.1, 1.4, 0.5, 2.4, 0).key(PELVIS_PITCH, 0, 0, 0.28, 12, 0.85, -8, 2.1, 0).key(SURGE, 0, 0, 0.28, 1.3, 0.95, 0.8, 2.5, 0)
		.key(CHEST_PITCH, 0, 0, 0.56, 9, 1.3, 6, 2.6, 0).key(RISE, 0, 0, 0.56, -1, 1.4, -0.7, 2.8, 0).key(HEAD_Y, 0, 0, 0.28, 0.6, 0.85, -2, 1.5, -1.6, 2.3, -0.4, 3.3, 0)
		.key(HEAD_YAW, 0, 0, 1.4, 0, 2.1, 64, 2.8, 54, 3.3, 0).key(HEAD_X, 0, 0, 1.4, 0, 2.1, 2.4, 2.8, 2, 3.3, 0).key(JAW, 0, 0, 0.17, 36, 0.85, 13, 1.3, 22, 2.1, 4, 3.1, 0)
		.key(LIPS, 0, 0, 0.2, 1, 2.8, 0.7, 3.3, 0).key(LIDS, 0, 0, 0.1, 1, 0.4, 0.2, 2, 0, 3.4, 0).key(BREATH, 0, 0, 0.95, 2, 3.4, 0.5).key(INTENT, 0, 0, 0.1, 1, 2.6, 0.9, 3.3, 0)
		.key(GO_AHEAD, 0, 0, 0.38, 1.1, 0.95, 3.3, 1.4, 3.7, 3.4, 3.7);
	/** 倒地: its feet go from under it to the one side, and the silk comes down after it. */
	public static final Clip FALL_LEFT = new Clip("fall_left", 2.1F, false)
		.key(TOPPLE, 0, 0, 0.26, -7, 0.56, 12, 0.92, 58, 1.1, 68, 1.34, 62, 2.1, 64).key(HEAVE, 0, 0, 0.28, 0.2, 0.6, -0.8, 1.04, -2.5, 1.34, -2.2, 2.1, -2.35)
		.key(SWAY, 0, 0, 0.28, -0.6, 0.75, 0.8, 1.14, 0.4, 2.1, 0.4).key(KNEEL, 0, 0, 0.66, 0.1, 1.14, 0.35, 2.1, 0.35).key(SIT, 0, 0, 0.66, 0.1, 1.14, 0.3, 2.1, 0.3)
		.key(HEAD_Y, 0, 0, 0.28, 0.8, 0.8, -2.4, 1.18, -5.4, 1.42, -6, 2.1, -6.2).key(HEAD_X, 0, 0, 0.28, -1, 0.85, -1.2, 1.34, 0.6, 2.1, 0.6)
		.key(HEAD_ROLL, 0, 0, 0.3, 15, 0.85, 12, 1.34, -24, 2.1, -28).key(JAW, 0, 0, 0.18, 34, 0.75, 20, 1.24, 34, 1.7, 7, 2.1, 9)
		.key(LIDS, 0, 0, 0.12, 0.9, 0.56, 0, 1.14, 1, 1.6, 0.4, 2.1, 0.4).key(LIPS, 0, 0, 0.2, 1, 1.6, 0.5, 2.1, 0.5).key(OPENS, 0, 0, 0.4, 0.5, 1.06, 0.4, 1.2, 1, 1.7, 0.1, 2.1, 0)
		.key(LEFT_HIND_LOOSE, 0, 0, 0.7, 0, 1.04, 1, 2.1, 1).key(RIGHT_HIND_LOOSE, 0, 0, 0.5, 0, 0.9, 1, 2.1, 1).key(LEFT_FORE_LOOSE, 0, 0, 0.7, 0, 1.04, 1, 2.1, 1)
		.key(RIGHT_FORE_LOOSE, 0, 0, 0.5, 0, 0.9, 1, 2.1, 1).key(TAIL_YAW, 0, 0, 0.46, -22, 1.04, 14, 1.7, 0).key(TAIL_PITCH, 0, 0, 0.9, -8, 1.4, -12, 2.1, -10)
		.key(BREATH, 0, 0, 1.04, 0, 1.7, 2.4, 2.1, 2.2).key(INTENT, 0, 0, 0.1, 1, 2.1, 1);
	public static final Clip FALL_RIGHT = FALL_LEFT.mirror("fall_right");
	/** Lying there with its legs going. Once round. */
	public static final Clip DOWN_LEFT = new Clip("down_left", 2.2F, true)
		.key(TOPPLE, 0, 64, 0.6, 59, 1.3, 66, 2.2, 64).key(HEAVE, 0, -2.35, 0.65, -2.25, 1.4, -2.4, 2.2, -2.35).key(SWAY, 0, 0.4, 2.2, 0.4)
		.key(KNEEL, 0, 0.35, 0.5, 0.6, 1.1, 0.2, 2.2, 0.35).key(SIT, 0, 0.3, 0.7, 0.1, 1.3, 0.5, 2.2, 0.3).key(HEAD_Y, 0, -6.2, 0.65, -4.6, 0.95, -4.6, 1.3, -6.4, 2.2, -6.2)
		.key(HEAD_X, 0, 0.6, 0.75, -0.6, 1.4, 0.8, 2.2, 0.6).key(HEAD_ROLL, 0, -28, 0.75, -8, 1.4, -30, 2.2, -28).key(JAW, 0, 9, 0.55, 26, 1, 12, 1.4, 4, 1.85, 13, 2.2, 9)
		.key(LIDS, 0, 0.4, 0.65, 0.05, 1.3, 0.8, 2.2, 0.4).key(LIPS, 0, 0.5, 0.6, 0.9, 1.4, 0.5, 2.2, 0.5).key(LEFT_HIND_LOOSE, 0, 1, 2.2, 1).key(RIGHT_HIND_LOOSE, 0, 1, 2.2, 1)
		.key(LEFT_FORE_LOOSE, 0, 1, 2.2, 1).key(RIGHT_FORE_LOOSE, 0, 1, 2.2, 1).key(LEFT_FORE_Z, 0, 0, 0.42, 1.2, 0.95, -0.9, 1.6, 0.4, 2.2, 0)
		.key(RIGHT_FORE_Z, 0, 0, 0.5, -1, 1, 1.3, 1.65, -0.3, 2.2, 0).key(LEFT_HIND_Z, 0, 0, 0.6, -1, 1.2, 0.9, 2.2, 0).key(RIGHT_HIND_Z, 0, 0, 0.42, 1.2, 1, -1.2, 1.65, 0.4, 2.2, 0)
		.key(TAIL_YAW, 0, 0, 0.55, 14, 1.3, -12, 2.2, 0).key(TAIL_PITCH, 0, -10, 2.2, -10).key(OPENS, 0, 0, 0.6, 0.3, 1.3, 0, 2.2, 0).key(BREATH, 0, 2.2, 1.1, 2.8, 2.2, 2.2)
		.key(INTENT, 0, 1, 2.2, 1);
	public static final Clip DOWN_RIGHT = DOWN_LEFT.mirror("down_right");
	/** Up again from its left side. */
	public static final Clip UP_LEFT = new Clip("up_left", 2.6F, false)
		.key(TOPPLE, 0, 64, 0.3, 70, 0.75, 20, 1.02, 1, 1.3, -4, 1.8, 0).key(HEAVE, 0, -2.35, 0.42, -2.5, 0.88, -2.5, 1.2, -2.3, 1.8, -0.5, 2.15, -0.2, 2.5, 0)
		.key(SWAY, 0, 0.4, 0.95, 0, 2.6, 0).key(KNEEL, 0, 0.35, 0.88, 0.6, 1.3, 0.4, 1.8, 0).key(SIT, 0, 0.3, 0.88, 0.6, 1.4, 0.5, 2, 0).key(CHEST_PITCH, 0, 0, 1.2, -6, 1.7, 5, 2.2, 0)
		.key(HEAD_Y, 0, -6.2, 0.56, -3.2, 1.1, -3.6, 1.6, -2, 2.05, 0.3, 2.6, 0).key(HEAD_X, 0, 0.6, 0.66, -1.2, 1.3, 0, 2.6, 0)
		.key(HEAD_ROLL, 0, -28, 0.66, 8, 1.2, 0, 1.8, 0, 1.93, 12, 2.08, -11, 2.24, 6, 2.42, 0).key(JAW, 0, 9, 0.66, 20, 1.3, 6, 1.9, 18, 2.3, 0).key(LIPS, 0, 0.5, 2.05, 1, 2.6, 0)
		.key(LIDS, 0, 0.4, 0.66, 0, 1.95, 0.8, 2.2, 0).key(OPENS, 0, 0, 1.6, 0, 2, 0.8, 2.6, 0).key(LEFT_HIND_LOOSE, 0, 1, 0.6, 1, 0.88, 0, 2.6, 0)
		.key(RIGHT_HIND_LOOSE, 0, 1, 0.7, 1, 0.98, 0, 2.6, 0).key(LEFT_FORE_LOOSE, 0, 1, 0.5, 1, 0.8, 0, 2.6, 0).key(RIGHT_FORE_LOOSE, 0, 1, 0.6, 1, 0.88, 0, 2.6, 0)
		.key(TAIL_PITCH, 0, -10, 0.8, -6, 1.8, 6, 2.6, 0).key(BREATH, 0, 2.2, 1.4, 1.6, 2.6, 0.8).key(INTENT, 0, 1, 1.4, 1, 2.15, 0);
	public static final Clip UP_RIGHT = UP_LEFT.mirror("up_right");
	/** 花落: it begins on its song, and there is not breath enough for that; it folds what it has as it has always folded it, and lies down on it; and one petal after another comes away. */
	public static final Clip DIES = new Clip("dies", 13.0F, false)
		.key(HEAVE, 0, 0, 0.6, -0.7, 1.6, -0.3, 4.4, -0.3, 6.2, -0.9, 7.4, -2.2, 8, -2.8, 8.6, -2.7, 13, -2.8).key(BOW_Y, 0, 0, 7, 0, 8.2, 0.6, 13, 0.6)
		.key(KNEEL, 0, 0, 6, 0.1, 7.2, 0.55, 8, 0.7, 13, 0.7).key(SIT, 0, 0, 6.4, 0.1, 7.6, 0.55, 8.2, 0.7, 13, 0.7).key(REAR, 0, 0, 1.8, 0, 2.6, 5, 3.8, 4, 4.6, 0, 13, 0)
		.key(CHEST_PITCH, 0, 0, 0.4, -10, 1.2, 5, 2.6, -7, 3.8, -4, 5, 3, 7, 4, 8.6, 0, 13, 0).key(CHEST_ROLL, 0, 0, 0.8, 6, 1.8, -3, 5, 3, 7.2, 0, 13, 0)
		.key(HEAD_Y, 0, 0, 0.4, 0.9, 1.3, -2.6, 2.6, 1, 3.4, 1.3, 4.3, -0.8, 5.4, -2.4, 6.8, -3.2, 8.2, -3.6, 10, -5, 10.6, -5.3, 13, -5.4)
		.key(HEAD_Z, 0, 0, 2.6, 0.4, 5.4, -0.6, 8.6, 0.6, 13, 0.8).key(HEAD_X, 0, 0, 6, 0, 8.6, 0.6, 10.2, 1.8, 13, 1.9).key(HEAD_YAW, 0, 0, 6.2, 0, 8.6, 14, 10.2, 46, 13, 50)
		.key(HEAD_PITCH, 0, 0, 0.4, -24, 1.3, 18, 2.6, -18, 3.4, -22, 4.3, 8, 6.8, 14, 8.6, 6, 10.2, 10, 13, 10)
		.key(HEAD_ROLL, 0, 0, 0.4, 15, 1.2, -9, 2.4, 0, 5.4, 5, 8.2, 0, 10.4, 13, 13, 16)
		.key(JAW, 0, 0, 0.3, 34, 1.2, 8, 2.1, 5, 2.6, 16, 3.5, 13, 3.9, 3, 5.2, 8, 7.4, 5, 8.2, 12, 9.2, 6, 10.6, 3, 13, 2).key(LIPS, 0, 0, 0.3, 1, 1.4, 0.2, 2.4, 0, 13, 0)
		.key(OPENS, 0, 0, 0.3, 0.9, 1, 0, 2.6, 0.4, 3.6, 0.8, 4.4, 0.2, 5.4, 0, 7.6, 0.1, 8.2, 0.3, 9.4, -0.1, 13, -0.15)
		.key(FANS, 0, 0, 3.4, 0.5, 4.6, 0, 8, 0, 8.4, 0.9, 10.5, 0.3, 13, 0.2)
		.key(LIDS, 0, 0, 0.2, 1, 0.8, 0.2, 2.5, 0.8, 3.6, 0.6, 4.4, 0.2, 7.4, 0.3, 9, 0.6, 10.2, 0.5, 11.6, 1, 13, 1).key(TAIL_PITCH, 0, 0, 0.5, 14, 1.8, -4, 5, -6, 8.2, -10, 13, -10)
		.key(TAIL_YAW, 0, 0, 1, 12, 2.4, -10, 4.4, 0, 8.4, 0, 10.8, 30, 13, 32).key(CURL_YAW, 0, 0, 8.4, 0, 11, 4, 13, 4.2).key(TAIL_HELD, 0, 0, 8.6, 0, 10.6, 0.2, 13, 0.1)
		.key(BREATH, 0, 0, 1, 2.4, 2.4, 2.6, 3.6, -0.6, 4.6, 2, 6.6, 1.6, 8.6, 2, 10.4, 0.3, 11.4, -0.6, 12, -1, 13, -1).key(INTENT, 0, 0, 0.2, 1, 13, 1)
		.key(GO_AHEAD, 0, 0, 0.5, -1.4, 1.5, -2.4, 13, -2.4);

	private RougeFeels() {
	}
}
