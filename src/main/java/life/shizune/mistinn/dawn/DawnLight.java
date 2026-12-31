package life.shizune.mistinn.dawn;

import static life.shizune.mistinn.dawn.DawnDress.BURNS;
import static life.shizune.mistinn.dawn.DawnDress.EARS;
import static life.shizune.mistinn.dawn.DawnDress.PLATES;
import static life.shizune.mistinn.dawn.DawnDress.SNARL;
import static life.shizune.mistinn.living.Channel.BREATH;
import static life.shizune.mistinn.living.Channel.CHEST_PITCH;
import static life.shizune.mistinn.living.Channel.CURL_PITCH;
import static life.shizune.mistinn.living.Channel.GO_AHEAD;
import static life.shizune.mistinn.living.Channel.GO_TURN;
import static life.shizune.mistinn.living.Channel.GO_UP;
import static life.shizune.mistinn.living.Channel.HEAD_PITCH;
import static life.shizune.mistinn.living.Channel.HEAD_ROLL;
import static life.shizune.mistinn.living.Channel.HEAD_Y;
import static life.shizune.mistinn.living.Channel.HEAD_YAW;
import static life.shizune.mistinn.living.Channel.HEAD_Z;
import static life.shizune.mistinn.living.Channel.HEAVE;
import static life.shizune.mistinn.living.Channel.INTENT;
import static life.shizune.mistinn.living.Channel.JAW;
import static life.shizune.mistinn.living.Channel.KNEEL;
import static life.shizune.mistinn.living.Channel.LEFT_FORE_HELD;
import static life.shizune.mistinn.living.Channel.LEFT_FORE_LOOSE;
import static life.shizune.mistinn.living.Channel.LEFT_FORE_Y;
import static life.shizune.mistinn.living.Channel.LEFT_FORE_Z;
import static life.shizune.mistinn.living.Channel.LEFT_HIND_LOOSE;
import static life.shizune.mistinn.living.Channel.LIDS;
import static life.shizune.mistinn.living.Channel.PELVIS_PITCH;
import static life.shizune.mistinn.living.Channel.REAR;
import static life.shizune.mistinn.living.Channel.RIGHT_FORE_HELD;
import static life.shizune.mistinn.living.Channel.RIGHT_FORE_LOOSE;
import static life.shizune.mistinn.living.Channel.RIGHT_FORE_Y;
import static life.shizune.mistinn.living.Channel.RIGHT_FORE_Z;
import static life.shizune.mistinn.living.Channel.RIGHT_HIND_LOOSE;
import static life.shizune.mistinn.living.Channel.RISE;
import static life.shizune.mistinn.living.Channel.SIT;
import static life.shizune.mistinn.living.Channel.SURGE;
import static life.shizune.mistinn.living.Channel.TAIL_HELD;
import static life.shizune.mistinn.living.Channel.TAIL_PITCH;

import life.shizune.mistinn.living.Clip;

/**
 * What the dawnmane does with the light it has gathered: how it goes back along its own tracks, calls to those who are not
 * there and has them come, burns, and goes out. Everything it does so costs it, and is seen coming.
 */
public final class DawnLight {
	/** How far round and how far on {@link #RETURN} goes as it is drawn, in degrees and metres; it is turned and drawn out to wherever the print is. */
	static final float ROUND = 90.0F;
	static final float FAR = 24.0F;
	/** When in it it is gone, and when it is there. */
	static final float GOES = 0.92F;
	static final float THERE = 1.14F;

