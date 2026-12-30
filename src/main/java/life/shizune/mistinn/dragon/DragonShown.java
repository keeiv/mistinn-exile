package life.shizune.mistinn.dragon;

import static life.shizune.mistinn.living.Channel.BOW_Y;
import static life.shizune.mistinn.living.Channel.BREATH;
import static life.shizune.mistinn.living.Channel.CAGE;
import static life.shizune.mistinn.living.Channel.CHEST_PITCH;
import static life.shizune.mistinn.living.Channel.CHEST_ROLL;
import static life.shizune.mistinn.living.Channel.CURL_YAW;
import static life.shizune.mistinn.living.Channel.FIRE;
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
import static life.shizune.mistinn.living.Channel.LEFT_HIND_LOOSE;
import static life.shizune.mistinn.living.Channel.LEFT_WING_FOLD;
import static life.shizune.mistinn.living.Channel.LEFT_WING_RAISE;
import static life.shizune.mistinn.living.Channel.LEFT_WING_SWEEP;
import static life.shizune.mistinn.living.Channel.LEFT_WING_TWIST;
import static life.shizune.mistinn.living.Channel.LIDS;
import static life.shizune.mistinn.living.Channel.RIGHT_FORE_LOOSE;
import static life.shizune.mistinn.living.Channel.RIGHT_FORE_Z;
import static life.shizune.mistinn.living.Channel.RIGHT_HIND_LOOSE;
import static life.shizune.mistinn.living.Channel.RIGHT_WING_FOLD;
import static life.shizune.mistinn.living.Channel.RIGHT_WING_RAISE;
import static life.shizune.mistinn.living.Channel.RIGHT_WING_SWEEP;
import static life.shizune.mistinn.living.Channel.RIGHT_WING_TWIST;
import static life.shizune.mistinn.living.Channel.RISE;
import static life.shizune.mistinn.living.Channel.SAILS;
import static life.shizune.mistinn.living.Channel.SIT;
import static life.shizune.mistinn.living.Channel.SURGE;
import static life.shizune.mistinn.living.Channel.SWAY;
import static life.shizune.mistinn.living.Channel.TAIL_BALANCE;
import static life.shizune.mistinn.living.Channel.TAIL_PITCH;
import static life.shizune.mistinn.living.Channel.TAIL_YAW;
import static life.shizune.mistinn.living.Channel.THROAT;
import static life.shizune.mistinn.living.Channel.TOPPLE;

import life.shizune.mistinn.living.Clip;

/** What the white dragon does only where it is shown: before a fight, and after one that was lost. */
final class DragonShown {
	/** 白丘: folded under itself, its sails laid over it, its head round against its own flank. It breathes, and nothing else. */
	public static final Clip LAIN = lying("lain", 6.0F, true)
		.key(HEAVE, 0, -4.3, 3, -4.15, 6, -4.3)
		.key(LEFT_WING_RAISE, 0, 10, 3, 12, 6, 10).key(RIGHT_WING_RAISE, 0, 10, 3, 12, 6, 10)
		.key(TAIL_YAW, 0, 0, 6, 0).key(CURL_YAW, 0, 0, 6, 0)
		.key(BREATH, 0, 1.0, 3, 1.8, 6, 1.0);

	/** Still lying there: the end of its tail is drawn away over the salt, and laid round it. */
	public static final Clip TAIL_AWAY = lying("tail_away", 32.0F, false)
		.key(HEAVE, 0, -4.3, 3, -4.15, 6, -4.3, 10, -4.1, 14, -4.3, 18, -4.1, 22, -4.3, 26, -4.1, 32, -4.3)
		.key(LEFT_WING_RAISE, 0, 10, 3, 12, 6, 10, 32, 10).key(RIGHT_WING_RAISE, 0, 10, 3, 12, 6, 10, 32, 10)
		.key(TAIL_YAW, 0, 0, 1.2, -1.5, 3.4, 16, 4.8, 24, 6, 25, 32, 25)
		.key(CURL_YAW, 0, 0, 1.0, -0.6, 3.6, 7, 5.0, 11, 6, 11.5, 32, 11.5)
		.key(BREATH, 0, 1.0, 3, 1.8, 6, 1.0, 10, 1.8, 14, 1.0, 18, 1.8, 22, 1.0, 26, 2.0, 32, 1.0);

