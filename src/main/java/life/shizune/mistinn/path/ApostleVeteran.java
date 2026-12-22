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
	/** Of the breaths between blows, the share they do not take at all. */
	static final float SNAP = 0.25F;
	/** And the share drawn out into a long look, standing square and open, every answer ready for the blow it invites. */
	static final float STARE = 0.15F;
	/** How much longer that look is than a breath would be. */
	static final double STARE_LONG = 1.4;
	/** Answers on end the same way before the habit is named aloud. */
	static final int STREAK = 3;
	/** Ticks at the least between one thing said and the next habit named. */
	static final int CALL_EVERY = 240;
	/** The voice their lines are said in. */
	static final String VOICE = "apostle_veteran";

	private ApostleVeteran() {
	}

	/** A wait before answering again, shortened if they are the one who remembers. */
	static int react(final boolean veteran, final int ticks) {
		return veteran ? (int) Math.round(ticks * REACT) : ticks;
	}

	/** How long one breath between blows is, of what it would be, for a roll of the dice: none, a long look, or a short one. */
	public static double beat(final float roll) {
		return roll < SNAP ? 0.0 : roll < SNAP + STARE ? STARE_LONG : BREATH;
	}

	/** Whether that roll makes the breath a long look that invites a blow. */
	public static boolean stares(final float roll) {
		return roll >= SNAP && roll < SNAP + STARE;
	}

	/**
	 * The line that names the hunter's habit when they have answered the same way {@link #STREAK} times on end, and nothing
	 * has been said for {@link #CALL_EVERY} ticks ({@code quiet}); null when it is not the moment.
	 */
	public static @Nullable String callOut(final PlayerModel model, final long quiet) {
		Response last = model.last();
		return last == null || model.streak() < STREAK || quiet < CALL_EVERY ? null : VOICE + "_again_" + habit(last);
	}

	/** The line the fight opens on: what this hunter has done most against them, as remembered; a plain one when nothing is. */
	public static String greeting(final PlayerModel model) {
		@Nullable Response most = model.favourite();
		return VOICE + "_open_" + (most == null ? "none" : habit(most));
	}

	/** A habit as its lines name it. */
	private static String habit(final Response response) {
		return switch (response) {
			case ROLL_LEFT, STEP_LEFT -> "left";
			case ROLL_RIGHT, STEP_RIGHT -> "right";
			case ROLL_BACK, BACK_OFF, RUN -> "back";
			case ROLL_IN -> "in";
			case JUMP -> "jump";
			case TRADE -> "trade";
			case STAY -> "stay";
			case TOW_OUT, TOW_IN -> "tow";
		};
	}
}
