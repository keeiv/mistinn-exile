package life.shizune.mistinn.thorn;

import static life.shizune.mistinn.living.Channel.BREATH;
import static life.shizune.mistinn.living.Channel.CHEST_PITCH;
import static life.shizune.mistinn.living.Channel.CHEST_ROLL;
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
import static life.shizune.mistinn.living.Channel.LIDS;
import static life.shizune.mistinn.living.Channel.PELVIS_ROLL;
import static life.shizune.mistinn.living.Channel.RISE;
import static life.shizune.mistinn.living.Channel.SIT;
import static life.shizune.mistinn.living.Channel.SURGE;
import static life.shizune.mistinn.living.Channel.SWAY;
import static life.shizune.mistinn.living.Channel.TAIL_PITCH;
import static life.shizune.mistinn.living.Channel.TAIL_YAW;
import static life.shizune.mistinn.thorn.ThornDress.BRISTLE;
import static life.shizune.mistinn.thorn.ThornDress.CLOSE_LEFT;
import static life.shizune.mistinn.thorn.ThornDress.CLOSE_RIGHT;
import static life.shizune.mistinn.thorn.ThornDress.OPEN_LEFT;
import static life.shizune.mistinn.thorn.ThornDress.OPEN_RIGHT;
import static life.shizune.mistinn.thorn.ThornDress.SNARL;

import life.shizune.mistinn.living.Clip;

/**
 * What the thorncrown does that strikes nobody, or not at once: how it buries what it has killed, how it calls, how its
 * thorns are put up and called home, and how it lets somebody know that it is not in any hurry.
 */
public final class ThornRites {
	/** 守: it stands over somebody with its head down and the crown shut, and breathes. Once round. */
	public static final Clip MOURN = new Clip("mourn", 9.0F, true)
		.key(HEAD_Y, 0, -1.0, 4.5, -1.15, 9.0, -1.0).key(HEAD_Z, 0, -1.2, 9.0, -1.2).key(HEAD_PITCH, 0, 26, 3.0, 28, 6.0, 25, 9.0, 26)
		.key(HEAVE, 0, -0.35, 4.5, -0.45, 9.0, -0.35).key(CHEST_PITCH, 0, 3, 9.0, 3)
		.key(OPEN_LEFT, 0, -0.13, 9.0, -0.13).key(OPEN_RIGHT, 0, -0.13, 9.0, -0.13).key(BRISTLE, 0, -0.25, 9.0, -0.25)
		.key(LIDS, 0, 0.8, 2.6, 0.8, 3.0, 1, 3.4, 0.8, 9.0, 0.8).key(BREATH, 0, 0.5, 4.5, 0.9, 9.0, 0.5).key(TAIL_PITCH, 0, 4, 9.0, 4)
		.key(INTENT, 0, 1, 9.0, 1);

	/** 抬頭: it has heard. The eyes first, then the head, then the shoulders, and the crown last of all, and wide. */
	public static final Clip RISE_UP = new Clip("rise_up", 5.6F, false)
		.key(HEAD_Y, 0, -1.0, 1.0, -1.0, 2.2, 0.2, 3.2, 1.3, 4.4, 1.2, 5.5, 0).key(HEAD_Z, 0, -1.2, 1.0, -1.2, 2.6, -0.8, 5.4, 0)
		.key(HEAD_PITCH, 0, 26, 1.0, 26, 2.2, 6, 3.2, -4, 5.0, 0).key(HEAVE, 0, -0.35, 1.4, -0.4, 3.2, 0.0, 4.6, 0.0, 5.5, 0)
		.key(RISE, 0, 0, 1.4, -0.1, 3.0, 0.2, 4.6, 0.15, 5.5, 0).key(CHEST_PITCH, 0, 3, 1.4, 3, 3.0, -7, 4.6, -3, 5.5, 0)
		.key(LIDS, 0, 0.8, 0.5, 0.8, 0.64, 0, 1.5, 0, 1.62, 1, 1.76, 0, 5.6, 0)
		.key(OPEN_LEFT, 0, -0.13, 2.0, -0.13, 2.9, 0.4, 3.8, 1.05, 4.8, 0.95, 5.6, 0).key(OPEN_RIGHT, 0, -0.13, 2.3, -0.13, 3.1, 0.4, 4.0, 1.05, 4.8, 0.95, 5.6, 0)
		.key(BRISTLE, 0, -0.25, 1.8, -0.25, 3.2, 0.7, 4.6, 0.8, 5.6, 0).key(SNARL, 0, 0, 2.6, 0, 3.4, 0.8, 5.0, 0.4, 5.6, 0)
		.key(JAW, 0, 0, 3.0, 0, 3.8, 9, 4.8, 5, 5.5, 0).key(TAIL_YAW, 0, 0, 2.4, 0, 3.2, 10, 4.2, -10, 5.2, 0)
		.key(BREATH, 0, 0.5, 2.2, 2.0, 3.6, 0, 4.4, 1.0, 5.6, 0).key(INTENT, 0, 1, 1.4, 0.6, 2.2, 0, 5.6, 0);