	/** Back at its mark, coiled on the side clear of the pillar behind it. */
	public static final Clip COILED = lying("coiled", 18.0F, false)
		.key(HEAVE, 0, -4.3, 4, -4.1, 8, -4.3, 12, -4.1, 16, -4.3, 18, -4.3)
		.key(LEFT_WING_RAISE, 0, 10, 18, 10).key(RIGHT_WING_RAISE, 0, 10, 18, 10)
		.key(TAIL_YAW, 0, -25, 18, -25).key(CURL_YAW, 0, -11.5, 18, -11.5)
		.key(BREATH, 0, 1.0, 4, 1.8, 8, 1.0, 12, 1.8, 16, 1.0, 18, 1.0);

	/** Its sails fill, and are let fall, and fill again and stand; then it gets up under them, and its head goes up out of sight. */
	public static final Clip WAKES = new Clip("wakes", 15.0F, false)
		.key(KNEEL, 0, 1, 6.4, 1, 9.0, 0.12, 9.8, 0).key(SIT, 0, 1, 7.4, 1, 10.0, 0.1, 10.8, 0)
		.key(HEAVE, 0, -4.3, 5.8, -4.0, 6.6, -4.4, 9.2, -1.0, 11.0, 0.2, 12.4, 0)
		.key(CHEST_PITCH, 0, 0, 6.4, 0, 8.0, -6, 9.6, -2, 11.4, 0)
		.key(CHEST_ROLL, 0, 0, 7.0, 0, 8.0, 4, 9.0, -3, 10.4, 0)
		.key(SURGE, 0, 0, 7.0, 0, 8.4, 0.5, 10.6, 0)
		.key(HEAD_X, 0, 7, 5.0, 7, 6.8, 6.75, 8.6, 1.2, 10.0, 0, 15, 0)
		.key(HEAD_Y, 0, -7, 5.0, -7, 7.0, -5.2, 9.0, -3.4, 11.4, 2.6, 13.6, 4.4, 15, 4.4)
		.key(HEAD_Z, 0, -6, 5.0, -6, 7.0, -4.3, 9.0, 0, 11.4, -1.0, 13.6, -1.6, 15, -1.6)
		.key(HEAD_YAW, 0, 130, 5.0, 130, 7.0, 82, 9.0, 12, 10.4, 0, 15, 0)
		.key(HEAD_PITCH, 0, 0, 7.0, 6, 9.0, 12, 11.4, -6, 13.6, 4, 15, 8)
		.key(BOW_Y, 0, 0, 10.0, 0, 13.0, 0.8, 15, 0.8)
		.key(LIDS, 0, 1, 4.6, 1, 5.4, 0.5, 6.0, 0.9, 7.2, 0.35, 15, 0.3)
		.key(LEFT_WING_RAISE, 0, 10, 1.4, 16, 2.6, 19, 3.6, 10, 6.2, 21, 8.0, 12, 9.4, 23, 11.4, 15, 13.6, 10, 14.8, 0)
		.key(RIGHT_WING_RAISE, 0, 10, 1.6, 14, 2.9, 18, 3.9, 9, 6.5, 20, 8.2, 11, 9.6, 22, 11.7, 14, 13.8, 9, 14.9, 0)
		.key(LEFT_WING_SWEEP, 0, 0, 3.0, -5, 6.2, -7, 9.4, -3, 12.0, 0)
		.key(RIGHT_WING_SWEEP, 0, 0, 3.2, -5, 6.5, -7, 9.6, -3, 12.2, 0)
		.key(LEFT_WING_FOLD, 0, -0.1, 1.4, -0.16, 2.7, -0.5, 3.8, -0.36, 6.4, -0.8, 9.6, -0.84, 11.8, -0.5, 14.0, -0.06, 14.8, 0)
		.key(RIGHT_WING_FOLD, 0, -0.1, 1.6, -0.14, 3.0, -0.48, 4.1, -0.34, 6.7, -0.8, 9.8, -0.84, 12.0, -0.5, 14.2, -0.06, 14.9, 0)
		.key(LEFT_WING_TWIST, 0, 10, 2.4, -6, 3.6, 8, 5.4, -10, 7.4, 0).key(RIGHT_WING_TWIST, 0, 10, 2.6, -6, 3.8, 8, 5.7, -10, 7.6, 0)
		.key(SAILS, 0, 0, 5.0, 0, 6.6, 0.35, 11.0, 0.15, 15, 0)
		.key(TAIL_PITCH, 0, -12, 7.0, -12, 9.4, -6, 11.7, -1, 13.6, 0)
		.key(TAIL_YAW, 0, -25, 6.4, -25, 8.8, -10, 10.9, 6, 12.8, -1.5, 14.6, 0).key(CURL_YAW, 0, -11.5, 6.6, -11.5, 8.9, -5.5, 11.2, -0.4, 12.8, 0.3, 14.8, 0)
		.key(BREATH, 0, 1.0, 1.2, 2.6, 3.4, 0.4, 5.6, 3.2, 8.0, 0.6, 15, 1.2)
		.key(INTENT, 0, 1, 15, 1);

