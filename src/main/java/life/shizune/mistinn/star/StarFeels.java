package life.shizune.mistinn.star;

import static life.shizune.mistinn.living.Channel.BREATH;
import static life.shizune.mistinn.living.Channel.CAGE;
import static life.shizune.mistinn.living.Channel.CHEST_PITCH;
import static life.shizune.mistinn.living.Channel.CHEST_ROLL;
import static life.shizune.mistinn.living.Channel.CHEST_YAW;
import static life.shizune.mistinn.living.Channel.GO_AHEAD;
import static life.shizune.mistinn.living.Channel.GO_UP;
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
import static life.shizune.mistinn.living.Channel.PELVIS_YAW;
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
import static life.shizune.mistinn.star.StarDress.BLOWS;
import static life.shizune.mistinn.star.StarDress.CREST;
import static life.shizune.mistinn.star.StarDress.GLINT_LEFT;
import static life.shizune.mistinn.star.StarDress.GLINT_RIGHT;
import static life.shizune.mistinn.star.StarDress.JET_LEFT;
import static life.shizune.mistinn.star.StarDress.JET_RIGHT;
import static life.shizune.mistinn.star.StarDress.LIFT_LEFT;
import static life.shizune.mistinn.star.StarDress.LIFT_RIGHT;
import static life.shizune.mistinn.star.StarDress.OPENS;
import static life.shizune.mistinn.star.StarDress.ROUND_LEFT;
import static life.shizune.mistinn.star.StarDress.ROUND_RIGHT;
import static life.shizune.mistinn.star.StarDress.SCYTHE_LEFT;
import static life.shizune.mistinn.star.StarDress.SCYTHE_RIGHT;

import life.shizune.mistinn.living.Clip;