	/** 吼: the arms driven in, the breath taken, and the whole crown thrown up with what comes out. */
	public static final Clip ROAR = new Clip("roar", 4.8F, false)
		.key(HEAVE, 0, 0, 0.7, -0.6, 1.2, 0.1, 3.0, 0, 4.4, 0).key(SURGE, 0, 0, 0.7, -0.9, 1.25, 0.8, 3.0, 0.6, 4.4, 0)
		.key(RISE, 0, 0, 0.7, -0.5, 1.25, 0.4, 3.0, 0.2, 4.4, 0).key(CHEST_PITCH, 0, 0, 0.7, 6, 1.25, -9, 3.0, -7, 4.4, 0)
		.key(HEAD_Y, 0, 0, 0.7, -0.8, 1.25, 1.5, 2.2, 1.2, 3.1, 1.4, 4.4, 0).key(HEAD_Z, 0, 0, 0.7, -1.6, 1.25, 0.4, 3.1, 0.2, 4.4, 0)
		.key(HEAD_PITCH, 0, 0, 0.7, 18, 1.25, -22, 2.2, -14, 3.1, -18, 4.2, 0)
		.key(HEAD_YAW, 0, 0, 1.3, 0, 1.8, 11, 2.4, -11, 3.0, 5, 3.8, 0)
		.key(HEAD_ROLL, 0, 0, 1.4, 0, 1.5, 3, 1.6, -3, 1.7, 3, 1.8, -3, 1.9, 3, 2.0, -3, 2.1, 3, 2.2, -3, 2.3, 3, 2.4, -3, 2.5, 2, 2.6, -2, 2.8, 0)
		.key(JAW, 0, 0, 0.8, 4, 1.12, 20, 1.3, 47, 2.9, 44, 3.4, 10, 4.2, 0).key(SNARL, 0, 0, 0.6, 1, 3.6, 1, 4.6, 0)
		.key(OPEN_LEFT, 0, 0, 0.7, -0.1, 1.35, 1.1, 3.0, 1.0, 4.5, 0).key(OPEN_RIGHT, 0, 0, 0.7, -0.1, 1.35, 1.1, 3.0, 1.0, 4.5, 0)
		.key(BRISTLE, 0, 0, 0.7, 0, 1.4, 1.2, 3.0, 1.0, 4.5, 0).key(TAIL_PITCH, 0, 0, 0.7, 6, 1.4, -8, 3.0, -4, 4.3, 0)
		.key(BREATH, 0, 0, 0.9, 3.2, 3.2, -0.6, 3.9, 1.6, 4.8, 0.4).key(LIDS, 0, 0, 1.3, 0.3, 3.0, 0.4, 3.6, 0)
		.key(LEFT_FORE_Y, 0, 0, 0.3, 0, 0.52, 0.8, 0.74, 0).hit(LEFT_FORE_Y, 0.74).key(LEFT_FORE_X, 0, 0, 0.3, 0, 0.74, 0.5, 4.8, 0.5).key(LEFT_FORE_HELD, 0, 0, 0.27, 0, 0.36, 1, 3.4, 1, 3.6, 0)
		.key(INTENT, 0, 0, 0.5, 0.7, 1.3, 0.8, 3.2, 0.6, 4.4, 0);

