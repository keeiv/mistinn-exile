package life.shizune.mistinn.thorn;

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
import static life.shizune.mistinn.living.Channel.HEAD_YAW;
import static life.shizune.mistinn.living.Channel.HEAD_Z;
import static life.shizune.mistinn.living.Channel.HEAVE;
import static life.shizune.mistinn.living.Channel.INTENT;
import static life.shizune.mistinn.living.Channel.JAW;
import static life.shizune.mistinn.living.Channel.LEFT_FORE_HELD;
import static life.shizune.mistinn.living.Channel.LEFT_FORE_X;
import static life.shizune.mistinn.living.Channel.LEFT_FORE_Y;
import static life.shizune.mistinn.living.Channel.LEFT_FORE_Z;
import static life.shizune.mistinn.living.Channel.PELVIS_YAW;
import static life.shizune.mistinn.living.Channel.RIGHT_FORE_HELD;
import static life.shizune.mistinn.living.Channel.RIGHT_FORE_X;
import static life.shizune.mistinn.living.Channel.RIGHT_FORE_Y;
import static life.shizune.mistinn.living.Channel.RIGHT_FORE_Z;
import static life.shizune.mistinn.living.Channel.RISE;
import static life.shizune.mistinn.living.Channel.SURGE;
import static life.shizune.mistinn.living.Channel.SWAY;
import static life.shizune.mistinn.living.Channel.TAIL_YAW;
import static life.shizune.mistinn.thorn.ThornDress.OPEN_LEFT;
import static life.shizune.mistinn.thorn.ThornDress.OPEN_RIGHT;
import static life.shizune.mistinn.thorn.ThornDress.SNARL;

import life.shizune.mistinn.living.Clip;

/** What the thorncrown does to other great beasts, which it knows better than any hunter does: it takes hold where it hurts, and does not let go to look about. */
public final class ThornPrey {
	/** 叼甩: its jaws shut on the prey, the weight taken, and the prey thrown over its left shoulder at whoever is worth hitting with it. */
	public static final Clip SEIZE_LEFT = new Clip("seize_left", 4.2F, false)
		.key(HEAD_Z, 0, 0, 0.5, -1.7, 0.80, 1.0, 1.3, 0.2, 1.9, -0.4, 2.2, 0.2, 3.8, 0).key(HEAD_AIM, 0, 0, 0.5, 0, 0.80, 0.8, 1.0, 0.7, 1.4, 0, 4.2, 0)
		.key(HEAD_Y, 0, 0, 0.5, -0.5, 0.8, 0, 1.3, 0.9, 1.8, 1.7, 2.15, 0.3, 3.0, -0.4, 4.0, 0)
		.key(HEAD_X, 0, 0, 1.3, -1.2, 1.8, -1.6, 2.15, 2.0, 2.8, 1.2, 3.8, 0).key(HEAD_YAW, 0, 0, 1.3, -20, 1.8, -34, 2.15, 48, 2.8, 26, 3.8, 0)
		.key(HEAD_ROLL, 0, 0, 0.95, 14, 1.1, -14, 1.3, 8, 1.8, -20, 2.15, 24, 3.0, 0).key(HEAD_PITCH, 0, 0, 1.2, 8, 1.8, -20, 2.2, -4, 3.4, 0)
		.key(JAW, 0, 0, 0.35, 10, 0.66, 48, 0.76, 46, 0.86, 14, 1.9, 13, 2.1, 40, 2.6, 6, 3.4, 0).key(SNARL, 0, 0, 0.4, 1, 2.8, 1, 3.8, 0)
		.key(CHEST_YAW, 0, 0, 1.3, -10, 1.8, -17, 2.15, 21, 2.9, 10, 3.8, 0).key(CHEST_PITCH, 0, 0, 0.5, -4, 0.8, 6, 1.4, -6, 1.8, -10, 2.15, 6, 3.6, 0)
		.key(PELVIS_YAW, 0, 0, 1.6, 9, 2.1, -10, 3.4, 0).key(SURGE, 0, 0, 0.5, -0.8, 0.8, 0.8, 1.4, -0.4, 1.8, -0.8, 2.15, 0.5, 3.6, 0).key(SWAY, 0, 0, 1.6, -0.6, 2.1, 0.6, 3.4, 0)
		.key(HEAVE, 0, 0, 1.2, -0.6, 1.7, -0.7, 2.1, 0.1, 3.4, 0).key(OPEN_LEFT, 0, 0, 1.6, 0.3, 2.2, 0, 3.4, 0).key(OPEN_RIGHT, 0, 0, 1.6, 0.1, 2.2, 0.5, 3.4, 0)
		.key(TAIL_YAW, 0, 0, 1.6, 20, 2.15, -26, 3.0, 0).key(BREATH, 0, 0, 1.2, 1.4, 2.1, 0, 2.8, 1.6, 4.0, 0).key(INTENT, 0, 0, 0.3, 0.8, 2.4, 1, 3.6, 0)
		.key(GO_AHEAD, 0, 0, 0.45, -0.2, 0.86, 2.2, 1.2, 2.6, 4.2, 2.6);
	public static final Clip SEIZE_RIGHT = SEIZE_LEFT.mirror("seize_right");

