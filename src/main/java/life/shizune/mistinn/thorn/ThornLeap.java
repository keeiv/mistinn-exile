package life.shizune.mistinn.thorn;

import static life.shizune.mistinn.living.Channel.BREATH;
import static life.shizune.mistinn.living.Channel.CHEST_PITCH;
import static life.shizune.mistinn.living.Channel.CHEST_ROLL;
import static life.shizune.mistinn.living.Channel.CHEST_YAW;
import static life.shizune.mistinn.living.Channel.CURL_YAW;
import static life.shizune.mistinn.living.Channel.GO_AHEAD;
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
import static life.shizune.mistinn.living.Channel.LEFT_FORE_LOOSE;
import static life.shizune.mistinn.living.Channel.LEFT_FORE_Z;
import static life.shizune.mistinn.living.Channel.LEFT_HIND_LOOSE;
import static life.shizune.mistinn.living.Channel.LEFT_HIND_Z;
import static life.shizune.mistinn.living.Channel.LIDS;
import static life.shizune.mistinn.living.Channel.PELVIS_PITCH;
import static life.shizune.mistinn.living.Channel.PELVIS_ROLL;
import static life.shizune.mistinn.living.Channel.PELVIS_YAW;
import static life.shizune.mistinn.living.Channel.RIGHT_FORE_HELD;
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
import static life.shizune.mistinn.thorn.ThornDress.BRISTLE;
import static life.shizune.mistinn.thorn.ThornDress.OPEN_LEFT;
import static life.shizune.mistinn.thorn.ThornDress.OPEN_RIGHT;
import static life.shizune.mistinn.thorn.ThornDress.SNARL;

import life.shizune.mistinn.living.Clip;

/**
 * How the thorncrown comes, how it goes, and what it does where nothing without wings has any business: it goes up by its
 * hocks alone, holds itself there a moment on the spread of its crown, and picks where it comes down.
 */
public final class ThornLeap {
	/** 躍空: straight up from where it stands, and hung there. What is up there with it is what it went for. */
	public static final Clip SOAR = new Clip("soar", 2.5F, false)
		.key(HEAVE, 0, 0, 0.4, -1.0, 0.85, -1.8, 1.05, 0.4, 2.4, 0).key(SIT, 0, 0, 0.85, 0.6, 1.05, 0, 2.5, 0).key(CHEST_PITCH, 0, 0, 0.85, 4, 1.1, -28, 1.8, -12, 2.5, 0)
		.key(PELVIS_PITCH, 0, 0, 0.85, 0, 1.1, -22, 2.0, -4, 2.5, 0)
		.key(HEAD_Y, 0, 0, 0.85, -0.6, 1.1, 1.4, 2.4, 0.6).key(HEAD_PITCH, 0, 0, 0.6, -20, 0.85, -30, 1.2, -14, 1.9, 22, 2.5, 24).key(JAW, 0, 0, 0.85, 4, 1.3, 38, 1.9, 10, 2.5, 6)
		.key(SNARL, 0, 0, 0.6, 1, 2.5, 1)
		.key(OPEN_LEFT, 0, 0, 0.85, -0.12, 1.2, 0.4, 1.8, 1.15, 2.5, 1.15).key(OPEN_RIGHT, 0, 0, 0.85, -0.12, 1.2, 0.4, 1.8, 1.15, 2.5, 1.15).key(BRISTLE, 0, 0, 0.85, 0, 1.8, 1.1, 2.5, 1.1)
		.key(TAIL_PITCH, 0, 0, 0.85, 8, 1.1, -26, 1.9, 4, 2.5, 6).key(BREATH, 0, 0, 0.7, 1.6, 2.5, 0).key(INTENT, 0, 0, 0.5, 0.7, 1.4, 1, 2.5, 1)
		.key(GO_UP, 0, 0, 0.94, 0, 1.2, 7.5, 1.6, 15.0, 2.0, 17.6, 2.5, 18.2).key(GO_AHEAD, 0, 0, 0.94, 0, 2.0, 3.0, 2.5, 3.6);

