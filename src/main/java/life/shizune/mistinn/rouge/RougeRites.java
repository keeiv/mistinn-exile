package life.shizune.mistinn.rouge;

import static life.shizune.mistinn.living.Channel.BOW_Y;
import static life.shizune.mistinn.living.Channel.BREATH;
import static life.shizune.mistinn.living.Channel.CHEST_PITCH;
import static life.shizune.mistinn.living.Channel.CHEST_YAW;
import static life.shizune.mistinn.living.Channel.CURL_YAW;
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
import static life.shizune.mistinn.living.Channel.LEFT_FORE_X;
import static life.shizune.mistinn.living.Channel.LEFT_FORE_Y;
import static life.shizune.mistinn.living.Channel.LEFT_FORE_Z;
import static life.shizune.mistinn.living.Channel.LIDS;
import static life.shizune.mistinn.living.Channel.PELVIS_PITCH;
import static life.shizune.mistinn.living.Channel.REAR;
import static life.shizune.mistinn.living.Channel.RIGHT_FORE_LOOSE;
import static life.shizune.mistinn.living.Channel.RIGHT_FORE_X;
import static life.shizune.mistinn.living.Channel.RIGHT_FORE_Y;
import static life.shizune.mistinn.living.Channel.RIGHT_FORE_Z;
import static life.shizune.mistinn.living.Channel.RISE;
import static life.shizune.mistinn.living.Channel.SIT;
import static life.shizune.mistinn.living.Channel.SURGE;
import static life.shizune.mistinn.living.Channel.TAIL_HELD;
import static life.shizune.mistinn.living.Channel.TAIL_PITCH;
import static life.shizune.mistinn.living.Channel.TAIL_YAW;
import static life.shizune.mistinn.rouge.RougeDress.CREST;
import static life.shizune.mistinn.rouge.RougeDress.FANS;
import static life.shizune.mistinn.rouge.RougeDress.LIPS;
import static life.shizune.mistinn.rouge.RougeDress.OPENS;
import static life.shizune.mistinn.rouge.RougeDress.SILKS;

import life.shizune.mistinn.living.Clip;

