package life.shizune.mistinn.rouge;

import static life.shizune.mistinn.living.Channel.BREATH;
import static life.shizune.mistinn.living.Channel.CHEST_PITCH;
import static life.shizune.mistinn.living.Channel.CHEST_ROLL;
import static life.shizune.mistinn.living.Channel.CURL_PITCH;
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
import static life.shizune.mistinn.living.Channel.KNEEL;
import static life.shizune.mistinn.living.Channel.LEFT_FORE_LOOSE;
import static life.shizune.mistinn.living.Channel.LEFT_HIND_LOOSE;
import static life.shizune.mistinn.living.Channel.LIDS;
import static life.shizune.mistinn.living.Channel.PELVIS_PITCH;
import static life.shizune.mistinn.living.Channel.REAR;
import static life.shizune.mistinn.living.Channel.RIGHT_FORE_LOOSE;
import static life.shizune.mistinn.living.Channel.RIGHT_HIND_LOOSE;
import static life.shizune.mistinn.living.Channel.SIT;
import static life.shizune.mistinn.living.Channel.TAIL_HELD;
import static life.shizune.mistinn.living.Channel.TAIL_PITCH;
import static life.shizune.mistinn.living.Channel.TAIL_YAW;
import static life.shizune.mistinn.rouge.RougeDress.FANS;
import static life.shizune.mistinn.rouge.RougeDress.FLICK;
import static life.shizune.mistinn.rouge.RougeDress.LIPS;
import static life.shizune.mistinn.rouge.RougeDress.OPENS;

import life.shizune.mistinn.living.Clip;

