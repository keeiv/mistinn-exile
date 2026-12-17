package life.shizune.mistinn.path;

import life.shizune.mistinn.boss.PlayerModel;
import life.shizune.mistinn.boss.Response;
import org.jspecify.annotations.Nullable;

/**
 * 歷戰: the 3412 who has fought this hunter enough to know them, met in the duel ground once there is enough remembered
 * ({@link ApostleMemory}). They see at once and believe all of what they remember; they breathe less between blows,
 * answer sooner, show a wind-up for nothing twice as often, keep an exchange going longer, and are on a hunter who has
 * just rolled out of a blow before the roll is done (until the exchange is long enough that a breath is due). And they say so: the fight opens on the thing this hunter always does.
 */
public final class ApostleVeteran {
	/** Every breath between blows, of what it would be. */
	static final double BREATH = 0.6;
	/** Every wait before answering again, of what it would be. */
	static final double REACT = 0.6;
	/** Ticks between one feint and the next. */
	static final int FEINT_EVERY = ApostleGuile.FEINT_EVERY / 2;
	/** Blows more in an exchange before a breath has to be taken. */
	static final int LONGER = 2;
	/** The voice their lines are said in. */
	static final String VOICE = "apostle_veteran";

	private ApostleVeteran() {
	}

	/** A wait before answering again, shortened if they are the one who remembers. */
	static int react(final boolean veteran, final int ticks) {
		return veteran ? (int) Math.round(ticks * REACT) : ticks;
	}

	/** The line the fight opens on: what this hunter has done most against them, as remembered; a plain one when nothing is. */
	public static String greeting(final PlayerModel model) {
		@Nullable Response most = model.favourite();
		String habit = most == null ? "none" : switch (most) {
			case ROLL_LEFT, STEP_LEFT -> "left";
			case ROLL_RIGHT, STEP_RIGHT -> "right";
			case ROLL_BACK, BACK_OFF, RUN -> "back";
			case ROLL_IN -> "in";
			case JUMP -> "jump";
			case TRADE -> "trade";
			case STAY -> "stay";
		};
		return VOICE + "_open_" + habit;
	}
}
