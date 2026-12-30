package life.shizune.mistinn.dragon;

import static life.shizune.mistinn.living.Channel.BREATH;
import static life.shizune.mistinn.living.Channel.CAGE;
import static life.shizune.mistinn.living.Channel.CHEST_PITCH;
import static life.shizune.mistinn.living.Channel.CHEST_ROLL;
import static life.shizune.mistinn.living.Channel.CHEST_YAW;
import static life.shizune.mistinn.living.Channel.FIRE;
import static life.shizune.mistinn.living.Channel.HEAD_PITCH;
import static life.shizune.mistinn.living.Channel.HEAD_ROLL;
import static life.shizune.mistinn.living.Channel.HEAD_X;
import static life.shizune.mistinn.living.Channel.HEAD_Y;
import static life.shizune.mistinn.living.Channel.HEAD_YAW;
import static life.shizune.mistinn.living.Channel.HEAD_Z;
import static life.shizune.mistinn.living.Channel.INTENT;
import static life.shizune.mistinn.living.Channel.JAW;
import static life.shizune.mistinn.living.Channel.LEFT_FORE_HELD;
import static life.shizune.mistinn.living.Channel.LEFT_FORE_Y;
import static life.shizune.mistinn.living.Channel.LEFT_FORE_Z;
import static life.shizune.mistinn.living.Channel.LEFT_WING_FOLD;
import static life.shizune.mistinn.living.Channel.LEFT_WING_RAISE;
import static life.shizune.mistinn.living.Channel.LEFT_WING_TWIST;
import static life.shizune.mistinn.living.Channel.LIDS;
import static life.shizune.mistinn.living.Channel.RIGHT_WING_FOLD;
import static life.shizune.mistinn.living.Channel.RIGHT_WING_RAISE;
import static life.shizune.mistinn.living.Channel.RISE;
import static life.shizune.mistinn.living.Channel.SWAY;
import static life.shizune.mistinn.living.Channel.TAIL_BALANCE;
import static life.shizune.mistinn.living.Channel.TAIL_PITCH;
import static life.shizune.mistinn.living.Channel.TAIL_YAW;
import static life.shizune.mistinn.living.Channel.THROAT;

import life.shizune.mistinn.living.Clip;

/**
 * What the white dragon does when it is about nothing: it looks, it listens, it counts its lamps and stands between them and
 * the wind. None of these takes a foot from the ground, so any of them may be going while it walks, and any may be broken off.
 */
public final class DragonEase {
	public static final Clip LOOK_LEFT = new Clip("look_left", 3.6F, false)
		.key(HEAD_YAW, 0, 0, 0.8, 38, 1.2, 44, 2.1, 42, 2.9, 6, 3.5, 0)
		.key(HEAD_X, 0, 0, 0.9, 2.2, 2.2, 2.4, 3.4, 0)
		.key(HEAD_Y, 0, 0, 0.9, 0.7, 1.6, 0.9, 2.3, 0.6, 3.4, 0)
		.key(HEAD_ROLL, 0, 0, 0.8, -6, 2.0, -3, 3.2, 0)
		.key(LIDS, 0, 0, 0.35, 0.8, 0.55, 0, 2.5, 0, 2.62, 0.9, 2.8, 0)
		.key(CHEST_YAW, 0, 0, 1.0, 5, 2.2, 5, 3.4, 0)
		.key(TAIL_YAW, 0, 0, 1.0, 6, 2.4, 3, 3.5, 0)
		.key(INTENT, 0, 0, 0.6, 1, 2.6, 1, 3.4, 0);
	public static final Clip LOOK_RIGHT = LOOK_LEFT.mirror("look_right");

	/** 嗅: the nose put down along the salt, and what it finds there breathed in, three short and one long. */
	public static final Clip SNIFF = new Clip("sniff", 4.0F, false)
		.key(HEAD_Y, 0, 0, 0.9, -5.6, 1.6, -6.0, 2.4, -5.8, 3.0, -4.6, 3.9, 0)
		.key(HEAD_Z, 0, 0, 0.9, 0.6, 2.4, 1.4, 3.8, 0)
		.key(HEAD_X, 0, 0, 0.9, 0.9, 1.7, -0.7, 2.5, 0.4, 3.6, 0)
		.key(HEAD_YAW, 0, 0, 0.9, 9, 1.7, -8, 2.5, 4, 3.6, 0)
		.key(HEAD_PITCH, 0, 0, 0.9, 14, 2.4, 9, 3.6, 0)
		.key(RISE, 0, 0, 0.9, -0.7, 2.4, -0.7, 3.8, 0)
		.key(JAW, 0, 0, 1.1, 2, 1.25, 0, 1.5, 2, 1.65, 0, 1.9, 2, 2.05, 0, 2.9, 5, 3.4, 0)
		.key(BREATH, 0, 0, 1.0, 0.8, 1.25, 1.3, 1.4, 1.0, 1.65, 1.6, 1.8, 1.3, 2.05, 2.0, 2.8, 3.0, 3.4, -0.4, 4.0, 0)
		.key(LIDS, 0, 0, 0.9, 0.4, 2.4, 0.6, 3.2, 0)
		.key(INTENT, 0, 0, 0.6, 1, 2.8, 1, 3.8, 0);