	/** Its head comes down out of the mist until it is level with whoever stands there; it goes after a light they hold, and breathes on it. */
	public static final Clip LOOMS = new Clip("looms", 17.0F, false)
		.key(HEAD_Y, 0, 4.4, 1.2, 3.8, 3.2, -1.4, 5.0, -5.6, 6.0, -5.9, 9.0, -5.7, 12.0, -5.9, 13.4, -5.5, 14.2, -5.9, 17, -5.9)
		.key(HEAD_Z, 0, -1.6, 1.2, -1.2, 3.2, 2.0, 5.0, 3.0, 6.0, 3.0, 9.0, 3.3, 12.0, 3.2, 13.4, 2.6, 14.2, 3.2, 17, 3.1)
		.key(HEAD_X, 0, 0, 5.6, 0, 7.4, 0.55, 8.4, 0.6, 10.2, -0.6, 11.2, -0.6, 12.6, 0, 17, 0)
		.key(HEAD_YAW, 0, 0, 5.6, 0, 7.4, 7, 8.4, 7, 10.2, -7, 11.2, -7, 12.6, 0, 17, 0)
		.key(HEAD_ROLL, 0, 0, 7.6, 0, 8.6, -9, 9.6, -8, 11.0, 6, 12.6, 0, 17, 0)
		.key(HEAD_PITCH, 0, 8, 1.2, 10, 3.2, 18, 5.0, 4, 6.0, 1, 12.6, 1, 13.4, -4, 14.2, 3, 17, 2)
		.key(CHEST_PITCH, 0, 0, 3.6, 4, 5.4, 6, 14.0, 6, 17, 5)
		.key(RISE, 0, 0, 3.6, -0.7, 5.4, -1.1, 17, -1.1)
		.key(BOW_Y, 0, 0.8, 3.0, 1.0, 5.4, 0)
		.key(JAW, 0, 0, 12.8, 0, 13.4, 6, 13.9, 9, 15.4, 5, 16.4, 0)
		.key(LIDS, 0, 0.3, 4.4, 0.45, 5.6, 0.1, 6.9, 0.08, 7.05, 1, 7.25, 0.05, 11.4, 0.1, 13.4, 0.5, 14.4, 0.35, 17, 0.4)
		.key(THROAT, 0, 0, 12.6, 0, 13.6, 0.25, 14.8, 0)
		.key(BREATH, 0, 1.2, 4.6, 0.2, 6.0, 1.0, 9.0, 0.2, 11.6, 1.0, 13.4, 2.8, 15.2, -1.2, 17, 0.4)
		.key(TAIL_YAW, 0, 0, 7.0, 7, 11.0, -7, 15.0, 0)
		.key(INTENT, 0, 1, 4.4, 1, 5.8, 0.55, 12.4, 0.55, 13.2, 1, 17, 1);

