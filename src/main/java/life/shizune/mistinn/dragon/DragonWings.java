package life.shizune.mistinn.dragon;

import static life.shizune.mistinn.living.Channel.BREATH;
import static life.shizune.mistinn.living.Channel.CHEST_PITCH;
import static life.shizune.mistinn.living.Channel.CHEST_ROLL;
import static life.shizune.mistinn.living.Channel.GO_AHEAD;
import static life.shizune.mistinn.living.Channel.GO_UP;
import static life.shizune.mistinn.living.Channel.HEAD_PITCH;
import static life.shizune.mistinn.living.Channel.HEAD_ROLL;
import static life.shizune.mistinn.living.Channel.HEAD_X;
import static life.shizune.mistinn.living.Channel.HEAD_Y;
import static life.shizune.mistinn.living.Channel.HEAD_Z;
import static life.shizune.mistinn.living.Channel.HEAVE;
import static life.shizune.mistinn.living.Channel.INTENT;
import static life.shizune.mistinn.living.Channel.JAW;
import static life.shizune.mistinn.living.Channel.KNEEL;
import static life.shizune.mistinn.living.Channel.LEFT_FORE_LOOSE;
import static life.shizune.mistinn.living.Channel.LEFT_FORE_Y;
import static life.shizune.mistinn.living.Channel.LEFT_FORE_Z;
import static life.shizune.mistinn.living.Channel.LEFT_HIND_LOOSE;
import static life.shizune.mistinn.living.Channel.LEFT_HIND_Y;
import static life.shizune.mistinn.living.Channel.LEFT_WING_FAN;
import static life.shizune.mistinn.living.Channel.LEFT_WING_FOLD;
import static life.shizune.mistinn.living.Channel.LEFT_WING_RAISE;
import static life.shizune.mistinn.living.Channel.LEFT_WING_SWEEP;
import static life.shizune.mistinn.living.Channel.LIDS;
import static life.shizune.mistinn.living.Channel.PELVIS_PITCH;
import static life.shizune.mistinn.living.Channel.PELVIS_ROLL;
import static life.shizune.mistinn.living.Channel.REAR;
import static life.shizune.mistinn.living.Channel.RIGHT_FORE_LOOSE;
import static life.shizune.mistinn.living.Channel.RIGHT_FORE_Y;
import static life.shizune.mistinn.living.Channel.RIGHT_FORE_Z;
import static life.shizune.mistinn.living.Channel.RIGHT_HIND_LOOSE;
import static life.shizune.mistinn.living.Channel.RIGHT_HIND_Y;
import static life.shizune.mistinn.living.Channel.RIGHT_WING_FAN;
import static life.shizune.mistinn.living.Channel.RIGHT_WING_FOLD;
import static life.shizune.mistinn.living.Channel.RIGHT_WING_RAISE;
import static life.shizune.mistinn.living.Channel.RIGHT_WING_SWEEP;
import static life.shizune.mistinn.living.Channel.SAILS;
import static life.shizune.mistinn.living.Channel.SIT;
import static life.shizune.mistinn.living.Channel.SURGE;
import static life.shizune.mistinn.living.Channel.TAIL_PITCH;
import static life.shizune.mistinn.living.Channel.TAIL_YAW;
import static life.shizune.mistinn.living.Channel.TOPPLE;

import life.shizune.mistinn.living.Clip;

