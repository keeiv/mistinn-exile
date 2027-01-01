package life.shizune.mistinn.rouge;

import static life.shizune.mistinn.living.Channel.BOW_Y;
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
import static life.shizune.mistinn.living.Channel.HEAD_Z;
import static life.shizune.mistinn.living.Channel.HEAVE;
import static life.shizune.mistinn.living.Channel.INTENT;
import static life.shizune.mistinn.living.Channel.JAW;
import static life.shizune.mistinn.living.Channel.KNEEL;
import static life.shizune.mistinn.living.Channel.LEFT_FORE_HELD;
import static life.shizune.mistinn.living.Channel.LEFT_FORE_X;
import static life.shizune.mistinn.living.Channel.LEFT_FORE_Y;
import static life.shizune.mistinn.living.Channel.LEFT_FORE_Z;
import static life.shizune.mistinn.living.Channel.LIDS;
import static life.shizune.mistinn.living.Channel.PELVIS_PITCH;
import static life.shizune.mistinn.living.Channel.PELVIS_YAW;
import static life.shizune.mistinn.living.Channel.RIGHT_FORE_HELD;
import static life.shizune.mistinn.living.Channel.RIGHT_FORE_X;
import static life.shizune.mistinn.living.Channel.RIGHT_FORE_Y;
import static life.shizune.mistinn.living.Channel.RIGHT_FORE_Z;
import static life.shizune.mistinn.living.Channel.RISE;
import static life.shizune.mistinn.living.Channel.SIT;
import static life.shizune.mistinn.living.Channel.SURGE;
import static life.shizune.mistinn.living.Channel.SWAY;
import static life.shizune.mistinn.living.Channel.TAIL_PITCH;
import static life.shizune.mistinn.living.Channel.TAIL_YAW;
import static life.shizune.mistinn.rouge.RougeDress.CREST;
import static life.shizune.mistinn.rouge.RougeDress.LIPS;
import static life.shizune.mistinn.rouge.RougeDress.SILKS;

import life.shizune.mistinn.living.Clip;