	/** 偏頭: one eye laid on you, and then the other. */
	public static final Clip TILT_LEFT = new Clip("tilt_left", 2.8F, false)
		.key(HEAD_ROLL, 0, 0, 0.5, 23, 1.2, 25, 1.7, -14, 2.2, -12, 2.7, 0)
		.key(HEAD_X, 0, 0, 0.5, 1.1, 1.2, 1.1, 1.7, -0.8, 2.6, 0)
		.key(HEAD_YAW, 0, 0, 0.5, -20, 1.2, -22, 1.7, 14, 2.6, 0)
		.key(HEAD_Y, 0, 0, 0.6, -1.4, 1.7, -1.8, 2.6, 0)
		.key(HEAD_Z, 0, 0, 0.6, 0.6, 1.8, 1.0, 2.6, 0)
		.key(LIDS, 0, 0, 1.1, 0, 1.22, 0.9, 1.4, 0, 2.7, 0)
		.key(INTENT, 0, 0, 0.4, 0.7, 2.0, 0.7, 2.7, 0);
	public static final Clip TILT_RIGHT = TILT_LEFT.mirror("tilt_right");

	/** 數燈: its head goes from one to the next of them, stopping a moment at each, and once goes back. */
	public static final Clip COUNT = new Clip("count", 6.4F, false)
		.key(HEAD_YAW, 0, 0, 0.6, 58, 1.0, 58, 1.35, 88, 1.8, 88, 2.4, 20, 2.8, 20, 3.2, -46, 3.6, -46, 3.95, -82, 4.4, -82, 4.8, -44, 5.2, -44, 6.2, 0)
		.key(HEAD_X, 0, 0, 0.6, 3.2, 1.0, 3.2, 1.35, 4.4, 1.8, 4.4, 2.4, 1.0, 2.8, 1.0, 3.2, -2.8, 3.6, -2.8, 3.95, -4.4, 4.4, -4.4, 4.8, -2.8, 5.2, -2.8, 6.2, 0)
		.key(HEAD_Z, 0, 0, 0.8, -1.8, 1.6, -4.0, 2.6, -2.0, 4.1, -4.0, 5.0, -1.8, 6.2, 0)
		.key(HEAD_Y, 0, 0, 0.8, 0.4, 1.6, -0.8, 2.6, 0.9, 4.1, -0.8, 5.0, 0.2, 6.2, 0)
		.key(HEAD_ROLL, 0, 0, 1.5, -9, 2.6, 0, 4.1, 9, 5.2, 0)
		.key(LIDS, 0, 0, 1.0, 0, 1.15, 0.8, 1.35, 0, 2.8, 0, 2.95, 0.8, 3.15, 0, 4.4, 0, 4.55, 0.9, 4.8, 0, 6.2, 0)
		.key(CHEST_YAW, 0, 0, 1.4, 8, 2.6, 0, 4.0, -8, 5.4, 0)
		.key(INTENT, 0, 0, 0.5, 1, 5.3, 1, 6.2, 0);

	/** 替火擋風: a wing let down on that side with the lamps in behind it, and its own neck laid round them. */
	public static final Clip SHELTER_LEFT = new Clip("shelter_left", 4.6F, false)
		.key(LEFT_WING_RAISE, 0, 0, 0.9, -40, 3.2, -42, 4.2, 0)
		.key(LEFT_WING_FOLD, 0, 0, 0.9, -0.44, 3.2, -0.46, 4.3, 0)
		.key(LEFT_WING_TWIST, 0, 0, 0.9, 24, 3.2, 24, 4.2, 0)
		.key(CHEST_ROLL, 0, 0, 0.9, -5, 3.2, -5, 4.2, 0)
		.key(HEAD_X, 0, 0, 1.0, 4.2, 3.2, 4.4, 4.4, 0)
		.key(HEAD_YAW, 0, 0, 1.0, 82, 3.2, 86, 4.3, 0)
		.key(HEAD_Y, 0, 0, 1.0, -3.0, 3.2, -3.4, 4.4, 0)
		.key(HEAD_Z, 0, 0, 1.0, -4.0, 3.2, -4.4, 4.4, 0)
		.key(LIDS, 0, 0, 1.2, 0.5, 2.0, 0.9, 2.8, 0.6, 3.6, 0)
		.key(BREATH, 0, 0, 1.4, 1.2, 3.2, 0.8, 4.4, 0)
		.key(FIRE, 0, 0, 1.4, 0.3, 3.0, 0.4, 4.4, 0)
		.key(INTENT, 0, 0, 0.7, 1, 3.4, 1, 4.4, 0);
	public static final Clip SHELTER_RIGHT = SHELTER_LEFT.mirror("shelter_right");

