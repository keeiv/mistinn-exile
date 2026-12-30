package life.shizune.mistinn.thorn;

import static life.shizune.mistinn.living.Channel.BREATH;
import static life.shizune.mistinn.living.Channel.CHEST_PITCH;
import static life.shizune.mistinn.living.Channel.CHEST_ROLL;
import static life.shizune.mistinn.living.Channel.CHEST_YAW;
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
import static life.shizune.mistinn.living.Channel.RIGHT_FORE_LOOSE;
import static life.shizune.mistinn.living.Channel.RIGHT_FORE_Z;
import static life.shizune.mistinn.living.Channel.RIGHT_HIND_LOOSE;
import static life.shizune.mistinn.living.Channel.RIGHT_HIND_Z;
import static life.shizune.mistinn.living.Channel.RISE;
import static life.shizune.mistinn.living.Channel.SIT;
import static life.shizune.mistinn.living.Channel.SURGE;
import static life.shizune.mistinn.living.Channel.SWAY;
import static life.shizune.mistinn.living.Channel.TAIL_PITCH;
import static life.shizune.mistinn.living.Channel.TAIL_YAW;
import static life.shizune.mistinn.living.Channel.TOPPLE;
import static life.shizune.mistinn.thorn.ThornDress.BRISTLE;
import static life.shizune.mistinn.thorn.ThornDress.OPEN_LEFT;
import static life.shizune.mistinn.thorn.ThornDress.OPEN_RIGHT;
import static life.shizune.mistinn.thorn.ThornDress.SNARL;

import life.shizune.mistinn.living.Clip;

/** What being hurt does to the thorncrown: it hides none of it, and it is slow to get up only when it cannot help it. */
public final class ThornFeels {
	/** 吃痛: struck from its left, it gives to the right and comes back at once. */
	public static final Clip FLINCH_LEFT = new Clip("flinch_left", 1.1F, false)
		.key(CHEST_YAW, 0, 0, 0.14, -9, 0.5, 3, 1.0, 0).key(CHEST_ROLL, 0, 0, 0.14, 7, 0.55, -3, 1.0, 0).key(SWAY, 0, 0, 0.16, -0.5, 0.6, 0.1, 1.0, 0)
		.key(HEAD_X, 0, 0, 0.16, -1.2, 0.6, 0.3, 1.0, 0).key(HEAD_Y, 0, 0, 0.16, 0.7, 0.5, -0.6, 1.0, 0).key(HEAD_ROLL, 0, 0, 0.16, 16, 0.5, -8, 1.0, 0)
		.key(JAW, 0, 0, 0.12, 30, 0.5, 9, 1.0, 0).key(SNARL, 0, 0, 0.1, 1, 0.8, 0.8, 1.1, 0).key(LIDS, 0, 0, 0.08, 1, 0.3, 0.2, 0.7, 0)
		.key(OPEN_LEFT, 0, 0, 0.16, -0.1, 0.5, 0.2, 1.0, 0).key(OPEN_RIGHT, 0, 0, 0.18, 0.4, 0.6, 0.1, 1.0, 0).key(BRISTLE, 0, 0, 0.2, 0.6, 1.0, 0).key(INTENT, 0, 0, 0.1, 0.8, 0.7, 0.4, 1.0, 0);
	public static final Clip FLINCH_RIGHT = FLINCH_LEFT.mirror("flinch_right");

