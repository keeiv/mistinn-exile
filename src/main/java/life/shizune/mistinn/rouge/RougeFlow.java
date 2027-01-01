package life.shizune.mistinn.rouge;

import static life.shizune.mistinn.living.Channel.BOW_Y;
import static life.shizune.mistinn.living.Channel.BREATH;
import static life.shizune.mistinn.living.Channel.CHEST_PITCH;
import static life.shizune.mistinn.living.Channel.CHEST_ROLL;
import static life.shizune.mistinn.living.Channel.CHEST_YAW;
import static life.shizune.mistinn.living.Channel.CURL_PITCH;
import static life.shizune.mistinn.living.Channel.CURL_YAW;
import static life.shizune.mistinn.living.Channel.GO_AHEAD;
import static life.shizune.mistinn.living.Channel.GO_LEFT;
import static life.shizune.mistinn.living.Channel.GO_TURN;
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
import static life.shizune.mistinn.living.Channel.LEFT_FORE_HELD;
import static life.shizune.mistinn.living.Channel.LEFT_FORE_LOOSE;
import static life.shizune.mistinn.living.Channel.LEFT_FORE_Y;
import static life.shizune.mistinn.living.Channel.LEFT_FORE_Z;
import static life.shizune.mistinn.living.Channel.LIDS;
import static life.shizune.mistinn.living.Channel.PELVIS_PITCH;
import static life.shizune.mistinn.living.Channel.PELVIS_ROLL;
import static life.shizune.mistinn.living.Channel.PELVIS_YAW;
import static life.shizune.mistinn.living.Channel.RIGHT_FORE_HELD;
import static life.shizune.mistinn.living.Channel.RIGHT_FORE_LOOSE;
import static life.shizune.mistinn.living.Channel.RIGHT_FORE_Y;
import static life.shizune.mistinn.living.Channel.RIGHT_FORE_Z;
import static life.shizune.mistinn.living.Channel.RISE;
import static life.shizune.mistinn.living.Channel.SIT;
import static life.shizune.mistinn.living.Channel.SURGE;
import static life.shizune.mistinn.living.Channel.SWAY;
import static life.shizune.mistinn.living.Channel.TAIL_HELD;
import static life.shizune.mistinn.living.Channel.TAIL_PITCH;
import static life.shizune.mistinn.living.Channel.TAIL_YAW;
import static life.shizune.mistinn.rouge.RougeDress.CREST;
import static life.shizune.mistinn.rouge.RougeDress.FANS;
import static life.shizune.mistinn.rouge.RougeDress.LIPS;
import static life.shizune.mistinn.rouge.RougeDress.SILKS;

import life.shizune.mistinn.living.Clip;