/** What the rougeveil does that strikes nobody: how it meets somebody, how it thinks better of a thing, how it goes, and what it is when nobody has come. */
public final class RougeRites {
	/** 迎: it stands up to the whole of its height, comes open by a third, and looks; and says so. */
	public static final Clip ROAR = new Clip("roar", 4.2F, false)
		.key(HEAVE, 0, 0, 0.7, -0.6, 1.1, 0.2, 3.2, 0.1, 4, 0).key(RISE, 0, 0, 0.7, -0.4, 1.1, 0.6, 3.2, 0.4, 4, 0).key(SURGE, 0, 0, 0.7, -0.9, 1.14, 0.9, 3.1, 0.5, 4, 0)
		.key(CHEST_PITCH, 0, 0, 0.7, 6, 1.1, -9, 3.1, -7, 4, 0).key(HEAD_Y, 0, 0, 0.7, -2.4, 1.16, 0.8, 2, 0.2, 3, 0.7, 4, 0).key(HEAD_Z, 0, 0, 0.7, -1.8, 1.16, 0.8, 3, 0.5, 4, 0)
		.key(HEAD_PITCH, 0, 0, 0.7, 18, 1.16, -6, 2, 4, 3, -4, 3.9, 0).key(HEAD_YAW, 0, 0, 1.2, 0, 1.7, 13, 2.5, -13, 3.1, 4, 3.7, 0)
		.key(HEAD_ROLL, 0, 0, 1.3, 0, 1.4, 3, 1.56, -3, 1.72, 3, 1.9, -3, 2.1, 3, 2.3, -3, 2.5, 2, 2.8, 0).key(JAW, 0, 0, 0.8, 4, 1.04, 18, 1.2, 34, 2.8, 31, 3.3, 6, 3.9, 0)
		.key(LIPS, 0, 0, 0.5, 0.9, 3.3, 1, 4, 0).key(OPENS, 0, 0, 0.7, -0.06, 1.25, 0.6, 3, 0.5, 4, 0).key(TAIL_PITCH, 0, 0, 0.7, -6, 1.3, 16, 3.1, 8, 4, 0)
		.key(BREATH, 0, 0, 0.8, 2.6, 3.1, -0.6, 3.6, 1.4, 4.2, 0.3).key(INTENT, 0, 0, 0.4, 0.7, 1.2, 0.8, 3.2, 0.6, 4, 0);
	/** 遲疑: what it was about to do goes out of it; its head goes over to one side, and it has thought of something better. */
	public static final Clip BALK = new Clip("balk", 0.9F, false)
		.key(HEAD_ROLL, 0, 0, 0.18, 17, 0.5, 15, 0.8, 0).key(HEAD_Y, 0, 0, 0.16, 0.7, 0.5, 0.5, 0.8, 0).key(HEAD_Z, 0, 0, 0.16, -1.2, 0.5, -0.9, 0.8, 0)
		.key(CHEST_PITCH, 0, 0, 0.16, -4, 0.6, 0).key(SURGE, 0, 0, 0.16, -0.5, 0.6, -0.2, 0.85, 0).key(FANS, 0, 0, 0.14, 0.7, 0.3, 0.1, 0.44, 0.6, 0.7, 0)
		.key(CREST, 0, 0, 0.2, -0.5, 0.6, -0.3, 0.9, 0).key(TAIL_YAW, 0, 0, 0.14, 12, 0.3, -12, 0.46, 9, 0.7, 0).key(LIDS, 0, 0, 0.2, 0.45, 0.6, 0.3, 0.9, 0)
		.key(INTENT, 0, 0, 0.1, 0.5, 0.6, 0.4, 0.9, 0);
	/** 去: one look back along the length of it, and it goes as a handful of petals goes. */
	public static final Clip LEAVE = new Clip("leave", 4.0F, false)
		.key(HEAD_X, 0, 0, 0.7, 2.2, 1.9, 2.4, 2.5, 1, 4, 1).key(HEAD_YAW, 0, 0, 0.7, 60, 1.9, 64, 2.5, 30, 4, 30).key(HEAD_Y, 0, 0, 0.7, 0.8, 1.9, 0.8, 2.5, -3.6, 4, -4)
		.key(LIDS, 0, 0, 1.2, 0, 1.3, 0.9, 1.5, 0, 2, 0, 2.4, 1, 4, 1).key(OPENS, 0, 0, 1.4, 0.2, 2.5, 1.15, 4, 1.15).key(HEAVE, 0, 0, 1.8, 0, 2.5, -1.8, 4, -2.2)
		.key(KNEEL, 0, 0, 1.8, 0, 2.5, 0.5, 4, 0.6).key(SIT, 0, 0, 1.8, 0, 2.5, 0.5, 4, 0.6).key(TAIL_PITCH, 0, 0, 1.5, 12, 2.6, -4, 4, -4).key(BREATH, 0, 0, 1.8, 1.4, 2.6, 0, 4, 0)
		.key(INTENT, 0, 0, 0.3, 1, 4, 1);
	/** 聽: its head up and quite still, and then to the other side. */
	public static final Clip LISTENS = new Clip("listens", 4.6F, false)
		.key(HEAD_Y, 0, 0, 0.5, 0.9, 3.8, 0.8, 4.5, 0).key(HEAD_YAW, 0, 0, 0.5, 24, 1.9, 26, 2.3, -22, 3.7, -24, 4.4, 0).key(HEAD_ROLL, 0, 0, 0.5, 9, 1.9, 9, 2.3, -10, 3.7, -9, 4.3, 0)
		.key(HEAD_X, 0, 0, 0.5, 0.5, 1.9, 0.5, 2.3, -0.5, 3.7, -0.5, 4.4, 0).key(CREST, 0, 0, 0.5, 0.35, 3.8, 0.3, 4.5, 0)
		.key(LIDS, 0, 0, 1.1, 0, 1.2, 1, 1.32, 0, 3, 0, 3.1, 1, 3.22, 0, 4.6, 0).key(TAIL_YAW, 0, 0, 1, 8, 2.4, -9, 3.6, 6, 4.5, 0)
		.key(BREATH, 0, 0, 0.5, -0.4, 1.8, -0.3, 2.5, 0.5, 4.6, 0.2).key(INTENT, 0, 0, 0.4, 0.5, 3.8, 0.5, 4.5, 0);
	/** 理羽: its head back along its own side, and one silk after another drawn through its lips. */
	public static final Clip PREENS = new Clip("preens", 6.8F, false)
		.key(CHEST_YAW, 0, 0, 0.9, 12, 5.4, 13, 6.3, 0).key(HEAD_X, 0, 0, 1, 2.6, 2.4, 2.8, 3.8, 2.6, 5.3, 2.8, 6.4, 0)
		.key(HEAD_Y, 0, 0, 1, -1.6, 1.8, -2.1, 2.4, -1.3, 3.2, -2.1, 3.8, -1.2, 4.6, -2.1, 5.3, -1.2, 6.4, 0)
		.key(HEAD_Z, 0, 0, 1, -2.6, 1.8, -3, 2.4, -2.5, 3.2, -3.3, 3.8, -2.8, 4.6, -3.5, 5.3, -2.8, 6.4, 0).key(HEAD_YAW, 0, 0, 1, 92, 5.3, 98, 6.2, 0)
		.key(HEAD_PITCH, 0, 0, 1, 20, 1.8, 26, 2.4, 8, 3.2, 26, 3.8, 8, 4.6, 26, 5.3, 8, 6.3, 0).key(HEAD_ROLL, 0, 0, 1, 14, 5.3, 14, 6.2, 0)
		.key(JAW, 0, 0, 1.2, 5, 1.7, 2, 2.3, 4, 2.6, 6, 3.1, 2, 3.8, 5, 4.5, 2, 5.2, 4, 5.8, 0).key(SILKS, 0, 0, 1, 0.5, 5.3, 0.6, 6.3, 0).key(LIDS, 0, 0, 1.1, 0.6, 5.3, 0.7, 5.9, 0)
		.key(TAIL_YAW, 0, 0, 1.5, -10, 4, 9, 6.2, 0).key(BREATH, 0, 0, 1.5, 0.4, 5.5, 0.4, 6.7, 0.2).key(INTENT, 0, 0, 0.6, 1, 5.4, 1, 6.4, 0);
	/** 伏: down on its elbows with its feet under it, and all its tails brought round to the front. */
	public static final Clip LIES_DOWN = new Clip("lies_down", 4.4F, false)
		.key(HEAD_Y, 0, 0, 0.8, -3.2, 1.8, -2.4, 3, -1.6, 4.4, -3.6).key(HEAD_PITCH, 0, 0, 0.8, 16, 2, 6, 4.4, 4).key(HEAD_X, 0, 0, 2.6, 0, 4.4, 2).key(HEAD_YAW, 0, 0, 2.6, 0, 4.4, 50)
		.key(HEAVE, 0, 0, 0.8, -0.3, 1.7, -1.6, 2.5, -2.9, 2.9, -2.7, 4.4, -2.8).key(KNEEL, 0, 0, 0.6, 0, 1.7, 0.6, 2.5, 0.7, 4.4, 0.7)
		.key(SIT, 0, 0, 1.2, 0, 2.3, 0.7, 2.7, 0.7, 4.4, 0.7).key(CHEST_PITCH, 0, 0, 1.5, 6, 2.5, -2, 4.4, 0).key(TAIL_YAW, 0, 0, 1.5, 6, 3.2, 34, 4.4, 40)
		.key(CURL_YAW, 0, 0, 1.5, 0, 3.4, 5, 4.4, 6).key(TAIL_HELD, 0, 0, 2, 0.1, 3.4, 0.35, 4.4, 0.35).key(FANS, 0, 0, 2, 0.5, 3.4, 0.2, 4.4, 0).key(LIDS, 0, 0, 2, 0.4, 4.2, 1)
		.key(BREATH, 0, 0, 2.4, 1.2, 3, -0.3, 4.4, 0.5).key(INTENT, 0, 0, 0.5, 0.8, 4.4, 1);
	/** 睡: once round. */
	public static final Clip SLEEPS = new Clip("sleeps", 9.0F, true)
		.key(HEAVE, 0, -2.8, 4.5, -2.74, 9, -2.8).key(KNEEL, 0, 0.7, 9, 0.7).key(SIT, 0, 0.7, 9, 0.7).key(HEAD_Y, 0, -3.6, 4.5, -3.54, 9, -3.6).key(HEAD_PITCH, 0, 4, 9, 4)
		.key(HEAD_X, 0, 2, 9, 2).key(HEAD_YAW, 0, 50, 9, 50).key(TAIL_YAW, 0, 40, 9, 40).key(CURL_YAW, 0, 6, 9, 6).key(TAIL_HELD, 0, 0.35, 9, 0.35)
		.key(FANS, 0, 0, 5, 0, 5.2, 0.3, 5.6, 0, 9, 0).key(LIDS, 0, 1, 9, 1).key(BREATH, 0, 0.5, 4.5, 0.7, 9, 0.5).key(INTENT, 0, 1, 9, 1);
	/** 起: its hips first and its elbows still down, its back let sink and its tails up; and the rest of it after that. */
	public static final Clip GETS_UP = new Clip("gets_up", 4.4F, false)
		.key(SIT, 0, 0.7, 0.7, 0.1, 1.1, 0, 4.4, 0).key(BOW_Y, 0, 0, 0.8, 0.8, 1.6, 1.4, 2.3, 1.2, 3.1, 0, 4.4, 0).key(KNEEL, 0, 0.7, 0.6, 0.72, 2.3, 0.68, 3, 0.1, 3.4, 0)
		.key(HEAVE, 0, -2.8, 0.8, -1.5, 1.4, -1.5, 2.3, -1.5, 3.1, -0.2, 4.3, 0).key(RISE, 0, 0, 0.8, -0.5, 1.5, -0.7, 2.3, -0.6, 3.1, 0.3, 4.3, 0)
		.key(SURGE, 0, 0, 0.8, -0.6, 1.6, -1.4, 2.3, -1.3, 3.2, 0.8, 4.3, 0).key(CHEST_PITCH, 0, 0, 0.8, 2, 1.6, 4, 2.3, 3, 3.1, -5, 4.3, 0)
		.key(PELVIS_PITCH, 0, 0, 0.8, 8, 1.6, 12, 2.3, 11, 3.2, -6, 4.3, 0).key(HEAD_Y, 0, -3.6, 0.8, -2.6, 1.6, -2.2, 2.3, -1.8, 3.1, 0.3, 4.3, 0).key(HEAD_X, 0, 2, 0.9, 0, 4.4, 0)
		.key(HEAD_YAW, 0, 50, 0.9, 0, 4.4, 0).key(HEAD_PITCH, 0, 4, 0.8, 0, 1.6, -18, 2.2, -14, 2.9, 4, 4, 0).key(JAW, 0, 0, 0.9, 3, 1.6, 32, 2.1, 30, 2.5, 1, 4.4, 0)
		.key(OPENS, 0, 0, 1.3, 0.1, 1.9, 0.5, 2.5, 0.3, 3.4, 0).key(TAIL_YAW, 0, 40, 1, 6, 2, -5, 3, 0).key(CURL_YAW, 0, 6, 1, 0, 4.4, 0).key(TAIL_HELD, 0, 0.35, 1, 0.2, 3, 0)
		.key(TAIL_PITCH, 0, 0, 0.9, 6, 1.7, 20, 2.3, 18, 3.3, 0).key(LIDS, 0, 1, 0.6, 0.6, 1.5, 1, 2.3, 1, 2.8, 0.1, 4.4, 0).key(BREATH, 0, 0.5, 1.5, 2.8, 2.2, 2, 2.7, -0.4, 4.3, 0.2)
		.key(INTENT, 0, 1, 2.8, 1, 3.9, 0);
	/** 虛張: up off its forefeet with everything it has held out, as if the whole of that were to come down on them. It never does. */
	public static final Clip SHAM = new Clip("sham", 2.1F, false)
		.key(HEAVE, 0, 0, 0.3, -0.9, 0.62, 0.3, 1, 0.2, 1.5, -0.5, 2, 0).key(SURGE, 0, 0, 0.3, -0.6, 0.65, -1.2, 1, -0.9, 1.5, 0.2, 2, 0)
		.key(REAR, 0, 0, 0.28, -4, 0.62, 30, 0.95, 33, 1.45, 2, 1.9, 0).key(RISE, 0, 0, 0.3, -0.5, 0.62, 0.6, 1, 0.5, 1.6, 0)
		.key(CHEST_PITCH, 0, 0, 0.3, 6, 0.65, -8, 1, -6, 1.5, 3, 2, 0).key(HEAD_Y, 0, 0, 0.3, -2, 0.65, 1, 1, 1.2, 1.5, -0.5, 2, 0)
		.key(HEAD_Z, 0, 0, 0.3, -1, 0.65, -0.8, 1, -0.6, 1.6, 0).key(HEAD_PITCH, 0, 0, 0.3, 12, 0.65, 22, 1, 28, 1.5, 6, 2, 0).key(JAW, 0, 0, 0.4, 5, 0.68, 26, 1, 24, 1.4, 4, 1.9, 0)
		.key(LIPS, 0, 0, 0.3, 0.9, 1.2, 1, 1.9, 0).key(OPENS, 0, 0, 0.3, -0.05, 0.68, 0.75, 1.05, 0.7, 1.6, 0.1, 2, 0).key(FANS, 0, 0, 0.4, 0.3, 0.7, 1, 1.1, 0.9, 1.7, 0)
		.key(CREST, 0, 0, 0.4, -0.3, 1, -0.3, 1.6, 0).key(LEFT_FORE_Y, 0, 0, 0.36, 1, 0.64, 3.6, 0.95, 3.9, 1.45, 0).hit(LEFT_FORE_Y, 1.45)
		.key(RIGHT_FORE_Y, 0, 0, 0.38, 0.9, 0.66, 3.4, 0.95, 3.7, 1.5, 0).hit(RIGHT_FORE_Y, 1.5).key(LEFT_FORE_Z, 0, 0, 0.64, 0.8, 1, 0.9, 1.45, 0.4, 2.1, 0.4)
		.key(RIGHT_FORE_Z, 0, 0, 0.66, 0.8, 1, 0.9, 1.5, 0.4, 2.1, 0.4).key(LEFT_FORE_X, 0, 0, 0.64, 0.9, 1, 1, 1.45, 0).key(RIGHT_FORE_X, 0, 0, 0.66, -0.9, 1, -1, 1.5, 0)
		.key(LEFT_FORE_LOOSE, 0, 0, 0.2, 0, 0.36, 1, 1.2, 1, 1.4, 0).key(RIGHT_FORE_LOOSE, 0, 0, 0.22, 0, 0.38, 1, 1.25, 1, 1.45, 0)
		.key(TAIL_PITCH, 0, 0, 0.3, -6, 0.7, 20, 1.1, 16, 1.7, 0).key(BREATH, 0, 0, 0.6, 1.6, 1.2, 0.2, 2, 0.4).key(INTENT, 0, 0, 0.3, 0.8, 1.1, 0.9, 1.9, 0);

	private RougeRites() {
	}
}