	/** 豎棘: shaken from the neck to the club as a dog shakes off water, and every thorn left standing after it. */
	public static final Clip BRISTLES = new Clip("bristles", 2.94F, false)
		.key(HEAVE, 0, 0, 0.83, -0.5, 1.33, 0.1, 2.73, 0).key(HEAD_Y, 0, 0, 0.83, -0.8, 1.43, 0.5, 2.73, 0).key(HEAD_PITCH, 0, 0, 0.83, 16, 1.43, -6, 2.63, 0)
		.key(HEAD_ROLL, 0, 0, 0.78, 0, 0.91, 13, 1.07, -13, 1.23, 10, 1.38, -6, 1.53, 0)
		.key(CHEST_ROLL, 0, 0, 0.85, 0, 0.99, 8, 1.15, -9, 1.31, 7, 1.47, -4, 1.63, 0).key(PELVIS_ROLL, 0, 0, 0.95, 0, 1.1, 8, 1.26, -9, 1.42, 7, 1.59, -3, 1.78, 0)
		.key(TAIL_YAW, 0, 0, 1.05, 0, 1.21, 13, 1.37, -14, 1.53, 10, 1.73, -4, 2.03, 0)
		.key(BRISTLE, 0, 0, 0.78, -0.2, 1.23, 1.0, 1.63, 1.3, 2.33, 0.7, 2.93, 0)
		.key(OPEN_LEFT, 0, 0, 0.83, -0.1, 1.13, 0.5, 1.33, 0.2, 1.63, 0.7, 2.73, 0).key(OPEN_RIGHT, 0, 0, 0.83, -0.1, 1.03, 0.4, 1.23, 0.6, 1.43, 0.3, 1.73, 0.7, 2.73, 0)
		.key(JAW, 0, 0, 1.13, 4, 1.53, 14, 2.13, 0).key(SNARL, 0, 0, 0.83, 0.7, 2.13, 0.6, 2.73, 0).key(BREATH, 0, 0, 0.83, 1.4, 1.53, 0, 2.73, 0).key(INTENT, 0, 0, 0.69, 0.4, 1.53, 0.3, 2.53, 0);

	/** 收棘: the crown opened like two hands, held out, and drawn in; whatever it left in the ground comes home the short way. */
	public static final Clip RECALL = new Clip("recall", 3.8F, false)
		.key(OPEN_LEFT, 0, 0, 0.5, 0.7, 1.0, 1.1, 1.5, 1.15, 1.9, 0.2, 2.6, 0.1, 3.6, 0).key(OPEN_RIGHT, 0, 0, 0.5, 0.7, 1.0, 1.1, 1.5, 1.15, 1.9, 0.2, 2.6, 0.1, 3.6, 0)
		.key(CLOSE_LEFT, 0, 0, 1.0, 0.35, 1.5, 0.42, 1.95, 0.05, 2.8, 0).key(CLOSE_RIGHT, 0, 0, 1.0, 0.35, 1.5, 0.42, 1.95, 0.05, 2.8, 0)
		.key(HEAVE, 0, 0, 0.8, -0.3, 1.5, -0.5, 1.95, 0.2, 3.2, 0).key(SURGE, 0, 0, 0.9, 0.5, 1.5, 0.6, 1.95, -0.7, 3.2, 0)
		.key(CHEST_PITCH, 0, 0, 0.9, 5, 1.5, 6, 1.95, -8, 3.2, 0).key(HEAD_Y, 0, 0, 0.9, -0.6, 1.5, -0.7, 2.0, 0.9, 3.4, 0)
		.key(HEAD_PITCH, 0, 0, 0.9, 12, 1.5, 14, 2.0, -12, 3.2, 0).key(BRISTLE, 0, 0, 0.9, 0.6, 1.5, 0.7, 2.0, 1.3, 2.8, 0.5, 3.7, 0)
		.key(JAW, 0, 0, 1.2, 6, 1.9, 24, 2.6, 4, 3.4, 0).key(SNARL, 0, 0, 0.7, 0.6, 2.4, 0.8, 3.4, 0).key(TAIL_PITCH, 0, 0, 1.4, -4, 2.0, 8, 3.0, 0)
		.key(BREATH, 0, 0, 1.4, 1.8, 2.1, 0, 3.6, 0).key(INTENT, 0, 0, 0.5, 0.4, 2.2, 0.6, 3.2, 0);