	/** In the dark: the light comes up its breast from the lowest rib, and it goes down over it. */
	public static final Clip KINDLES = new Clip("kindles", 5.0F, false)
		.key(HEAD_Y, 0, -5.9, 1.4, -5.0, 3.4, -3.4, 5, -3.0)
		.key(HEAD_Z, 0, 3.1, 1.4, 1.2, 3.4, -1.0, 5, -1.4)
		.key(HEAD_PITCH, 0, 2, 1.4, 8, 3.4, 22, 5, 26)
		.key(CHEST_PITCH, 0, 5, 2.0, 2, 5, -3)
		.key(RISE, 0, -1.1, 2.0, -0.7, 5, -0.9)
		.key(HEAVE, 0, 0, 2.4, -0.3, 5, -0.8)
		.key(LIDS, 0, 0.4, 1.0, 1, 2.6, 0.8, 3.2, 0.1, 5, 0.1)
		.key(CAGE, 0, 0, 0.6, 0.15, 2.2, 0.5, 5, 0.8)
		.key(FIRE, 0, 0, 0.5, 0.1, 2.2, 0.7, 5, 1.1)
		.key(THROAT, 0, 0, 2.6, 0, 4.4, 0.5, 5, 0.6)
		.key(BREATH, 0, 0.4, 1.2, 3.0, 2.4, 0.6, 4.0, 3.6, 5, 3.4)
		.key(TAIL_PITCH, 0, 0, 2.0, 0, 5, 2.1)
		.key(TAIL_BALANCE, 0, 0, 3.8, 0.96, 5, 0.96)
		.key(INTENT, 0, 1, 5, 1);

	/** Its head comes down to somebody who lies there, stays, and is taken away again. */
	public static final Clip PEERS = new Clip("peers", 5.8F, false)
		.key(HEAD_Y, 0, 0, 0.41, -0.4, 1.38, -5.2, 2, -7.0, 2.35, -7.1, 3.59, -6.9, 4.21, -7.0, 4.97, -4.0, 5.8, 0)
		.key(HEAD_Z, 0, 0, 0.41, -0.2, 1.38, 1.8, 2, 2.4, 3.59, 2.5, 4.21, 2.2, 4.97, 0.6, 5.8, 0)
		.key(HEAD_X, 0, 0, 4.07, 0, 4.55, -1.2, 5.11, -1.8, 5.8, 0)
		.key(HEAD_YAW, 0, 0, 4, 0, 4.55, -20, 5.11, -30, 5.8, 0)
		.key(HEAD_ROLL, 0, 0, 2.35, 0, 2.9, 10, 3.73, 9, 4.28, 0)
		.key(HEAD_PITCH, 0, 0, 0.83, 14, 2, 12, 2.35, 9, 4, 9, 4.97, 4, 5.8, 0)
		.key(CHEST_PITCH, 0, 0, 1.38, 5, 2.07, 8, 4.14, 8, 5.11, 1, 5.8, 0)
		.key(RISE, 0, 0, 1.38, -0.9, 2.07, -1.5, 4.14, -1.5, 5.24, 0)
		.key(JAW, 0, 0, 2.21, 0, 2.76, 3, 3.45, 0)
		.key(LIDS, 0, 0, 1.79, 0.3, 3.17, 0.25, 3.31, 1, 3.52, 0.3, 4.14, 0.5, 4.83, 0.2, 5.8, 0)
		.key(BREATH, 0, 0.4, 1.93, 0.2, 2.62, 2.2, 3.45, -0.8, 4.42, 1.0, 5.8, 0.3)
		.key(TAIL_YAW, 0, 0, 2.07, 5, 4.14, -5, 5.8, 0)
		.key(INTENT, 0, 0, 0.69, 1, 4.83, 1, 5.66, 0);