	/** 踉蹌: driven back off its line, one arm down on its wrist. */
	public static final Clip STAGGER = new Clip("stagger", 2.7F, false)
		.key(SURGE, 0, 0, 0.22, -1.2, 0.8, -0.5, 1.8, -0.2, 2.6, 0).key(HEAVE, 0, 0, 0.3, -0.5, 1.0, -0.8, 1.7, -0.6, 2.6, 0).key(RISE, 0, 0, 0.24, 0.6, 0.7, -0.6, 1.6, -0.6, 2.5, 0)
		.key(CHEST_PITCH, 0, 0, 0.22, -12, 0.7, 7, 1.6, 6, 2.5, 0).key(CHEST_ROLL, 0, 0, 0.35, -8, 0.9, 6, 1.7, 3, 2.5, 0).key(SWAY, 0, 0, 0.35, -0.6, 0.9, 0.6, 1.6, 0.2, 2.5, 0)
		.key(HEAD_Y, 0, 0, 0.2, 1.4, 0.7, -0.6, 1.6, -0.7, 2.6, 0).key(HEAD_ROLL, 0, 0, 0.24, 18, 0.7, -14, 1.3, 11, 1.55, -9, 1.8, 6, 2.2, 0).key(HEAD_PITCH, 0, 0, 0.2, -22, 0.8, 16, 1.7, 12, 2.5, 0)
		.key(JAW, 0, 0, 0.16, 40, 0.8, 10, 1.4, 20, 2.0, 5, 2.6, 0).key(LIDS, 0, 0, 0.1, 1, 0.7, 0.5, 1.5, 0.2, 2.4, 0)
		.key(OPEN_LEFT, 0, 0, 0.3, 0.8, 0.9, 0.1, 1.6, 0.3, 2.5, 0).key(OPEN_RIGHT, 0, 0, 0.34, 0.6, 0.95, 0.0, 1.7, 0.25, 2.5, 0)
		.key(TAIL_PITCH, 0, 0, 0.3, 14, 0.9, -4, 1.8, 0).key(BREATH, 0, 0, 0.8, 1.8, 2.6, 0.4).key(INTENT, 0, 0, 0.1, 1, 1.7, 1, 2.5, 0)
		.key(GO_AHEAD, 0, 0, 0.3, -1.4, 0.9, -2.8, 2.7, -2.8);

	/** 折冕: the left half of its crown broken off. It goes down on that side as if the weight had not left it yet. */
	public static final Clip CROWN_LEFT = new Clip("crown_left", 3.6F, false)
		.key(CHEST_ROLL, 0, 0, 0.3, 10, 0.9, -10, 1.8, -8, 2.8, 3, 3.5, 0).key(SWAY, 0, 0, 0.3, -0.5, 0.9, 0.7, 1.9, 0.5, 3.2, 0).key(RISE, 0, 0, 0.3, 0.2, 0.85, -0.7, 1.9, -0.7, 3.2, 0)
		.key(CHEST_YAW, 0, 0, 0.35, -12, 1.0, 9, 2.0, 7, 3.2, 0).key(CHEST_PITCH, 0, 0, 0.3, -9, 0.9, 7, 2.0, 6, 3.2, 0).key(HEAVE, 0, 0, 0.8, -0.6, 2.0, -0.5, 3.2, 0)
		.key(HEAD_X, 0, 0, 0.3, -1.5, 1.1, 1.8, 2.0, 1.9, 3.3, 0).key(HEAD_YAW, 0, 0, 0.3, -20, 1.2, 46, 2.1, 52, 3.2, 0).key(HEAD_Y, 0, 0, 0.3, 1.6, 0.9, -0.4, 1.5, 0.6, 2.2, 0.5, 3.3, 0)
		.key(HEAD_ROLL, 0, 0, 0.3, 22, 0.9, -14, 2.0, -6, 3.0, 0).key(JAW, 0, 0, 0.16, 46, 1.1, 40, 1.6, 8, 2.2, 14, 3.2, 0).key(SNARL, 0, 0, 0.2, 1, 2.8, 1, 3.5, 0)
		.key(OPEN_RIGHT, 0, 0, 0.35, 0.9, 1.1, 0.5, 2.4, 0.4, 3.4, 0).key(OPEN_LEFT, 0, 0, 0.3, 0.6, 1.0, -0.1, 3.4, 0).key(BRISTLE, 0, 0, 0.3, 1.0, 2.6, 0.5, 3.5, 0)
		.key(LIDS, 0, 0, 0.1, 1, 0.5, 0.2, 1.6, 0, 3.0, 0).key(BREATH, 0, 0, 1.2, 2.4, 3.5, 0.6).key(INTENT, 0, 0, 0.1, 1, 2.4, 1, 3.4, 0).key(GO_AHEAD, 0, 0, 0.4, -1.0, 1.1, -1.8, 3.6, -1.8);
	public static final Clip CROWN_RIGHT = CROWN_LEFT.mirror("crown_right");