	/** 插棘: one paw to its own shoulder, a thorn broken off there, and set in the ground beside them. It takes its time over it. */
	public static final Clip PLANT = new Clip("plant", 5.4F, false)
		.key(SWAY, 0, 0, 0.8, -0.7, 3.4, -0.6, 4.4, 0).key(CHEST_ROLL, 0, 0, 0.9, 9, 1.7, 11, 2.9, -4, 3.6, -3, 4.6, 0)
		.key(HEAD_X, 0, 0, 0.9, 1.4, 1.7, 1.6, 2.6, 0.3, 4.4, 0).key(HEAD_YAW, 0, 0, 0.9, 42, 1.7, 48, 2.6, 6, 4.4, 0).key(HEAD_Y, 0, 0, 0.9, 0.2, 1.7, 0.3, 2.9, -1.1, 4.0, -1.1, 5.2, 0)
		.key(HEAD_PITCH, 0, 0, 1.6, 4, 2.9, 24, 4.0, 26, 5.2, 0)
		.key(LEFT_FORE_Y, 0, 0, 0.3, 0, 0.9, 3.0, 1.6, 4.4, 1.9, 4.2, 2.86, -0.1, 4.1, -0.1, 4.4, 0.6, 4.7, 0).hit(LEFT_FORE_Y, 2.86).hit(LEFT_FORE_Y, 4.7)
		.key(LEFT_FORE_Z, 0, 0, 0.3, 0, 1.6, -0.6, 2.86, 2.0, 4.1, 2.0, 4.7, 0, 5.4, 0).key(LEFT_FORE_X, 0, 0, 0.3, 0, 1.6, 0.6, 2.86, -0.7, 4.1, -0.7, 4.7, 0, 5.4, 0)
		.key(LEFT_FORE_LOOSE, 0, 0, 0.32, 0, 0.9, 1, 2.0, 1, 2.6, 0).key(LEFT_FORE_HELD, 0, 0, 0.27, 0, 0.45, 1, 4.8, 1, 4.95, 0)
		.key(OPEN_LEFT, 0, 0, 1.2, -0.1, 1.8, 0.15, 2.6, -0.1, 5.2, 0).key(OPEN_RIGHT, 0, 0, 1.2, -0.12, 5.2, 0)
		.key(LIDS, 0, 0, 2.9, 0, 3.3, 0.9, 4.1, 0.9, 4.5, 0).key(JAW, 0, 0, 1.6, 3, 1.75, 12, 2.0, 2, 3.0, 0).key(BREATH, 0, 0, 3.0, 0.5, 4.0, 1.2, 5.2, 0)
		.key(INTENT, 0, 0, 0.5, 0.8, 4.2, 1, 5.0, 0);

	/** 不急: down on its elbows and its haunches, one arm over the other, for as long as the show lasts. Once round. */
	public static final Clip WATCH = new Clip("watch", 12.0F, true)
		.key(HEAVE, 0, -2.6, 6.0, -2.66, 12.0, -2.6).key(KNEEL, 0, 0.72, 12.0, 0.72).key(SIT, 0, 0.72, 12.0, 0.72).key(CHEST_PITCH, 0, -3, 12.0, -3)
		.key(HEAD_Y, 0, 1.6, 4.0, 1.7, 8.0, 1.4, 12.0, 1.6).key(HEAD_ROLL, 0, 0, 2.6, 0, 3.4, 11, 5.6, 11, 6.4, 0, 12.0, 0)
		.key(OPEN_LEFT, 0, -0.08, 12.0, -0.08).key(OPEN_RIGHT, 0, -0.08, 12.0, -0.08)
		.key(TAIL_YAW, 0, 6, 2.0, 16, 3.0, 14, 6.0, -12, 7.2, -14, 9.0, -8, 12.0, 6).key(TAIL_PITCH, 0, -6, 12.0, -6)
		.key(LIDS, 0, 0.35, 5.0, 0.35, 5.2, 1, 5.5, 0.35, 12.0, 0.35).key(BREATH, 0, 0.2, 12.0, 0.2);