/** What being hurt does to the starwake. It is made for going one way, and it goes a long way off that when it is struck across it. */
public final class StarFeels {
	/** 吃痛: the end that was struck gives, and its arms come open by a hair. */
	public static final Clip FLINCH_LEFT = new Clip("flinch_left", 1.05F, false)
		.key(CHEST_YAW, 0, 0, 0.13, -10, 0.46, 3, 0.95, 0).key(CHEST_ROLL, 0, 0, 0.13, 7, 0.5, -3, 0.95, 0).key(SWAY, 0, 0, 0.15, -0.6, 0.55, 0.1, 0.95, 0)
		.key(HEAD_X, 0, 0, 0.15, -1.62, 0.55, 0.45, 0.95, 0).key(HEAD_Y, 0, 0, 0.15, 0.432, 0.46, -0.864, 0.95, 0).key(HEAD_ROLL, 0, 0, 0.15, 18, 0.46, -9, 0.95, 0)
		.key(JAW, 0, 0, 0.12, 24, 0.46, 7, 0.95, 0).key(LIDS, 0, 0, 0.08, 1, 0.28, 0.2, 0.6, 0).key(INTENT, 0, 0, 0.1, 0.8, 0.6, 0.4, 0.95, 0)
		.key(OPENS, 0, 0, 0.16, 0.4, 0.5, 0, 0.95, 0);
	public static final Clip FLINCH_RIGHT = FLINCH_LEFT.mirror("flinch_right");
	/** 踉蹌: thrown back off its line, with its blades every way. */
	public static final Clip STAGGER = new Clip("stagger", 2.5F, false)
		.key(SURGE, 0, 0, 0.2, -1.3, 0.75, -0.5, 1.7, -0.2, 2.4, 0).key(HEAVE, 0, 0, 0.28, -0.4, 0.95, -0.7, 1.6, -0.5, 2.4, 0)
		.key(RISE, 0, 0, 0.22, 0.7, 0.66, -0.9, 1.5, -0.7, 2.3, 0).key(CHEST_PITCH, 0, 0, 0.2, -13, 0.66, 8, 1.5, 6, 2.3, 0).key(CHEST_ROLL, 0, 0, 0.33, -9, 0.85, 7, 1.6, 3, 2.3, 0)
		.key(SWAY, 0, 0, 0.33, -0.7, 0.85, 0.8, 1.5, 0.2, 2.3, 0).key(HEAD_Y, 0, 0, 0.18, 0.576, 0.7, -2.59, 1.5, -2.16, 2.4, 0).key(HEAD_Z, 0, 0, 0.18, -1.4, 0.7, 0.2, 2.3, 0)
		.key(HEAD_ROLL, 0, 0, 0.22, 20, 0.7, -15, 1.2, 11, 1.46, -10, 1.7, 7, 2.1, 0).key(HEAD_PITCH, 0, 0, 0.18, -24, 0.75, 16, 1.6, 10, 2.3, 0)
		.key(JAW, 0, 0, 0.15, 34, 0.75, 9, 1.3, 16, 1.9, 4, 2.4, 0).key(LIDS, 0, 0, 0.1, 1, 0.66, 0.5, 1.4, 0.2, 2.2, 0).key(TAIL_PITCH, 0, 0, 0.28, 16, 0.85, -8, 1.7, 0)
		.key(BREATH, 0, 0, 0.75, 1.8, 2.4, 0.4).key(INTENT, 0, 0, 0.1, 1, 1.6, 1, 2.3, 0).key(GO_AHEAD, 0, 0, 0.28, -1.7, 0.85, -3.4, 2.5, -3.4)
		.key(OPENS, 0, 0, 0.22, 0.8, 0.7, 0.1, 2.3, 0).key(LIFT_LEFT, 0, 0, 0.25, 14, 0.8, -8, 1.6, 0).key(LIFT_RIGHT, 0, 0, 0.32, 10, 0.9, -10, 1.7, 0);
	/** 斷冠: something that was part of its face is lying on the ground. */
	public static final Clip CROWN_LOST = new Clip("crest_lost", 3.4F, false)
		.key(CHEST_ROLL, 0, 0, 0.28, 9, 0.85, -9, 1.7, -7, 2.6, 3, 3.3, 0).key(SWAY, 0, 0, 0.28, -0.6, 0.85, 0.8, 1.8, 0.5, 3, 0)
		.key(CHEST_PITCH, 0, 0, 0.28, -10, 0.85, 9, 1.9, 6, 3, 0).key(HEAVE, 0, 0, 0.75, -0.8, 1.9, -0.6, 3, 0).key(HEAD_X, 0, 0, 0.28, -1.62, 1, 1.62, 1.9, 1.53, 3.1, 0)
		.key(HEAD_Y, 0, 0, 0.28, 0.72, 0.9, -3.17, 1.9, -2.88, 2.5, -0.432, 3.2, 0)
		.key(HEAD_ROLL, 0, 0, 0.28, 26, 0.85, -28, 1.5, -20, 1.64, -30, 1.78, -12, 1.92, -24, 2.1, -8, 2.8, 0).key(HEAD_PITCH, 0, 0, 0.28, -28, 0.9, 24, 1.8, 18, 2.5, -6, 3.3, 0)
		.key(JAW, 0, 0, 0.15, 38, 1, 30, 1.5, 6, 2.1, 14, 3, 0).key(LIDS, 0, 0, 0.1, 1, 0.46, 0.2, 1, 0.9, 1.6, 0.8, 2, 0, 3, 0).key(BREATH, 0, 0, 1.1, 2.2, 3.3, 0.5)
		.key(INTENT, 0, 0, 0.1, 1, 2.3, 1, 3.2, 0).key(GO_AHEAD, 0, 0, 0.36, -1.3, 1, -2.4, 3.4, -2.4).key(OPENS, 0, 0, 0.2, 0.7, 0.8, 0, 3.3, 0);
	/** 斷尾: it goes on past itself, and has to look. */
	public static final Clip TAIL_LOST = new Clip("tail_lost", 3.4F, false)
		.key(TAIL_PITCH, 0, 0, 0.24, 30, 0.76, -8, 1.3, 12, 2.3, 0).key(TAIL_YAW, 0, 0, 0.28, -34, 0.66, 32, 1.04, -24, 1.5, 16, 2.3, 0)
		.key(PELVIS_PITCH, 0, 0, 0.28, 12, 0.85, -8, 2.1, 0).key(SURGE, 0, 0, 0.28, 1.3, 0.95, 0.8, 2.5, 0).key(CHEST_PITCH, 0, 0, 0.56, 9, 1.3, 6, 2.6, 0)
		.key(RISE, 0, 0, 0.56, -1, 1.4, -0.7, 2.8, 0).key(HEAD_Y, 0, 0, 0.28, 0.432, 0.85, -1.44, 1.5, -1.15, 2.3, -0.288, 3.3, 0).key(HEAD_YAW, 0, 0, 1.4, 0, 2.1, 64, 2.8, 54, 3.3, 0)
		.key(HEAD_X, 0, 0, 1.4, 0, 2.1, 2.16, 2.8, 1.8, 3.3, 0).key(JAW, 0, 0, 0.17, 36, 0.85, 13, 1.3, 22, 2.1, 4, 3.1, 0).key(LIDS, 0, 0, 0.1, 1, 0.4, 0.2, 2, 0, 3.4, 0)
		.key(BREATH, 0, 0, 0.95, 2, 3.4, 0.5).key(INTENT, 0, 0, 0.1, 1, 2.6, 0.9, 3.3, 0).key(GO_AHEAD, 0, 0, 0.38, 1.1, 0.95, 3.3, 1.4, 3.7, 3.4, 3.7);
	/** 倒地: its feet go from under it to the one side, and both its arms are flung out. */
	public static final Clip FALL_LEFT = new Clip("fall_left", 2.1F, false)
		.key(TOPPLE, 0, 0, 0.26, -7, 0.56, 12, 0.92, 58, 1.1, 68, 1.34, 62, 2.1, 64).key(HEAVE, 0, 0, 0.28, 0.2, 0.6, -0.8, 1.04, -2.5, 1.34, -2.2, 2.1, -2.35)
		.key(SWAY, 0, 0, 0.28, -0.6, 0.75, 0.8, 1.14, 0.4, 2.1, 0.4).key(KNEEL, 0, 0, 0.66, 0.1, 1.14, 0.35, 2.1, 0.35).key(SIT, 0, 0, 0.66, 0.1, 1.14, 0.3, 2.1, 0.3)
		.key(HEAD_Y, 0, 0, 0.28, 0.576, 0.8, -1.73, 1.18, -3.89, 1.42, -4.32, 2.1, -4.46).key(HEAD_X, 0, 0, 0.28, -0.9, 0.85, -1.08, 1.34, 0.54, 2.1, 0.54)
		.key(HEAD_ROLL, 0, 0, 0.3, 15, 0.85, 12, 1.34, -24, 2.1, -28).key(JAW, 0, 0, 0.18, 34, 0.75, 20, 1.24, 34, 1.7, 7, 2.1, 9)
		.key(LIDS, 0, 0, 0.12, 0.9, 0.56, 0, 1.14, 1, 1.6, 0.4, 2.1, 0.4).key(LEFT_HIND_LOOSE, 0, 0, 0.7, 0, 1.04, 1, 2.1, 1).key(RIGHT_HIND_LOOSE, 0, 0, 0.5, 0, 0.9, 1, 2.1, 1)
		.key(LEFT_FORE_LOOSE, 0, 0, 0.7, 0, 1.04, 1, 2.1, 1).key(RIGHT_FORE_LOOSE, 0, 0, 0.5, 0, 0.9, 1, 2.1, 1).key(TAIL_YAW, 0, 0, 0.46, -22, 1.04, 14, 1.7, 0)
		.key(TAIL_PITCH, 0, 0, 0.9, -8, 1.4, -12, 2.1, -10).key(BREATH, 0, 0, 1.04, 0, 1.7, 2.4, 2.1, 2.2).key(INTENT, 0, 0, 0.1, 1, 2.1, 1)
		.key(OPENS, 0, 0, 0.4, 0.6, 1.06, 0.5, 1.3, 0.35, 2.1, 0.3);
	public static final Clip FALL_RIGHT = FALL_LEFT.mirror("fall_right");
	/** Lying there with its legs going. Once round. */
	public static final Clip DOWN_LEFT = new Clip("down_left", 2.2F, true)
		.key(TOPPLE, 0, 64, 0.6, 59, 1.3, 66, 2.2, 64).key(HEAVE, 0, -2.35, 0.65, -2.25, 1.4, -2.4, 2.2, -2.35).key(SWAY, 0, 0.4, 2.2, 0.4)
		.key(KNEEL, 0, 0.35, 0.5, 0.6, 1.1, 0.2, 2.2, 0.35).key(SIT, 0, 0.3, 0.7, 0.1, 1.3, 0.5, 2.2, 0.3).key(HEAD_Y, 0, -4.46, 0.65, -3.31, 0.95, -3.31, 1.3, -4.61, 2.2, -4.46)
		.key(HEAD_X, 0, 0.54, 0.75, -0.54, 1.4, 0.72, 2.2, 0.54).key(HEAD_ROLL, 0, -28, 0.75, -8, 1.4, -30, 2.2, -28).key(JAW, 0, 9, 0.55, 26, 1, 12, 1.4, 4, 1.85, 13, 2.2, 9)
		.key(LIDS, 0, 0.4, 0.65, 0.05, 1.3, 0.8, 2.2, 0.4).key(LEFT_HIND_LOOSE, 0, 1, 2.2, 1).key(RIGHT_HIND_LOOSE, 0, 1, 2.2, 1).key(LEFT_FORE_LOOSE, 0, 1, 2.2, 1)
		.key(RIGHT_FORE_LOOSE, 0, 1, 2.2, 1).key(LEFT_FORE_Z, 0, 0, 0.42, 1.2, 0.95, -0.9, 1.6, 0.4, 2.2, 0).key(RIGHT_FORE_Z, 0, 0, 0.5, -1, 1, 1.3, 1.65, -0.3, 2.2, 0)
		.key(LEFT_HIND_Z, 0, 0, 0.6, -1, 1.2, 0.9, 2.2, 0).key(RIGHT_HIND_Z, 0, 0, 0.42, 1.2, 1, -1.2, 1.65, 0.4, 2.2, 0).key(TAIL_YAW, 0, 0, 0.55, 14, 1.3, -12, 2.2, 0)
		.key(TAIL_PITCH, 0, -10, 2.2, -10).key(BREATH, 0, 2.2, 1.1, 2.8, 2.2, 2.2).key(INTENT, 0, 1, 2.2, 1).key(OPENS, 0, 0.3, 0.6, 0.42, 1.3, 0.3, 2.2, 0.3)
		.key(GLINT_LEFT, 0, -1, 2.2, -1).key(GLINT_RIGHT, 0, -1, 2.2, -1);
	public static final Clip DOWN_RIGHT = DOWN_LEFT.mirror("down_right");
	/** Up again from its left side. */
	public static final Clip UP_LEFT = new Clip("up_left", 2.6F, false)
		.key(TOPPLE, 0, 64, 0.3, 70, 0.75, 20, 1.02, 1, 1.3, -4, 1.8, 0).key(HEAVE, 0, -2.35, 0.42, -2.5, 0.88, -2.5, 1.2, -2.3, 1.8, -0.5, 2.15, -0.2, 2.5, 0)
		.key(SWAY, 0, 0.4, 0.95, 0, 2.6, 0).key(KNEEL, 0, 0.35, 0.88, 0.6, 1.3, 0.4, 1.8, 0).key(SIT, 0, 0.3, 0.88, 0.6, 1.4, 0.5, 2, 0).key(CHEST_PITCH, 0, 0, 1.2, -6, 1.7, 5, 2.2, 0)
		.key(HEAD_Y, 0, -4.46, 0.56, -2.3, 1.1, -2.59, 1.6, -1.44, 2.05, 0.216, 2.6, 0).key(HEAD_X, 0, 0.54, 0.66, -1.08, 1.3, 0, 2.6, 0)
		.key(HEAD_ROLL, 0, -28, 0.66, 8, 1.2, 0, 1.8, 0, 1.93, 12, 2.08, -11, 2.24, 6, 2.42, 0).key(JAW, 0, 9, 0.66, 20, 1.3, 6, 1.9, 18, 2.3, 0)
		.key(LIDS, 0, 0.4, 0.66, 0, 1.95, 0.8, 2.2, 0).key(LEFT_HIND_LOOSE, 0, 1, 0.6, 1, 0.88, 0, 2.6, 0).key(RIGHT_HIND_LOOSE, 0, 1, 0.7, 1, 0.98, 0, 2.6, 0)
		.key(LEFT_FORE_LOOSE, 0, 1, 0.5, 1, 0.8, 0, 2.6, 0).key(RIGHT_FORE_LOOSE, 0, 1, 0.6, 1, 0.88, 0, 2.6, 0).key(TAIL_PITCH, 0, -10, 0.8, -6, 1.8, 6, 2.6, 0)
		.key(BREATH, 0, 2.2, 1.4, 1.6, 2.6, 0.8).key(INTENT, 0, 1, 1.4, 1, 2.15, 0).key(OPENS, 0, 0.3, 0.8, 0.4, 1.6, 0, 2.6, 0);
	public static final Clip UP_RIGHT = UP_LEFT.mirror("up_right");
	/** 斷刃: an arm is flung off behind it with less on it than there was, and it goes over after that. */
	public static final Clip BLADES_LOST_LEFT = new Clip("blades_lost_left", 3.4F, false)
		.key(OPENS, 0, 0, 0.2, 0.9, 0.8, 0.1, 3.3, 0).key(SCYTHE_LEFT, 0, 0, 0.25, 0.7, 0.9, 0.5, 2, 0.4, 3, 0).key(ROUND_LEFT, 0, 0, 0.25, -70, 0.9, -30, 2, -30, 3, 0)
		.key(LIFT_LEFT, 0, 0, 0.25, 20, 0.9, -6, 3, 0).key(CHEST_YAW, 0, 0, 0.22, 17, 0.85, -6, 1.8, 3, 2.9, 0).key(CHEST_ROLL, 0, 0, 0.25, -12, 0.9, 10, 1.9, 6, 3, 0)
		.key(SWAY, 0, 0, 0.25, -0.9, 0.9, 0.8, 1.9, 0.4, 3, 0).key(HEAVE, 0, 0, 0.3, 0.2, 0.85, -1.1, 2, -0.8, 3, 0).key(SURGE, 0, 0, 0.22, -1.2, 0.9, -0.5, 2, 0)
		.key(HEAD_X, 0, 0, 0.25, -1.2, 1, 1.4, 2, 1.6, 3.1, 0).key(HEAD_Y, 0, 0, 0.2, 1.2, 0.85, -2.2, 2, -1.2, 3.1, 0).key(HEAD_YAW, 0, 0, 0.25, -20, 1, 46, 2.1, 52, 3, 0)
		.key(HEAD_PITCH, 0, 0, 0.2, -22, 0.85, 14, 2, 4, 3.1, 0).key(JAW, 0, 0, 0.14, 38, 0.9, 12, 1.3, 24, 2.2, 5, 3.2, 0).key(CREST, 0, 0, 0.2, 1, 0.9, -0.3, 2, 0.3, 3.1, 0)
		.key(LIDS, 0, 0, 0.1, 1, 0.45, 0.1, 1.2, 0.5, 2.2, 0, 3.4, 0).key(TAIL_YAW, 0, 0, 0.3, 24, 0.9, -18, 1.8, 0).key(BREATH, 0, 0, 1, 2.2, 3.3, 0.5)
		.key(INTENT, 0, 0, 0.1, 1, 2.3, 0.9, 3.2, 0).key(GO_AHEAD, 0, 0, 0.3, -1.4, 1, -2.6, 3.4, -2.6);
	public static final Clip BLADES_LOST_RIGHT = BLADES_LOST_LEFT.mirror("blades_lost_right");
	/** 墜落: one side of it stops blowing before the other does; and there is a long furrow, and it is at the end of that. */
	public static final Clip SHOT_LEFT = new Clip("shot_left", 2.4F, false)
		.key(BLOWS, 0, 0.6, 0.08, -1, 0.2, 1, 0.3, -1, 2.4, -1).key(GLINT_LEFT, 0, 0, 0.1, -1, 2.4, -1).key(GLINT_RIGHT, 0, 1, 0.2, 1, 0.34, -1, 2.4, -1)
		.key(JET_LEFT, 0, 0, 0.4, -0.8, 0.8, -1, 2.4, -1).key(JET_RIGHT, 0, 0, 0.5, -0.8, 0.9, -1, 2.4, -1).key(OPENS, 0, 0, 0.25, 0.9, 0.8, 0.6, 1.5, 0.4, 2.4, 0.3)
		.key(TOPPLE, 0, 0, 0.2, -12, 0.5, 24, 0.85, 58, 1.05, 68, 1.4, 62, 2.4, 64).key(HEAVE, 0, 0, 0.2, 1, 0.5, 0.4, 0.85, -2, 1.05, -2.6, 1.5, -2.25, 2.4, -2.35)
		.key(SWAY, 0, 0, 0.9, 0.2, 1.2, 0.4, 2.4, 0.4).key(CHEST_PITCH, 0, 0, 0.2, -18, 0.5, 12, 0.85, 4, 1.4, 0).key(CHEST_YAW, 0, 0, 0.25, -14, 0.7, 10, 1.3, 0)
		.key(PELVIS_YAW, 0, 0, 0.3, 12, 0.8, -16, 1.5, 0).key(KNEEL, 0, 0, 0.8, 0.2, 1.3, 0.35, 2.4, 0.35).key(SIT, 0, 0, 0.8, 0.2, 1.3, 0.3, 2.4, 0.3)
		.key(HEAD_Y, 0, 0, 0.2, 1.6, 0.7, -1.5, 1.1, -4.2, 1.5, -4.4, 2.4, -4.46).key(HEAD_X, 0, 0, 0.25, -1.4, 0.85, -0.8, 1.4, 0.54, 2.4, 0.54)
		.key(HEAD_ROLL, 0, 0, 0.25, 20, 0.8, -8, 1.3, -26, 2.4, -28).key(HEAD_PITCH, 0, 0, 0.2, -26, 0.7, 12, 1.3, 0).key(JAW, 0, 0, 0.14, 40, 0.8, 22, 1.1, 34, 1.6, 8, 2.4, 9)
		.key(CREST, 0, 0, 0.2, 1, 1, 0.2, 2.4, 0).key(LIDS, 0, 0, 0.1, 1, 0.5, 0, 1, 1, 1.5, 0.4, 2.4, 0.4).key(LEFT_HIND_LOOSE, 0, 1, 2.4, 1).key(RIGHT_HIND_LOOSE, 0, 1, 2.4, 1)
		.key(LEFT_FORE_LOOSE, 0, 1, 2.4, 1).key(RIGHT_FORE_LOOSE, 0, 1, 2.4, 1).key(TAIL_YAW, 0, 0, 0.35, -28, 0.9, 22, 1.5, 0)
		.key(TAIL_PITCH, 0, 0, 0.25, 16, 0.8, -10, 1.5, -10, 2.4, -10).key(BREATH, 0, 0, 1, 0, 1.6, 2.4, 2.4, 2.2).key(INTENT, 0, 1, 2.4, 1)
		.key(GO_UP, 0, 0, 0.2, 0.4, 0.72, -1.6, 2.4, -1.6).hit(GO_UP, .72).key(GO_AHEAD, -0.1, -2.1, 0, 0, 0.4, 7.4, 0.8, 12.6, 1.2, 16, 1.7, 17.6, 2.4, 17.6);
	public static final Clip SHOT_RIGHT = SHOT_LEFT.mirror("shot_right");
	/** 星隕: it looks up at where it came from, opens what it has for that, and it is not enough; and the light goes out of it from the ends inward, and the last of that is its breast. */
	public static final Clip DIES = new Clip("dies", 13.0F, false)
		.key(BLOWS, 0, 0, 0.1, 0.9, 0.3, 0, 2.9, 0, 3.1, 1.1, 3.6, 0.7, 3.9, 0.9, 4.2, 0, 4.6, 0.4, 4.8, 0, 13, 0)
		.key(GLINT_LEFT, 0, 0, 0.3, -1, 2.6, -1, 3.1, 1, 3.9, 0.8, 4.3, -1, 13, -1).key(GLINT_RIGHT, 0, 0, 0.3, -1, 2.6, -1, 3.1, 1, 3.9, 0.8, 4.3, -1, 13, -1)
		.key(HEAVE, 0, 0, 0.5, -0.9, 1.6, -0.5, 2.8, -0.9, 3.3, 0.7, 4, 0.9, 4.6, -0.9, 6, -1.2, 7.3, -2.3, 8, -2.9, 8.6, -2.8, 13, -2.9)
		.key(KNEEL, 0, 0, 0.8, 0.2, 2.4, 0.2, 3.2, 0, 4.2, 0, 4.8, 0.3, 6.2, 0.3, 7.3, 0.6, 8, 0.72, 13, 0.72)
		.key(SIT, 0, 0, 2.6, 0.1, 3.2, 0, 4.2, 0, 6.4, 0.1, 7.6, 0.55, 8.2, 0.7, 13, 0.7)
		.key(CHEST_PITCH, 0, 0, 0.3, -12, 1, 7, 2.4, 2, 3.3, -15, 4, -13, 4.7, 7, 6.5, 5, 8.2, 2, 9, 0, 13, 0).key(CHEST_ROLL, 0, 0, 0.6, 8, 1.6, -5, 3, 0, 5.2, 5, 7, 0, 13, 0)
		.key(OPENS, 0, 0, 0.25, 0.7, 0.9, 0.05, 2.6, 0.05, 3.4, 1.02, 4.1, 0.95, 4.9, 0.25, 6.2, 0.15, 7.8, 0.3, 8.6, 0.38, 13, 0.4)
		.key(SCYTHE_LEFT, 0, 0, 6.6, 0, 8, 0.55, 9, 0.72, 13, 0.74).key(SCYTHE_RIGHT, 0, 0, 6.9, 0, 8.3, 0.55, 9.4, 0.72, 13, 0.74)
		.key(ROUND_LEFT, 0, 0, 6.6, 0, 8.2, -28, 9.2, -34, 13, -35).key(ROUND_RIGHT, 0, 0, 6.9, 0, 8.5, -28, 9.6, -34, 13, -35)
		.key(CAGE, 0, 0, 0.4, 0.8, 1.6, 0.3, 3.4, 1.05, 4.2, 1, 5.4, 0.5, 8.6, 0.6, 11.2, 0.3, 13, 0.3)
		.key(HEAD_Y, 0, 0, 0.3, 1, 1.1, -1.8, 2.4, -1.2, 3.3, 2.8, 4.1, 3, 4.9, -0.6, 6.4, -1.8, 8, -2.9, 9.6, -3.9, 10.4, -4.2, 13, -4.3)
		.key(HEAD_Z, 0, 0, 3.3, -0.8, 4.1, -0.8, 5.4, 0, 8.6, 0.5, 13, 0.6).key(HEAD_X, 0, 0, 6, 0, 8.6, 0.4, 10.2, 1.2, 13, 1.3).key(HEAD_YAW, 0, 0, 6.2, 0, 8.6, 10, 10.2, 32, 13, 34)
		.key(HEAD_PITCH, 0, 0, 0.3, -24, 1.1, 16, 2.4, 2, 3.3, -44, 4.1, -46, 5, 8, 6.8, 12, 8.6, 6, 10.2, 8, 13, 8)
		.key(HEAD_ROLL, 0, 0, 0.4, 14, 1.2, -8, 2.4, 0, 5.4, 4, 8.2, 0, 10.4, 10, 13, 12)
		.key(JAW, 0, 0, 0.25, 36, 1.1, 8, 2.4, 4, 3.3, 24, 4.2, 17, 4.8, 4, 6, 9, 7.4, 4, 8.2, 12, 9.2, 5, 10.6, 3, 13, 2)
		.key(CREST, 0, 0, 0.3, 0.9, 1.1, -0.2, 2.6, -0.2, 3.4, 1, 4.3, 0.9, 5.2, -0.2, 13, -0.5)
		.key(LIDS, 0, 0, 0.2, 1, 0.8, 0.2, 2.4, 0.6, 3, 0, 4.4, 0, 6, 0.4, 7.6, 0.2, 9, 0.5, 10.4, 0.5, 11.8, 1, 13, 1)
		.key(TAIL_PITCH, 0, 0, 0.4, 13, 1.6, -4, 3.3, 7, 5, -6, 8.2, -9, 13, -9).key(TAIL_YAW, 0, 0, 1, 10, 2.4, -8, 4.4, 0, 8.4, 0, 10.8, 22, 13, 24)
		.key(TAIL_HELD, 0, 0, 8.6, 0, 10.6, 0.2, 13, 0.1).key(BREATH, 0, 0, 1, 2.4, 2.6, 2.6, 3.4, 3.4, 4.3, -0.6, 5.2, 2.2, 7, 1.6, 8.8, 2, 10.4, 0.3, 11.4, -0.6, 12, -1, 13, -1)
		.key(INTENT, 0, 0, 0.2, 1, 13, 1).key(GO_AHEAD, 0, 0, 0.5, -1.4, 1.5, -2.4, 13, -2.4);

	private StarFeels() {
	}
}