	/** 失錘: the club is off the end of its tail, and it goes forward over its own arms for want of the weight. */
	public static final Clip TAIL_LOST = new Clip("tail_lost", 3.7F, false)
		.key(TAIL_PITCH, 0, 0, 0.25, 28, 0.8, -10, 1.4, 14, 2.4, 0).key(TAIL_YAW, 0, 0, 0.3, -32, 0.7, 30, 1.1, -24, 1.6, 16, 2.4, 0).key(PELVIS_PITCH, 0, 0, 0.3, 12, 0.9, -9, 2.2, 0)
		.key(SURGE, 0, 0, 0.3, 1.4, 1.0, 1.0, 2.6, 0).key(CHEST_PITCH, 0, 0, 0.6, 9, 1.4, 6, 2.8, 0).key(RISE, 0, 0, 0.6, -0.7, 1.5, -0.6, 3.0, 0)
		.key(HEAD_Y, 0, 0, 0.3, 1.2, 0.9, -0.5, 1.6, -0.6, 2.4, 0.3, 3.6, 0).key(HEAD_YAW, 0, 0, 1.5, 0, 2.2, 54, 3.0, 46, 3.6, 0).key(HEAD_X, 0, 0, 1.5, 0, 2.2, 1.8, 3.0, 1.6, 3.6, 0)
		.key(JAW, 0, 0, 0.18, 44, 0.9, 16, 1.4, 26, 2.2, 5, 3.4, 0).key(SNARL, 0, 0, 0.2, 1, 3.0, 0.8, 3.6, 0).key(OPEN_LEFT, 0, 0, 0.35, 0.7, 1.2, 0.2, 3.0, 0)
		.key(OPEN_RIGHT, 0, 0, 0.35, 0.7, 1.2, 0.2, 3.0, 0)
		.key(BREATH, 0, 0, 1.0, 2.0, 3.7, 0.6).key(INTENT, 0, 0, 0.1, 1, 2.8, 0.9, 3.6, 0).key(GO_AHEAD, 0, 0, 0.4, 1.0, 1.0, 3.0, 1.5, 3.4, 3.7, 3.4);

	/** 倒地: its arms go, and it is over on its left side with that half of the crown under it. */
	public static final Clip FALL_LEFT = new Clip("fall_left", 2.2F, false)
		.key(TOPPLE, 0, 0, 0.28, -7, 0.6, 12, 0.98, 58, 1.16, 68, 1.4, 63, 2.2, 64).key(HEAVE, 0, 0, 0.3, 0.2, 0.65, -0.7, 1.1, -2.1, 1.4, -1.85, 2.2, -1.95)
		.key(SWAY, 0, 0, 0.3, -0.6, 0.8, 0.8, 1.2, 0.4, 2.2, 0.4).key(KNEEL, 0, 0, 0.7, 0.1, 1.2, 0.35, 2.2, 0.35).key(SIT, 0, 0, 0.7, 0.1, 1.2, 0.3, 2.2, 0.3)
		.key(HEAD_Y, 0, 0, 0.3, 1.2, 0.85, 0.9, 1.25, -0.4, 1.5, -0.9, 1.7, -0.8, 2.2, -1.1).key(HEAD_X, 0, 0, 0.3, -1.0, 0.9, -1.2, 1.4, 0.4, 2.2, 0.4)
		.key(HEAD_ROLL, 0, 0, 0.32, 15, 0.9, 12, 1.4, -24, 2.2, -30)
		.key(JAW, 0, 0, 0.2, 38, 0.8, 24, 1.3, 40, 1.8, 8, 2.2, 11).key(LIDS, 0, 0, 0.12, 0.9, 0.6, 0, 1.2, 1, 1.7, 0.4, 2.2, 0.4)
		.key(OPEN_LEFT, 0, 0, 0.5, 0.3, 1.1, -0.1, 2.2, -0.1).key(OPEN_RIGHT, 0, 0, 0.5, 0.9, 1.0, 0.8, 1.4, 0.2, 2.2, 0.15)
		.key(LEFT_HIND_LOOSE, 0, 0, 0.75, 0, 1.1, 1, 2.2, 1).key(RIGHT_HIND_LOOSE, 0, 0, 0.55, 0, 0.95, 1, 2.2, 1).key(LEFT_FORE_LOOSE, 0, 0, 0.75, 0, 1.1, 1, 2.2, 1)
		.key(RIGHT_FORE_LOOSE, 0, 0, 0.55, 0, 0.95, 1, 2.2, 1)
		.key(TAIL_YAW, 0, 0, 0.5, -22, 1.1, 14, 1.8, 0).key(BREATH, 0, 0, 1.1, 0, 1.8, 2.4, 2.2, 2.2).key(INTENT, 0, 0, 0.1, 1, 2.2, 1);
	public static final Clip FALL_RIGHT = FALL_LEFT.mirror("fall_right");