	/** 舔爪: it sees to a paw, with somebody else's fight going on in front of it. */
	public static final Clip LICK = new Clip("lick", 5.2F, false)
		.key(HEAVE, 0, -2.6, 5.2, -2.6).key(KNEEL, 0, 0.72, 5.2, 0.72).key(SIT, 0, 0.72, 5.2, 0.72).key(CHEST_PITCH, 0, -3, 5.2, -3)
		.key(HEAD_Y, 0, 1.6, 0.9, 0.4, 1.4, 0.7, 1.9, 0.35, 2.4, 0.7, 2.9, 0.35, 3.4, 0.7, 4.0, 0.5, 5.2, 1.6).key(HEAD_X, 0, 0, 0.9, 1.3, 4.0, 1.3, 5.0, 0)
		.key(HEAD_PITCH, 0, 0, 0.9, 30, 1.4, 14, 1.9, 32, 2.4, 14, 2.9, 32, 3.4, 14, 4.2, 8, 5.2, 0).key(HEAD_YAW, 0, 0, 0.9, 20, 4.0, 18, 5.0, 0).key(HEAD_ROLL, 0, 0, 0.9, 14, 4.0, 12, 5.0, 0)
		.key(JAW, 0, 0, 0.9, 15, 1.4, 9, 1.9, 16, 2.4, 9, 2.9, 16, 3.4, 9, 4.1, 0).key(LIDS, 0, 0.35, 0.9, 0.7, 4.0, 0.7, 4.6, 0.2, 5.2, 0.35)
		.key(OPEN_LEFT, 0, -0.08, 5.2, -0.08).key(OPEN_RIGHT, 0, -0.08, 5.2, -0.08).key(TAIL_PITCH, 0, -6, 5.2, -6).key(TAIL_YAW, 0, 6, 2.4, -10, 5.2, 6).key(INTENT, 0, 0, 0.7, 1, 3.8, 1, 4.6, 0);

	/** 打呵欠: right in the middle of it. */
	public static final Clip YAWN = new Clip("yawn", 4.4F, false)
		.key(HEAVE, 0, -2.6, 4.4, -2.6).key(KNEEL, 0, 0.72, 4.4, 0.72).key(SIT, 0, 0.72, 4.4, 0.72).key(CHEST_PITCH, 0, -3, 1.6, -7, 3.0, -4, 4.4, -3)
		.key(HEAD_Y, 0, 1.6, 1.5, 2.6, 2.6, 2.4, 4.4, 1.6).key(HEAD_PITCH, 0, 0, 1.4, -26, 2.5, -22, 3.4, 8, 4.4, 0).key(HEAD_ROLL, 0, 0, 1.6, -9, 2.6, 7, 4.0, 0)
		.key(JAW, 0, 0, 0.6, 8, 1.6, 48, 2.5, 46, 3.0, 2, 3.2, 7, 3.45, 0).key(SNARL, 0, 0, 1.5, 0.9, 2.5, 0.7, 3.2, 0).key(LIDS, 0, 0.35, 1.2, 1, 2.8, 1, 3.4, 0.35, 4.4, 0.35)
		.key(OPEN_LEFT, 0, -0.08, 1.7, 0.4, 3.0, -0.05, 4.4, -0.08).key(OPEN_RIGHT, 0, -0.08, 1.7, 0.4, 3.0, -0.05, 4.4, -0.08).key(TAIL_PITCH, 0, -6, 4.4, -6).key(TAIL_YAW, 0, 6, 4.4, 6)
		.key(BREATH, 0, 0.2, 1.5, 3.4, 3.0, -0.4, 4.4, 0.2).key(INTENT, 0, 0, 0.8, 0.8, 2.8, 0.7, 3.6, 0);

	private ThornRites() {
	}
}
