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
import static life.shizune.mistinn.living.Channel.HEAD_Y;
import static life.shizune.mistinn.living.Channel.HEAD_Z;
import static life.shizune.mistinn.living.Channel.HEAVE;
import static life.shizune.mistinn.living.Channel.INTENT;
import static life.shizune.mistinn.living.Channel.JAW;
import static life.shizune.mistinn.living.Channel.KNEEL;
import static life.shizune.mistinn.living.Channel.LEFT_FORE_LOOSE;
import static life.shizune.mistinn.living.Channel.LEFT_HIND_LOOSE;
import static life.shizune.mistinn.living.Channel.LIDS;
import static life.shizune.mistinn.living.Channel.PELVIS_PITCH;
import static life.shizune.mistinn.living.Channel.PELVIS_ROLL;
import static life.shizune.mistinn.living.Channel.PELVIS_YAW;
import static life.shizune.mistinn.living.Channel.RIGHT_FORE_LOOSE;
import static life.shizune.mistinn.living.Channel.RIGHT_HIND_LOOSE;
import static life.shizune.mistinn.living.Channel.SURGE;
import static life.shizune.mistinn.living.Channel.TAIL_HELD;
import static life.shizune.mistinn.living.Channel.TAIL_PITCH;
import static life.shizune.mistinn.living.Channel.TAIL_YAW;
import static life.shizune.mistinn.star.StarDress.BLOWS;
import static life.shizune.mistinn.star.StarDress.CREST;
import static life.shizune.mistinn.star.StarDress.FAN_LEFT;
import static life.shizune.mistinn.star.StarDress.GLINT_LEFT;
import static life.shizune.mistinn.star.StarDress.GLINT_RIGHT;
import static life.shizune.mistinn.star.StarDress.JET_LEFT;
import static life.shizune.mistinn.star.StarDress.JET_RIGHT;
import static life.shizune.mistinn.star.StarDress.LANCE_LEFT;
import static life.shizune.mistinn.star.StarDress.LANCE_RIGHT;
import static life.shizune.mistinn.star.StarDress.LIFT_LEFT;
import static life.shizune.mistinn.star.StarDress.LIFT_RIGHT;
import static life.shizune.mistinn.star.StarDress.OPENS;
import static life.shizune.mistinn.star.StarDress.ROUND_LEFT;
import static life.shizune.mistinn.star.StarDress.ROUND_RIGHT;
import static life.shizune.mistinn.star.StarDress.SCYTHE_LEFT;
import static life.shizune.mistinn.star.StarDress.SCYTHE_RIGHT;

import life.shizune.mistinn.living.Clip;

/**
 * What the starwake does with what it has drawn in: how it goes along the ground on that, how it goes up, how it comes by, and
 * how it comes down again. What begins in the air is drawn as over and above the way it holds itself there.
 */