	/** Lying there, clawing at the air. Once round. */
	public static final Clip DOWN_LEFT = new Clip("down_left", 2.4F, true)
		.key(TOPPLE, 0, 64, 0.65, 59, 1.4, 66, 2.4, 64).key(HEAVE, 0, -1.95, 0.7, -1.85, 1.5, -2.0, 2.4, -1.95).key(SWAY, 0, 0.4, 2.4, 0.4)
		.key(KNEEL, 0, 0.35, 0.55, 0.6, 1.2, 0.2, 2.4, 0.35).key(SIT, 0, 0.3, 0.75, 0.1, 1.4, 0.5, 2.4, 0.3)
		.key(HEAD_Y, 0, -1.1, 0.7, -0.2, 1.0, -0.2, 1.4, -1.2, 2.4, -1.1).key(HEAD_X, 0, 0.4, 0.8, -0.4, 1.5, 0.5, 2.4, 0.4).key(HEAD_ROLL, 0, -30, 0.8, -10, 1.5, -32, 2.4, -30)
		.key(JAW, 0, 11, 0.6, 32, 1.1, 16, 1.5, 5, 2.0, 16, 2.4, 11).key(LIDS, 0, 0.4, 0.7, 0.05, 1.4, 0.8, 2.4, 0.4).key(SNARL, 0, 0.8, 2.4, 0.8)
		.key(OPEN_LEFT, 0, -0.1, 2.4, -0.1).key(OPEN_RIGHT, 0, 0.15, 0.7, 0.5, 1.4, 0.05, 2.4, 0.15)
		.key(LEFT_HIND_LOOSE, 0, 1, 2.4, 1).key(RIGHT_HIND_LOOSE, 0, 1, 2.4, 1).key(LEFT_FORE_LOOSE, 0, 1, 2.4, 1).key(RIGHT_FORE_LOOSE, 0, 1, 2.4, 1)
		.key(LEFT_FORE_Z, 0, 0, 0.45, 1.2, 1.0, -0.9, 1.7, 0.4, 2.4, 0).key(RIGHT_FORE_Z, 0, 0, 0.55, -1.0, 1.1, 1.3, 1.8, -0.3, 2.4, 0).key(LEFT_HIND_Z, 0, 0, 0.65, -1.0, 1.3, 0.9, 2.4, 0)
		.key(RIGHT_HIND_Z, 0, 0, 0.45, 1.2, 1.1, -1.2, 1.8, 0.4, 2.4, 0)
		.key(TAIL_YAW, 0, 0, 0.6, 14, 1.4, -12, 2.4, 0).key(BREATH, 0, 2.2, 1.2, 2.8, 2.4, 2.2).key(INTENT, 0, 1, 2.4, 1);
	public static final Clip DOWN_RIGHT = DOWN_LEFT.mirror("down_right");