/** What the white dragon does off the ground. It is never long up there: fifty tonnes are flown by beating, not by floating. */
public final class DragonWings {
	/** 起飛: gathered down on all four, thrown up off the hind legs, and three great strokes before anything bears it. */
	public static final Clip TAKE_OFF = new Clip("take_off", 2.8F, false)
		.key(HEAVE, 0, 0, 0.55, -1.7, 0.75, -1.8, 1.0, 0.4, 1.8, 0)
		.key(SURGE, 0, 0, 0.55, -0.6, 1.0, 0.4, 1.8, 0)
		.key(CHEST_PITCH, 0, 0, 0.55, 5, 0.95, -14, 1.6, -4, 2.6, 0)
		.key(PELVIS_PITCH, 0, 0, 0.55, -3, 1.0, 3, 2.0, 0)
		.key(HEAD_Y, 0, 0, 0.55, -3.0, 1.0, 0.6, 2.0, 0)
		.key(HEAD_PITCH, 0, 0, 0.55, 14, 0.95, -16, 1.7, 0)
		.key(LEFT_WING_RAISE, 0, 0, 0.45, 8, 0.72, 16, 0.98, -46, 1.3, 0, 2.0, 0)
		.key(RIGHT_WING_RAISE, 0, 0, 0.45, 8, 0.72, 16, 0.98, -46, 1.3, 0, 2.0, 0)
		.key(LEFT_WING_FOLD, 0, 0, 0.35, -0.2, 0.68, -0.85, 1.0, -0.8, 1.4, 0)
		.key(RIGHT_WING_FOLD, 0, 0, 0.35, -0.2, 0.68, -0.85, 1.0, -0.8, 1.4, 0)
		.key(LEFT_WING_FAN, 0, 0, 0.7, 0.8, 1.3, 0)
		.key(RIGHT_WING_FAN, 0, 0, 0.7, 0.8, 1.3, 0)
		.key(SAILS, 0, 0, 0.7, 0.9, 1.6, 0.5, 2.8, 0.2)
		.key(JAW, 0, 0, 0.7, 3, 1.0, 17, 1.6, 2, 2.4, 0)
		.key(BREATH, 0, 0, 0.6, 2.0, 1.1, 0, 2.6, 0.8)
		.key(TAIL_PITCH, 0, 0, 0.55, 8, 1.0, -14, 1.9, 0)
		.key(INTENT, 0, 0, 0.5, 0.4, 1.2, 0.4, 2.4, 0)
		.key(GO_UP, 0, 0, 0.72, 0, 1.0, 1.5, 1.4, 3.6, 2.0, 6.4, 2.5, 7.8, 2.8, 8.0)
		.key(GO_AHEAD, 0, 0, 0.72, 0, 1.4, -1.0, 2.8, -2.0);

	/** 低空俯衝: stooped from where it hangs, along just over the salt with its claws let down, and thrown up again beyond. */
	public static final Clip SWOOP = new Clip("swoop", 4.4F, false)
		.key(GO_UP, 0, 0, 0.55, 1.1, 0.95, 0.6, 1.5, -4.2, 1.9, -6.2, 2.4, -6.3, 2.9, -4.4, 3.6, -0.8, 4.4, 0)
		.key(GO_AHEAD, 0, 0, 0.55, -1.6, 0.95, 0.4, 1.5, 9.5, 1.9, 17.5, 2.4, 27.5, 2.9, 35.5, 3.6, 42, 4.4, 44)
		.key(HEAD_Y, 0, 0, 0.6, 0.8, 1.6, -2.4, 2.5, -2.6, 3.2, 0.4, 4.2, 0)
		.key(HEAD_PITCH, 0, 0, 0.6, 12, 1.6, -4, 2.5, -8, 3.2, -14, 4.2, 0)
		.key(JAW, 0, 0, 1.0, 3, 1.7, 18, 2.4, 24, 2.7, 4, 3.5, 0)
		.key(LEFT_FORE_Y, 0, 0, 1.0, 0, 1.75, -2.0, 2.5, -1.9, 3.0, 0)
		.key(LEFT_FORE_Z, 0, 0, 1.0, 0, 1.75, 1.4, 2.5, -1.0, 3.1, 0)
		.key(RIGHT_FORE_Y, 0, 0, 1.0, 0, 1.7, -1.7, 2.45, -1.7, 3.0, 0)
		.key(RIGHT_FORE_Z, 0, 0, 1.0, 0, 1.7, 1.7, 2.45, -0.7, 3.1, 0)
		.key(LEFT_HIND_Y, 0, 0, 1.9, 0, 2.3, -1.3, 2.8, 0)
		.key(RIGHT_HIND_Y, 0, 0, 1.9, 0, 2.35, -1.4, 2.85, 0)
		.key(LEFT_WING_FOLD, 0, 0, 0.95, 0.15, 1.4, 0.3, 1.8, 0, 3.0, 0)
		.key(RIGHT_WING_FOLD, 0, 0, 0.95, 0.15, 1.4, 0.3, 1.8, 0, 3.0, 0)
		.key(SAILS, 0, 0, 0.8, 0.8, 2.4, 0.7, 3.4, 0)
		.key(BREATH, 0, 0, 2.6, 0, 3.4, 1.4, 4.4, 0.6)
		.key(INTENT, 0, 0, 0.6, 0.7, 2.3, 0.9, 3.2, 0);

