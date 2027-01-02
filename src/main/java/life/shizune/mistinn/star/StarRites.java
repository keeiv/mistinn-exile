package life.shizune.mistinn.star;

import static life.shizune.mistinn.living.Channel.BREATH;
import static life.shizune.mistinn.living.Channel.CAGE;
import static life.shizune.mistinn.living.Channel.CHEST_PITCH;
import static life.shizune.mistinn.living.Channel.CHEST_ROLL;
import static life.shizune.mistinn.living.Channel.GO_AHEAD;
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
import static life.shizune.mistinn.living.Channel.LEFT_FORE_LOOSE;
import static life.shizune.mistinn.living.Channel.LIDS;
import static life.shizune.mistinn.living.Channel.PELVIS_PITCH;
import static life.shizune.mistinn.living.Channel.RIGHT_FORE_LOOSE;
import static life.shizune.mistinn.living.Channel.RISE;
import static life.shizune.mistinn.living.Channel.SIT;
import static life.shizune.mistinn.living.Channel.SURGE;
import static life.shizune.mistinn.living.Channel.TAIL_PITCH;
import static life.shizune.mistinn.star.StarDress.BLOWS;
import static life.shizune.mistinn.star.StarDress.CREST;
import static life.shizune.mistinn.star.StarDress.GLINT_LEFT;
import static life.shizune.mistinn.star.StarDress.GLINT_RIGHT;
import static life.shizune.mistinn.star.StarDress.JET_LEFT;
import static life.shizune.mistinn.star.StarDress.JET_RIGHT;
import static life.shizune.mistinn.star.StarDress.OPENS;
import static life.shizune.mistinn.star.StarDress.ROUND_LEFT;
import static life.shizune.mistinn.star.StarDress.ROUND_RIGHT;
import static life.shizune.mistinn.star.StarDress.SCYTHE_LEFT;
import static life.shizune.mistinn.star.StarDress.SCYTHE_RIGHT;

import life.shizune.mistinn.living.Clip;