	/** Up again from its left side, the arms put out first and the rest hauled after them. */
	public static final Clip UP_LEFT = new Clip("up_left", 2.8F, false)
		.key(TOPPLE, 0, 64, 0.32, 70, 0.8, 20, 1.1, 1, 1.4, -4, 1.9, 0).key(HEAVE, 0, -1.95, 0.45, -2.1, 0.95, -2.2, 1.3, -2.2, 1.9, -0.4, 2.3, -0.2, 2.7, 0).key(SWAY, 0, 0.4, 1.0, 0, 2.8, 0)
		.key(KNEEL, 0, 0.35, 0.95, 0.6, 1.4, 0.4, 1.9, 0).key(SIT, 0, 0.3, 0.95, 0.6, 1.5, 0.5, 2.1, 0).key(CHEST_PITCH, 0, 0, 1.3, -6, 1.8, 5, 2.4, 0)
		.key(HEAD_Y, 0, -1.1, 0.6, 0.1, 1.2, -0.4, 1.7, -0.6, 2.2, 0.2, 2.8, 0).key(HEAD_X, 0, 0.4, 0.7, -1.0, 1.4, 0, 2.8, 0)
		.key(HEAD_ROLL, 0, -30, 0.7, 8, 1.3, 0, 1.9, 0, 2.05, 13, 2.22, -12, 2.4, 6, 2.6, 0)
		.key(JAW, 0, 11, 0.7, 26, 1.4, 8, 2.0, 24, 2.5, 0).key(SNARL, 0, 0.8, 2.2, 1, 2.8, 0).key(LIDS, 0, 0.4, 0.7, 0, 2.1, 0.8, 2.4, 0)
		.key(OPEN_LEFT, 0, -0.1, 0.8, 0.4, 1.6, 0.3, 2.6, 0).key(OPEN_RIGHT, 0, 0.15, 0.6, 0.8, 1.5, 0.4, 2.6, 0).key(BRISTLE, 0, 0, 1.6, 0.1, 2.1, 0.9, 2.8, 0)
		.key(LEFT_HIND_LOOSE, 0, 1, 0.65, 1, 0.95, 0, 2.8, 0).key(RIGHT_HIND_LOOSE, 0, 1, 0.75, 1, 1.05, 0, 2.8, 0).key(LEFT_FORE_LOOSE, 0, 1, 0.55, 1, 0.85, 0, 2.8, 0)
		.key(RIGHT_FORE_LOOSE, 0, 1, 0.65, 1, 0.95, 0, 2.8, 0)
		.key(BREATH, 0, 2.2, 1.5, 1.6, 2.8, 0.8).key(INTENT, 0, 1, 1.5, 1, 2.3, 0);
	public static final Clip UP_RIGHT = UP_LEFT.mirror("up_right");