	/** 懸停鼓翼: hung on the air, and the air thrown down and forward at whoever is before it. */
	public static final Clip HANG_BEAT = new Clip("hang_beat", 3.6F, false)
		.key(LEFT_WING_RAISE, 0, 0, 0.7, 34, 0.98, -40, 1.5, 26, 1.8, -42, 2.5, 0)
		.key(RIGHT_WING_RAISE, 0, 0, 0.7, 34, 0.98, -40, 1.5, 26, 1.8, -42, 2.5, 0)
		.key(LEFT_WING_SWEEP, 0, 0, 0.7, 18, 0.98, -30, 1.5, 14, 1.8, -34, 2.5, 0)
		.key(RIGHT_WING_SWEEP, 0, 0, 0.7, 18, 0.98, -30, 1.5, 14, 1.8, -34, 2.5, 0)
		.key(LEFT_WING_FAN, 0, 0, 0.7, 0.2, 0.95, 0.9, 1.5, 0.2, 1.8, 1, 2.5, 0)
		.key(RIGHT_WING_FAN, 0, 0, 0.7, 0.2, 0.95, 0.9, 1.5, 0.2, 1.8, 1, 2.5, 0)
		.key(CHEST_PITCH, 0, 0, 0.7, -8, 1.0, 7, 1.5, -5, 1.85, 8, 2.8, 0)
		.key(HEAD_Y, 0, 0, 0.7, 1.0, 1.0, -1.4, 1.5, 0.4, 1.85, -1.8, 3.0, 0)
		.key(HEAD_Z, 0, 0, 0.7, -1.2, 1.0, 0.8, 1.5, -0.8, 1.85, 0.8, 3.0, 0)
		.key(JAW, 0, 0, 0.9, 12, 1.4, 4, 1.8, 17, 2.4, 0)
		.key(SAILS, 0, 0, 0.7, 0.9, 1.9, 1, 3.0, 0)
		.key(GO_UP, 0, 0, 0.7, -0.4, 1.1, 0.7, 1.5, 0.3, 2.0, 1.2, 3.6, 0)
		.key(GO_AHEAD, 0, 0, 1.0, -0.6, 2.0, -2.0, 3.6, -2.2)
		.key(INTENT, 0, 0, 0.6, 0.5, 2.2, 0.5, 3.2, 0);