/** What the starwake does that strikes nobody: how it draws breath, how it meets somebody, and how it goes up to where it came from and is no more than a light there. */
public final class StarRites {
	/** 吸星: both its arms thrown wide and its breast open, and everything that shines about it goes in there. */
	public static final Clip INTAKE = new Clip("intake", 3.5F, false)
		.key(OPENS, 0, 0, 0.7, 0.75, 2.7, 1, 3.3, 0).key(CAGE, 0, 0, 0.6, 0.8, 2.7, 1.05, 3.1, 0).key(GLINT_LEFT, 0, 0, 0.7, 0.1, 2.6, 1.2, 3.4, 0)
		.key(GLINT_RIGHT, 0, 0, 0.7, 0.1, 2.6, 1.2, 3.4, 0).key(HEAVE, 0, 0, 0.6, -0.7, 1.2, -0.3, 2.7, 0.3, 2.95, -0.6, 3.4, 0)
		.key(RISE, 0, 0, 0.6, -0.4, 1.3, 0.3, 2.7, 0.7, 3, -0.3, 3.4, 0).key(CHEST_PITCH, 0, 0, 0.6, 4, 1.3, -7, 2.7, -11, 3, 4, 3.4, 0)
		.key(HEAD_Y, 0, 0, 0.6, -1, 1.4, 1, 2.7, 2.2, 3, -0.5, 3.4, 0).key(HEAD_Z, 0, 0, 0.6, -0.6, 2.7, -1, 3.1, 0.3, 3.4, 0).key(HEAD_PITCH, 0, 0, 1.4, -6, 2.7, -14, 3, 6, 3.4, 0)
		.key(JAW, 0, 0, 0.8, 6, 1.4, 20, 2.7, 26, 2.95, 1, 3.4, 0).key(CREST, 0, 0, 0.8, 0.3, 2.7, 1, 3.1, -0.4, 3.5, 0).key(TAIL_PITCH, 0, 0, 1.4, 4, 2.7, 9, 3.2, 0)
		.key(LIDS, 0, 0, 1.2, 0.3, 2.7, 0.6, 2.95, 0, 3.5, 0).key(BREATH, 0, 0, 0.5, -0.8, 0.8, 3.4, 2.7, 3.8, 3, 0, 3.5, 0).key(INTENT, 0, 0, 0.5, 0.6, 2.8, 0.8, 3.4, 0);
	/** 嗆火: it goes in, and comes out again the wrong way. */
	public static final Clip CHOKE = new Clip("choke", 3.9F, false)
		.key(BLOWS, 0, 0, 0.05, 1.8, 0.25, 0, 0.55, 1.3, 0.72, 0, 1.2, 0.8, 1.35, 0, 3.9, 0).key(GLINT_LEFT, 0, 1, 0.25, -1, 0.55, 1, 0.72, -1, 1.2, 1, 1.35, -1, 3.4, -1, 3.9, 0)
		.key(GLINT_RIGHT, 0, 1, 0.25, -1, 0.62, 1, 0.8, -1, 1.3, 1, 1.45, -1, 3.4, -1, 3.9, 0).key(SURGE, 0, 0, 0.16, -1.5, 0.6, -0.6, 1.6, -0.3, 3.6, 0)
		.key(GO_AHEAD, 0, 0, 0.22, -2, 0.8, -3.6, 3.9, -3.6).key(HEAVE, 0, 0, 0.2, 0.5, 0.7, -1.1, 1.4, -1.3, 2.9, -1.2, 3.7, 0).key(KNEEL, 0, 0, 0.8, 0.1, 1.3, 0.4, 2.9, 0.4, 3.6, 0)
		.key(CHEST_PITCH, 0, 0, 0.16, -16, 0.6, 9, 0.8, -4, 1.1, 10, 1.35, 0, 1.7, 9, 2.9, 6, 3.7, 0).key(CHEST_ROLL, 0, 0, 0.25, 9, 0.7, -9, 1.3, 6, 2.2, 0)
		.key(CAGE, 0, 1, 0.2, 1.2, 1.2, 0.9, 2.9, 0.9, 3.6, 0).key(OPENS, 0, 0.8, 0.2, 1.05, 0.8, 0.2, 1.5, 0, 3.9, 0).key(SCYTHE_LEFT, 0, 0, 0.6, 0, 1.3, 0.5, 2.9, 0.5, 3.7, 0)
		.key(SCYTHE_RIGHT, 0, 0, 0.7, 0, 1.5, 0.5, 2.9, 0.5, 3.7, 0).key(ROUND_LEFT, 0, 0, 0.6, 0, 1.3, -34, 2.9, -34, 3.7, 0)
		.key(ROUND_RIGHT, 0, 0, 0.7, 0, 1.5, -34, 2.9, -34, 3.7, 0).key(HEAD_Y, 0, 0, 0.16, 1.4, 0.6, -2.2, 0.85, -0.8, 1.15, -2.6, 1.4, -1.4, 1.8, -2.7, 2.9, -2.3, 3.7, 0)
		.key(HEAD_PITCH, 0, 0, 0.16, -26, 0.6, 20, 0.85, 0, 1.15, 24, 1.4, 6, 1.8, 20, 2.9, 14, 3.7, 0).key(HEAD_ROLL, 0, 0, 0.2, 14, 0.65, -11, 1.2, 9, 1.9, 0)
		.key(JAW, 0, 0, 0.14, 36, 0.5, 12, 0.62, 34, 0.9, 10, 1.16, 32, 1.5, 12, 2.2, 20, 2.9, 10, 3.6, 0).key(CREST, 0, 0, 0.2, 1, 0.8, -0.3, 3, -0.2, 3.8, 0)
		.key(LIDS, 0, 0, 0.1, 1, 0.45, 0.1, 1.2, 0.8, 2.9, 0.5, 3.4, 0, 3.9, 0).key(TAIL_PITCH, 0, 0, 0.22, 20, 0.8, -8, 1.7, 0).key(BREATH, 0, 0, 0.6, 1, 1.5, 3, 2.9, 3, 3.8, 0.4)
		.key(INTENT, 0, 0, 0.1, 1, 3, 1, 3.7, 0);
	/** 迎: everything it has thrown open at once, and the night on it, and a cry that comes down from higher than it goes up. */
	public static final Clip ROAR = new Clip("roar", 3.9F, false)
		.key(OPENS, 0, 0, 0.6, -0.08, 1.05, 1.05, 2.9, 1, 3.7, 0).key(GLINT_LEFT, 0, 0, 0.6, 0, 1.05, 1.3, 2.9, 0.8, 3.7, 0).key(GLINT_RIGHT, 0, 0, 0.6, 0, 1.05, 1.3, 2.9, 0.8, 3.7, 0)
		.key(CAGE, 0, 0, 0.9, 0.2, 1.15, 1, 2.9, 0.8, 3.6, 0).key(HEAVE, 0, 0, 0.65, -1, 1.1, 0.3, 2.9, 0.2, 3.7, 0).key(RISE, 0, 0, 0.65, -0.5, 1.1, 0.7, 2.9, 0.5, 3.7, 0)
		.key(SURGE, 0, 0, 0.65, -1, 1.1, 1, 2.9, 0.5, 3.7, 0).key(CHEST_PITCH, 0, 0, 0.65, 6, 1.1, -10, 2.9, -7, 3.7, 0)
		.key(HEAD_Y, 0, 0, 0.65, -1.7, 1.15, 2.3, 2, 1.7, 2.9, 2.1, 3.8, 0).key(HEAD_Z, 0, 0, 0.65, -1.5, 1.15, 0.4, 2.9, 0, 3.8, 0)
		.key(HEAD_PITCH, 0, 0, 0.65, 16, 1.15, -12, 2, 0, 2.9, -8, 3.7, 0).key(HEAD_YAW, 0, 0, 1.2, 0, 1.7, 12, 2.4, -12, 3, 0)
		.key(JAW, 0, 0, 0.8, 4, 1.05, 20, 1.2, 36, 2.6, 32, 3.1, 6, 3.7, 0).key(CREST, 0, 0, 0.6, -0.4, 1.1, 1, 2.9, 0.8, 3.7, 0)
		.key(TAIL_PITCH, 0, 0, 0.65, -6, 1.25, 15, 2.9, 8, 3.8, 0).key(BREATH, 0, 0, 0.7, 2.6, 2.8, -0.6, 3.3, 1.4, 3.9, 0.3).key(INTENT, 0, 0, 0.4, 0.7, 1.2, 0.8, 3, 0.6, 3.7, 0);
	/** 歸天: as low as it can get, and then straight up, on all of it at once. */
	public static final Clip ASCEND = new Clip("ascend", 2.5F, false)
		.key(JET_LEFT, 0, 0, 0.35, 0.15, 0.8, 1.05, 2.5, 1.05).key(JET_RIGHT, 0, 0, 0.45, 0.15, 0.9, 1.05, 2.5, 1.05).key(GLINT_LEFT, 0, 0, 0.6, 0.9, 1.3, 1.5, 2.5, 1.5)
		.key(GLINT_RIGHT, 0, 0, 0.6, 0.9, 1.3, 1.5, 2.5, 1.5).key(BLOWS, 0, 0, 0.6, 0.05, 1.1, 0.7, 1.26, 0.35, 1.33, 2, 2.5, 2)
		.key(HEAVE, 0, 0, 0.6, -1.2, 1.28, -2.3, 1.45, -0.2, 1.8, 0).key(KNEEL, 0, 0, 0.6, 0.2, 1.28, 0.45, 1.42, 0, 2.5, 0).key(SIT, 0, 0, 0.6, 0.25, 1.28, 0.55, 1.42, 0, 2.5, 0)
		.key(CHEST_PITCH, 0, 0, 0.6, 4, 1, -4, 1.28, -12, 1.5, -46, 1.9, -34, 2.5, -30).key(PELVIS_PITCH, 0, 0, 1.28, 2, 1.5, -38, 1.9, -32, 2.5, -30)
		.key(HEAD_Y, 0, 0, 0.7, -1.4, 1.28, 0.6, 1.6, 0.6, 2.5, 0.4).key(HEAD_PITCH, 0, 0, 0.7, 6, 1.28, -34, 1.6, -40, 2.5, -36).key(JAW, 0, 0, 1.1, 4, 1.4, 34, 1.9, 8, 2.5, 2)
		.key(CREST, 0, 0, 0.9, 0.4, 1.3, 0.8, 1.6, -0.9, 2.5, -0.9).key(TAIL_PITCH, 0, 0, 1.28, -6, 1.55, -26, 2.5, -12).key(LEFT_FORE_LOOSE, 0, 0, 1.3, 0, 1.4, 1, 2.5, 1)
		.key(RIGHT_FORE_LOOSE, 0, 0, 1.3, 0, 1.4, 1, 2.5, 1).key(BREATH, 0, 0, 1.1, 3, 1.4, -0.5, 2.5, 0).key(INTENT, 0, 0, 0.5, 0.9, 2.5, 1)
		.key(GO_UP, 0, 0, 1.3, 0, 1.5, 3.5, 1.75, 13, 2, 27, 2.5, 62, 2.6, 70).key(GO_AHEAD, 0, 0, 1.35, 0, 1.7, 1, 2.5, 9);
	/** 彗星: what comes down is no longer going anywhere else. */
	public static final Clip COMET = new Clip("comet", 2.3F, false)
		.key(JET_LEFT, 0, 1.05, 0.62, 1.05, 0.8, 0.2, 2.3, 0).key(JET_RIGHT, 0, 1.05, 0.62, 1.05, 0.8, 0.2, 2.3, 0).key(GLINT_LEFT, 0, 1.5, 0.7, 1.5, 1.1, 0, 2.3, -0.6)
		.key(GLINT_RIGHT, 0, 1.5, 0.7, 1.5, 1.1, 0, 2.3, -0.6).key(BLOWS, 0, 2, 0.6, 2, 0.68, 0, 2.3, 0).key(SCYTHE_LEFT, 0, 0, 0.58, 0, 0.85, 0.85, 2.3, 0.6)
		.key(SCYTHE_RIGHT, 0, 0, 0.58, 0, 0.85, 0.85, 2.3, 0.6).key(ROUND_LEFT, 0, 0, 0.58, 0, 0.85, -10, 1.3, -40, 2.3, -40)
		.key(ROUND_RIGHT, 0, 0, 0.58, 0, 0.85, -10, 1.3, -40, 2.3, -40).key(CHEST_PITCH, 0, 40, 0.5, 28, 0.72, -6, 1.1, 8, 1.7, 4, 2.3, 3)
		.key(PELVIS_PITCH, 0, 40, 0.5, 28, 0.74, -2, 1.1, 2, 1.7, 0, 2.3, 0).key(HEAVE, 0, 0, 0.6, 0, 0.72, -2.2, 1.1, -2, 1.6, -1.5, 2.3, -1.2)
		.key(HEAD_Y, 0, 0, 0.62, -0.4, 0.85, -2.6, 1.4, -1.4, 2.3, -1.5).key(HEAD_PITCH, 0, -6, 0.62, -6, 0.85, 14, 1.4, 8, 2.3, 10).key(JAW, 0, 10, 0.6, 30, 0.85, 6, 1.5, 16, 2.3, 18)
		.key(CREST, 0, -0.9, 0.62, -0.9, 0.8, 1, 1.5, 0.4, 2.3, 0.1).key(TAIL_PITCH, 0, -10, 0.62, -10, 0.85, 24, 1.3, -4, 2.3, 0).key(CAGE, 0, 0, 0.9, 0, 1.4, 0.9, 2.3, 0.9)
		.key(LIDS, 0, 0, 0.55, 0, 0.66, 1, 1, 0.2, 2.3, 0.2).key(BREATH, 0, 0, 1, 0, 1.6, 3, 2.3, 3).key(INTENT, 0, 1, 1.4, 1, 2.3, 0.5)
		.key(GO_UP, 0, 0, 0.1, -3.4, 0.62, -28, 2.3, -28).hit(GO_UP, .62).key(GO_AHEAD, -0.1, -5.5, 0, 0, 0.62, 32, 0.9, 36.5, 1.3, 38, 2.3, 38);
	/** 展翼: a deep breath, and both its arms thrown wide for anybody to look at, and folded again. */
	public static final Clip SHOWS = new Clip("shows", 9.5F, false)
		.key(OPENS, 0, 0, 1, -0.08, 2.1, 1, 6.8, 1, 9, 0).key(CAGE, 0, 0, 0.9, 0.6, 2.1, 1, 6.8, 0.9, 8.8, 0).key(BREATH, 0, 0, 0.9, 2.2, 2.3, 0.6, 6.8, 0.5, 9.5, 0)
		.key(JAW, 0, 0, 1.2, 2, 2.2, 15, 3.6, 7, 6.6, 6, 8.2, 0).key(RISE, 0, 0, 1, -0.35, 2.3, 0.45, 6.8, 0.35, 9.3, 0).key(CHEST_PITCH, 0, 0, 1, 2, 2.3, -5, 6.8, -4, 9.3, 0)
		.key(HEAD_Y, 0, 0, 1, -0.7, 2.4, 2, 6.8, 1.8, 9.4, 0).key(HEAD_Z, 0, 0, 1, -0.5, 2.4, -0.9, 6.8, -0.9, 9.4, 0).key(HEAD_PITCH, 0, 0, 1, 6, 2.4, 8, 6.8, 9, 9.4, 0)
		.key(TAIL_PITCH, 0, 0, 2.4, 5, 6.8, 4, 9.4, 0);
	/** Gone: a light, and no more of it than that. Once round. */
	public static final Clip GONE = new Clip("gone", 1.0F, true)
		.key(INTENT, 0, 1, 1, 1);

	private StarRites() {
	}
}