	/** 按地連砸: one arm on its neck to hold it there, and the other, and the other again. */
	public static final Clip PIN = new Clip("pin", 4.6F, false)
		.key(RISE, 0, 0, 0.5, 0.4, 0.86, -0.4, 1.3, 0.4, 1.62, -0.6, 2.0, 0.4, 2.3, -0.6, 2.7, 0.5, 3.04, -0.7, 3.6, -0.3, 4.4, 0)
		.key(CHEST_ROLL, 0, 0, 0.5, 11, 0.86, -7, 1.3, -14, 1.62, 5, 2.0, -14, 2.3, 5, 2.7, -16, 3.04, 6, 4.2, 0)
		.key(CHEST_PITCH, 0, 0, 0.5, -7, 0.86, 7, 1.3, -6, 1.62, 9, 2.0, -6, 2.3, 9, 2.7, -9, 3.04, 12, 4.2, 0)
		.key(CHEST_YAW, 0, 0, 0.5, 8, 0.86, -8, 1.3, -11, 1.62, 7, 2.0, -11, 2.3, 7, 2.7, -13, 3.04, 9, 4.2, 0).key(SURGE, 0, 0, 0.5, -0.7, 0.86, 0.7, 2.7, 0.3, 3.04, 0.9, 4.2, 0)
		.key(LEFT_FORE_Y, 0, 0, 0.2, 0, 0.56, 2.6, 0.86, 0.5, 3.5, 0.5, 3.8, 0.9, 4.1, 0).hit(LEFT_FORE_Y, 0.86).key(LEFT_FORE_Z, 0, 0, 0.2, 0, 0.86, 2.7, 3.5, 2.7, 4.1, 0.6, 4.6, 0.6)
		.key(LEFT_FORE_X, 0, 0, 0.2, 0, 0.86, -1.1, 3.5, -1.1, 4.1, 0, 4.6, 0).key(LEFT_FORE_HELD, 0, 0, 0.17, 0, 0.3, 1, 4.2, 1, 4.35, 0)
		.key(RIGHT_FORE_Y, 0, 0, 0.96, 0, 1.36, 3.4, 1.62, 0.4, 2.02, 3.4, 2.3, 0.4, 2.76, 4.0, 3.04, 0.2, 3.8, 0.2, 4.0, 0.6, 4.25, 0).hit(RIGHT_FORE_Y, 1.62).hit(RIGHT_FORE_Y, 2.3)
		.hit(RIGHT_FORE_Y, 3.04).key(RIGHT_FORE_Z, 0, 0, 0.96, 0, 1.36, 0.6, 1.62, 2.6, 2.02, 1.0, 2.3, 2.6, 2.76, 0.6, 3.04, 2.8, 3.8, 2.8, 4.25, 0.6, 4.6, 0.6)
		.key(RIGHT_FORE_X, 0, 0, 1.62, 1.0, 3.8, 1.0, 4.25, 0, 4.6, 0).key(RIGHT_FORE_HELD, 0, 0, 0.93, 0, 1.06, 1, 4.35, 1, 4.5, 0)
		.key(HEAD_Y, 0, 0, 0.5, 0.4, 0.9, 0.3, 2.7, 0.6, 3.1, -0.3, 4.3, 0).key(JAW, 0, 0, 0.8, 14, 1.3, 8, 1.62, 26, 2.0, 8, 2.3, 28, 2.7, 10, 3.04, 42, 3.6, 8, 4.3, 0)
		.key(SNARL, 0, 0, 0.4, 1, 3.6, 1, 4.4, 0)
		.key(OPEN_RIGHT, 0, 0, 1.3, 0.4, 1.7, 0.1, 2.0, 0.4, 2.4, 0.1, 2.7, 0.6, 3.1, 0.1, 4.2, 0).key(TAIL_YAW, 0, 0, 1.3, -14, 1.7, 10, 2.0, -14, 2.4, 10, 2.7, -18, 3.1, 12, 4.2, 0)
		.key(BREATH, 0, 0, 3.0, 0, 3.6, 1.8, 4.5, 0).key(INTENT, 0, 0, 0.3, 1, 3.4, 1, 4.3, 0).key(GO_AHEAD, 0, 0, 0.5, 0, 0.9, 1.8, 4.6, 1.8);

	private ThornPrey() {
	}
}