	/** 收翼落地: wings shut, and all of it let fall. It is a while before its legs will have it up again. */
	public static final Clip DROP = new Clip("drop", 5.4F, false)
		.key(GO_UP, 0, 0, 0.5, 0.8, 0.8, 0.5, 1.1, -1.2, 1.45, -4.8, 1.75, -8.0, 5.4, -8.0)
		.key(GO_AHEAD, 0, 0, 0.6, 0, 1.75, 4.0, 5.4, 4.0)
		.key(LEFT_WING_FOLD, 0, 0, 0.6, 0, 0.9, 0.9, 1.5, 0.9, 1.8, -0.5, 2.6, -0.3, 3.6, 0)
		.key(RIGHT_WING_FOLD, 0, 0, 0.6, 0, 0.9, 0.9, 1.5, 0.9, 1.8, -0.5, 2.6, -0.3, 3.6, 0)
		.key(LEFT_WING_RAISE, 0, 0, 0.6, 12, 1.0, 30, 1.6, 30, 1.85, -24, 2.6, -14, 3.8, 0)
		.key(RIGHT_WING_RAISE, 0, 0, 0.6, 12, 1.0, 30, 1.6, 30, 1.85, -24, 2.6, -14, 3.8, 0)
		.key(HEAVE, 0, 0, 1.7, 0.5, 1.92, -2.6, 2.3, -1.7, 3.6, -1.5, 4.8, 0)
		.key(KNEEL, 0, 0, 1.75, 0, 1.95, 0.5, 3.6, 0.4, 4.6, 0)
		.key(CHEST_PITCH, 0, 0, 1.0, 9, 1.7, -3, 1.95, 9, 2.5, 5, 4.6, 0)
		.key(HEAD_Y, 0, 0, 1.0, -1.0, 1.7, 1.0, 2.1, -5.6, 2.5, -5.0, 3.7, -5.4, 4.9, 0)
		.key(HEAD_PITCH, 0, 0, 1.0, 26, 1.75, 8, 2.1, -4, 2.8, 12, 4.8, 0)
		.key(JAW, 0, 0, 1.75, 0, 1.95, 24, 2.4, 6, 2.9, 15, 3.3, 5, 3.8, 14, 4.6, 0)
		.key(LIDS, 0, 0, 1.8, 0, 1.92, 1, 2.3, 0.3, 4.2, 0)
		.key(BREATH, 0, 0, 1.9, 0, 2.5, 2.4, 4.6, 1.6, 5.4, 0.4)
		.key(TAIL_PITCH, 0, 0, 1.2, 14, 1.9, -8, 2.6, 0)
		.key(INTENT, 0, 0, 0.6, 0.7, 1.9, 0.9, 3.4, 0.3, 4.8, 0);

	/** Down again by its own choosing: braked on its wings, the hind feet first. */
	public static final Clip LAND = new Clip("land", 3.6F, false)
		.key(GO_UP, 0, 0, 0.6, -1.4, 1.2, -4.8, 1.75, -7.4, 2.0, -8.0, 3.6, -8.0)
		.key(GO_AHEAD, 0, 0, 1.2, 1.6, 2.0, 2.6, 3.6, 2.6)
		.key(HEAVE, 0, 0, 1.9, 0, 2.2, -1.2, 2.7, -0.5, 3.4, 0)
		.key(REAR, 0, 0, 1.6, 0, 1.98, 13, 2.4, -2, 2.9, 0)
		.key(CHEST_PITCH, 0, 0, 1.6, -6, 2.3, 5, 3.2, 0)
		.key(HEAD_Y, 0, 0, 1.8, 0.6, 2.35, -2.6, 3.4, 0)
		.key(LEFT_WING_FOLD, 0, 0, 1.9, 0, 2.2, -0.5, 2.8, -0.2, 3.5, 0)
		.key(RIGHT_WING_FOLD, 0, 0, 1.9, 0, 2.2, -0.5, 2.8, -0.2, 3.5, 0)
		.key(JAW, 0, 0, 2.0, 0, 2.25, 9, 2.9, 0)
		.key(BREATH, 0, 0, 2.2, 0.4, 2.8, 1.2, 3.6, 0.3)
		.key(TAIL_PITCH, 0, 0, 1.6, -10, 2.4, 6, 3.2, 0);

	/** 送燈 from the air: the lamps let go off the tips of the wings on the stroke down. */
	public static final Clip AIR_SEND = new Clip("air_send", 2.2F, false)
		.key(LEFT_WING_SWEEP, 0, 0, 0.7, 16, 1.0, -22, 1.8, 0)
		.key(RIGHT_WING_SWEEP, 0, 0, 0.7, 16, 1.0, -22, 1.8, 0)
		.key(LEFT_WING_RAISE, 0, 0, 0.7, 20, 1.0, -26, 1.7, 0)
		.key(RIGHT_WING_RAISE, 0, 0, 0.7, 20, 1.0, -26, 1.7, 0)
		.key(CHEST_PITCH, 0, 0, 0.7, -6, 1.05, 5, 1.9, 0)
		.key(HEAD_Y, 0, 0, 0.7, 0.8, 1.05, -1.0, 2.0, 0)
		.key(SAILS, 0, 0, 0.7, 1, 1.4, 0.3, 2.2, 0)
		.key(JAW, 0, 0, 0.8, 5, 1.05, 14, 1.6, 0)
		.key(INTENT, 0, 0, 0.6, 0.4, 1.3, 0.4, 2.0, 0);