	/** 俯落: the crown shut, both arms ahead, and down on the place it has picked. Falls from wherever it is. */
	public static final Clip STOOP = new Clip("stoop", 3.6F, false)
		.key(CHEST_PITCH, 0, 0, 0.3, 22, 0.66, 34, 0.86, 5, 1.4, -2, 2.8, 0).key(PELVIS_PITCH, 0, 0, 0.3, 18, 0.66, 28, 0.9, 2, 2.0, 0).key(HEAVE, 0, 0, 0.8, 0, 0.92, -0.6, 1.6, -0.5, 3.0, 0)
		.key(RISE, 0, 0, 0.8, 0, 0.94, -0.2, 1.8, -0.1, 3.0, 0).key(SURGE, 0, 0, 0.9, 0.6, 2.0, 0.4, 3.2, 0)
		.key(HEAD_Y, 0, 0.6, 0.6, 1.0, 1.0, 0.7, 2.0, 0.2, 3.2, 0).key(HEAD_PITCH, 0, 24, 0.7, -2, 1.0, 2, 2.4, 10, 3.4, 0).key(JAW, 0, 6, 0.5, 42, 0.92, 30, 1.3, 6, 2.0, 14, 3.0, 0)
		.key(SNARL, 0, 1, 2.2, 1, 3.2, 0)
		.key(OPEN_LEFT, 0, 1.15, 0.3, 0.2, 0.7, -0.1, 1.0, 0.7, 1.8, 0.3, 3.2, 0).key(OPEN_RIGHT, 0, 1.15, 0.3, 0.2, 0.7, -0.1, 1.0, 0.7, 1.8, 0.3, 3.2, 0)
		.key(BRISTLE, 0, 1.1, 0.9, 1.0, 1.4, 0.2, 3.0, 0)
		.key(LEFT_FORE_Z, 0, 0, 0.5, 1.4, 0.86, 2.2, 2.0, 2.2, 2.5, 0.6, 3.6, 0.6).key(RIGHT_FORE_Z, 0, 0, 0.5, 1.4, 0.86, 2.0, 2.2, 2.0, 2.7, 0.6, 3.6, 0.6)
		.key(LEFT_FORE_HELD, 0, 0, 0.7, 0, 0.82, 1, 2.6, 1, 2.75, 0).key(RIGHT_FORE_HELD, 0, 0, 0.7, 0, 0.82, 1, 2.8, 1, 2.95, 0)
		.key(TAIL_PITCH, 0, 6, 0.5, 30, 0.95, 4, 2.0, 0).key(LIDS, 0, 0, 0.84, 0, 0.92, 1, 1.4, 0.2, 2.6, 0).key(BREATH, 0, 0, 1.4, 1.8, 3.4, 0.4).key(INTENT, 0, 1, 1.4, 1, 2.8, 0)
		.key(GO_UP, 0, 0, 0.2, 0.2, 0.5, -3.0, 0.88, -8.0, 3.6, -8.0).hit(GO_UP, 0.88).key(GO_AHEAD, 0, 0, 0.3, 1.0, 0.88, 9.0, 1.2, 9.8, 3.6, 9.8);

	/** 走: it has what it came for. One look back, and over the ridge. */
	public static final Clip WITHDRAW = new Clip("withdraw", 4.6F, false)
		.key(HEAD_YAW, 0, 0, 0.6, 60, 1.6, 62, 2.2, 0, 4.6, 0).key(HEAD_X, 0, 0, 0.6, 1.8, 1.6, 1.9, 2.2, 0, 4.6, 0).key(HEAD_Y, 0, 0, 0.7, 0.8, 1.7, 0.8, 2.3, -0.5, 2.7, 0.8, 4.6, 0.4)
		.key(HEAVE, 0, 0, 1.7, 0, 2.2, -1.7, 2.45, 0.4, 4.6, 0).key(SIT, 0, 0, 1.7, 0, 2.2, 0.55, 2.45, 0, 4.6, 0).key(CHEST_PITCH, 0, 0, 2.2, 4, 2.5, -26, 3.4, -10, 4.6, 0)
		.key(PELVIS_PITCH, 0, 0, 2.2, 0, 2.5, -20, 3.4, 0, 4.6, 6)
		.key(LIDS, 0, 0, 1.0, 0, 1.2, 0.8, 1.4, 0, 4.6, 0).key(OPEN_LEFT, 0, 0, 2.2, -0.12, 2.6, 0.5, 3.2, 1.0, 4.6, 0.6).key(OPEN_RIGHT, 0, 0, 2.2, -0.12, 2.6, 0.5, 3.2, 1.0, 4.6, 0.6)
		.key(TAIL_PITCH, 0, 0, 2.2, 8, 2.5, -24, 3.4, 6, 4.6, 14).key(JAW, 0, 0, 0.9, 0, 1.2, 7, 1.7, 0, 4.6, 0).key(SNARL, 0, 0, 1.0, 0.8, 1.8, 0.2, 4.6, 0).key(INTENT, 0, 0, 0.3, 1, 4.6, 1)
		.key(GO_UP, 0, 0, 2.3, 0, 2.7, 9.0, 3.2, 17.0, 3.8, 24.0, 4.6, 30.0).key(GO_AHEAD, 0, 0, 2.3, 0, 2.7, 5.0, 3.6, 26.0, 4.6, 52.0);