/** What the rougeveil does with all of its length. It is never straight for two steps together, and wherever its head has been the rest of it has still to go by. */
public final class RougeFlow {
	/** 繞身: past them, and round, and round behind; and they have thirty metres of it to step over before that is done. */
	public static final Clip COIL_LEFT = new Clip("coil_left", 4.2F, false)
		.key(HEAVE, 0, 0, 0.45, -0.8, 0.95, -1.3, 1.5, -1, 2.8, -1, 3.6, -0.3, 4.1, 0).key(SURGE, 0, 0, 0.5, -0.8, 0.98, -1.3, 1.3, 0.7, 2.8, 0.3, 3.8, 0)
		.key(SWAY, 0, 0, 0.6, -0.8, 1.3, 0.5, 2.6, 0.5, 3.4, 0).key(CHEST_YAW, 0, 0, 0.5, -9, 1, -11, 1.5, 15, 2.8, 15, 3.5, 4, 4, 0)
		.key(CHEST_ROLL, 0, 0, 0.5, -5, 1.3, 10, 2.7, 9, 3.5, 0).key(PELVIS_YAW, 0, 0, 1, 6, 1.6, -12, 2.8, -12, 3.6, 0)
		.key(HEAD_X, 0, 0, 0.5, -1.6, 1, -2.2, 1.5, 2.2, 2.8, 2.4, 3.6, 0).key(HEAD_YAW, 0, 0, 0.5, -14, 1, -18, 1.5, 34, 2.8, 38, 3.5, 8, 4, 0)
		.key(HEAD_Y, 0, 0, 0.6, -2.6, 1, -4.2, 1.5, -4.6, 2.8, -4.2, 3.5, -1.2, 4.1, 0).key(HEAD_Z, 0, 0, 0.6, -0.8, 1, -1.2, 1.4, 0.6, 2.8, 0.2, 4, 0)
		.key(JAW, 0, 0, 0.9, 4, 1.3, 18, 2.6, 14, 3.2, 3, 4, 0).key(LIPS, 0, 0, 0.4, 0.8, 3, 0.8, 4, 0).key(CREST, 0, 0, 0.6, -0.4, 1.4, -0.2, 2.8, 0.2, 3.8, 0)
		.key(SILKS, 0, 0, 0.8, 0.2, 1.5, 0.7, 2.8, 0.6, 3.7, 0).key(FANS, 0, 0, 1, 0.1, 1.6, 0.8, 2.9, 0.8, 3.7, 0)
		.key(TAIL_YAW, 0, 0, 0.6, 14, 1, 20, 1.5, -14, 2.1, -30, 2.8, -34, 3.4, -14, 4, 0).key(CURL_YAW, 0, 0, 1.4, 0, 2, -4, 2.9, -5, 3.6, 0)
		.key(TAIL_PITCH, 0, 0, 1, 4, 1.5, -6, 2.8, -6, 3.6, 0).key(TAIL_HELD, 0, 0, 1.2, 0.25, 2.9, 0.3, 3.7, 0).key(BREATH, 0, 0, 0.9, 1.6, 1.3, 0, 3, 0.2, 3.5, 1.6, 4.2, 0.3)
		.key(INTENT, 0, 0, 0.4, 0.8, 2.9, 0.9, 3.8, 0).key(GO_TURN, 0, 0, 1.05, 0, 1.5, 34, 2.1, 110, 2.7, 190, 3.1, 226, 3.5, 236, 4.2, 236)
		.key(GO_AHEAD, 0, 0, 0.5, -0.3, 1, -0.5, 1.25, 3, 1.6, 10, 2.1, 19, 2.6, 26, 3, 30, 3.5, 32, 4.2, 32).key(GO_LEFT, 0, 0, 0.9, 0, 1.4, -2.2, 2, -3, 4.2, -3);
	public static final Clip COIL_RIGHT = COIL_LEFT.mirror("coil_right");
	/** 九尾掃: a look over its shoulder, its tail opened as a fan is, and that taken right round. */
	public static final Clip SWEEP_LEFT = new Clip("sweep_left", 3.9F, false)
		.key(HEAD_X, 0, 0, 0.5, 1.4, 1, 2, 1.6, 0.8, 2.4, 0).key(HEAD_YAW, 0, 0, 0.5, 40, 1, 54, 1.6, 22, 2.4, 0).key(HEAD_Y, 0, 0, 0.6, -1.4, 1.4, -2.6, 2.2, -1, 3.2, 0)
		.key(CHEST_YAW, 0, 0, 0.55, 9, 1, 15, 1.6, 8, 2.5, 0).key(PELVIS_YAW, 0, 0, 0.55, -9, 1, -18, 1.4, 14, 1.9, 8, 2.8, 0).key(CHEST_ROLL, 0, 0, 1, 4, 1.5, 6, 2.3, 0)
		.key(PELVIS_ROLL, 0, 0, 1, 5, 1.5, 10, 2.3, 0).key(HEAVE, 0, 0, 0.6, -0.7, 1.3, -1.2, 2.2, -0.5, 3.2, 0)
		.key(TAIL_PITCH, 0, 0, 0.5, 10, 1, -2, 1.3, -10, 2, -10, 2.6, -2, 3.2, 0).key(TAIL_YAW, 0, 0, 0.55, 20, 1, 42, 1.35, 30, 1.85, -42, 2.4, -26, 3, 6, 3.7, 0)
		.key(CURL_YAW, 0, 0, 1, 3.5, 1.35, 5, 1.85, -3, 2.4, -3.5, 3.2, 0).key(TAIL_HELD, 0, 0, 0.6, 0.45, 1.1, 0.55, 2.1, 0.5, 3, 0)
		.key(FANS, 0, 0, 0.45, 0.3, 0.95, 1.1, 2.1, 1.1, 3, 0).key(SILKS, 0, 0, 0.8, 0.3, 1.5, 0.7, 2.6, 0).key(CREST, 0, 0, 0.8, 0.2, 1.5, 0.5, 2.6, 0)
		.key(JAW, 0, 0, 0.9, 4, 1.5, 20, 2.2, 3, 2.8, 7, 3.5, 0).key(LIPS, 0, 0, 0.4, 0.7, 2, 0.8, 3.2, 0).key(BREATH, 0, 0, 2, 0, 2.6, 1.4, 3.8, 0.2)
		.key(INTENT, 0, 0, 0.36, 0.7, 1.8, 0.9, 2.8, 0).key(GO_TURN, 0, 0, 0.6, 0, 1, 12, 1.4, 70, 1.85, 148, 2.3, 186, 2.8, 198, 3.9, 200);
	public static final Clip SWEEP_RIGHT = SWEEP_LEFT.mirror("sweep_right");
	/** 扇擊: all nine drawn up over its own back till they stand against the sky, and let fall behind it. */
	public static final Clip LASH = new Clip("lash", 3.8F, false)
		.key(TAIL_PITCH, 0, 0, 0.35, -8, 0.95, 46, 1.2, 54, 1.42, -20, 1.6, -14, 2.4, -12, 2.9, -4, 3.5, 0)
		.key(CURL_PITCH, 0, 0, 0.35, -1, 0.95, 5, 1.2, 6.5, 1.42, -4, 1.6, -2.5, 2.4, -2, 3, 0).key(TAIL_HELD, 0, 0, 0.45, 0.45, 1.2, 0.6, 1.65, 0.6, 2.5, 0.4, 3.2, 0)
		.key(FANS, 0, 0, 0.6, 0.2, 1.15, 1.15, 2.2, 1.1, 3.2, 0).key(PELVIS_PITCH, 0, 0, 0.45, 5, 1, 15, 1.2, 16, 1.42, -13, 2, -5, 3, 0)
		.key(HEAVE, 0, 0, 0.45, -0.5, 1.05, 0.3, 1.42, -0.9, 2.3, -0.4, 3.2, 0).key(CHEST_PITCH, 0, 0, 0.5, -3, 1.1, -7, 1.42, 6, 2.4, 0)
		.key(HEAD_X, 0, 0, 0.5, 1.6, 1.1, 2.2, 2.1, 0.8, 3, 0).key(HEAD_YAW, 0, 0, 0.5, 44, 1.1, 60, 2.1, 28, 3, 0).key(HEAD_Y, 0, 0, 0.6, -0.8, 1.4, -1.8, 2.6, 0)
		.key(JAW, 0, 0, 1.2, 2, 1.44, 26, 2.1, 3, 2.7, 9, 3.4, 0).key(LIPS, 0, 0, 0.4, 0.7, 2.6, 0.8, 3.4, 0).key(SILKS, 0, 0, 0.9, 0.5, 1.5, 0.2, 2.6, 0)
		.key(CREST, 0, 0, 0.9, 0.4, 1.5, 0.1, 2.6, 0).key(BREATH, 0, 0, 1.1, 1.3, 1.42, 0, 2.4, 1.4, 3.7, 0.2).key(INTENT, 0, 0, 0.4, 0.7, 1.8, 0.9, 3, 0);
	/** 狐撲: still, with its nose to where they are; straight up off its hind feet; and down out of the air head first, as a fox goes into snow. */
	public static final Clip POUNCE = new Clip("pounce", 3.8F, false)
		.key(HEAVE, 0, 0, 0.45, -1, 0.92, -1.9, 1.08, 0.3, 1.4, 0.2, 1.72, -0.7, 2.3, -0.5, 3.4, 0).key(BOW_Y, 0, 0, 1.5, 0.3, 1.72, 2.4, 2.3, 2.4, 3, 0.2, 3.6, 0)
		.key(SIT, 0, 0, 0.45, 0.25, 0.92, 0.6, 1.08, 0, 3.8, 0).key(SURGE, 0, 0, 0.45, -0.7, 0.92, -1.5, 1.1, 0.3, 1.7, 0.5, 2.2, 1, 2.9, 0.4, 3.6, 0)
		.key(RISE, 0, 0, 0.5, 0.2, 0.92, 0.1, 1.08, 1, 1.4, 0.2, 1.72, -0.1, 2.1, -0.2, 2.8, 0, 3.5, 0)
		.key(CHEST_PITCH, 0, 0, 0.92, 0, 1.1, -30, 1.34, -4, 1.56, 24, 1.74, 6, 2.3, 2, 3.3, 0).key(PELVIS_PITCH, 0, 0, 0.92, 2, 1.1, -26, 1.34, 0, 1.56, 22, 1.76, 10, 2.2, -3, 3.2, 0)
		.key(PELVIS_YAW, 0, 0, 0.35, 5, 0.52, -5, 0.68, 5, 0.84, -4, 0.96, 0)
		.key(HEAD_Y, 0, 0, 0.5, 0.8, 0.92, 1.2, 1.12, 0.6, 1.4, 0, 1.6, -3.4, 1.74, -4.6, 2.2, -3.6, 2.9, -0.6, 3.6, 0)
		.key(HEAD_Z, 0, 0, 0.92, -1.2, 1.12, 0, 1.6, 1.2, 2.1, 0.2, 3.3, 0).key(HEAD_PITCH, 0, 0, 0.5, 24, 0.92, 30, 1.12, 20, 1.4, 44, 1.72, 30, 2.2, 10, 3, 0)
		.key(HEAD_ROLL, 0, 0, 0.5, 0, 0.62, 9, 0.78, 9, 0.9, 0, 3.8, 0).key(JAW, 0, 0, 0.8, 2, 1.2, 8, 1.5, 34, 1.74, 10, 2.1, 2, 2.6, 10, 3.4, 0)
		.key(LIPS, 0, 0, 0.5, 0.6, 2.2, 1, 3.4, 0).key(CREST, 0, 0, 0.5, 0.5, 0.92, 0.7, 1.2, -0.4, 1.7, -0.5, 2, 0.6, 3, 0)
		.key(SILKS, 0, 0, 0.9, 0, 1.3, 0.9, 1.6, 0.6, 1.8, 1, 2.6, 0).key(FANS, 0, 0, 0.9, 0.1, 1.3, 0.9, 1.8, 0.6, 2.8, 0)
		.key(LEFT_FORE_Y, 0, 0, 0.94, 0, 1.1, 1.6, 1.34, 2.4, 1.55, 2.4, 1.72, 0, 2.4, 0, 2.62, 0.6, 2.84, 0).hit(LEFT_FORE_Y, 1.72).hit(LEFT_FORE_Y, 2.84)
		.key(RIGHT_FORE_Y, 0, 0, 0.96, 0, 1.12, 1.5, 1.34, 2.2, 1.55, 2.2, 1.74, 0, 2.6, 0, 2.82, 0.6, 3.04, 0).hit(RIGHT_FORE_Y, 1.74).hit(RIGHT_FORE_Y, 3.04)
		.key(LEFT_FORE_Z, 0, 0, 1.04, 0, 1.36, 0.6, 1.72, 1.8, 2.4, 1.8, 2.84, 0.6, 3.8, 0.6).key(RIGHT_FORE_Z, 0, 0, 1.04, 0, 1.36, 0.4, 1.74, 1.6, 2.6, 1.6, 3.04, 0.6, 3.8, 0.6)
		.key(LEFT_FORE_HELD, 0, 0, 1.48, 0, 1.6, 1, 2.95, 1, 3.06, 0).key(RIGHT_FORE_HELD, 0, 0, 1.48, 0, 1.62, 1, 3.16, 1, 3.26, 0)
		.key(LEFT_FORE_LOOSE, 0, 0, 0.92, 0, 1.04, 1, 1.3, 1, 1.45, 0).key(RIGHT_FORE_LOOSE, 0, 0, 0.94, 0, 1.06, 1, 1.3, 1, 1.46, 0)
		.key(TAIL_PITCH, 0, 0, 0.9, 10, 1.12, -30, 1.4, -6, 1.6, 24, 1.9, 10, 2.8, 0).key(TAIL_YAW, 0, 0, 0.3, 8, 0.5, -10, 0.7, 10, 0.9, 0, 3.8, 0)
		.key(LIDS, 0, 0, 0.5, 0.3, 0.9, 0.5, 1, 0, 3.8, 0).key(BREATH, 0, 0, 0.9, 1.8, 1.7, 0, 2.3, 1.6, 3.6, 0.2).key(INTENT, 0, 0, 0.36, 0.9, 1.8, 1, 3, 0)
		.key(GO_UP, 0, 0, 0.98, 0, 1.16, 3.4, 1.36, 5.4, 1.5, 4.6, 1.72, 0, 3.8, 0).hit(GO_UP, 1.72)
		.key(GO_AHEAD, 0, 0, 0.5, -0.3, 0.96, -0.4, 1.14, 2.6, 1.72, 13, 2, 14, 2.4, 14.3, 3.8, 14.3);
	/** 後躍: gone back from them before they have their feet, and its face still to them. */
	public static final Clip SPRING_BACK = new Clip("spring_back", 1.7F, false)
		.key(HEAVE, 0, 0, 0.22, -0.9, 0.42, 0.4, 0.86, -0.8, 1.5, 0).key(SURGE, 0, 0, 0.22, 0.6, 0.46, -0.8, 0.95, -0.7, 1.6, 0)
		.key(RISE, 0, 0, 0.22, -0.8, 0.42, 1, 0.82, -0.5, 1.4, 0).key(CHEST_PITCH, 0, 0, 0.22, 6, 0.46, -14, 0.84, 7, 1.4, 0).key(HEAD_Y, 0, 0, 0.26, -1, 0.5, 0.4, 0.85, -0.8, 1.6, 0)
		.key(HEAD_Z, 0, 0, 0.26, -1, 0.6, -0.6, 1.5, 0).key(JAW, 0, 0, 0.36, 8, 0.72, 16, 1.3, 0).key(LIPS, 0, 0, 0.2, 0.8, 1.1, 0.7, 1.7, 0)
		.key(SILKS, 0, 0, 0.4, 0.9, 0.9, 0.3, 1.6, 0).key(CREST, 0, 0, 0.4, 0.5, 0.9, 0.1, 1.6, 0).key(FANS, 0, 0, 0.4, 0.7, 1, 0.2, 1.6, 0)
		.key(TAIL_PITCH, 0, 0, 0.4, 18, 0.85, -6, 1.5, 0).key(INTENT, 0, 0, 0.2, 0.4, 1.1, 0.3, 1.7, 0).key(GO_UP, 0, 0, 0.27, 0, 0.52, 1.4, 0.8, 0, 1.7, 0).hit(GO_UP, .80)
		.key(GO_AHEAD, 0, 0, 0.24, 0.1, 0.52, -5.4, 0.82, -11.6, 1.05, -12.8, 1.7, -12.8);
	/** 側滑: out to its left and low, as if the ground had been drawn from under it. */
	public static final Clip SLIP_LEFT = new Clip("slip_left", 1.45F, false)
		.key(HEAVE, 0, 0, 0.18, -0.9, 0.38, -0.2, 0.7, -1.1, 1.3, 0).key(SWAY, 0, 0, 0.18, -0.7, 0.42, 0.7, 0.74, 0.8, 1.35, 0)
		.key(CHEST_ROLL, 0, 0, 0.2, -9, 0.46, 12, 0.8, 5, 1.35, 0).key(PELVIS_ROLL, 0, 0, 0.2, -6, 0.46, 10, 0.8, 4, 1.35, 0).key(CHEST_YAW, 0, 0, 0.3, -9, 0.66, -13, 1.3, 0)
		.key(PELVIS_YAW, 0, 0, 0.3, 8, 0.66, 10, 1.3, 0).key(HEAD_Y, 0, 0, 0.3, -1, 0.7, -1.8, 1.35, 0).key(HEAD_X, 0, 0, 0.3, -1, 0.7, -1.4, 1.3, 0)
		.key(LIPS, 0, 0, 0.24, 0.7, 1, 0.4, 1.4, 0).key(SILKS, 0, 0, 0.34, 0.7, 0.8, 0.2, 1.4, 0).key(FANS, 0, 0, 0.34, 0.6, 0.9, 0.1, 1.4, 0)
		.key(TAIL_YAW, 0, 0, 0.38, -26, 0.84, 14, 1.4, 0).key(INTENT, 0, 0, 0.2, 0.3, 0.9, 0.3, 1.4, 0).key(GO_UP, 0, 0, 0.24, 0, 0.44, 0.7, 0.66, 0, 1.45, 0).hit(GO_UP, .66)
		.key(GO_LEFT, 0, 0, 0.16, -0.1, 0.44, 4.6, 0.68, 9, 0.95, 10.4, 1.45, 10.4);
	public static final Clip SLIP_RIGHT = SLIP_LEFT.mirror("slip_right");

	private RougeFlow() {
	}
}