/** What the rougeveil does with its jaws and its claws. Its neck is as long as its forelegs are, and is drawn back before it goes: what comes of that is over before it can be seen to have begun. */
public final class RougeGround {
	/** 啄咬: the neck drawn back on itself as a heron's is, and out to the whole of its length. */
	public static final Clip BITE = new Clip("bite", 2.12F, false)
		.key(HEAD_X, 0, 0, 0.437, -0.5, 0.72, 0, 2.12, 0).key(HEAD_Z, 0, 0, 0.486, -2.6, 0.607, -2.4, 0.78, 0.9, 0.96, 0.8, 1.42, -0.3, 2.02, 0)
		.key(HEAD_Y, 0, 0, 0.486, -1.6, 0.78, -1.1, 1.02, -1.4, 1.52, -0.6, 2.02, 0).key(HEAD_AIM, 0, 0, 0.534, 0.05, 0.77, 0.92, 0.94, 0.85, 1.27, 0.1, 1.62, 0)
		.key(HEAD_PITCH, 0, 0, 0.486, -8, 0.78, 8, 1.07, 14, 1.82, 0).key(HEAD_ROLL, 0, 0, 0.461, -12, 0.76, 10, 0.92, -14, 1.06, 12, 1.2, -7, 1.42, 0)
		.key(JAW, 0, 0, 0.364, 6, 0.631, 36, 0.72, 36, 0.8, 1, 1.22, 0, 1.42, 6, 1.92, 0).key(CHEST_PITCH, 0, 0, 0.486, -5, 0.78, 8, 1.32, 3, 2.02, 0)
		.key(CHEST_YAW, 0, 0, 0.461, -6, 0.78, 5, 1.32, 0).key(SURGE, 0, 0, 0.486, -1.1, 0.78, 1.2, 1.32, 0.5, 2.02, 0).key(RISE, 0, 0, 0.486, 0.3, 0.8, -0.8, 1.32, -0.4, 2.02, 0)
		.key(LIPS, 0, 0, 0.304, 1, 1.22, 0.8, 1.92, 0).key(CREST, 0, 0, 0.437, -0.5, 0.78, 0.5, 1.32, 0.1, 1.92, 0).key(TAIL_YAW, 0, 0, 0.51, -12, 0.92, 14, 1.52, 0)
		.key(LIDS, 0, 0, 0.72, 0, 0.82, 0.8, 1.07, 0.1, 1.72, 0).key(INTENT, 0, 0, 0.267, 0.8, 1.22, 1, 1.92, 0).key(GO_AHEAD, 0, 0, 0.413, -0.3, 0.82, 2.6, 1.22, 3, 2.12, 3);
	/** 爪: the left paw up from under the sleeve, and across. */
	public static final Clip CLAW_LEFT = new Clip("claw_left", 2.36F, false)
		.key(SWAY, 0, 0, 0.549, -0.7, 0.82, -0.1, 1.46, 0).key(SURGE, 0, 0, 0.549, -0.7, 0.84, 0.9, 1.36, 0.4, 2.16, 0).key(RISE, 0, 0, 0.549, 0.6, 0.86, -0.5, 1.46, -0.3, 2.16, 0)
		.key(CHEST_YAW, 0, 0, 0.575, 19, 0.88, -19, 1.36, -8, 2.06, 0).key(CHEST_ROLL, 0, 0, 0.575, 11, 0.88, -9, 1.46, -3, 2.16, 0)
		.key(CHEST_PITCH, 0, 0, 0.575, -8, 0.88, 8, 1.46, 3, 2.16, 0).key(PELVIS_YAW, 0, 0, 0.523, 7, 0.84, -8, 1.46, 0).key(HEAD_X, 0, 0, 0.575, -1.4, 0.92, 1, 1.76, 0)
		.key(HEAD_Y, 0, 0, 0.575, 0.2, 0.9, -1.6, 1.56, -0.8, 2.26, 0).key(HEAD_Z, 0, 0, 0.575, -1.4, 0.92, -0.4, 1.86, 0).key(HEAD_ROLL, 0, 0, 0.602, -12, 0.9, 10, 1.66, 0)
		.key(JAW, 0, 0, 0.549, 6, 0.82, 20, 1.26, 4, 1.86, 0).key(LIPS, 0, 0, 0.392, 0.8, 1.36, 0.6, 2.16, 0)
		.key(LEFT_FORE_X, 0, 0, 0.209, 0, 0.575, 2.6, 0.7, 2.2, 0.82, -0.4, 0.94, -2.8, 1.06, -3, 1.22, -1.6, 2.36, -1.6)
		.key(LEFT_FORE_Y, 0, 0, 0.209, 0, 0.549, 3.2, 0.69, 2.8, 0.82, 1.1, 0.94, 0.8, 1.06, 1, 1.22, 0).hit(LEFT_FORE_Y, 1.22)
		.key(LEFT_FORE_Z, 0, 0, 0.209, 0, 0.575, 0.8, 0.71, 2.6, 0.82, 4.1, 0.94, 3.6, 1.22, 1.6, 2.36, 1.6).key(LEFT_FORE_HELD, 0, 0, 0.183, 0, 0.353, 1, 1.46, 1, 1.58, 0)
		.key(SILKS, 0, 0, 0.549, 0.35, 0.96, 0.1, 1.76, 0).key(CREST, 0, 0, 0.523, 0.3, 0.96, 0, 1.76, 0).key(TAIL_YAW, 0, 0, 0.588, 18, 0.98, -22, 1.76, 0)
		.key(BREATH, 0, 0, 1.16, 0.6, 2.26, 0).key(INTENT, 0, 0, 0.392, 0.7, 1.26, 0.8, 2.06, 0).key(GO_AHEAD, 0, 0, 0.471, 0, 0.92, 2.6, 1.22, 3, 2.36, 3);
	public static final Clip CLAW_RIGHT = CLAW_LEFT.mirror("claw_right");
	/** 雙爪: one paw, and a breath in which nothing comes, and the other out of that; whoever has already moved has moved too soon. */
	public static final Clip TWICE_LEFT = new Clip("twice_left", 3.6F, false)
		.key(SWAY, 0, 0, 0.583, -0.7, 0.88, 0, 1.2, 0.7, 1.52, 0.8, 1.76, -0.1, 2.5, 0).key(SURGE, 0, 0, 0.583, -0.8, 0.9, 0.8, 1.3, 0.1, 1.52, -0.3, 1.76, 1.1, 2.4, 0.5, 3.3, 0)
		.key(RISE, 0, 0, 0.583, 0.6, 0.9, -0.5, 1.3, 0.3, 1.52, 0.7, 1.78, -0.7, 2.5, -0.4, 3.3, 0)
		.key(CHEST_YAW, 0, 0, 0.607, 19, 0.92, -18, 1.24, -19, 1.54, -22, 1.8, 19, 2.4, 8, 3.3, 0)
		.key(CHEST_ROLL, 0, 0, 0.607, 11, 0.92, -9, 1.24, -11, 1.54, -13, 1.8, 9, 2.5, 3, 3.3, 0).key(CHEST_PITCH, 0, 0, 0.607, -7, 0.92, 7, 1.3, -3, 1.54, -9, 1.8, 9, 2.5, 4, 3.3, 0)
		.key(PELVIS_YAW, 0, 0, 0.56, 7, 0.88, -8, 1.3, -7, 1.54, -8, 1.78, 8, 2.5, 0).key(HEAD_X, 0, 0, 0.607, -1.4, 0.94, 0.9, 1.3, 1.4, 1.56, 1.5, 1.84, -1, 2.6, 0)
		.key(HEAD_Y, 0, 0, 0.607, 0.2, 0.94, -1.5, 1.3, -0.3, 1.54, 0.3, 1.82, -1.7, 2.5, -0.9, 3.4, 0).key(HEAD_Z, 0, 0, 0.607, -1.4, 0.94, -0.4, 1.54, -1.5, 1.84, -0.4, 2.9, 0)
		.key(HEAD_ROLL, 0, 0, 0.607, -12, 0.92, 10, 1.3, 12, 1.54, 14, 1.82, -11, 2.6, 0).key(JAW, 0, 0, 0.583, 6, 0.86, 20, 1.2, 3, 1.5, 6, 1.74, 24, 2.3, 4, 2.9, 10, 3.4, 0)
		.key(LIPS, 0, 0, 0.35, 0.8, 2.2, 0.8, 3.1, 0).key(LEFT_FORE_X, 0, 0, 0.257, 0, 0.607, 2.6, 0.72, 2.2, 0.86, -0.4, 0.98, -2.7, 1.12, -1.2, 3.6, -1.2)
		.key(LEFT_FORE_Y, 0, 0, 0.257, 0, 0.583, 3.2, 0.71, 2.8, 0.86, 1.1, 0.98, 0.8, 1.12, 0).hit(LEFT_FORE_Y, 1.12)
		.key(LEFT_FORE_Z, 0, 0, 0.257, 0, 0.607, 0.8, 0.73, 2.6, 0.86, 4, 0.98, 3.2, 1.12, 1.6, 3.6, 1.6).key(LEFT_FORE_HELD, 0, 0, 0.233, 0, 0.385, 1, 2.5, 1, 2.65, 0)
		.key(RIGHT_FORE_X, 0, 0, 1.14, 0, 1.52, -2.7, 1.62, -2.2, 1.76, 0.4, 1.88, 2.8, 2.02, 1.2, 3.6, 1.2)
		.key(RIGHT_FORE_Y, 0, 0, 1.14, 0, 1.46, 3.4, 1.6, 3.1, 1.76, 1.1, 1.88, 0.8, 2.02, 0).hit(RIGHT_FORE_Y, 2.02)
		.key(RIGHT_FORE_Z, 0, 0, 1.14, 0, 1.52, 0.8, 1.63, 2.7, 1.76, 4.2, 1.88, 3.4, 2.02, 1.8, 3.6, 1.8).key(RIGHT_FORE_HELD, 0, 0, 1.12, 0, 1.24, 1, 2.7, 1, 2.85, 0)
		.key(SILKS, 0, 0, 0.583, 0.35, 1, 0.1, 1.52, 0.5, 1.9, 0.1, 2.7, 0).key(CREST, 0, 0, 0.537, 0.3, 1, 0, 1.5, 0.5, 1.9, 0, 2.7, 0)
		.key(TAIL_YAW, 0, 0, 0.607, 18, 0.98, -20, 1.54, -22, 1.9, 20, 2.7, 0).key(BREATH, 0, 0, 1.3, -0.6, 2, 0, 2.4, 1.6, 3.5, 0.3).key(INTENT, 0, 0, 0.35, 0.7, 2.1, 0.9, 3.2, 0)
		.key(GO_AHEAD, 0, 0, 0.49, 0, 0.94, 2.5, 1.2, 2.9, 1.52, 2.9, 1.88, 5.8, 2.2, 6.3, 3.6, 6.3);
	public static final Clip TWICE_RIGHT = TWICE_LEFT.mirror("twice_right");
	/** 伏掠: its breast laid along the ground and its chin on that, and all the length of it let go like something poured. */
	public static final Clip LUNGE = new Clip("lunge", 3.3F, false)
		.key(HEAVE, 0, 0, 0.45, -0.8, 0.95, -1.5, 1.15, -1.3, 1.7, -1.3, 2.2, -0.9, 3.1, 0).key(BOW_Y, 0, 0, 0.9, 0.8, 1.3, 0.4, 1.8, 0.9, 2.4, 0, 3.3, 0)
		.key(KNEEL, 0, 0, 0.5, 0.25, 0.95, 0.5, 1.15, 0.3, 1.7, 0.35, 2.3, 0, 3.3, 0).key(SIT, 0, 0, 0.5, 0.1, 0.95, 0.3, 1.15, 0.1, 1.7, 0.2, 2.3, 0, 3.3, 0)
		.key(RISE, 0, 0, 0.5, -0.5, 0.95, -0.6, 1.7, -0.3, 2.4, 0, 3.1, 0).key(SURGE, 0, 0, 0.5, -0.9, 1, -1.8, 1.25, 1.2, 1.7, 0.8, 2.3, 0.2, 3.2, 0)
		.key(CHEST_PITCH, 0, 0, 0.5, 6, 0.95, 9, 1.2, 0, 1.7, 3, 2.2, -6, 3, 0).key(PELVIS_PITCH, 0, 0, 0.95, -6, 1.2, 5, 1.7, 2, 2.4, 0)
		.key(PELVIS_YAW, 0, 0, 0.4, 5, 0.6, -5, 0.8, 4, 1, 0, 2.4, 0).key(HEAD_Y, 0, 0, 0.5, -3.4, 0.95, -5.8, 1.2, -5.5, 1.7, -5, 2.2, -2.4, 3.1, 0)
		.key(HEAD_Z, 0, 0, 0.5, -0.9, 0.98, -1.8, 1.22, 1.8, 1.7, 1.4, 2.3, 0.2, 3.1, 0).key(HEAD_PITCH, 0, 0, 0.5, 10, 0.95, 16, 1.2, 4, 1.7, 2, 2.2, -8, 3, 0)
		.key(JAW, 0, 0, 0.6, 5, 1, 8, 1.16, 34, 1.6, 32, 1.72, 2, 2.2, 0, 2.7, 7, 3.2, 0).key(LIPS, 0, 0, 0.4, 1, 2, 0.9, 3, 0)
		.key(CREST, 0, 0, 0.5, -0.6, 1, -0.8, 1.3, -0.4, 2, 0.3, 3, 0).key(SILKS, 0, 0, 0.6, -0.1, 1.2, 0.5, 1.8, 0.3, 2.8, 0).key(TAIL_PITCH, 0, 0, 0.8, 6, 1.2, -14, 1.8, -8, 2.6, 0)
		.key(TAIL_YAW, 0, 0, 0.35, 10, 0.6, -12, 0.85, 12, 1.1, 0, 1.5, -10, 2, 8, 2.8, 0).key(LEFT_FORE_Z, 0, 0, 0.98, 0, 1.25, 1.6, 1.7, 1.8, 2.2, 0.6, 3.3, 0.6)
		.key(RIGHT_FORE_Z, 0, 0, 1, 0, 1.32, 1.4, 1.7, 1.6, 2.3, 0.6, 3.3, 0.6).key(BREATH, 0, 0, 0.9, 1.8, 1.2, 0, 2, 1.4, 3.2, 0.2).key(LIDS, 0, 0, 0.7, 0.4, 1.1, 0, 3.3, 0)
		.key(INTENT, 0, 0, 0.35, 0.9, 1.9, 1, 2.9, 0).key(GO_AHEAD, 0, 0, 0.5, -0.3, 1, -0.5, 1.2, 3.4, 1.45, 10, 1.75, 15, 2.1, 16.8, 2.5, 17.2, 3.3, 17.2);

	private RougeGround() {
	}
}