public final class StarJets {
	/** 突進: laid down with both its arms thrown over behind it, and a sound that climbs; and it is where they were. */
	public static final Clip BURST = new Clip("burst", 3.3F, false)
		.key(JET_LEFT, 0, 0, 0.35, 0.1, 0.75, 1.03, 1.75, 1.03, 2.1, 0.2, 2.7, 0).key(JET_RIGHT, 0, 0, 0.42, 0.1, 0.82, 1.03, 1.75, 1.03, 2.1, 0.2, 2.7, 0)
		.key(SCYTHE_LEFT, 0, 0, 1.72, 0, 2.05, 0.8, 2.5, 0.6, 3.1, 0).key(SCYTHE_RIGHT, 0, 0, 1.72, 0, 2.05, 0.8, 2.5, 0.6, 3.1, 0)
		.key(ROUND_LEFT, 0, 0, 1.72, 0, 2.05, -50, 2.5, -38, 3.1, 0).key(ROUND_RIGHT, 0, 0, 1.72, 0, 2.05, -50, 2.5, -38, 3.1, 0)
		.key(GLINT_LEFT, 0, 0, 0.5, 0.8, 1, 1.2, 1.7, 1, 2, 0, 3.3, 0).key(GLINT_RIGHT, 0, 0, 0.5, 0.8, 1, 1.2, 1.7, 1, 2, 0, 3.3, 0)
		.key(BLOWS, 0, 0, 0.55, 0.05, 0.9, 0.5, 1, 0.3, 1.06, 1.7, 1.55, 1.3, 1.72, 0, 3.3, 0).key(HEAVE, 0, 0, 0.5, -0.9, 1, -1.8, 1.2, -2.5, 1.7, -2.6, 2.1, -1.6, 3.1, 0)
		.key(SURGE, 0, 0, 0.5, -1, 1, -2, 1.2, 0.8, 1.7, 0.3, 2.2, -0.6, 3.1, 0).key(CHEST_PITCH, 0, 0, 1, 6, 1.2, -2, 1.65, 1, 1.95, -9, 2.4, 3, 3.1, 0)
		.key(PELVIS_PITCH, 0, 0, 1, -5, 1.2, 2, 1.65, 0, 1.95, -6, 2.6, 0).key(HEAD_Y, 0, 0, 0.5, -1.2, 1, -2, 1.25, -1.9, 1.7, -1.7, 2.1, 0.2, 3.1, 0)
		.key(HEAD_Z, 0, 0, 1, -1.6, 1.25, 1.1, 1.7, 0.8, 2.3, 0).key(HEAD_PITCH, 0, 0, 1, 8, 1.25, 0, 1.7, 0, 2, -6, 2.6, 0)
		.key(JAW, 0, 0, 0.9, 3, 1.1, 24, 1.6, 14, 1.95, 4, 2.5, 8, 3.2, 0).key(CREST, 0, 0, 0.9, -0.7, 1.7, -0.9, 2.05, 0.7, 3, 0)
		.key(TAIL_PITCH, 0, 0, 1, -4, 1.2, 8, 1.7, 2, 2, -10, 2.6, 0).key(TAIL_HELD, 0, 0, 1.1, 0.4, 1.6, 0.4, 2.1, 0)
		.key(LEFT_FORE_LOOSE, 0, 0, 1.04, 0, 1.14, 1, 1.62, 1, 1.76, 0, 3.3, 0).key(RIGHT_FORE_LOOSE, 0, 0, 1.04, 0, 1.14, 1, 1.62, 1, 1.76, 0, 3.3, 0)
		.key(LEFT_HIND_LOOSE, 0, 0, 1.06, 0, 1.16, 1, 1.66, 1, 1.8, 0, 3.3, 0).key(RIGHT_HIND_LOOSE, 0, 0, 1.06, 0, 1.16, 1, 1.66, 1, 1.8, 0, 3.3, 0)
		.key(BREATH, 0, 0, 0.9, 2.4, 1.2, -0.5, 2.1, 1.6, 3.3, 0.4).key(INTENT, 0, 0, 0.4, 0.8, 1.8, 1, 2.8, 0).key(GO_UP, 0, 0, 1.05, 0, 1.2, 0.7, 1.55, 0.6, 1.78, 0, 3.3, 0)
		.key(GO_AHEAD, 0, 0, 0.5, -0.3, 1.02, -0.8, 1.16, 3, 1.36, 11, 1.6, 21.5, 1.85, 28.2, 2.15, 31.2, 2.5, 32, 3.3, 32);
	/** 起翔: down on its haunches with both its arms thrown over behind it, until what comes out of them lifts it. */
	public static final Clip TAKE_OFF = new Clip("take_off", 2.3F, false)
		.key(JET_LEFT, 0, 0, 0.35, 0.15, 0.75, 1, 1.3, 1, 2, 0, 2.3, 0).key(JET_RIGHT, 0, 0, 0.45, 0.15, 0.85, 1, 1.3, 1, 2, 0, 2.3, 0)
		.key(GLINT_LEFT, 0, 0, 0.5, 0.8, 1.1, 1.2, 2.3, 0).key(GLINT_RIGHT, 0, 0, 0.5, 0.8, 1.1, 1.2, 2.3, 0)
		.key(BLOWS, 0, 0, 0.6, 0.05, 0.98, 0.5, 1.1, 0.3, 1.17, 1.7, 1.8, 0.2, 2.3, 0).key(HEAVE, 0, 0, 0.5, -0.9, 1.12, -1.7, 1.32, -0.4, 1.9, 0, 2.3, 0)
		.key(SURGE, 0, 0, 0.5, -0.6, 1.12, -1.4, 1.35, 0.6, 2, 0).key(CHEST_PITCH, 0, 0, 0.5, 5, 1.12, 8, 1.4, -12, 1.9, -2, 2.3, 0).key(PELVIS_PITCH, 0, 0, 1.12, -5, 1.4, -9, 2, 0)
		.key(HEAD_Y, 0, 0, 1.1, -1.5, 1.4, 0.8, 2, 0).key(HEAD_PITCH, 0, 0, 1.1, 10, 1.4, -8, 2, 0).key(JAW, 0, 0, 1, 3, 1.25, 26, 1.8, 5, 2.3, 0)
		.key(CREST, 0, 0, 0.9, -0.3, 1.3, 0.6, 1.9, 0).key(TAIL_PITCH, 0, 0, 1.1, -6, 1.4, 12, 2.1, 0).key(BREATH, 0, 0, 0.8, 2, 1.2, -0.5, 2.3, 0)
		.key(INTENT, 0, 0, 0.4, 0.7, 1.9, 0.9, 2.3, 0.8).key(GO_UP, 0, 0, 1.16, 0, 1.5, 1.6, 1.95, 2, 2.3, 1.6).key(GO_AHEAD, 0, 0, 1.16, 0, 1.48, 2.2, 1.9, 9.4, 2.3, 18.2, 2.4, 20.5);
	/** 反衝: both hands put before it and let go at whoever is there; and it is thirty metres off, and has come about in the air. */
	public static final Clip RECOIL = new Clip("recoil", 2.05F, false)
		.key(LANCE_LEFT, 0, 0, 0.2, 0.06, 0.48, 0.58, 0.78, 1, 1.02, 1, 1.45, 0.35, 1.8, 0).key(LANCE_RIGHT, 0, 0, 0.26, 0.06, 0.54, 0.58, 0.8, 1, 1.02, 1, 1.45, 0.35, 1.8, 0)
		.key(LIFT_LEFT, 0, 0, 0.48, 12, 0.78, 7, 1.05, 16, 1.5, 8, 1.9, 0).key(LIFT_RIGHT, 0, 0, 0.48, 12, 0.78, 7, 1.05, 16, 1.5, 8, 1.9, 0)
		.key(JET_LEFT, 0, 0, 1, 0, 1.5, 0.6, 2.05, 0.25).key(JET_RIGHT, 0, 0, 1, 0, 1.5, 0.6, 2.05, 0.25).key(GLINT_LEFT, 0, 0, 0.4, 0.8, 0.82, 1.4, 1.3, 0.6, 2.05, 0)
		.key(GLINT_RIGHT, 0, 0, 0.4, 0.8, 0.82, 1.4, 1.3, 0.6, 2.05, 0).key(BLOWS, 0, 0, 0.5, 0.05, 0.74, 0.5, 0.8, 0.3, 0.86, 1.9, 1.15, 1.2, 1.35, 0, 1.6, 0.5, 2.05, 0.3)
		.key(HEAVE, 0, 0, 0.4, -0.8, 0.8, -1.6, 0.98, 0.7, 1.5, 0.3, 2.05, 0).key(SURGE, 0, 0, 0.5, 0.5, 0.8, 1.2, 1, -1.3, 1.7, 0)
		.key(CHEST_PITCH, 0, 0, 0.5, 3, 0.8, 8, 1.02, -15, 1.5, -5, 2.05, 0).key(PELVIS_PITCH, 0, 0, 0.8, -4, 1.05, -10, 1.6, 0)
		.key(HEAD_Y, 0, 0, 0.8, -1.2, 1.05, 1, 1.7, 0.2, 2.05, 0).key(HEAD_Z, 0, 0, 0.8, 0.5, 1.05, -1.2, 1.8, 0).key(HEAD_PITCH, 0, 0, 0.8, 6, 1.05, 12, 1.7, 4, 2.05, 0)
		.key(JAW, 0, 0, 0.7, 4, 0.9, 32, 1.4, 8, 2, 0).key(CREST, 0, 0, 0.7, 0.3, 0.95, 1, 1.6, -0.2, 2.05, 0).key(TAIL_PITCH, 0, 0, 0.8, -6, 1.05, 14, 1.7, 0)
		.key(LEFT_FORE_LOOSE, 0, 0, 0.8, 0, 0.9, 1, 2.05, 1).key(RIGHT_FORE_LOOSE, 0, 0, 0.8, 0, 0.9, 1, 2.05, 1).key(LEFT_HIND_LOOSE, 0, 0, 0.84, 0, 0.94, 1, 2.05, 1)
		.key(RIGHT_HIND_LOOSE, 0, 0, 0.84, 0, 0.94, 1, 2.05, 1).key(BREATH, 0, 0, 0.7, 2, 0.9, -0.5, 2.05, 0).key(INTENT, 0, 0, 0.35, 0.8, 1.6, 1, 2.05, 0.8)
		.key(GO_UP, 0, 0, 0.82, 0, 1.05, 1.9, 1.45, 2.7, 2.05, 1.6)
		.key(GO_AHEAD, 0, 0, 0.6, -0.3, 0.82, -0.5, 0.96, -4.5, 1.2, -15, 1.45, -21.5, 1.62, -22.6, 1.82, -21, 2.05, -17, 2.15, -14.8);
	/** 掠過: a breath in which nothing blows, everything on it drawn in to the one line, and it has gone by. */
	public static final Clip PASS = new Clip("pass", 1.7F, false)
		.key(JET_LEFT, 0, 0, 0.5, 0.06, 2.2, 0).key(JET_RIGHT, 0, 0, 0.5, 0.06, 2.2, 0).key(GLINT_LEFT, 0, 0, 0.3, 0.9, 0.9, 1.2, 1.5, 0.6, 2.2, 0)
		.key(GLINT_RIGHT, 0, 0, 0.3, 0.9, 0.9, 1.2, 1.5, 0.6, 2.2, 0).key(BLOWS, 0, 0, 0.3, 0, 0.42, -0.7, 0.6, -0.7, 0.66, 0.8, 1.3, 0.4, 2.2, 0)
		.key(HEAVE, 0, 0, 0.4, 0.7, 0.84, -1.3, 1.25, -1.3, 1.8, 0.2, 2.2, 0).key(CHEST_PITCH, 0, 0, 0.4, -4, 0.84, 5, 1.25, 1, 1.8, -4, 2.2, 0)
		.key(HEAD_Y, 0, 0, 0.4, 0.8, 0.84, -2.6, 1.25, -2.4, 1.8, 0.4, 2.2, 0).key(HEAD_Z, 0, 0, 0.4, -0.9, 0.84, 0.9, 1.4, 0.6, 2.1, 0)
		.key(HEAD_PITCH, 0, 0, 0.4, 6, 0.84, 4, 1.4, 0, 2.2, 0).key(JAW, 0, 0, 0.6, 2, 0.84, 22, 1.3, 10, 1.9, 0).key(CREST, 0, 0, 0.45, -0.6, 1.4, -0.5, 2.1, 0)
		.key(TAIL_PITCH, 0, 0, 0.45, 5, 0.88, -4, 1.5, 0).key(TAIL_HELD, 0, 0, 0.5, 0.4, 1.4, 0.4, 2, 0).key(LIFT_LEFT, 0, 0, 0.4, 10, 0.84, -12, 1.25, -12, 1.8, 0)
		.key(LIFT_RIGHT, 0, 0, 0.4, 10, 0.84, -12, 1.25, -12, 1.8, 0).key(INTENT, 0, 0.8, 0.4, 1, 1.5, 1, 2.2, 0.8)
		.key(GO_AHEAD, -0.1, -2.2, 0, 0, 0.4, 8.4, 0.64, 12.8, 0.84, 18, 1.1, 27, 1.4, 37.6, 1.7, 45.6, 1.8, 48);
	/** 熄火: what blows behind it goes out, and it hangs there, all of it, without a sound; and then it does not. */
	public static final Clip CUT = new Clip("cut", 2.58F, false)
		.key(JET_LEFT, 0, 0, 0.6, -0.4, 1, -0.35, 1.23, 0.06, 3.08, 0).key(JET_RIGHT, 0, 0, 0.6, -0.4, 1, -0.35, 1.23, 0.06, 3.08, 0)
		.key(OPENS, 0, 0, 0.6, 0.45, 1, 0.4, 1.23, 0, 3.08, 0).key(GLINT_LEFT, 0, 0, 0.3, 0.9, 0.38, 0.9, 0.44, -1, 0.99, -1, 1.03, 1.5, 1.98, 0.8, 2.88, 0)
		.key(GLINT_RIGHT, 0, 0, 0.3, 0.9, 0.38, 0.9, 0.44, -1, 0.99, -1, 1.03, 1.5, 1.98, 0.8, 2.88, 0).key(BLOWS, 0, 0, 0.38, 0, 0.44, -1, 0.99, -1, 1.04, 1, 1.88, 0.5, 3.08, 0)
		.key(HEAVE, 0, 0, 0.6, 1.4, 1, 0.6, 1.58, -1.3, 2.13, -1.3, 2.68, 0.2, 3.08, 0).key(CHEST_PITCH, 0, 0, 0.5, -14, 0.95, -9, 1.43, 5, 1.98, 1, 2.68, 0)
		.key(PELVIS_PITCH, 0, 0, 0.5, -9, 0.95, -6, 1.38, 2, 2.08, 0).key(HEAD_Y, 0, 0, 0.6, 1.2, 1, 0.4, 1.58, -2.6, 2.08, -2.4, 2.68, 0.3, 3.08, 0)
		.key(HEAD_Z, 0, 0, 0.6, -1.2, 1, -1.4, 1.58, 0.9, 2.18, 0.6, 2.98, 0).key(HEAD_PITCH, 0, 0, 0.6, 12, 1, 14, 1.58, 4, 2.18, 0).key(JAW, 0, 0, 1, 2, 1.28, 24, 2.08, 10, 2.68, 0)
		.key(CREST, 0, 0, 0.55, 0.9, 1, 0.8, 1.33, -0.6, 2.18, -0.5, 2.98, 0).key(TAIL_PITCH, 0, 0, 0.6, -8, 1, -4, 1.48, -2, 2.18, 0)
		.key(TAIL_HELD, 0, 0, 1.1, 0, 1.38, 0.4, 2.18, 0.4, 2.88, 0).key(LIFT_LEFT, 0, 0, 0.6, 12, 1, 10, 1.58, -12, 2.08, -12, 2.68, 0)
		.key(LIFT_RIGHT, 0, 0, 0.6, 12, 1, 10, 1.58, -12, 2.08, -12, 2.68, 0).key(INTENT, 0, 0.8, 0.4, 1, 2.28, 1, 3.08, 0.8)
		.key(GO_AHEAD, -0.1, -2.2, 0, 0, 0.36, 7.2, 0.6, 9.8, 1, 12, 1.28, 13.4, 1.53, 16.6, 1.73, 21, 1.98, 29, 2.28, 39.5, 2.58, 47.5, 2.68, 50);
	/** 翻刃: over on its side as it comes, with one arm let down till the blades of it run along the grass. */
	public static final Clip SHEAR_LEFT = new Clip("shear_left", 1.8F, false)
		.key(JET_LEFT, 0, 0, 0.5, -0.9, 1.5, -0.9, 2.1, 0).key(SCYTHE_LEFT, 0, 0, 0.5, 0.95, 1.45, 0.95, 2.1, 0).key(ROUND_LEFT, 0, 0, 0.5, -34, 0.9, -26, 1.45, -30, 2.1, 0)
		.key(LIFT_LEFT, 0, 0, 0.4, 10, 0.8, 0, 1.45, 0, 2, 0).key(JET_RIGHT, 0, 0, 0.6, -0.35, 1.5, -0.35, 2.1, 0).key(OPENS, 0, 0, 0.6, 0.3, 1.5, 0.3, 2.1, 0)
		.key(FAN_LEFT, 0, 0, 0.6, 0.6, 1.5, 0.5, 2.1, 0).key(GLINT_LEFT, 0, 0, 0.3, 1, 0.9, 1.3, 1.5, 0.8, 2.2, 0).key(GLINT_RIGHT, 0, 0, 0.3, 0.5, 1.5, 0.4, 2.2, 0)
		.key(BLOWS, 0, 0, 0.5, 0.1, 0.7, 0.5, 1.5, 0.3, 2.2, 0).key(CHEST_ROLL, 0, 0, 0.55, -26, 1.45, -27, 2, 4, 2.3, 0).key(PELVIS_ROLL, 0, 0, 0.62, -20, 1.5, -22, 2.05, 3, 2.3, 0)
		.key(HEAVE, 0, 0, 0.5, 0.9, 0.9, -0.2, 1.45, 0, 2, 0.3, 2.3, 0).key(HEAD_ROLL, 0, 0, 0.6, 14, 1.5, 14, 2.2, 0).key(HEAD_Y, 0, 0, 0.6, 0.6, 1.5, 0.4, 2.2, 0)
		.key(JAW, 0, 0, 0.7, 3, 0.95, 18, 1.5, 6, 2.1, 0).key(CREST, 0, 0, 0.6, 0.5, 1.5, 0.2, 2.2, 0).key(TAIL_YAW, 0, 0, 0.7, 10, 1.5, -8, 2.2, 0)
		.key(INTENT, 0, 0.8, 0.4, 0.9, 1.6, 0.9, 2.3, 0.8).key(GO_AHEAD, -0.1, -2.2, 0, 0, 0.5, 10.6, 0.9, 19.5, 1.3, 30.5, 1.6, 38.6, 1.8, 43.6, 1.9, 46);
	public static final Clip SHEAR_RIGHT = SHEAR_LEFT.mirror("shear_right");
	/** 墜刃: up off its line on the last of what it has, all six blades over, and down with the whole of it behind them. */
	public static final Clip DROP = new Clip("drop", 2.9F, false)
		.key(JET_LEFT, 0, 0, 0.45, -0.5, 0.8, -1, 1.6, -1, 2.2, -0.6, 2.9, 0).key(JET_RIGHT, 0, 0, 0.45, -0.5, 0.8, -1, 1.6, -1, 2.2, -0.6, 2.9, 0)
		.key(LANCE_LEFT, 0, 0, 0.4, 0.25, 0.85, 0.58, 0.96, 0.6, 1.2, 1.03, 1.9, 1, 2.5, 0.2, 2.9, 0)
		.key(LANCE_RIGHT, 0, 0, 0.4, 0.25, 0.85, 0.58, 0.96, 0.6, 1.2, 1.03, 1.9, 1, 2.5, 0.2, 2.9, 0).key(LIFT_LEFT, 0, 0, 0.85, 14, 0.96, 16, 1.2, -6, 1.9, -6, 2.5, 6, 2.9, 0)
		.key(LIFT_RIGHT, 0, 0, 0.85, 14, 0.96, 16, 1.2, -6, 1.9, -6, 2.5, 6, 2.9, 0).key(GLINT_LEFT, 0, 0, 0.3, 1, 1.18, 1.3, 1.6, 0.2, 2.2, 0)
		.key(GLINT_RIGHT, 0, 0, 0.3, 1, 1.18, 1.3, 1.6, 0.2, 2.2, 0).key(BLOWS, 0, 0, 0.2, 0.6, 0.55, 0.3, 0.8, -1, 2.9, -1)
		.key(CHEST_PITCH, 0, 0, 0.45, -26, 0.9, -14, 1.2, 18, 1.6, 7, 2.3, 4, 2.9, 0).key(PELVIS_PITCH, 0, 0, 0.45, -22, 0.9, -8, 1.2, 14, 1.6, 2, 2.3, 0)
		.key(HEAVE, 0, 0, 0.5, 1.2, 0.96, 1.6, 1.22, -0.6, 1.6, -1.4, 2.3, -1.2, 2.9, -0.6).key(HEAD_Y, 0, 0, 0.5, 0.8, 0.96, 0.6, 1.22, -1.8, 1.8, -1.6, 2.9, -1.2)
		.key(HEAD_PITCH, 0, 0, 0.5, 6, 0.96, 30, 1.22, 10, 1.8, 8, 2.9, 6).key(JAW, 0, 0, 0.8, 6, 1.05, 34, 1.3, 8, 1.9, 16, 2.9, 8)
		.key(CREST, 0, 0, 0.9, 1, 1.2, -0.3, 2.2, 0.2, 2.9, 0).key(TAIL_PITCH, 0, 0, 0.5, -16, 0.96, 10, 1.22, 16, 1.7, 0, 2.9, 0).key(CAGE, 0, 0, 1.4, 0, 2, 0.5, 2.9, 0.8)
		.key(BREATH, 0, 1, 1.3, -0.5, 2, 2.6, 2.9, 3).key(INTENT, 0, 0.8, 1.4, 1, 2.9, 0.6).key(GO_UP, 0, 0, 0.25, 0.6, 0.6, 5.4, 0.88, 6.6, 1, 6, 1.22, -1.6, 2.9, -1.6)
		.hit(GO_UP, 1.22).key(GO_AHEAD, -0.1, -2.2, 0, 0, 0.35, 6.6, 0.7, 11, 1, 14, 1.22, 17, 1.5, 18, 2.9, 18);
	/** 著陸: nose up, the blades of both hands into the ground behind it, and it stops where it has made up its mind to. */
	public static final Clip LAND = new Clip("land", 2.4F, false)
		.key(JET_LEFT, 0, 0, 0.45, -0.2, 0.85, -0.9, 2.4, -1).key(JET_RIGHT, 0, 0, 0.45, -0.2, 0.85, -0.9, 2.4, -1).key(SCYTHE_LEFT, 0, 0, 0.35, 0.1, 0.75, 0.8, 1.5, 0.75, 2.4, 0.6)
		.key(SCYTHE_RIGHT, 0, 0, 0.3, 0.1, 0.65, 0.8, 1.5, 0.75, 2.4, 0.6).key(ROUND_LEFT, 0, 0, 0.75, -48, 1.5, -44, 2.4, -40).key(ROUND_RIGHT, 0, 0, 0.65, -48, 1.5, -44, 2.4, -40)
		.key(GLINT_LEFT, 0, 0, 0.6, 0.3, 1.3, 0, 2.4, -0.3).key(GLINT_RIGHT, 0, 0, 0.6, 0.3, 1.3, 0, 2.4, -0.3).key(BLOWS, 0, 0, 0.12, 0.4, 0.28, -0.6, 0.42, -1, 2.4, -1)
		.key(HEAVE, 0, 0, 0.3, 1.5, 0.62, 0.5, 0.95, -1.6, 1.6, -1.4, 2.4, -1.2).key(CHEST_PITCH, 0, 0, 0.3, -18, 0.66, -8, 1, 8, 1.6, 4, 2.4, 3)
		.key(CHEST_YAW, 0, 0, 0.7, 0, 1.1, 9, 1.6, 3, 2.4, 0).key(CHEST_ROLL, 0, 0, 0.7, 0, 1.05, -7, 1.6, -2, 2.4, 0).key(PELVIS_YAW, 0, 0, 0.7, 0, 1.1, -12, 1.7, -3, 2.4, 0)
		.key(PELVIS_PITCH, 0, 0, 0.32, -12, 0.8, -3, 1.5, 0).key(HEAD_Y, 0, 0, 0.3, 1.4, 0.9, -1.4, 1.6, -1.2, 2.4, -1.5).key(HEAD_PITCH, 0, 0, 0.3, -8, 0.9, 12, 1.6, 8, 2.4, 10)
		.key(JAW, 0, 0, 0.5, 14, 1, 22, 1.6, 12, 2.4, 18).key(CREST, 0, 0, 0.5, 0.8, 1.5, 0.5, 2.4, 0.1).key(TAIL_PITCH, 0, 0, 0.35, -14, 0.9, 8, 1.8, 0)
		.key(CAGE, 0, 0, 1.5, 0, 1.75, 1, 2.4, 0.9).key(BREATH, 0, 1, 0.8, 0, 1.6, 3, 2.4, 3).key(INTENT, 0, 0.8, 1.2, 0.9, 2.4, 0.5).key(GO_UP, 0, 0, 0.2, 0.3, 0.6, -1.6, 2.4, -1.6)
		.hit(GO_UP, .6).key(GO_AHEAD, -0.1, -2.1, 0, 0, 0.3, 5.4, 0.6, 9.6, 1, 13.6, 1.5, 15.8, 1.8, 16.1, 2.4, 16.1);
	/** 喘: its breast open and its head down, and both its hands on the ground. This is what the rest of it costs. */
	public static final Clip VENT = new Clip("vent", 4.6F, false)
		.key(SCYTHE_LEFT, 0, 0.6, 1, 0.55, 3.4, 0.5, 4.4, 0).key(SCYTHE_RIGHT, 0, 0.6, 1, 0.55, 3.4, 0.5, 4.4, 0).key(ROUND_LEFT, 0, -40, 3.4, -38, 4.4, 0)
		.key(ROUND_RIGHT, 0, -40, 3.4, -38, 4.4, 0).key(GLINT_LEFT, 0, -0.3, 0.6, -1, 3.8, -1, 4.5, 0).key(GLINT_RIGHT, 0, -0.3, 0.6, -1, 3.8, -1, 4.5, 0)
		.key(HEAVE, 0, -1.2, 0.7, -1.5, 1.3, -1.1, 1.9, -1.5, 2.5, -1.1, 3.1, -1.5, 3.8, -0.7, 4.5, 0).key(KNEEL, 0, 0, 0.6, 0.35, 3.2, 0.35, 4.1, 0, 4.6, 0)
		.key(CHEST_PITCH, 0, 3, 0.7, 7, 1.3, 2, 1.9, 7, 2.5, 2, 3.1, 7, 3.9, -2, 4.5, 0).key(HEAD_Y, 0, -1.5, 0.7, -2.6, 1.3, -1.9, 1.9, -2.6, 2.5, -1.9, 3.1, -2.5, 3.9, 0.2, 4.5, 0)
		.key(HEAD_Z, 0, 0, 0.7, -0.5, 3.1, -0.5, 4.1, 0).key(HEAD_PITCH, 0, 10, 0.7, 18, 1.3, 10, 1.9, 18, 2.5, 10, 3.1, 16, 3.9, -4, 4.5, 0)
		.key(JAW, 0, 18, 0.7, 24, 1.3, 11, 1.9, 24, 2.5, 11, 3.1, 22, 3.8, 4, 4.5, 0).key(CAGE, 0, 0.9, 0.7, 1, 1.3, 0.75, 1.9, 1, 2.5, 0.75, 3.1, 1, 4, 0, 4.6, 0)
		.key(CREST, 0, 0.1, 0.7, -0.3, 3.1, -0.3, 3.9, 0.5, 4.5, 0).key(LIDS, 0, 0, 0.7, 0.5, 1.3, 0.2, 1.9, 0.5, 2.5, 0.2, 3.1, 0.5, 3.7, 0, 4.6, 0)
		.key(TAIL_PITCH, 0, 0, 1, -4, 3.2, -4, 4.3, 0).key(BREATH, 0, 3, 3.3, 3, 4.5, 0.4).key(INTENT, 0, 0.5, 0.6, 1, 3.3, 1, 4.2, 0);

	private StarJets() {
	}
}