/** What the rougeveil does with what it is dressed in: how it shakes its petals out, goes as they go, sings, comes open all at once, and has nothing left. */
public final class RougeBloom {
	/** 落花: gathered in on itself till every silk of it lies flat, and shaken out; and where they come down they come open. */
	public static final Clip SCATTER = new Clip("scatter", 3.0F, false)
		.key(HEAVE, 0, 0, 0.5, -0.7, 0.95, -1.1, 1.1, 0.4, 1.6, 0.1, 2.5, 0).key(CHEST_PITCH, 0, 0, 0.5, 5, 0.95, 7, 1.12, -11, 1.6, -5, 2.5, 0)
		.key(PELVIS_PITCH, 0, 0, 0.95, -4, 1.12, 5, 1.9, 0).key(HEAD_Y, 0, 0, 0.5, -1.8, 0.95, -2.6, 1.14, 1.2, 1.7, 0.8, 2.7, 0).key(HEAD_Z, 0, 0, 0.95, -2.2, 1.14, 0.2, 2.4, 0)
		.key(HEAD_PITCH, 0, 0, 0.95, 24, 1.14, -18, 1.7, -8, 2.5, 0).key(HEAD_ROLL, 0, 0, 1.08, 0, 1.18, 11, 1.28, -11, 1.38, 9, 1.48, -7, 1.58, 4, 1.7, 0)
		.key(CHEST_ROLL, 0, 0, 1.08, 0, 1.2, 5, 1.32, -5, 1.44, 4, 1.56, -3, 1.7, 0).key(OPENS, 0, 0, 0.4, -0.08, 0.98, -0.08, 1.16, 0.8, 1.8, 0.5, 2.7, 0)
		.key(JAW, 0, 0, 1, 2, 1.2, 18, 1.6, 6, 2.3, 0).key(LIPS, 0, 0, 0.6, 0.6, 1.8, 0.5, 2.7, 0).key(TAIL_PITCH, 0, 0, 0.95, -6, 1.2, 14, 1.9, 0)
		.key(LIDS, 0, 0, 0.7, 0.7, 1.05, 0, 3, 0).key(BREATH, 0, 0, 0.9, 2.2, 1.2, -0.4, 2, 1.2, 2.9, 0.1).key(INTENT, 0, 0, 0.4, 0.9, 1.6, 0.8, 2.6, 0);
	/** 花隱: its head goes down under its own sleeve, and it is petals. They go along the ground, and it comes up out of them. */
	public static final Clip VEIL = new Clip("veil", 3.2F, false)
		.key(HEAVE, 0, 0, 0.5, -1.3, 0.72, -2.2, 1.7, -2.2, 2, -0.3, 2.7, 0).key(KNEEL, 0, 0, 0.5, 0.3, 0.72, 0.55, 1.7, 0.55, 2, 0.1, 2.4, 0, 3.2, 0)
		.key(SIT, 0, 0, 0.5, 0.3, 0.72, 0.55, 1.7, 0.55, 2, 0.1, 2.4, 0, 3.2, 0).key(HEAD_Y, 0, 0, 0.5, -4.2, 0.72, -5.2, 1.7, -5.2, 2.05, 0.5, 2.7, 0)
		.key(HEAD_X, 0, 0, 0.5, 1.6, 0.72, 2, 1.7, 2, 2.1, 0, 3.2, 0).key(HEAD_YAW, 0, 0, 0.5, 38, 0.72, 50, 1.7, 50, 2.1, 0, 3.2, 0)
		.key(HEAD_PITCH, 0, 0, 0.6, 20, 1.7, 20, 2.05, -10, 2.7, 0).key(OPENS, 0, 0, 0.4, 0.3, 0.7, 1.1, 1.7, 1.1, 2, 0.7, 2.8, 0).key(TAIL_YAW, 0, 0, 0.6, 30, 1.7, 30, 2.2, -8, 3, 0)
		.key(TAIL_PITCH, 0, 0, 0.6, -8, 1.7, -8, 2.1, 10, 3, 0).key(JAW, 0, 0, 1.9, 0, 2.06, 14, 2.5, 3, 3.1, 0).key(LIDS, 0, 0, 0.5, 1, 1.75, 1, 1.95, 0, 3.2, 0)
		.key(LEFT_FORE_LOOSE, 0, 0, 0.12, 0, 0.24, 1, 0.42, 1, 0.58, 0, 3.2, 0).key(RIGHT_FORE_LOOSE, 0, 0, 0.12, 0, 0.24, 1, 0.42, 1, 0.58, 0, 3.2, 0)
		.key(LEFT_HIND_LOOSE, 0, 0, 0.12, 0, 0.24, 1, 0.42, 1, 0.58, 0, 3.2, 0).key(RIGHT_HIND_LOOSE, 0, 0, 0.12, 0, 0.24, 1, 0.42, 1, 0.58, 0, 3.2, 0)
		.key(GO_UP, 0, 0, 0.14, 0, 0.36, 0.9, 0.58, 0, 3.2, 0).hit(GO_UP, .58).key(BREATH, 0, 0, 0.6, 1, 1.8, 0, 2.4, 1, 3.1, 0.2).key(INTENT, 0, 0, 0.2, 0.6, 1.9, 0.9, 2.8, 0);
	/** 長歌: one long breath, and all of it in the one note; and whoever has heard the end of that is not quite where they were. */
	public static final Clip SONG = new Clip("song", 6.4F, false)
		.key(HEAVE, 0, 0, 0.7, -0.5, 1.4, 0.2, 5, 0.3, 5.8, 0).key(REAR, 0, 0, 0.7, -2, 1.5, 5, 5, 6, 5.8, 0).key(CHEST_PITCH, 0, 0, 0.7, 6, 1.5, -7, 5, -8, 5.9, 0)
		.key(HEAD_Y, 0, 0, 0.8, -2.6, 1.6, 1.2, 3, 1.5, 5, 1.7, 5.9, 0).key(HEAD_Z, 0, 0, 0.8, -1.6, 1.6, 0.5, 5, 0.4, 5.9, 0)
		.key(HEAD_PITCH, 0, 0, 0.8, 24, 1.6, -16, 3, -22, 5, -26, 5.7, 4, 6.2, 0).key(HEAD_YAW, 0, 0, 1.6, 0, 2.5, 9, 3.5, -9, 4.5, 7, 5.2, 0)
		.key(JAW, 0, 0, 0.8, 2, 1.5, 10, 2.4, 15, 4.9, 18, 5.3, 4, 5.8, 0).key(OPENS, 0, 0, 0.8, -0.06, 1.6, 0.25, 3.4, 0.6, 5, 1, 5.4, 0.8, 6.3, 0)
		.key(TAIL_PITCH, 0, 0, 1.5, 6, 3.5, 12, 5, 16, 6, 0).key(LIDS, 0, 0, 1.2, 0.5, 2, 0.9, 4.8, 0.9, 5.2, 0, 6.4, 0)
		.key(BREATH, 0, 0, 0.8, 3, 1.5, 1.6, 4.9, -0.9, 5.6, 1.6, 6.4, 0.2).key(INTENT, 0, 0, 0.5, 0.9, 5, 1, 6, 0);
	/** 滿開: drawn down small under all of it, and then there is no more of it folded anywhere. */
	public static final Clip OPEN = new Clip("open", 3.6F, false)
		.key(HEAVE, 0, 0, 0.6, -1, 1.35, -1.7, 1.56, 0.5, 2.2, 0.3, 3.2, 0).key(KNEEL, 0, 0, 0.6, 0.2, 1.35, 0.4, 1.5, 0, 3.6, 0).key(SIT, 0, 0, 0.6, 0.1, 1.35, 0.25, 1.5, 0, 3.6, 0)
		.key(REAR, 0, 0, 1.35, -3, 1.6, 14, 2.3, 11, 3, 0, 3.6, 0).key(CHEST_PITCH, 0, 0, 0.6, 7, 1.35, 10, 1.6, -12, 2.3, -9, 3.2, 0)
		.key(HEAD_Y, 0, 0, 0.6, -3, 1.35, -4.6, 1.64, 2, 2.4, 1.8, 3.3, 0).key(HEAD_Z, 0, 0, 0.6, -1.4, 1.35, -2, 1.62, 0.4, 3.2, 0)
		.key(HEAD_X, 0, 0, 0.6, 0.8, 1.35, 1.2, 1.62, 0, 3.6, 0).key(HEAD_PITCH, 0, 0, 0.6, 18, 1.35, 30, 1.62, -26, 2.4, -22, 3.2, 0)
		.key(OPENS, 0, 0, 0.5, -0.08, 1.38, -0.08, 1.62, 1.15, 3.6, 1).key(FLICK, 0, 0, 1.5, 0, 2.3, 9, 3.6, 9).key(JAW, 0, 0, 1.3, 2, 1.6, 30, 2.3, 28, 2.7, 5, 3.3, 0)
		.key(LIPS, 0, 0, 0.9, 0.5, 2.4, 0.9, 3.3, 0).key(TAIL_PITCH, 0, 0, 1.35, -8, 1.66, 20, 2.4, 12, 3.5, 4).key(LIDS, 0, 0, 0.6, 0.8, 1.34, 1, 1.5, 0, 3.6, 0)
		.key(BREATH, 0, 0, 1.3, 2.6, 1.66, -0.5, 2.6, 1, 3.5, 0.3).key(INTENT, 0, 0, 0.5, 0.9, 1.6, 1, 2.5, 0.7, 3.3, 0);
	/** 九重: it does not move from where it is. One after another its tails go up, and something comes open at whatever place each of them means. */
	public static final Clip NINE = new Clip("nine", 6.6F, false)
		.key(HEAVE, 0, 0, 0.7, -0.9, 1.2, -1.2, 4.9, -1, 5.6, -0.4, 6.4, 0).key(CHEST_PITCH, 0, 0, 0.7, 5, 1.2, 7, 4.9, 5, 5.8, 0)
		.key(PELVIS_PITCH, 0, 0, 0.8, 8, 1.3, 11, 4.9, 10, 5.6, 0).key(HEAD_Y, 0, 0, 0.8, -3, 1.3, -3.4, 4.8, -3, 5.6, -1.2, 6.5, 0).key(HEAD_Z, 0, 0, 0.8, -1, 4.8, -0.8, 6.2, 0)
		.key(HEAD_PITCH, 0, 0, 0.8, 8, 4.8, 8, 6, 0).key(OPENS, 0, 1, 0.9, 0.7, 1.3, 1.1, 4.9, 1.1, 5.7, 0.5, 6.6, 0).key(FANS, 0, 0.2, 1, 1.15, 4.9, 1.15, 5.7, 0.3, 6.6, 0)
		.key(FLICK, 0, 0, 1, 0, 4.9, 9, 5.4, 9, 5.41, 0, 6.6, 0).key(TAIL_PITCH, 0, 4, 0.9, 30, 1.3, 34, 4.9, 30, 5.5, -6, 6.4, 0)
		.key(CURL_PITCH, 0, 0, 0.9, 3, 1.3, 3.6, 4.9, 3.2, 5.5, 0, 6.6, 0).key(TAIL_HELD, 0, 0.1, 0.9, 0.5, 4.9, 0.5, 5.8, 0)
		.key(JAW, 0, 0, 1, 4, 2, 8, 4.9, 8, 5.3, 22, 5.8, 6, 6.4, 0).key(LIPS, 0, 0, 0.8, 0.9, 5.4, 1, 6.4, 0).key(BREATH, 0, 0, 1, 1.2, 5, 0.8, 5.6, 2, 6.6, 1.6)
		.key(INTENT, 0, 0, 0.5, 0.8, 4.9, 0.9, 6, 0.3);
	/** 花謝: there is nothing on it that stands up any more. It is a thin animal under a great deal of cloth, and it has to lie down. */
	public static final Clip SPENT = new Clip("spent", 6.4F, false)
		.key(HEAVE, 0, -0.2, 0.8, -2.2, 1.2, -2.5, 4.6, -2.5, 5.4, -1, 6.3, 0).key(KNEEL, 0, 0, 0.8, 0.5, 1.2, 0.62, 4.5, 0.62, 5.4, 0, 6.4, 0)
		.key(SIT, 0, 0, 0.8, 0.5, 1.3, 0.62, 4.6, 0.62, 5.6, 0, 6.4, 0).key(CHEST_PITCH, 0, 0, 0.9, 4, 1.4, 1, 4.5, 1, 5.3, -5, 6.2, 0)
		.key(HEAD_Y, 0, 0, 0.8, -3.4, 1.5, -4.6, 2.2, -4.3, 2.9, -4.6, 3.6, -4.3, 4.3, -4.6, 5.1, -1, 6.3, 0).key(HEAD_Z, 0, 0, 1.2, 0.8, 4.4, 0.8, 5.4, -0.4, 6.3, 0)
		.key(HEAD_PITCH, 0, 0, 1.4, 12, 4.4, 12, 5.2, -8, 6.2, 0).key(HEAD_ROLL, 0, 0, 1.5, 9, 4.4, 7, 5.2, 0, 5.5, 0, 5.62, 10, 5.78, -10, 5.94, 6, 6.1, 0)
		.key(JAW, 0, 4, 1, 12, 1.6, 7, 2.2, 14, 2.9, 7, 3.6, 13, 4.3, 7, 5, 2, 6.4, 0).key(OPENS, 0, 0.3, 0.9, -0.1, 4.8, -0.1, 5.7, 0.3, 6.4, 0)
		.key(FANS, 0, 0, 1, -0.1, 5, -0.1, 6.4, 0).key(LIDS, 0, 0, 1.1, 0.6, 3, 0.5, 3.1, 1, 3.35, 0.5, 4.8, 0.4, 5.1, 0, 6.4, 0)
		.key(TAIL_PITCH, 0, 0, 0.9, -8, 1.3, -10, 4.7, -10, 5.6, 3, 6.3, 0).key(BREATH, 0, 1, 1, 2.4, 1.6, 1, 2.2, 2.4, 2.9, 1, 3.6, 2.2, 4.3, 1, 5.4, 1.4, 6.4, 0.3)
		.key(INTENT, 0, 0.4, 1.3, 0.8, 4.4, 0.7, 5.4, 0.3, 6.2, 0);

	private RougeBloom() {
	}
}