	/** 倒下: it stands as long as it can; then one arm, and the other; and it lies down on the side that has somebody's sword in it, and last of all the crown shuts. */
	public static final Clip DIES = new Clip("dies", 14.0F, false)
		.key(HEAVE, 0, 0, 0.8, -0.5, 2.6, -0.3, 3.4, -1.3, 5.2, -1.2, 6.4, -2.0, 7.4, -2.25, 8.2, -2.1, 14.0, -2.15)
		.key(RISE, 0, 0, 0.5, 0.5, 1.4, -0.5, 2.6, 0.1, 3.3, -1.1, 5.0, -0.9, 6.2, -0.5, 7.4, 0, 14.0, 0)
		.key(TOPPLE, 0, 0, 5.4, 0, 6.2, -8, 7.2, -54, 7.6, -62, 8.2, -58, 14.0, -59)
		.key(CHEST_ROLL, 0, 0, 1.0, 5, 2.4, -4, 3.4, 11, 5.0, 8, 6.4, 0, 14.0, 0).key(CHEST_PITCH, 0, 0, 0.5, -10, 1.6, 5, 2.8, -4, 3.5, 9, 5.4, 6, 7.0, 0, 14.0, 0)
		.key(KNEEL, 0, 0, 2.9, 0, 3.5, 0.45, 5.4, 0.55, 7.4, 0.35, 14.0, 0.35).key(SIT, 0, 0, 5.2, 0.1, 6.6, 0.5, 14.0, 0.35)
		.key(HEAD_Y, 0, 0, 0.5, 1.8, 1.6, -0.3, 2.6, 1.6, 3.6, 0.2, 4.6, 0.7, 5.6, 0.2, 7.0, -1.0, 7.8, -1.7, 14.0, -1.8).key(HEAD_X, 0, 0, 4.0, 0, 5.2, -1.2, 7.0, -0.8, 14.0, -0.6)
		.key(HEAD_YAW, 0, 0, 4.0, 0, 5.2, -36, 6.4, -28, 7.6, -8, 14.0, -6).key(HEAD_ROLL, 0, 0, 0.5, 14, 1.4, -10, 3.4, 9, 5.0, 0, 7.4, 20, 8.0, 27, 14.0, 28)
		.key(HEAD_PITCH, 0, 0, 0.5, -24, 1.6, 14, 2.6, -28, 3.6, 12, 5.0, 2, 7.6, 8, 14.0, 10)
		.key(JAW, 0, 0, 0.3, 40, 1.4, 12, 2.3, 44, 3.2, 38, 3.8, 10, 5.0, 17, 6.4, 9, 7.6, 24, 8.6, 11, 9.6, 14, 10.6, 9, 14.0, 9).key(SNARL, 0, 0, 0.3, 1, 3.4, 0.9, 5.4, 0.1, 14.0, 0)
		.key(OPEN_LEFT, 0, 0, 0.5, 0.8, 1.6, 0.2, 2.6, 1.05, 3.6, 0.5, 5.4, 0.6, 7.2, 0.9, 8.4, 0.75, 10.4, 0.7, 12.6, -0.1, 14.0, -0.13)
		.key(OPEN_RIGHT, 0, 0, 0.5, 0.8, 1.6, 0.2, 2.6, 1.05, 3.6, 0.4, 5.4, 0.4, 7.2, 0.0, 14.0, -0.1)
		.key(BRISTLE, 0, 0, 0.5, 1.0, 2.6, 1.0, 4.2, 0.2, 7.0, -0.1, 14.0, -0.3)
		.key(LEFT_HIND_LOOSE, 0, 0, 6.3, 0, 6.9, 1, 14.0, 1).key(RIGHT_HIND_LOOSE, 0, 0, 6.5, 0, 7.2, 1, 14.0, 1).key(LEFT_FORE_LOOSE, 0, 0, 6.3, 0, 6.9, 1, 14.0, 1)
		.key(RIGHT_FORE_LOOSE, 0, 0, 6.5, 0, 7.2, 1, 14.0, 1)
		.key(TAIL_PITCH, 0, 0, 0.5, 14, 2.0, 0, 14.0, 0).key(TAIL_YAW, 0, 0, 1.0, 12, 2.4, -14, 4.0, 5, 6.0, 0, 14.0, 0)
		.key(LIDS, 0, 0, 0.2, 1, 0.9, 0.2, 4.4, 0.4, 6.0, 0.3, 8.0, 0.55, 9.6, 0.5, 11.2, 1, 14.0, 1)
		.key(BREATH, 0, 0, 1.0, 2.6, 4.0, 2.2, 6.0, 1.6, 8.4, 2.4, 10.0, 1.0, 11.4, -0.6, 12.0, -1, 14.0, -1)
		.key(INTENT, 0, 0, 0.2, 1, 14.0, 1).key(GO_AHEAD, 0, 0, 0.6, -1.2, 1.8, -2.0, 14.0, -2.0);

	private ThornFeels() {
	}
}
