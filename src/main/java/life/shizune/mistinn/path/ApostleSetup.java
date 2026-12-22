package life.shizune.mistinn.path;

import java.util.Map;
import life.shizune.mistinn.boss.Response;
import org.jspecify.annotations.Nullable;

/**
 * What the 3412 who remembers ({@link ApostleVeteran}) does with a habit: they do not only turn a blow on it, they
 * build on it. A hunter who answers a blow the same way nearly every time is sent there on purpose: the blow is thrown
 * for where it sends them, and the next is chosen before the first has landed, for the place and the moment their
 * answer ends. A blow that sets up another is worth more to them than the same blow alone; and if the hunter answers as
 * they were expected to, the second comes with no breath between and no choosing. One who answers some other way has
 * broken it, and is fought as they come.
 */
public final class ApostleSetup {
	/** Of a hunter's answers to a blow, the share one must have before anything is built on it. */
	public static final double SURE = 0.45;
	/** How much of what the second blow is worth is counted into the first. */
	public static final double LIFT = 0.6;
	/** What a second blow must be worth, 0 to 1, to be planned at all. */
	public static final double WORTH_IT = 0.5;
	/** A blow whose first cut falls this late lands after a roll is over. */
	private static final int AFTER_A_ROLL = 13;

	/** A hunter's expected answer to the blow in hand, and the blow chosen for it. */
	public record Plan(Response expects, ApostleMove then, double worth) {
	}

	private @Nullable Plan plan;
	/** How many tells the hunter had answered when the plan was made: the answer that counts is one given since. */
	private int answered;

	/** The answer a hunter gives to a blow most of the time, if any is sure enough to build on. */
	public static @Nullable Response sure(final Map<Response, Double> answers) {
		double all = 0.0;
		Response most = null;
		for (Map.Entry<Response, Double> each : answers.entrySet()) {
			all += each.getValue();
			if (most == null || each.getValue() > answers.get(most)) {
				most = each.getKey();
			}
		}
		return most == null || all <= 0.0 || answers.get(most) / all < SURE ? null : most;
	}

	/** How far off a hunter is, flat, once an answer begun {@code distance} off is over. */
	public static double away(final Response answer, final double distance) {
		return switch (answer) {
			case ROLL_BACK -> distance + Response.ROLL_DISTANCE;
			case BACK_OFF -> distance + 2.0;
			case RUN -> distance + 4.0;
			case TOW_OUT -> distance + Response.TOW_DISTANCE;
			case TOW_IN -> Math.abs(distance - Response.TOW_DISTANCE);
			case ROLL_IN -> Math.abs(distance - Response.ROLL_DISTANCE);
			case ROLL_LEFT, ROLL_RIGHT -> Math.hypot(distance, Response.ROLL_DISTANCE);
			case STEP_LEFT, STEP_RIGHT -> Math.hypot(distance, 1.5);
			case JUMP, TRADE, STAY -> distance;
		};
	}

	/** What a blow is worth as the second of two, thrown at a hunter {@code distance} off as their {@code answer} ends, 0 to 1. */
	public static double second(final ApostleMove move, final Response answer, final double distance) {
		boolean round = ApostleChoice.widest(move) >= 360.0F;
		int at = ApostleChoice.first(move);
		// out of a roll nothing finds them till they are up: a cut that comes all round, or one that falls after
		double timing = answer.roll() ? (round || at >= AFTER_A_ROLL ? 1.0 : 0.3) : at <= 12 ? 1.0 : 0.7;
		return ApostleChoice.fit(move, distance) * timing;
	}

	/**
	 * The plan a blow begins, thrown at a hunter {@code distance} off who answers it as {@code answers} has them: null if
	 * no answer is sure enough, if the sure one leaves them under the blow anyway, or if nothing is worth throwing after.
	 */
	public static @Nullable Plan plan(final ApostleMove first, final double distance, final Map<Response, Double> answers) {
		Response expects = sure(answers);
		if (expects == null || expects == Response.STAY || expects == Response.TRADE) {
			return null;
		}
		double there = away(expects, distance);
		Plan best = null;
		for (ApostleMove move : ApostleChoice.BLOWS) {
			double worth = move == first ? 0.0 : second(move, expects, there);
			if (worth >= WORTH_IT && (best == null || worth > best.worth())) {
				best = new Plan(expects, move, worth);
			}
		}
		return best;
	}

	/** How much more a blow is worth for what it sets up: 1 for a blow that sets up nothing. */
	public static double lift(final ApostleMove first, final double distance, final Map<Response, Double> answers) {
		Plan plan = plan(first, distance, answers);
		return plan == null ? 1.0 : 1.0 + LIFT * plan.worth();
	}

	/** A blow has been chosen: what it sets up is kept, if it sets up anything, and if they are the one who plans. */
	void begin(final boolean plans, final ApostleMove first, final double distance, final Map<Response, Double> answers, final int answered) {
		this.plan = plans ? plan(first, distance, answers) : null;
		this.answered = answered;
	}

	/** Whether the hunter has answered the blow as it was planned they would: {@code last} their answer, of {@code answered} in all. */
	boolean met(final @Nullable Response last, final int answered) {
		return this.plan != null && answered > this.answered && last == this.plan.expects();
	}

	/** The blow planned for now, if the plan was met and the blow still fits where the hunter is; either way the plan is spent. */
	@Nullable ApostleMove take(final @Nullable Response last, final int answered, final double distance) {
		Plan held = this.plan;
		boolean met = this.met(last, answered);
		this.plan = null;
		return met && held != null && ApostleChoice.fit(held.then(), distance) > 0.0 ? held.then() : null;
	}
}