	/** Of two minds: its weight goes one way and does not follow. */
	public static final Clip WAVER_LEFT = new Clip("waver_left", 1.7F, false)
		.key(SWAY, 0, 0, 0.35, 0.55, 0.75, 0.6, 1.15, -0.25, 1.6, 0)
		.key(CHEST_YAW, 0, 0, 0.35, 7, 0.75, 7, 1.15, -4, 1.6, 0)
		.key(HEAD_X, 0, 0, 0.3, 1.8, 0.75, 1.9, 1.1, -0.9, 1.6, 0)
		.key(HEAD_YAW, 0, 0, 0.3, 20, 0.75, 18, 1.1, -10, 1.6, 0)
		.key(HEAD_Y, 0, 0, 0.4, -1.1, 1.1, -0.4, 1.6, 0)
		.key(JAW, 0, 0, 0.5, 6, 0.9, 0)
		.key(INTENT, 0, 0, 0.3, 0.5, 1.1, 0.4, 1.6, 0);
	public static final Clip WAVER_RIGHT = WAVER_LEFT.mirror("waver_right");

	/** 噴氣: a stroke that did not come off. */
	public static final Clip SNORT = new Clip("snort", 1.7F, false)
		.key(HEAD_PITCH, 0, 0, 0.35, -11, 0.6, 17, 1.0, 5, 1.6, 0)
		.key(HEAD_Y, 0, 0, 0.35, 0.8, 0.62, -1.9, 1.6, 0)
		.key(HEAD_ROLL, 0, 0, 0.6, 6, 0.8, -6, 1.1, 0)
		.key(BREATH, 0, 0, 0.4, 2.0, 0.65, -1.4, 1.2, 0.8, 1.7, 0)
		.key(JAW, 0, 0, 0.5, 0, 0.62, 8, 1.0, 0)
		.key(LIDS, 0, 0, 0.55, 0.7, 0.9, 0)
		.key(CHEST_PITCH, 0, 0, 0.35, -2, 0.62, 3, 1.4, 0)
		.key(INTENT, 0, 0, 0.3, 0.4, 0.9, 0.4, 1.5, 0);

	/** 低吼: held low and level, teeth a little apart, the light come up behind them. */
	public static final Clip GROWL = new Clip("growl", 3.0F, false)
		.key(HEAD_Y, 0, 0, 0.6, -3.4, 2.2, -3.8, 2.9, 0)
		.key(HEAD_Z, 0, 0, 0.6, 0.6, 2.2, 1.0, 2.9, 0)
		.key(HEAD_PITCH, 0, 0, 0.6, 4, 2.2, 2, 2.9, 0)
		.key(RISE, 0, 0, 0.7, -0.7, 2.2, -0.8, 2.9, 0)
		.key(JAW, 0, 0, 0.6, 7, 1.2, 9, 1.5, 7, 2.1, 10, 2.6, 0)
		.key(LIDS, 0, 0, 0.6, 0.25, 2.3, 0.3, 2.8, 0)
		.key(FIRE, 0, 0, 0.7, 0.5, 2.2, 0.6, 3.0, 0)
		.key(THROAT, 0, 0, 0.8, 0.5, 2.0, 0.6, 2.6, 0)
		.key(CAGE, 0, 0, 0.8, 0.24, 2.2, 0.24, 2.9, 0)
		.key(LEFT_WING_RAISE, 0, 0, 0.8, 7, 2.2, 7, 2.9, 0)
		.key(RIGHT_WING_RAISE, 0, 0, 0.8, 7, 2.2, 7, 2.9, 0)
		.key(BREATH, 0, 0, 0.5, 1.6, 2.2, -0.6, 3.0, 0.4)
		.key(TAIL_YAW, 0, 0, 0.5, 0.3, 1.55, 3.4, 2.5, 1.4, 3, 0)
		.key(TAIL_BALANCE, 0, 0.94, 2.32, 0.94, 3, 0)
		.key(TAIL_PITCH, 0, 0, 0.65, -1.1, 2.15, -1.3, 2.95, 0)
		.key(INTENT, 0, 0, 0.5, 0.2, 2.2, 0.2, 2.9, 0);