	/** 倒下: it is done for, stands all the same, and looks at whoever did it; then its forelegs go, and its hind legs after them, and last of all its neck. */
	public static final Clip DIES = new Clip("dies", 60.0F, false)
		.key(SURGE, 0, 0, 0.3, -1.4, 0.9, -0.6, 1.7, 0.5, 2.6, 0, 60, 0)
		.key(SWAY, 0, 0, 0.5, 0.7, 1.4, -0.9, 2.4, 0.5, 3.4, -0.2, 4.2, 0, 60, 0)
		.key(CHEST_ROLL, 0, 0, 0.5, 6, 1.4, -8, 2.4, 5, 3.4, -3, 4.3, 0, 60, 0)
		.key(CHEST_PITCH, 0, 0, 0.35, -8, 1.2, 3, 2.4, -2, 3.3, 2, 4.0, 9, 4.6, 0, 60, 0)
		.key(KNEEL, 0, 0, 1.0, 0.2, 1.8, 0.06, 2.9, 0.12, 3.4, 0.3, 4.15, 1, 60, 1)
		.key(SIT, 0, 0, 3.3, 0, 4.1, 0.35, 4.9, 1, 60, 1)
		.key(HEAVE, 0, 0, 0.9, -0.7, 1.8, -0.2, 2.9, -0.5, 3.5, -1.3, 4.2, -4.3, 4.45, -3.9, 4.75, -4.35, 60, -4.35)
		.key(HEAD_Y, 0, 0, 0.35, 3.4, 1.1, -2.6, 2.1, 0.6, 3.2, 1.4, 4.1, 0.4, 4.4, -1.6, 5.0, -1.2, 5.9, -3.6, 6.7, -7.0, 6.95, -6.7, 7.25, -7.1, 60, -7.1)
		.key(HEAD_Z, 0, 0, 0.35, -1.8, 1.1, 0.6, 2.1, -0.4, 3.2, 0, 4.3, 0.8, 5.9, 2.4, 6.8, 3.9, 60, 3.9)
		.key(BOW_Y, 0, 0, 5.0, 0, 6.8, -2.2, 60, -2.2)
		.key(HEAD_X, 0, 0, 0.6, -1.0, 1.5, 1.4, 2.4, -0.3, 3.4, 0, 5.0, 0.5, 5.9, 1.0, 6.8, 1.6, 60, 1.6)
		.key(HEAD_YAW, 0, 0, 1.4, 10, 2.4, 0, 5.0, 4, 6.8, 14, 60, 14)
		.key(HEAD_PITCH, 0, 0, 0.35, -22, 1.1, 12, 2.1, 2, 3.4, 0, 4.4, 12, 5.0, 3, 6.0, 10, 6.8, -1, 60, -1)
		.key(HEAD_ROLL, 0, 0, 0.5, 12, 1.4, -10, 2.4, 2, 5.0, -4, 6.8, -11, 60, -11)
		.key(JAW, 0, 0, 0.2, 34, 1.0, 12, 1.9, 16, 3.2, 7, 4.2, 20, 4.9, 9, 6.7, 12, 8.4, 5, 60, 5)
		.key(LIDS, 0, 0, 0.15, 0.9, 0.8, 0.2, 2.1, 0.05, 4.2, 0.3, 6.6, 0.45, 8.6, 1, 60, 1)
		.key(LEFT_WING_RAISE, 0, 0, 0.5, 24, 1.4, 34, 2.4, 22, 3.6, 26, 4.4, 40, 5.2, 4, 6.0, -26, 6.4, -22, 60, -24)
		.key(RIGHT_WING_RAISE, 0, 0, 0.4, 30, 1.2, 20, 2.3, 30, 3.6, 20, 4.4, 34, 5.4, 2, 6.3, -32, 6.7, -28, 60, -30)
		.key(LEFT_WING_FOLD, 0, 0, 0.6, -0.4, 1.5, -0.52, 2.4, -0.3, 3.6, -0.34, 4.4, -0.55, 5.8, -0.5, 7.2, -0.42, 60, -0.42)
		.key(RIGHT_WING_FOLD, 0, 0, 0.5, -0.46, 1.3, -0.3, 2.4, -0.44, 3.6, -0.3, 4.4, -0.5, 6.0, -0.4, 7.4, -0.3, 60, -0.3)
		.key(TAIL_YAW, 0, 0, 0.5, -16, 1.6, 14, 2.8, -7, 4.2, 4, 5.2, 9, 60, 9)
		.key(TAIL_PITCH, 0, 0, 0.6, 12, 2.0, 3, 3.4, 2, 4.8, -12, 60, -12)
		.key(CAGE, 0, 0, 0.4, 0.7, 2.4, 0.2, 4.2, 0, 60, 0)
		.key(FIRE, 0, 0, 0.3, 0.7, 1.4, -0.2, 2.6, 0.3, 4.2, 0, 60, 0)
		.key(BREATH, 0, 0, 0.4, 3.0, 1.6, -0.6, 2.8, 2.6, 4.2, -1.4, 5.6, 1.2, 7.4, -2.4, 9.4, 0, 60, 0)
		.key(INTENT, 0, 0, 0.1, 1, 60, 1);