	/** 墜落: struck out of the air by its own fire; one wing shuts on it, and it comes down on that side. */
	public static final Clip SHOT_LEFT = new Clip("shot_left", 3.4F, false)
		.key(GO_UP, 0, 0, 0.2, 0.3, 0.5, -0.5, 1.0, -4.2, 1.35, -8.0, 3.4, -8.0)
		.key(GO_AHEAD, 0, 0, 1.35, 2.0, 1.9, 4.4, 2.4, 5.0, 3.4, 5.0)
		.key(CHEST_ROLL, 0, 0, 0.3, -14, 1.0, -34, 1.4, -14, 2.2, 0)
		.key(PELVIS_ROLL, 0, 0, 0.3, -6, 1.0, -26, 1.4, -10, 2.2, 0)
		.key(TOPPLE, 0, 0, 0.9, 0, 1.45, 34, 1.9, 70, 2.3, 76, 3.4, 76)
		.key(HEAVE, 0, 0, 1.3, 0, 1.6, -2.4, 2.2, -2.9, 3.4, -2.9)
		.key(LEFT_WING_FOLD, 0, 0, 0.3, 0.6, 1.2, 0.8, 2.2, 0, 3.4, 0)
		.key(RIGHT_WING_RAISE, 0, 0, 0.3, 34, 1.0, 40, 1.9, 16, 3.0, 6, 3.4, 0)
		.key(RIGHT_WING_FOLD, 0, 0, 1.4, -0.2, 1.8, -0.6, 2.8, -0.2, 3.4, 0)
		.key(HEAD_Y, 0, 0, 0.3, 1.8, 1.0, 0.8, 1.6, -4.4, 2.2, -5.8, 3.4, -5.8)
		.key(HEAD_X, 0, 0, 0.3, -1.6, 1.4, -2.0, 2.2, 0.8, 3.4, 0.8)
		.key(HEAD_ROLL, 0, 0, 0.3, 20, 1.4, -12, 2.2, -38, 3.4, -38)
		.key(JAW, 0, 0, 0.25, 34, 1.1, 24, 1.6, 30, 2.2, 6, 3.4, 9)
		.key(LIDS, 0, 0, 0.2, 0.9, 0.6, 0.2, 1.4, 0.9, 2.2, 0.4, 3.4, 0.4)
		.key(KNEEL, 0, 0, 1.4, 0.2, 2.2, 0.35, 3.4, 0.35)
		.key(SIT, 0, 0, 1.4, 0.2, 2.2, 0.3, 3.4, 0.3)
		.key(TAIL_YAW, 0, 0, 0.5, 24, 1.3, -18, 2.4, 6, 3.4, 0)
		.key(BREATH, 0, 0, 1.6, 0, 2.4, 2.2, 3.4, 2.0)
		.key(LEFT_HIND_LOOSE, 0, 0, 0.9, 0, 1.3, 1, 3.4, 1)
		.key(RIGHT_HIND_LOOSE, 0, 0, 0.9, 0, 1.3, 1, 3.4, 1)
		.key(LEFT_FORE_LOOSE, 0, 0, 0.9, 0, 1.3, 1, 3.4, 1)
		.key(RIGHT_FORE_LOOSE, 0, 0, 0.9, 0, 1.3, 1, 3.4, 1)
		.key(INTENT, 0, 0, 0.2, 1, 3.4, 1);
	public static final Clip SHOT_RIGHT = SHOT_LEFT.mirror("shot_right");

	private DragonWings() {
	}
}