	/** The wings shaken out a little way and laid to again, first one and then the other. */
	public static final Clip SETTLE = new Clip("settle", 2.4F, false)
		.key(LEFT_WING_RAISE, 0, 0, 0.4, 15, 0.8, -4, 1.2, 0)
		.key(LEFT_WING_FOLD, 0, 0, 0.4, -0.22, 0.9, 0.04, 1.3, 0)
		.key(RIGHT_WING_RAISE, 0, 0, 0.5, 0, 0.9, 16, 1.35, -4, 1.8, 0)
		.key(RIGHT_WING_FOLD, 0, 0, 0.5, 0, 0.9, -0.22, 1.4, 0.04, 1.8, 0)
		.key(CHEST_ROLL, 0, 0, 0.45, 2.5, 0.95, -2.5, 1.6, 0)
		.key(RISE, 0, 0, 0.6, 0.25, 1.6, 0);

	/** One foot drawn back through the salt. */
	public static final Clip PAW_LEFT = new Clip("paw_left", 2.6F, false)
		.key(SWAY, 0, 0, 0.45, -0.45, 1.7, -0.4, 2.4, 0)
		.key(CHEST_ROLL, 0, 0, 0.5, 4, 1.7, 3, 2.4, 0)
		.key(LEFT_FORE_Z, 0, 0, 0.3, 0, 0.65, 1.5, 1.25, -0.9, 1.5, 0, 2.6, 0)
		.key(LEFT_FORE_Y, 0, 0, 0.3, 0, 0.5, 0.7, 0.72, 0.1, 1.25, 0.1, 1.36, 0.45, 1.6, 0).hit(LEFT_FORE_Y, 1.6)
		.key(LEFT_FORE_HELD, 0, 0, 0.26, 0, 0.4, 1, 1.8, 1, 1.9, 0)
		.key(HEAD_Y, 0, 0, 0.7, -2.2, 1.7, -2.0, 2.5, 0)
		.key(HEAD_PITCH, 0, 0, 0.7, 7, 1.7, 5, 2.5, 0)
		.key(JAW, 0, 0, 0.9, 5, 1.5, 0)
		.key(INTENT, 0, 0, 0.5, 0.2, 1.7, 0.2, 2.4, 0);
	public static final Clip PAW_RIGHT = PAW_LEFT.mirror("paw_right");

	/** The last of its lamps: taken into its mouth, held there, and let out again. */
	public static final Clip SWALLOW = new Clip("swallow", 5.6F, false)
		.key(HEAD_X, 0, 0, 0.8, 2.6, 1.4, 2.4, 2.4, 0.4, 3.6, 0.6, 4.4, 2.2, 5.4, 0)
		.key(HEAD_YAW, 0, 0, 0.8, 58, 1.4, 54, 2.4, 6, 3.6, 10, 4.4, 50, 5.4, 0)
		.key(HEAD_Z, 0, 0, 0.8, -2.6, 1.4, -2.4, 2.4, -1.0, 4.4, -2.2, 5.4, 0)
		.key(HEAD_Y, 0, 0, 0.8, -0.8, 1.4, -1.0, 2.0, 0.8, 2.8, 1.2, 3.6, -1.8, 4.4, -1.2, 5.4, 0)
		.key(HEAD_PITCH, 0, 0, 1.4, 4, 2.0, -20, 2.8, -24, 3.4, 22, 4.4, 8, 5.4, 0)
		.key(JAW, 0, 0, 0.9, 20, 1.3, 26, 1.55, 3, 3.0, 2, 3.8, 5, 4.3, 24, 4.8, 8, 5.4, 0)
		.key(LIDS, 0, 0, 1.4, 0.3, 2.2, 0.9, 3.0, 1, 3.6, 0.6, 4.4, 0.2, 5.4, 0)
		.key(FIRE, 0, 0, 1.6, 0, 2.6, 0.9, 3.4, 0.4, 4.4, 0)
		.key(THROAT, 0, 1, 1.5, 1, 2.8, 0.7, 3.4, 0.9, 4.2, 1, 5.6, 1)
		.key(BREATH, 0, 0, 1.6, 0.6, 2.8, -0.8, 3.6, 1.8, 5.4, 0.3)
		.key(CHEST_PITCH, 0, 0, 2.6, -4, 3.6, 4, 5.0, 0)
		.key(INTENT, 0, 0, 0.6, 1, 4.6, 1, 5.4, 0);

	private DragonEase() {
	}
}