	/** 水中: borne up by the water, its arms laid along its sides, and driven by its back and its tail. Once round. */
	public static final Clip SWIM = new Clip("swim", 1.8F, true)
		.key(PELVIS_YAW, 0, 9, 0.9, -9, 1.8, 9).key(CHEST_YAW, 0, -5, 0.9, 5, 1.8, -5).key(TAIL_YAW, 0, -20, 0.45, 0, 0.9, 20, 1.35, 0, 1.8, -20)
		.key(CURL_YAW, 0, 0, 0.45, 5, 0.9, 0, 1.35, -5, 1.8, 0).key(TAIL_HELD, 0, 0.35, 1.8, 0.35)
		.key(SWAY, 0, 0.35, 0.9, -0.35, 1.8, 0.35).key(CHEST_ROLL, 0, 5, 0.9, -5, 1.8, 5).key(PELVIS_ROLL, 0, -4, 0.9, 4, 1.8, -4).key(HEAD_YAW, 0, 4, 0.9, -4, 1.8, 4)
		.key(LEFT_FORE_LOOSE, 0, 1, 1.8, 1).key(RIGHT_FORE_LOOSE, 0, 1, 1.8, 1).key(LEFT_HIND_LOOSE, 0, 1, 1.8, 1).key(RIGHT_HIND_LOOSE, 0, 1, 1.8, 1)
		.key(LEFT_FORE_Z, 0, -1.2, 0.5, 0.9, 1.0, -1.4, 1.8, -1.2).key(RIGHT_FORE_Z, 0, -1.4, 0.9, -1.2, 1.4, 0.9, 1.8, -1.4).key(LEFT_HIND_Z, 0, -0.4, 0.9, 0.6, 1.8, -0.4)
		.key(RIGHT_HIND_Z, 0, 0.6, 0.9, -0.4, 1.8, 0.6)
		.key(OPEN_LEFT, 0, -0.14, 1.8, -0.14).key(OPEN_RIGHT, 0, -0.14, 1.8, -0.14);

	/** 竄: out of the water, or through it, jaws first, at whoever is on the edge. */
	public static final Clip LUNGE = new Clip("lunge", 2.6F, false)
		.key(HEAD_Z, 0, 0, 0.55, -1.6, 0.86, 1.0, 1.3, 0.8, 2.4, 0).key(HEAD_PITCH, 0, 0, 0.55, 10, 0.86, -6, 1.3, 16, 2.4, 0).key(HEAD_ROLL, 0, 0, 0.9, 0, 1.1, 20, 1.35, -20, 1.6, 14, 2.0, 0)
		.key(HEAD_AIM, 0, 0, 0.6, 0, 0.86, 0.7, 1.1, 0.5, 1.6, 0)
		.key(CHEST_PITCH, 0, 0, 0.55, 6, 0.86, -14, 1.4, 5, 2.4, 0).key(PELVIS_PITCH, 0, 0, 0.55, 4, 0.86, -8, 1.6, 0).key(JAW, 0, 0, 0.4, 10, 0.72, 48, 0.84, 46, 0.93, 1, 1.6, 0)
		.key(SNARL, 0, 0, 0.4, 1, 1.8, 0.6, 2.5, 0)
		.key(TAIL_YAW, 0, 0, 0.3, 24, 0.55, -26, 0.8, 22, 1.1, -10, 1.8, 0).key(TAIL_HELD, 0, 0, 0.3, 0.4, 1.0, 0.4, 1.8, 0).key(LEFT_FORE_LOOSE, 0, 1, 2.6, 1).key(RIGHT_FORE_LOOSE, 0, 1, 2.6, 1)
		.key(LEFT_HIND_LOOSE, 0, 1, 2.6, 1).key(RIGHT_HIND_LOOSE, 0, 1, 2.6, 1)
		.key(LEFT_FORE_Z, 0, -1.2, 0.86, 1.4, 1.6, -0.6, 2.6, -1.2).key(RIGHT_FORE_Z, 0, -1.2, 0.86, 1.4, 1.6, -0.6, 2.6, -1.2).key(OPEN_LEFT, 0, -0.14, 0.86, 0.3, 2.6, -0.14)
		.key(OPEN_RIGHT, 0, -0.14, 0.86, 0.3, 2.6, -0.14).key(INTENT, 0, 0, 0.4, 1, 1.6, 1, 2.4, 0)
		.key(GO_UP, 0, 0, 0.55, -0.6, 0.9, 1.9, 1.3, 1.2, 1.8, 0, 2.6, 0).key(GO_AHEAD, 0, 0, 0.5, -0.8, 0.9, 6.5, 1.3, 8.8, 2.6, 9.6);

	private ThornLeap() {
	}
}