	/** It has been lying on its side already: it lies there, and there is less and less of it. */
	public static final Clip STILL_LEFT = new Clip("still_left", 60.0F, false)
		.key(TOPPLE, 0, 76, 1.2, 73, 2.6, 78, 60, 78).key(HEAVE, 0, -2.9, 1.2, -2.8, 2.6, -3.0, 60, -3.0).key(SWAY, 0, 0.4, 60, 0.4)
		.key(KNEEL, 0, 0.35, 60, 0.35).key(SIT, 0, 0.3, 60, 0.3)
		.key(HEAD_Y, 0, -5.8, 1.6, -4.2, 3.0, -4.0, 4.2, -5.9, 60, -5.9).key(HEAD_X, 0, 0.8, 60, 0.8)
		.key(HEAD_ROLL, 0, -38, 1.8, -24, 3.0, -24, 4.3, -42, 60, -42)
		.key(JAW, 0, 9, 1.6, 22, 4.2, 10, 60, 10).key(LIDS, 0, 0.4, 1.6, 0.1, 4.2, 0.5, 6.4, 1, 60, 1)
		.key(LEFT_HIND_LOOSE, 0, 1, 60, 1).key(RIGHT_HIND_LOOSE, 0, 1, 60, 1).key(LEFT_FORE_LOOSE, 0, 1, 60, 1).key(RIGHT_FORE_LOOSE, 0, 1, 60, 1)
		.key(RIGHT_FORE_Z, 0, 0, 1.4, 0.8, 3.4, 0, 60, 0)
		.key(BREATH, 0, 2.2, 1.6, 3.2, 4.4, -2.0, 7.0, 0, 60, 0).key(INTENT, 0, 1, 60, 1);
	public static final Clip STILL_RIGHT = STILL_LEFT.mirror("still_right");

	private DragonShown() {
	}

	/** Folded up on the salt, whatever the rest of it is about. */
	private static Clip lying(final String name, final float length, final boolean round) {
		return new Clip(name, length, round)
			.key(KNEEL, 0, 1, length, 1).key(SIT, 0, 1, length, 1)
			.key(HEAD_X, 0, 7, length, 7).key(HEAD_Y, 0, -7, length, -7).key(HEAD_Z, 0, -6, length, -6).key(HEAD_YAW, 0, 130, length, 130)
			.key(LIDS, 0, 1, length, 1)
			.key(LEFT_WING_FOLD, 0, -0.1, length, -0.1).key(RIGHT_WING_FOLD, 0, -0.1, length, -0.1)
			.key(LEFT_WING_TWIST, 0, 10, length, 10).key(RIGHT_WING_TWIST, 0, 10, length, 10)
			.key(TAIL_PITCH, 0, -12, length, -12)
			.key(INTENT, 0, 1, length, 1);
	}
}