	/** 歸影: round to face the print, down on its elbows with its eyes on it, and there. What was between the two of them has had it go through. */
	public static final Clip RETURN = new Clip("return", 2.5F, false)
		.key(GO_TURN, 0, 0, 0.12, 0, 0.60, ROUND, 2.5, ROUND).key(GO_AHEAD, 0, 0, 0.70, -0.4, GOES, 0, 1.0, 7.0, THERE, FAR, 1.42, FAR + 2.0, 2.5, FAR + 2.0)
		.key(GO_UP, 0, 0, 0.14, 0, 0.36, 1.3, 0.60, 0, 0.90, 0, 1.0, 0.7, THERE, 0, 2.5, 0).hit(GO_UP, 0.60).hit(GO_UP, THERE)
		.key(HEAVE, 0, 0, 0.5, -1.2, 0.88, -1.9, 1.0, -0.2, 1.16, -1.5, 1.6, -1.1, 2.3, 0).key(SIT, 0, 0, 0.5, 0.3, 0.86, 0.5, 1.0, 0, 2.5, 0)
		.key(KNEEL, 0, 0, 0.5, 0.2, 0.86, 0.3, 0.98, 0, 2.5, 0)
		.key(SURGE, 0, 0, 0.6, -0.8, 0.88, -1.5, 1.02, 0.9, 1.3, -0.3, 2.2, 0).key(CHEST_PITCH, 0, 0, 0.6, 5, 0.88, 7, 1.02, -5, 1.18, 9, 1.7, 3, 2.3, 0)
		.key(PELVIS_PITCH, 0, 0, 0.88, -4, 1.02, 6, 1.18, -9, 1.7, 0)
		.key(HEAD_Y, 0, 0, 0.6, -0.5, 0.88, -0.8, 1.04, 0, 1.2, -0.6, 2.2, 0).key(HEAD_Z, 0, 0, 0.6, -0.6, 0.88, -1.1, 1.04, 0.2, 1.3, -0.6, 2.2, 0)
		.key(HEAD_PITCH, 0, 0, 0.6, 4, 0.88, 8, 1.04, 0, 1.25, 10, 2.0, 0)
		.key(JAW, 0, 0, 0.8, 4, 1.04, 30, 1.3, 12, 1.9, 0).key(SNARL, 0, 0, 0.5, 0.8, 1.5, 1, 2.3, 0).key(EARS, 0, 0, 0.3, 1, 1.6, 0.9, 2.3, 0)
		.key(PLATES, 0, 0, 0.6, 0.3, 0.88, 0.7, 1.04, 1.2, 1.4, 0.3, 2.2, 0).key(BURNS, 0, 0, 0.4, 0.5, 0.88, 1, 1.2, 1, 1.7, 0.2, 2.3, 0)
		.key(LEFT_FORE_LOOSE, 0, 0, 0.12, 0, 0.24, 1, 0.42, 1, 0.58, 0, 0.88, 0, 0.95, 1, 1.02, 1, 1.12, 0)
		.key(RIGHT_FORE_LOOSE, 0, 0, 0.12, 0, 0.24, 1, 0.42, 1, 0.58, 0, 0.88, 0, 0.95, 1, 1.02, 1, 1.12, 0)
		.key(LEFT_HIND_LOOSE, 0, 0, 0.12, 0, 0.24, 1, 0.42, 1, 0.58, 0, 2.5, 0).key(RIGHT_HIND_LOOSE, 0, 0, 0.12, 0, 0.24, 1, 0.42, 1, 0.58, 0, 2.5, 0)
		.key(TAIL_PITCH, 0, 0, 0.6, 8, 0.88, 12, 1.04, -26, 1.3, 16, 1.9, 0).key(LIDS, 0, 0, 0.3, 0.3, 0.9, 0.35, 1.0, 0, 2.5, 0).key(BREATH, 0, 0, 0.7, 1.5, 1.1, 0, 1.6, 1.4, 2.4, 0)
		.key(INTENT, 0, 0, 0.2, 0.4, 0.8, 0.6, 1.2, 1, 2.0, 0);
	/** 喚群: back on its haunches with its head thrown up, and the one long call. They come. */
	public static final Clip PACK = new Clip("pack", 4.3F, false)
		.key(HEAVE, 0, 0, 0.5, -0.7, 1, -1.1, 3.2, -1.1, 3.9, 0).key(SIT, 0, 0, 0.5, 0.35, 1, 0.7, 3.2, 0.7, 3.9, 0).key(REAR, 0, 0, 0.5, -3, 1, 13, 3.1, 14, 3.7, 0)
		.key(CHEST_PITCH, 0, 0, 0.5, 6, 1, -7, 3.1, -8, 3.8, 0).key(HEAD_Y, 0, 0, 0.5, -0.9, 1, 1.8, 2.04, 2.1, 3.1, 1.9, 3.9, 0)
		.key(HEAD_Z, 0, 0, 0.5, -0.9, 1, -0.6, 3.1, -0.5, 3.9, 0)
		.key(HEAD_PITCH, 0, 0, 0.5, 16, 1, -44, 2.04, -52, 3.1, -46, 3.7, 0).key(HEAD_YAW, 0, 0, 1, 0, 1.56, 7, 2.68, -7, 3.4, 0)
		.key(JAW, 0, 0, 0.7, 4, 1, 20, 1.3, 26, 3, 22, 3.4, 4, 4, 0)
		.key(SNARL, 0, 0, 0.5, 0.3, 3.2, 0.2, 3.8, 0.8, 4.3, 0).key(EARS, 0, 0, 0.4, 0.8, 1, 1, 3.2, 1, 4, 0).key(LIDS, 0, 0, 0.9, 0.5, 1.3, 0.9, 3, 0.9, 3.3, 0, 4.3, 0)
		.key(PLATES, 0, 0, 0.6, 0.1, 1.2, 0.8, 3, 1.0, 3.8, 0).key(BURNS, 0, 0, 0.6, 0.4, 1.1, 1, 3.2, 1, 4, 0).key(TAIL_PITCH, 0, 0, 0.8, -8, 1.4, 10, 3.2, 8, 4, 0)
		.key(BREATH, 0, 0, 0.8, 3.0, 3.1, -0.8, 3.7, 1.4, 4.3, 0.2).key(INTENT, 0, 0, 0.4, 0.9, 1, 1, 3.2, 1, 3.9, 0);
	/** 煌起: drawn down small with every plate shut, till it can be held no longer; and the ring over its head closes. */
	public static final Clip IGNITE = new Clip("ignite", 3.4F, false)
		.key(HEAVE, 0, 0, 0.6, -1.1, 1.26, -1.7, 1.48, 0.5, 2.0, 0.2, 2.9, 0).key(KNEEL, 0, 0, 0.6, 0.15, 1.26, 0.3, 1.42, 0, 3.4, 0)
		.key(REAR, 0, 0, 1.26, -3, 1.50, 17, 2.1, 13, 2.7, 0, 3.4, 0)
		.key(CHEST_PITCH, 0, 0, 0.6, 6, 1.26, 9, 1.50, -12, 2.1, -8, 2.9, 0).key(PELVIS_PITCH, 0, 0, 1.26, -5, 1.50, 4, 2.4, 0)
		.key(HEAD_Y, 0, 0, 0.6, -0.9, 1.26, -1.5, 1.52, 1.7, 2.2, 1.4, 3.0, 0).key(HEAD_Z, 0, 0, 0.6, -0.9, 1.26, -1.2, 1.52, 0, 3.0, 0)
		.key(HEAD_PITCH, 0, 0, 0.6, 20, 1.26, 34, 1.52, -30, 2.2, -24, 2.9, 0)
		.key(HEAD_ROLL, 0, 0, 1.6, 0, 1.72, 4, 1.84, -4, 1.96, 4, 2.08, -3, 2.2, 0).key(JAW, 0, 0, 1.2, 3, 1.48, 40, 2.2, 38, 2.6, 8, 3.2, 0).key(SNARL, 0, 0, 0.6, 1, 2.5, 1, 3.3, 0)
		.key(EARS, 0, 0, 0.4, 1, 2.3, 0.9, 3.2, 0).key(LIDS, 0, 0, 0.7, 0.7, 1.24, 1, 1.42, 0, 3.4, 0).key(PLATES, 0, 0, 0.5, -0.2, 1.30, -0.2, 1.50, 1.25, 2.2, 1.0, 3.2, 0)
		.key(BURNS, 0, 0, 0.7, 0.4, 1.3, 0.6, 1.46, 1, 2.6, 0.8, 3.4, 0).key(TAIL_PITCH, 0, 0, 1.26, -12, 1.55, 12, 2.3, 0).key(TAIL_HELD, 0, 0, 1.0, 0.4, 2.0, 0.3, 2.9, 0)
		.key(BREATH, 0, 0, 1.2, 3.0, 1.6, -0.6, 2.6, 1.0, 3.4, 0.3).key(INTENT, 0, 0, 0.5, 0.9, 1.5, 1, 2.4, 0.7, 3.1, 0);
	/** 破曉（起）: a crouch that goes on too long, and up, and up, until there is only the light of it. */
	public static final Clip DAYBREAK_RISE = new Clip("daybreak_rise", 2.9F, false)
		.key(HEAVE, 0, 0, 0.6, -1.3, 1.16, -2.1, 1.38, 0.5, 2.9, 0).key(SIT, 0, 0, 0.6, 0.3, 1.16, 0.65, 1.36, 0, 2.9, 0).key(KNEEL, 0, 0, 1.16, 0.3, 1.34, 0, 2.9, 0)
		.key(CHEST_PITCH, 0, 0, 1.16, 6, 1.42, -30, 2.2, -16, 2.9, -8).key(PELVIS_PITCH, 0, 0, 1.16, 0, 1.42, -24, 2.3, -8, 2.9, 0)
		.key(HEAD_Y, 0, 0, 1.16, -1.0, 1.44, 1.2, 2.4, 0.6, 2.9, 0.6)
		.key(HEAD_Z, 0, 0, 1.16, -1.1, 1.44, 0.2, 2.9, 0.2).key(HEAD_PITCH, 0, 0, 0.8, 16, 1.16, -20, 1.5, -34, 2.3, -10, 2.9, 14).key(JAW, 0, 0, 1.2, 4, 1.5, 36, 2.3, 14, 2.9, 10)
		.key(SNARL, 0, 0, 0.7, 1, 2.9, 1).key(EARS, 0, 0, 0.5, 1, 2.9, 1).key(PLATES, 0, 0, 0.8, -0.1, 1.2, 0.2, 1.6, 1.0, 2.9, 1.25).key(BURNS, 0, 0, 0.8, 0.7, 1.3, 1, 2.9, 1)
		.key(LEFT_FORE_LOOSE, 0, 0, 1.24, 0, 1.36, 1, 2.9, 1).key(RIGHT_FORE_LOOSE, 0, 0, 1.24, 0, 1.36, 1, 2.9, 1).key(TAIL_PITCH, 0, 0, 1.16, 10, 1.42, -30, 2.3, 4, 2.9, 8)
		.key(BREATH, 0, 0, 1.1, 2.4, 1.5, 0, 2.9, 0).key(INTENT, 0, 0, 0.5, 0.8, 1.4, 1, 2.9, 1)
		.key(GO_UP, 0, 0, 1.26, 0, 1.50, 7.5, 1.9, 17.0, 2.3, 23.0, 2.9, 26.0).key(GO_AHEAD, 0, 0, 1.26, 0, 2.3, 3.0, 2.9, 3.4);
	/** 破曉（落）: hung there a moment, and then the whole of it at once. Falls from wherever it is. */
	public static final Clip DAYBREAK = new Clip("daybreak", 2.6F, false)
		.key(CHEST_PITCH, 0, -8, 0.4, 8, 0.70, 40, 0.98, 34, 1.16, 3, 1.7, -2, 2.6, 0).key(PELVIS_PITCH, 0, 0, 0.4, 6, 0.70, 34, 0.98, 28, 1.18, 4, 2.6, 0)
		.key(HEAVE, 0, 0, 1.08, 0, 1.18, -1.8, 1.6, -1.4, 2.6, -1.2)
		.key(HEAD_Y, 0, 0.6, 0.8, 1.0, 1.2, 0.4, 1.8, -0.2, 2.6, -0.4).key(HEAD_PITCH, 0, 14, 0.5, 34, 1.0, -4, 1.2, 10, 2.6, 14)
		.key(JAW, 0, 10, 0.7, 44, 1.16, 40, 1.6, 10, 2.1, 22, 2.6, 16)
		.key(SNARL, 0, 1, 1.6, 1, 2.6, 0.3).key(EARS, 0, 1, 1.6, 1, 2.6, 0.5).key(PLATES, 0, 1.25, 0.9, 0.9, 1.14, 0.2, 1.26, 1.25, 1.8, 0.2, 2.6, 0)
		.key(BURNS, 0, 1, 1.3, 1, 2.0, 0, 2.6, 0)
		.key(LEFT_FORE_Z, 0, 0, 0.8, 1.6, 1.14, 2.6, 2.6, 2.6).key(RIGHT_FORE_Z, 0, 0, 0.8, 1.6, 1.14, 2.4, 2.6, 2.4).key(LEFT_FORE_HELD, 0, 0, 0.96, 0, 1.08, 1, 2.6, 1)
		.key(RIGHT_FORE_HELD, 0, 0, 0.96, 0, 1.08, 1, 2.6, 1)
		.key(TAIL_PITCH, 0, 8, 0.7, 34, 1.2, 10, 1.6, -14, 2.6, -10).key(LIDS, 0, 0, 1.10, 0, 1.18, 1, 1.7, 0.3, 2.6, 0.4).key(BREATH, 0, 0, 1.3, 0, 1.8, 2.8, 2.6, 2.6)
		.key(INTENT, 0, 1, 2.6, 1)
		.key(GO_UP, 0, 0, 0.35, 0.15, 0.62, -0.9, 0.86, -4.2, 1.14, -8.0, 2.6, -8.0).hit(GO_UP, 1.14).key(GO_AHEAD, 0, 0, 0.5, 0.6, 1.14, 9.0, 1.4, 9.8, 2.6, 9.8);
	/** 燼: all of it is gone, and it is an animal on its elbows with its tongue out. It is the longest that it ever keeps still. */
	public static final Clip SPENT = new Clip("spent", 6.6F, false)
		.key(HEAVE, 0, -1.2, 0.8, -2.9, 1.2, -3.1, 4.8, -3.1, 5.6, -1.2, 6.5, 0).key(KNEEL, 0, 0, 0.8, 0.6, 1.2, 0.7, 4.7, 0.7, 5.6, 0)
		.key(SIT, 0, 0, 0.8, 0.55, 1.3, 0.7, 4.8, 0.7, 5.8, 0)
		.key(CHEST_PITCH, 0, 0, 0.9, 4, 1.4, 0, 4.7, 0, 5.5, -5, 6.4, 0).key(HEAD_Y, 0, -0.4, 0.9, -0.6, 1.4, 0.3, 4.4, 0.4, 5.3, 1.2, 6.5, 0)
		.key(HEAD_Z, 0, 0, 1.2, -0.4, 4.6, -0.4, 6.4, 0)
		.key(HEAD_PITCH, 0, 14, 1.2, 12, 2.4, 6, 4.4, 8, 5.4, -10, 6.4, 0).key(HEAD_ROLL, 0, 0, 1.4, 5, 3.2, -4, 4.6, 0, 5.5, 0, 5.62, 12, 5.78, -12, 5.94, 7, 6.1, 0)
		.key(JAW, pants(0.6, 4.6, 0.42, 17, 6)).key(EARS, 0, 0.5, 1.4, 0.2, 4.6, 0.1, 5.3, 1, 6.4, 0).key(SNARL, 0, 0.3, 1.0, 0, 5.0, 0, 5.5, 0.9, 6.4, 0)
		.key(LIDS, 0, 0.4, 1.2, 0.5, 3.0, 0.35, 3.1, 1, 3.4, 0.4, 5.0, 0.3, 5.3, 0, 6.6, 0)
		.key(PLATES, 0, 0, 1.0, -0.2, 4.8, -0.2, 5.8, 0.4, 6.6, 0).key(BURNS, 0, 0, 6.6, 0).key(TAIL_PITCH, 0, -10, 0.9, -26, 1.4, -34, 4.8, -34, 5.8, 4, 6.5, 0)
		.key(CURL_PITCH, 0, 0, 1.2, -3.0, 4.8, -3.0, 5.8, 0, 6.6, 0)
		.key(TAIL_HELD, 0, 0, 1.0, -0.2, 4.8, -0.2, 5.6, 0.1, 6.5, 0).key(BREATH, pants(0.6, 4.6, 0.42, 1.8, 1.0)).key(LEFT_FORE_Z, 0, 2.6, 0.8, 2.2, 5.1, 2.2, 5.5, 0, 6.6, 0)
		.key(LEFT_FORE_Y, 0, 0, 5.0, 0, 5.24, 0.5, 5.5, 0)
		.key(LEFT_FORE_HELD, 0, 1, 5.5, 1, 5.7, 0).key(RIGHT_FORE_Z, 0, 2.4, 0.8, 2.0, 5.3, 2.0, 5.7, 0, 6.6, 0).key(RIGHT_FORE_Y, 0, 0, 5.2, 0, 5.44, 0.5, 5.7, 0)
		.key(RIGHT_FORE_HELD, 0, 1, 5.7, 1, 5.9, 0)
		.key(INTENT, 0, 1, 1.4, 0.7, 4.4, 0.6, 5.4, 0.3, 6.3, 0);
	/** 踏光: it goes up as other things go up stairs, three bounds of it, and there is a print left in the air under each. */
	public static final Clip TREAD = new Clip("tread", 2.5F, false)
		.key(HEAVE, 0, 0, 0.44, -1.5, 0.62, 0.5, 0.92, -0.5, 1.06, 0.4, 1.36, -0.5, 1.50, 0.5, 2.5, 0).key(SIT, 0, 0, 0.44, 0.5, 0.60, 0, 2.5, 0)
		.key(CHEST_PITCH, 0, 0, 0.44, 5, 0.66, -28, 0.92, -8, 1.10, -26, 1.36, -8, 1.56, -26, 2.1, -4, 2.5, 6)
		.key(PELVIS_PITCH, 0, 0, 0.44, 0, 0.66, -22, 0.92, -14, 1.10, -22, 1.36, -14, 1.56, -20, 2.5, 0)
		.key(HEAD_Y, 0, 0, 0.44, -0.6, 0.7, 0.9, 1.6, 0.9, 2.5, 0.5).key(HEAD_PITCH, 0, 0, 0.4, -18, 0.7, -10, 1.5, -16, 2.0, 16, 2.5, 22)
		.key(JAW, 0, 0, 0.5, 5, 1.3, 14, 1.58, 46, 1.76, 2, 2.5, 6)
		.key(SNARL, 0, 0, 0.4, 1, 2.5, 1).key(EARS, 0, 0, 0.3, 1, 2.5, 1).key(PLATES, 0, 0, 0.44, 0, 0.7, 0.6, 1.6, 0.9, 2.5, 1.0).key(BURNS, 0, 0, 0.4, 0.6, 0.8, 1, 2.5, 1)
		.key(LEFT_FORE_LOOSE, 0, 0, 0.50, 0, 0.62, 1, 2.5, 1).key(RIGHT_FORE_LOOSE, 0, 0, 0.52, 0, 0.64, 1, 2.5, 1)
		.key(LEFT_FORE_Z, 0, 0, 0.62, 0, 0.80, 1.6, 0.96, -1.0, 1.22, 1.6, 1.40, -1.0, 1.66, 1.8, 2.5, 0)
		.key(RIGHT_FORE_Z, 0, 0, 0.62, 0, 0.84, 1.4, 1.00, -1.0, 1.26, 1.4, 1.44, -1.0, 1.70, 1.6, 2.5, 0)
		.key(TAIL_PITCH, 0, 0, 0.44, 8, 0.7, -24, 1.0, 0, 1.15, -18, 1.45, 0, 1.6, -18, 2.3, 6, 2.5, 8).key(BREATH, 0, 0, 0.42, 1.6, 2.5, 0).key(INTENT, 0, 0, 0.36, 0.7, 1.2, 1, 2.5, 1)
		.key(GO_UP, 0, 0, 0.54, 0, 0.78, 6.2, 0.94, 6.9, 1.02, 7.0, 1.24, 12.6, 1.38, 13.2, 1.46, 13.3, 1.70, 18.4, 2.0, 20.0, 2.5, 20.4).key(GO_AHEAD, 0, 0, 0.54, 0, 1.7, 7.0, 2.5, 8.2);
	/** 俯落: it has had its look at them from up there, and comes down on the place it has picked. Falls from wherever it is. */
	public static final Clip PLUNGE = new Clip("plunge", 3.3F, false)
		.key(CHEST_PITCH, 0, 6, 0.3, 24, 0.62, 36, 0.82, 6, 1.3, -2, 2.6, 0).key(PELVIS_PITCH, 0, 0, 0.3, 20, 0.62, 30, 0.84, 3, 1.9, 0)
		.key(HEAVE, 0, 0, 0.76, 0, 0.88, -1.0, 1.5, -0.7, 2.8, 0)
		.key(RISE, 0, 0, 0.76, 0, 0.9, -0.3, 1.7, -0.2, 2.8, 0).key(SURGE, 0, 0, 0.84, 0.7, 1.8, 0.4, 3.0, 0).key(HEAD_Y, 0, 0.5, 0.56, 1.0, 0.94, 0.5, 1.9, 0, 3.0, 0)
		.key(HEAD_PITCH, 0, 22, 0.66, -2, 0.96, 4, 2.2, 8, 3.1, 0)
		.key(JAW, 0, 6, 0.48, 42, 0.88, 30, 1.2, 6, 1.9, 14, 2.8, 0).key(SNARL, 0, 1, 2.0, 1, 3.0, 0).key(EARS, 0, 1, 2.0, 0.9, 3.0, 0)
		.key(PLATES, 0, 1.0, 0.7, 0.4, 0.86, 0, 1.0, 0.8, 1.6, 0.1, 2.8, 0).key(BURNS, 0, 1, 1.0, 0.7, 2.0, 0)
		.key(LEFT_FORE_Z, 0, 0, 0.48, 1.4, 0.82, 2.4, 1.8, 2.4, 2.3, 0.7, 3.3, 0.7).key(RIGHT_FORE_Z, 0, 0, 0.48, 1.4, 0.82, 2.2, 2.0, 2.2, 2.5, 0.7, 3.3, 0.7)
		.key(LEFT_FORE_HELD, 0, 0, 0.66, 0, 0.78, 1, 2.4, 1, 2.55, 0).key(RIGHT_FORE_HELD, 0, 0, 0.66, 0, 0.78, 1, 2.6, 1, 2.75, 0).key(TAIL_PITCH, 0, 8, 0.48, 30, 0.9, 6, 1.8, 0)
		.key(LIDS, 0, 0, 0.80, 0, 0.88, 1, 1.3, 0.2, 2.4, 0).key(BREATH, 0, 0, 1.3, 1.8, 3.2, 0.4).key(INTENT, 0, 1, 1.3, 1, 2.6, 0)
		.key(GO_UP, 0, 0, 0.2, 0.2, 0.48, -3.0, 0.84, -8.0, 3.3, -8.0).hit(GO_UP, 0.84).key(GO_AHEAD, 0, 0, 0.3, 1.0, 0.84, 9.0, 1.15, 9.8, 3.3, 9.8);

	private DawnLight() {
	}

	/** Mouth open and quick, from one moment to another: so often, about so much, by so much either way; shut again a good while after. */
	private static double[] pants(final double from, final double until, final double each, final double about, final double much) {
		int count = (int) Math.round((until - from) / each * 2.0);
		double[] pairs = new double[count * 2 + 6];
		pairs[1] = about * 0.5;
		for (int i = 0; i < count; i++) {
			pairs[2 + i * 2] = from + i * each * 0.5;
			pairs[3 + i * 2] = about + (i % 2 == 0 ? much : -much);
		}
		pairs[count * 2 + 2] = until + 0.5;
		pairs[count * 2 + 3] = about * 0.8;
		pairs[count * 2 + 4] = until + 1.2;
		return pairs;
	}
}
