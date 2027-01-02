package life.shizune.mistinn.star;

import static life.shizune.mistinn.living.Channel.BREATH;
import static life.shizune.mistinn.living.Channel.CHEST_PITCH;
import static life.shizune.mistinn.living.Channel.CHEST_ROLL;
import static life.shizune.mistinn.living.Channel.CHEST_YAW;
import static life.shizune.mistinn.living.Channel.CURL_YAW;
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
import static life.shizune.mistinn.living.Channel.LEFT_FORE_HELD;
import static life.shizune.mistinn.living.Channel.LEFT_FORE_X;
import static life.shizune.mistinn.living.Channel.LEFT_FORE_Y;
import static life.shizune.mistinn.living.Channel.LEFT_FORE_Z;
import static life.shizune.mistinn.living.Channel.LIDS;
import static life.shizune.mistinn.living.Channel.PELVIS_PITCH;
import static life.shizune.mistinn.living.Channel.PELVIS_ROLL;
import static life.shizune.mistinn.living.Channel.PELVIS_YAW;
import static life.shizune.mistinn.living.Channel.REAR;
import static life.shizune.mistinn.living.Channel.RIGHT_FORE_HELD;
import static life.shizune.mistinn.living.Channel.RIGHT_FORE_X;
import static life.shizune.mistinn.living.Channel.RIGHT_FORE_Y;
import static life.shizune.mistinn.living.Channel.RIGHT_FORE_Z;
import static life.shizune.mistinn.living.Channel.RISE;
import static life.shizune.mistinn.living.Channel.SIT;
import static life.shizune.mistinn.living.Channel.SURGE;
import static life.shizune.mistinn.living.Channel.SWAY;
import static life.shizune.mistinn.living.Channel.TAIL_HELD;
import static life.shizune.mistinn.living.Channel.TAIL_PITCH;
import static life.shizune.mistinn.living.Channel.TAIL_YAW;
import static life.shizune.mistinn.star.StarDress.CREST;
import static life.shizune.mistinn.star.StarDress.FAN_LEFT;
import static life.shizune.mistinn.star.StarDress.FAN_RIGHT;
import static life.shizune.mistinn.star.StarDress.GLINT_LEFT;
import static life.shizune.mistinn.star.StarDress.GLINT_RIGHT;
import static life.shizune.mistinn.star.StarDress.JET_RIGHT;
import static life.shizune.mistinn.star.StarDress.LANCE_LEFT;
import static life.shizune.mistinn.star.StarDress.LANCE_RIGHT;
import static life.shizune.mistinn.star.StarDress.LIFT_LEFT;
import static life.shizune.mistinn.star.StarDress.LIFT_RIGHT;
import static life.shizune.mistinn.star.StarDress.OPENS;
import static life.shizune.mistinn.star.StarDress.ROUND_LEFT;
import static life.shizune.mistinn.star.StarDress.SCYTHE_LEFT;

import life.shizune.mistinn.living.Clip;

/** What the starwake does from its feet, with no more in it than its own weight: three lengths of iron in either hand, as long again as it is, and a beak. */
public final class StarGround {
	/** 翼槍: the blades of one hand thrown over its shoulder till they stand up before the sky, and put down through whoever is there. */
	public static final Clip STAB_LEFT = new Clip("stab_left", 2.5F, false)
		.key(SURGE, 0, 0, 0.45, -1.3, 0.66, -1.5, 0.86, 2, 1.25, 1.7, 2.1, 0).key(HEAVE, 0, 0, 0.5, -0.5, 0.86, -1.6, 1.3, -1.3, 2.2, 0)
		.key(CHEST_YAW, 0, 0, 0.5, 12, 0.66, 13, 0.87, -13, 1.3, -10, 2.1, 0).key(CHEST_ROLL, 0, 0, 0.5, 9, 0.66, 10, 0.87, -9, 1.3, -7, 2.1, 0)
		.key(CHEST_PITCH, 0, 0, 0.5, -7, 0.66, -8, 0.87, 9, 1.3, 7, 2.1, 0).key(PELVIS_YAW, 0, 0, 0.5, -5, 0.87, 6, 1.5, 0)
		.key(LANCE_LEFT, 0, 0, 0.18, -0.04, 0.52, 0.6, 0.68, 0.64, 0.88, 1.04, 1.5, 1, 2, 0.3, 2.4, 0).key(LIFT_LEFT, 0, 0, 0.5, 12, 0.68, 14, 0.88, -5, 1.5, -5, 1.8, 10, 2.4, 0)
		.key(FAN_LEFT, 0, 0, 0.5, 0.6, 0.68, 0.5, 0.88, -0.8, 1.5, -0.7, 2.2, 0).key(JET_RIGHT, 0, 0, 0.5, 0.5, 0.9, 0.8, 1.5, 0.6, 2.3, 0)
		.key(GLINT_LEFT, 0, 0, 0.3, 0.8, 0.85, 1.1, 1.2, 0.4, 1.8, 0).key(HEAD_X, 0, 0, 0.5, -1, 0.9, 0.5, 1.6, 0).key(HEAD_Y, 0, 0, 0.5, -0.4, 0.9, -1.5, 1.4, -1.2, 2.3, 0)
		.key(HEAD_Z, 0, 0, 0.5, -1, 0.9, 0.5, 1.6, 0).key(JAW, 0, 0, 0.5, 3, 0.86, 22, 1.3, 4, 2, 0).key(CREST, 0, 0, 0.5, 0.5, 0.9, -0.5, 1.6, 0)
		.key(TAIL_YAW, 0, 0, 0.5, -14, 0.92, 16, 1.6, 0).key(BREATH, 0, 0, 0.6, 1.4, 0.9, -0.4, 1.6, 1.2, 2.5, 0.2).key(INTENT, 0, 0, 0.4, 0.7, 1.3, 0.9, 2.2, 0)
		.key(GO_AHEAD, 0, 0, 0.68, 0, 0.88, 3.6, 1.2, 4.4, 2.5, 4.4);
	public static final Clip STAB_RIGHT = STAB_LEFT.mirror("stab_right");
	/** 壓槍: the same, and then not; the light goes out of it while it stands up there; and when it comes back it falls. */
	public static final Clip HELD_LEFT = new Clip("held_left", 3.23F, false)
		.key(SURGE, 0, 0, 0.45, -1.3, 1.36, -1.9, 1.58, 2.1, 1.98, 1.7, 2.83, 0).key(HEAVE, 0, 0, 0.5, -0.5, 1.36, -0.3, 1.58, -1.7, 2.03, -1.3, 2.93, 0)
		.key(CHEST_YAW, 0, 0, 0.5, 12, 1.36, 16, 1.59, -14, 2.03, -10, 2.83, 0).key(CHEST_ROLL, 0, 0, 0.5, 9, 1.36, 12, 1.59, -10, 2.03, -7, 2.83, 0)
		.key(CHEST_PITCH, 0, 0, 0.5, -7, 1.36, -10, 1.59, 10, 2.03, 7, 2.83, 0).key(PELVIS_YAW, 0, 0, 0.5, -5, 1.36, -6, 1.59, 6, 2.18, 0)
		.key(LANCE_LEFT, 0, 0, 0.18, -0.04, 0.52, 0.6, 1.38, 0.56, 1.6, 1.04, 2.18, 1, 2.73, 0.3, 3.13, 0).key(LIFT_LEFT, 0, 0, 0.5, 12, 1.38, 17, 1.6, -5, 2.18, -5, 2.53, 10, 3.13, 0)
		.key(FAN_LEFT, 0, 0, 0.5, 0.6, 0.9, 0.1, 1.38, 0.8, 1.6, -0.8, 2.18, -0.7, 2.93, 0).key(JET_RIGHT, 0, 0, 0.5, 0.5, 1.38, 0.6, 1.62, 0.8, 2.18, 0.6, 3.03, 0)
		.key(GLINT_LEFT, 0, 0, 0.3, 0.8, 0.42, 0.8, 0.47, -1, 0.74, -1, 0.78, 1.4, 1.56, 1.1, 1.93, 0.4, 2.53, 0).key(HEAD_X, 0, 0, 0.5, -1, 1.36, -1.2, 1.62, 0.5, 2.33, 0)
		.key(HEAD_Y, 0, 0, 0.5, -0.4, 1.36, 0.2, 1.62, -1.6, 2.13, -1.2, 3.03, 0).key(HEAD_Z, 0, 0, 0.5, -1, 1.36, -1.5, 1.62, 0.5, 2.33, 0)
		.key(HEAD_ROLL, 0, 0, 0.5, 0, 0.7, 9, 1.2, 8, 1.58, 0, 3.23, 0).key(JAW, 0, 0, 0.5, 3, 1.36, 5, 1.58, 24, 2.03, 4, 2.73, 0)
		.key(CREST, 0, 0, 0.5, 0.5, 0.7, 0.9, 1.36, 0.8, 1.62, -0.5, 2.33, 0).key(TAIL_YAW, 0, 0, 0.5, -14, 1.36, -18, 1.64, 16, 2.33, 0)
		.key(BREATH, 0, 0, 0.6, 1.4, 1.2, 0.2, 1.62, -0.4, 2.33, 1.2, 3.23, 0.2).key(INTENT, 0, 0, 0.4, 0.7, 2.03, 0.9, 2.93, 0)
		.key(GO_AHEAD, 0, 0, 1.38, 0, 1.6, 3.8, 1.93, 4.6, 3.23, 4.6);
	public static final Clip HELD_RIGHT = HELD_LEFT.mirror("held_right");
	/** 連槍: the one hand, and out of the turn of that the other. */
	public static final Clip TWICE_LEFT = new Clip("twice_left", 3.4F, false)
		.key(SURGE, 0, 0, 0.45, -1.3, 0.66, -1.5, 0.86, 1.8, 1.14, -0.2, 1.28, -0.5, 1.48, 2, 1.9, 1.7, 2.9, 0)
		.key(HEAVE, 0, 0, 0.5, -0.5, 0.86, -1.6, 1.2, -0.7, 1.48, -1.7, 1.9, -1.3, 3, 0).key(CHEST_YAW, 0, 0, 0.5, 12, 0.66, 13, 0.87, -13, 1.28, -17, 1.49, 14, 1.9, 10, 2.9, 0)
		.key(CHEST_ROLL, 0, 0, 0.5, 9, 0.66, 10, 0.87, -9, 1.28, -12, 1.49, 9, 1.9, 7, 2.9, 0).key(CHEST_PITCH, 0, 0, 0.5, -7, 0.66, -8, 0.87, 9, 1.24, -5, 1.49, 10, 1.9, 7, 2.9, 0)
		.key(PELVIS_YAW, 0, 0, 0.5, -5, 0.87, 6, 1.28, 7, 1.49, -6, 2.2, 0).key(LANCE_LEFT, 0, 0, 0.18, -0.04, 0.52, 0.6, 0.68, 0.64, 0.88, 1.04, 1.15, 1, 1.6, 0.4, 2.3, 0)
		.key(LIFT_LEFT, 0, 0, 0.5, 12, 0.68, 14, 0.88, -5, 1.15, -2, 1.5, 14, 2.3, 0).key(FAN_LEFT, 0, 0, 0.5, 0.6, 0.68, 0.5, 0.88, -0.8, 1.2, -0.6, 2.1, 0)
		.key(LANCE_RIGHT, 0, 0, 0.6, 0, 1.12, 0.6, 1.29, 0.64, 1.5, 1.04, 2.1, 1, 2.6, 0.3, 3.1, 0)
		.key(LIFT_RIGHT, 0, 0, 0.6, 0, 1.12, 12, 1.29, 14, 1.5, -5, 2.1, -5, 2.45, 10, 3.1, 0).key(FAN_RIGHT, 0, 0, 0.6, 0, 1.12, 0.6, 1.29, 0.5, 1.5, -0.8, 2.1, -0.7, 2.9, 0)
		.key(GLINT_LEFT, 0, 0, 0.3, 0.8, 0.85, 1.1, 1.1, 0.3, 1.6, 0).key(GLINT_RIGHT, 0, 0, 0.7, 0, 0.95, 0.9, 1.48, 1.1, 1.8, 0.4, 2.4, 0)
		.key(HEAD_Y, 0, 0, 0.5, -0.4, 0.9, -1.5, 1.28, -0.5, 1.52, -1.6, 2, -1.2, 3.1, 0).key(HEAD_X, 0, 0, 0.5, -1, 0.9, 0.5, 1.28, 1.1, 1.52, -0.5, 2.2, 0)
		.key(JAW, 0, 0, 0.5, 3, 0.86, 18, 1.2, 4, 1.48, 24, 1.9, 4, 2.8, 0).key(CREST, 0, 0, 0.5, 0.5, 0.9, -0.5, 1.28, 0.5, 1.52, -0.5, 2.4, 0)
		.key(TAIL_YAW, 0, 0, 0.5, -14, 0.92, 16, 1.28, 18, 1.56, -16, 2.4, 0).key(BREATH, 0, 0, 1, 0.4, 1.6, -0.4, 2.2, 1.8, 3.4, 0.3).key(INTENT, 0, 0, 0.4, 0.7, 1.9, 0.9, 2.9, 0)
		.key(GO_AHEAD, 0, 0, 0.68, 0, 0.88, 3, 1.08, 3.4, 1.3, 3.4, 1.5, 7.2, 1.85, 8, 3.4, 8);
	public static final Clip TWICE_RIGHT = TWICE_LEFT.mirror("twice_right");
	/** 翼鐮: one arm let down to its side till the blades lie along the grass, and brought round; its head goes up out of the way of that. */
	public static final Clip SWATHE_LEFT = new Clip("swathe_left", 3.0F, false)
		.key(SCYTHE_LEFT, 0, 0, 0.55, 0.9, 0.9, 1, 1.55, 1, 2.3, 0).key(ROUND_LEFT, 0, 0, 0.55, -42, 0.92, -60, 1.38, 56, 1.7, 62, 2.4, 0)
		.key(LIFT_LEFT, 0, 0, 0.5, 12, 0.92, 5, 1.15, -4, 1.5, -2, 2.2, 0).key(FAN_LEFT, 0, 0, 0.6, 0.5, 1, 0.2, 1.5, 0.4, 2.2, 0)
		.key(GLINT_LEFT, 0, 0, 0.35, 0.8, 0.95, 1.1, 1.45, 0.6, 2.1, 0).key(JET_RIGHT, 0, 0, 0.6, 0.6, 1.4, 0.9, 2, 0.4, 2.7, 0)
		.key(CHEST_YAW, 0, 0, 0.55, 15, 0.92, 19, 1.38, -21, 1.7, -17, 2.6, 0).key(CHEST_ROLL, 0, 0, 0.55, -6, 0.92, -9, 1.35, -6, 1.7, -4, 2.6, 0)
		.key(PELVIS_YAW, 0, 0, 0.92, 9, 1.38, -11, 2.4, 0).key(SWAY, 0, 0, 0.9, 0.7, 1.4, -0.5, 2.3, 0).key(HEAVE, 0, 0, 0.6, -0.8, 1.1, -1.5, 1.6, -1.3, 2.7, 0)
		.key(SURGE, 0, 0, 0.9, -1.2, 1.38, 0.9, 2.4, 0).key(HEAD_Y, 0, 0, 0.6, 0.6, 1, 1.4, 1.45, 1.8, 2, 0.6, 2.9, 0).key(HEAD_X, 0, 0, 0.8, -1.2, 1.4, 0.8, 2.3, 0)
		.key(HEAD_YAW, 0, 0, 0.8, 20, 1.4, -8, 2.3, 0).key(JAW, 0, 0, 0.9, 4, 1.15, 22, 1.6, 4, 2.4, 0).key(CREST, 0, 0, 0.7, 0.4, 1.3, -0.3, 2.3, 0)
		.key(TAIL_YAW, 0, 0, 0.9, -18, 1.45, 24, 2.4, 0).key(BREATH, 0, 0, 0.8, 1.6, 1.3, -0.3, 2, 1.4, 3, 0.2).key(INTENT, 0, 0, 0.4, 0.6, 1.6, 0.8, 2.6, 0)
		.key(GO_TURN, 0, 0, 0.9, 5, 1.38, -30, 1.8, -40, 3, -40).key(GO_AHEAD, 0, 0, 0.9, -0.5, 1.38, 1.6, 1.8, 2.1, 3, 2.1);
	public static final Clip SWATHE_RIGHT = SWATHE_LEFT.mirror("swathe_right");
	/** 藏鐮: the same, drawn back behind it and kept there with nothing burning on it, and then brought round. */
	public static final Clip DRAWN_LEFT = new Clip("drawn_left", 3.66F, false)
		.key(SCYTHE_LEFT, 0, 0, 0.55, 0.9, 0.9, 1, 2.21, 1, 2.96, 0).key(ROUND_LEFT, 0, 0, 0.55, -42, 1.58, -60, 2.04, 56, 2.36, 62, 3.06, 0)
		.key(LIFT_LEFT, 0, 0, 0.5, 12, 1.58, 5, 1.81, -4, 2.16, -2, 2.86, 0).key(FAN_LEFT, 0, 0, 0.6, 0.5, 1.66, 0.2, 2.16, 0.4, 2.86, 0)
		.key(GLINT_LEFT, 0, 0, 0.35, 0.8, 0.5, 0.8, 0.56, -1, 0.94, -1, 0.98, 1.4, 1.66, 1.1, 2.11, 0.6, 2.79, 0).key(JET_RIGHT, 0, 0, 0.6, 0.6, 2.06, 0.9, 2.66, 0.4, 3.36, 0)
		.key(CHEST_YAW, 0, 0, 0.55, 15, 1.58, 19, 2.04, -21, 2.36, -17, 3.26, 0).key(CHEST_ROLL, 0, 0, 0.55, -6, 1.58, -9, 2.01, -6, 2.36, -4, 3.26, 0)
		.key(PELVIS_YAW, 0, 0, 1.58, 9, 2.04, -11, 3.06, 0).key(SWAY, 0, 0, 0.9, 0.7, 2.06, -0.5, 2.96, 0).key(HEAVE, 0, 0, 0.6, -0.8, 1.76, -1.5, 2.26, -1.3, 3.36, 0)
		.key(SURGE, 0, 0, 0.9, -1.2, 2.04, 0.9, 3.06, 0).key(HEAD_Y, 0, 0, 0.6, 0.6, 1.66, 1.4, 2.11, 1.8, 2.66, 0.6, 3.56, 0).key(HEAD_X, 0, 0, 0.8, -1.2, 2.06, 0.8, 2.96, 0)
		.key(HEAD_YAW, 0, 0, 0.8, 20, 2.06, -8, 2.96, 0).key(JAW, 0, 0, 0.9, 4, 1.81, 22, 2.26, 4, 3.06, 0).key(CREST, 0, 0, 0.7, 0.4, 1.96, -0.3, 2.96, 0)
		.key(TAIL_YAW, 0, 0, 0.9, -18, 2.11, 24, 3.06, 0).key(BREATH, 0, 0, 0.8, 1.6, 1.96, -0.3, 2.66, 1.4, 3.66, 0.2).key(INTENT, 0, 0, 0.4, 0.6, 2.26, 0.8, 3.26, 0)
		.key(GO_TURN, 0, 0, 1.52, 0, 2.04, -35, 2.46, -45, 3.66, -45).key(GO_AHEAD, 0, 0, 1.52, 0, 2.04, 2.1, 2.46, 2.6, 3.66, 2.6)
		.key(HEAD_ROLL, 0, 0, 0.6, 0, 0.85, 9, 1.35, 8, 1.64, 0, 3.66, 0);
	public static final Clip DRAWN_RIGHT = DRAWN_LEFT.mirror("drawn_right");
	/** 鉤喙: its head drawn back between its shoulders, and out. */
	public static final Clip BITE = new Clip("bite", 2.05F, false)
		.key(HEAD_Z, 0, 0, 0.46, -2.3, 0.6, -2.2, 0.78, 1.1, 0.96, 0.9, 1.4, -0.2, 2, 0).key(HEAD_Y, 0, 0, 0.46, 0.5, 0.78, -1.6, 1, -1.9, 1.5, -0.7, 2, 0)
		.key(HEAD_X, 0, 0, 0.44, -0.4, 0.72, 0, 2.05, 0).key(HEAD_AIM, 0, 0, 0.54, 0.05, 0.77, 0.92, 0.94, 0.85, 1.25, 0.1, 1.6, 0)
		.key(HEAD_PITCH, 0, 0, 0.46, -10, 0.78, 9, 1.05, 14, 1.8, 0).key(HEAD_ROLL, 0, 0, 0.78, 0, 0.9, -15, 1.04, 12, 1.2, -6, 1.4, 0)
		.key(JAW, 0, 0, 0.36, 6, 0.62, 38, 0.72, 38, 0.8, 1, 1.2, 0, 1.4, 6, 1.9, 0).key(CHEST_PITCH, 0, 0, 0.46, -5, 0.78, 8, 1.3, 3, 2, 0)
		.key(SURGE, 0, 0, 0.46, -1.1, 0.78, 1.3, 1.3, 0.5, 2, 0).key(RISE, 0, 0, 0.46, 0.3, 0.8, -0.9, 1.3, -0.5, 2, 0).key(LIFT_LEFT, 0, 0, 0.46, 8, 0.82, -6, 1.5, 0)
		.key(LIFT_RIGHT, 0, 0, 0.46, 8, 0.82, -6, 1.5, 0).key(CREST, 0, 0, 0.46, 0.7, 0.78, -0.6, 1.5, 0).key(TAIL_PITCH, 0, 0, 0.5, 6, 0.85, -4, 1.5, 0)
		.key(LIDS, 0, 0, 0.72, 0, 0.82, 0.8, 1.05, 0.1, 1.7, 0).key(INTENT, 0, 0, 0.27, 0.8, 1.2, 1, 1.9, 0).key(GO_AHEAD, 0, 0, 0.4, -0.3, 0.82, 2.8, 1.2, 3.2, 2.05, 3.2);
	/** 彗尾: looked round after, and brought round after that: the broad one along the ground, and the straight one over it. */
	public static final Clip TAIL_LEFT = new Clip("tail_left", 3.7F, false)
		.key(HEAD_X, 0, 0, 0.5, 1.3, 1, 1.8, 1.6, 0.7, 2.4, 0).key(HEAD_YAW, 0, 0, 0.5, 38, 1, 50, 1.6, 20, 2.4, 0).key(HEAD_Y, 0, 0, 0.6, -0.5, 1.4, -1.2, 2.2, -0.5, 3.2, 0)
		.key(CHEST_YAW, 0, 0, 0.55, 9, 1, 15, 1.6, 8, 2.5, 0).key(PELVIS_YAW, 0, 0, 0.55, -9, 1, -18, 1.4, 14, 1.9, 8, 2.8, 0).key(PELVIS_ROLL, 0, 0, 1, 5, 1.5, 9, 2.3, 0)
		.key(PELVIS_PITCH, 0, 0, 1.25, -6, 2, -6, 2.6, 0).key(HEAVE, 0, 0, 0.6, -0.8, 1.25, -1.7, 2.1, -1.5, 3.2, 0)
		.key(TAIL_PITCH, 0, 0, 0.5, 9, 1, -3, 1.25, -15, 2, -15, 2.6, -3, 3.2, 0).key(TAIL_YAW, 0, 0, 0.55, 20, 1, 40, 1.35, 30, 1.85, -40, 2.4, -24, 3, 6, 3.6, 0)
		.key(CURL_YAW, 0, 0, 1, 3, 1.35, 4.5, 1.85, -3, 2.4, -3, 3.2, 0).key(TAIL_HELD, 0, 0, 0.6, 0.45, 1.1, 0.55, 2.1, 0.5, 3, 0).key(OPENS, 0, 0, 0.8, 0.12, 1.4, 0.25, 2.4, 0)
		.key(JAW, 0, 0, 0.9, 4, 1.5, 18, 2.2, 3, 3.2, 0).key(CREST, 0, 0, 0.8, 0.3, 1.5, 0.6, 2.6, 0).key(BREATH, 0, 0, 2, 0, 2.6, 1.4, 3.7, 0.2)
		.key(INTENT, 0, 0, 0.36, 0.7, 1.8, 0.9, 2.8, 0).key(GO_TURN, 0, 0, 0.6, 0, 1, 12, 1.4, 70, 1.85, 148, 2.3, 186, 2.8, 198, 3.7, 200);
	public static final Clip TAIL_RIGHT = TAIL_LEFT.mirror("tail_right");
	/** 雙落: up on its hind feet with all six blades over it, and down on them. */
	public static final Clip CRUSH = new Clip("crush", 3.5F, false)
		.key(REAR, 0, 0, 0.5, 6, 1.02, 27, 1.2, 29, 1.46, 0, 3.5, 0).key(HEAVE, 0, 0, 0.5, -0.8, 1.02, 0.2, 1.2, 0.3, 1.46, -1.4, 2.3, -1, 3.3, 0)
		.key(SURGE, 0, 0, 0.5, -0.8, 1.2, -0.6, 1.46, 1.6, 2.3, 1, 3.2, 0).key(SIT, 0, 0, 0.6, 0.2, 1.2, 0.25, 1.5, 0, 3.5, 0).key(CHEST_PITCH, 0, 0, 1.2, -4, 1.46, 8, 2.3, 5, 3.2, 0)
		.key(LANCE_LEFT, 0, 0, 0.5, 0.28, 1.02, 0.58, 1.2, 0.6, 1.46, 1.03, 2.35, 1, 2.85, 0.25, 3.35, 0)
		.key(LANCE_RIGHT, 0, 0, 0.5, 0.28, 1.02, 0.58, 1.2, 0.6, 1.46, 1.03, 2.35, 1, 2.85, 0.25, 3.35, 0).key(LIFT_LEFT, 0, 0, 1.02, 14, 1.2, 16, 1.46, -8, 2.35, -8, 2.7, 8, 3.35, 0)
		.key(LIFT_RIGHT, 0, 0, 1.02, 14, 1.2, 16, 1.46, -8, 2.35, -8, 2.7, 8, 3.35, 0).key(FAN_LEFT, 0, 0, 1, 0.8, 1.2, 0.8, 1.46, 0.3, 2.3, 0.3, 3, 0)
		.key(FAN_RIGHT, 0, 0, 1, 0.8, 1.2, 0.8, 1.46, 0.3, 2.3, 0.3, 3, 0).key(GLINT_LEFT, 0, 0, 0.5, 0.8, 1.44, 1.2, 1.9, 0.4, 2.6, 0)
		.key(GLINT_RIGHT, 0, 0, 0.5, 0.8, 1.44, 1.2, 1.9, 0.4, 2.6, 0).key(HEAD_Y, 0, 0, 0.6, -0.8, 1.2, -0.4, 1.5, -1.6, 2.3, -1.3, 3.3, 0)
		.key(HEAD_PITCH, 0, 0, 1, 12, 1.2, 16, 1.5, 4, 2.4, 0).key(JAW, 0, 0, 1, 5, 1.3, 30, 1.6, 8, 2.4, 3, 3.2, 0).key(CREST, 0, 0, 1, 0.9, 1.5, -0.3, 2.6, 0)
		.key(TAIL_PITCH, 0, 0, 1.1, -8, 1.5, 10, 2.4, 0).key(BREATH, 0, 0, 1, 1.8, 1.46, -0.5, 2.3, 2, 3.5, 0.3).key(INTENT, 0, 0, 0.4, 0.7, 2, 0.9, 3.1, 0)
		.key(GO_AHEAD, 0, 0, 1.2, 0, 1.46, 3.2, 1.8, 3.8, 3.5, 3.8);
	/** 懸刃: the same, and it stands there, all of it, with nothing burning; and comes down when that does. */
	public static final Clip LOOM = new Clip("loom", 4.33F, false)
		.key(REAR, 0, 0, 0.5, 6, 1.02, 27, 2.02, 29, 2.28, 0, 4.32, 0).key(HEAVE, 0, 0, 0.5, -0.8, 1.02, 0.2, 2.02, 0.3, 2.28, -1.4, 3.12, -1, 4.12, 0)
		.key(SURGE, 0, 0, 0.5, -0.8, 2.02, -0.6, 2.28, 1.6, 3.12, 1, 4.02, 0).key(SIT, 0, 0, 0.6, 0.2, 2.02, 0.25, 2.32, 0, 4.32, 0)
		.key(CHEST_PITCH, 0, 0, 2.02, -4, 2.28, 8, 3.12, 5, 4.02, 0).key(LANCE_LEFT, 0, 0, 0.5, 0.28, 1.02, 0.58, 2.02, 0.6, 2.28, 1.03, 3.17, 1, 3.67, 0.25, 4.17, 0)
		.key(LANCE_RIGHT, 0, 0, 0.5, 0.28, 1.02, 0.58, 2.02, 0.6, 2.28, 1.03, 3.17, 1, 3.67, 0.25, 4.17, 0)
		.key(LIFT_LEFT, 0, 0, 1.02, 14, 2.02, 16, 2.28, -8, 3.17, -8, 3.52, 8, 4.17, 0).key(LIFT_RIGHT, 0, 0, 1.02, 14, 2.02, 16, 2.28, -8, 3.17, -8, 3.52, 8, 4.17, 0)
		.key(FAN_LEFT, 0, 0, 1, 0.8, 2.02, 0.8, 2.28, 0.3, 3.12, 0.3, 3.82, 0).key(FAN_RIGHT, 0, 0, 1, 0.8, 2.02, 0.8, 2.28, 0.3, 3.12, 0.3, 3.82, 0)
		.key(GLINT_LEFT, 0, 0, 0.5, 0.8, 0.9, 0.8, 0.96, -1, 1.42, -1, 1.46, 1.4, 2.26, 1.2, 2.73, 0.4, 3.43, 0)
		.key(GLINT_RIGHT, 0, 0, 0.5, 0.8, 0.9, 0.8, 0.96, -1, 1.42, -1, 1.46, 1.4, 2.26, 1.2, 2.73, 0.4, 3.43, 0)
		.key(HEAD_Y, 0, 0, 0.6, -0.8, 2.02, -0.4, 2.32, -1.6, 3.12, -1.3, 4.12, 0).key(HEAD_PITCH, 0, 0, 1, 12, 2.02, 16, 2.32, 4, 3.22, 0)
		.key(JAW, 0, 0, 1, 5, 2.12, 30, 2.42, 8, 3.22, 3, 4.02, 0).key(CREST, 0, 0, 1, 0.9, 2.32, -0.3, 3.42, 0).key(TAIL_PITCH, 0, 0, 1.92, -8, 2.32, 10, 3.22, 0)
		.key(BREATH, 0, 0, 1, 1.8, 2.28, -0.5, 3.12, 2, 4.32, 0.3).key(INTENT, 0, 0, 0.4, 0.7, 2.82, 0.9, 3.92, 0).key(GO_AHEAD, 0, 0, 2.02, 0, 2.28, 3.2, 2.62, 3.8, 4.32, 3.8)
		.key(HEAD_ROLL, 0, 0, 1.02, 0, 1.2, 10, 1.84, 9, 2.08, 0, 4.33, 0);
	/** 側躍: off the ground with both feet of the one side, and down again over there. There is nothing in that but its legs. */
	public static final Clip HOP_LEFT = new Clip("hop_left", 1.45F, false)
		.key(HEAVE, 0, 0, 0.18, -0.9, 0.38, -0.2, 0.7, -1.1, 1.3, 0).key(SWAY, 0, 0, 0.18, -0.7, 0.42, 0.7, 0.74, 0.8, 1.35, 0)
		.key(CHEST_ROLL, 0, 0, 0.2, -9, 0.46, 12, 0.8, 5, 1.35, 0).key(PELVIS_ROLL, 0, 0, 0.2, -6, 0.46, 10, 0.8, 4, 1.35, 0).key(CHEST_YAW, 0, 0, 0.3, -9, 0.66, -13, 1.3, 0)
		.key(PELVIS_YAW, 0, 0, 0.3, 8, 0.66, 10, 1.3, 0).key(HEAD_Y, 0, 0, 0.3, -0.6, 0.7, -1.3, 1.35, 0).key(HEAD_X, 0, 0, 0.3, -1, 0.7, -1.4, 1.3, 0)
		.key(LIFT_LEFT, 0, 0, 0.2, -6, 0.5, 9, 0.85, -3, 1.35, 0).key(LIFT_RIGHT, 0, 0, 0.2, -6, 0.45, 9, 0.85, -3, 1.35, 0).key(CREST, 0, 0, 0.34, 0.6, 0.8, 0.1, 1.4, 0)
		.key(TAIL_YAW, 0, 0, 0.38, -24, 0.84, 13, 1.4, 0).key(INTENT, 0, 0, 0.2, 0.3, 0.9, 0.3, 1.4, 0).key(GO_UP, 0, 0, 0.24, 0, 0.44, 0.7, 0.66, 0, 1.45, 0).hit(GO_UP, .66)
		.key(GO_LEFT, 0, 0, 0.16, -0.1, 0.44, 4.6, 0.68, 9, 0.95, 10.4, 1.45, 10.4);
	public static final Clip HOP_RIGHT = HOP_LEFT.mirror("hop_right");
	/** 連扒: the one forefoot across them, and the other on the heels of that. It is for whoever has come in under its blades. */
	public static final Clip RAKE_LEFT = new Clip("rake_left", 3.3F, false)
		.key(SWAY, 0, 0, 0.583, -0.7, 0.88, 0, 1.08, 0.7, 1.22, 0.8, 1.46, -0.1, 2.2, 0).key(SURGE, 0, 0, 0.583, -0.8, 0.9, 0.8, 1.13, 0.1, 1.22, -0.3, 1.46, 1.1, 2.1, 0.5, 3, 0)
		.key(RISE, 0, 0, 0.583, 0.6, 0.9, -0.5, 1.13, 0.3, 1.22, 0.7, 1.48, -0.7, 2.2, -0.4, 3, 0)
		.key(CHEST_YAW, 0, 0, 0.607, 19, 0.92, -18, 1.1, -19, 1.24, -22, 1.5, 19, 2.1, 8, 3, 0).key(CHEST_ROLL, 0, 0, 0.607, 11, 0.92, -9, 1.1, -11, 1.24, -13, 1.5, 9, 2.2, 3, 3, 0)
		.key(CHEST_PITCH, 0, 0, 0.607, -7, 0.92, 7, 1.13, -3, 1.24, -9, 1.5, 9, 2.2, 4, 3, 0).key(PELVIS_YAW, 0, 0, 0.56, 7, 0.88, -8, 1.13, -7, 1.24, -8, 1.48, 8, 2.2, 0)
		.key(HEAD_X, 0, 0, 0.607, -1.4, 0.94, 0.9, 1.13, 1.4, 1.26, 1.5, 1.54, -1, 2.3, 0)
		.key(HEAD_Y, 0, 0, 0.607, 0.14, 0.94, -1.05, 1.13, -0.21, 1.24, 0.21, 1.52, -1.19, 2.2, -0.63, 3.1, 0)
		.key(HEAD_Z, 0, 0, 0.607, -1.12, 0.94, -0.32, 1.24, -1.2, 1.54, -0.32, 2.6, 0).key(HEAD_ROLL, 0, 0, 0.607, -12, 0.92, 10, 1.13, 12, 1.24, 14, 1.52, -11, 2.3, 0)
		.key(JAW, 0, 0, 0.583, 6, 0.86, 20, 1.08, 3, 1.21, 6, 1.44, 24, 2, 4, 2.6, 10, 3.1, 0)
		.key(LEFT_FORE_X, 0, 0, 0.257, 0, 0.607, 2.6, 0.72, 2.2, 0.86, -0.4, 0.98, -2.7, 1.05, -1.2, 3.3, -1.2)
		.key(LEFT_FORE_Y, 0, 0, 0.257, 0, 0.583, 3.2, 0.71, 2.8, 0.86, 1.1, 0.98, 0.8, 1.05, 0).hit(LEFT_FORE_Y, 1.05)
		.key(LEFT_FORE_Z, 0, 0, 0.257, 0, 0.607, 0.8, 0.73, 2.6, 0.86, 4, 0.98, 3.2, 1.05, 1.6, 3.3, 1.6).key(LEFT_FORE_HELD, 0, 0, 0.233, 0, 0.385, 1, 2.2, 1, 2.35, 0)
		.key(RIGHT_FORE_X, 0, 0, 1.06, 0, 1.22, -2.7, 1.32, -2.2, 1.46, 0.4, 1.58, 2.8, 1.72, 1.2, 3.3, 1.2)
		.key(RIGHT_FORE_Y, 0, 0, 1.06, 0, 1.19, 3.4, 1.3, 3.1, 1.46, 1.1, 1.58, 0.8, 1.72, 0).hit(RIGHT_FORE_Y, 1.72)
		.key(RIGHT_FORE_Z, 0, 0, 1.06, 0, 1.22, 0.8, 1.33, 2.7, 1.46, 4.2, 1.58, 3.4, 1.72, 1.8, 3.3, 1.8).key(RIGHT_FORE_HELD, 0, 0, 1.05, 0, 1.1, 1, 2.4, 1, 2.55, 0)
		.key(TAIL_YAW, 0, 0, 0.607, 18, 0.98, -20, 1.24, -22, 1.6, 20, 2.4, 0).key(BREATH, 0, 0, 1.13, -0.6, 1.7, 0, 2.1, 1.6, 3.2, 0.3).key(INTENT, 0, 0, 0.35, 0.7, 1.8, 0.9, 2.9, 0)
		.key(GO_AHEAD, 0, 0, 0.49, 0, 0.94, 2.5, 1.08, 2.9, 1.22, 2.9, 1.58, 5.8, 1.9, 6.3, 3.3, 6.3).key(LIFT_LEFT, 0, 0, 0.6, 9, 0.95, -7, 1.25, 6, 1.6, -4, 2.4, 0)
		.key(LIFT_RIGHT, 0, 0, 0.6, 9, 0.95, -4, 1.25, 9, 1.55, -7, 2.4, 0).key(CREST, 0, 0, 0.55, 0.5, 1.5, -0.4, 2.4, 0);
	public static final Clip RAKE_RIGHT = RAKE_LEFT.mirror("rake_right");

	private StarGround() {
	}
}
