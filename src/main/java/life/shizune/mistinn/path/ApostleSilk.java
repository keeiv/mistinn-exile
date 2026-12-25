package life.shizune.mistinn.path;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;
import life.shizune.mistinn.boss.PlayerAction;
import life.shizune.mistinn.boss.Response;
import org.jspecify.annotations.Nullable;

/**
 * 曳空: what 3412．鏽錨使徒 thinks a line is worth. Nothing here is a chance of using one: each line is followed to its end
 * in the mind first. Where it sets them down and how the other will stand by then gives a {@link ApostleChoice.Situation}
 * of its own; the best blow that situation leaves is weighed as any blow is, by the same reasoning and with everything
 * learned of this hunter; that is held against how likely the line is to find them still there and how likely it is to be
 * cut on the way, and what the bug would have been worth later is taken off. What is left stands beside the blows that
 * could be made from here, in the same scale, and is chosen only when it is the better of them. It knows numbers only.
 */
public final class ApostleSilk {
	/** When things happen on a line, in ticks of its move: the bug let go, its bite, the body going, and the body there. */
	public record Beat(int cast, int bite, int pull, int land) {
	}

	/** What there is to spend: bugs at home on either side, how much of a pull the arms still hold, and the health of both, 0 to 1. */
	public record Means(int bugs, int theirBugs, double arms, double theirs, double mine) {
	}

	/** A line and the blow it is made for (null: it only gets away). */
	public record Plan(ApostleMove line, @Nullable ApostleMove blow, double worth) {
	}

	/** The farthest a line carries them with both arms whole, and how far off the other may be for one to be thought of. */
	public static final double CARRIES = 10.5;
	public static final double REEL_NEAR = 5.0;
	public static final double REEL_FAR = 10.5;
	/** How far off one hauled in is brought to a stand. */
	public static final double HAULED = 3.0;
	/** What a bug is worth kept, what the last one is worth on top while the other still has theirs, and more when badly hurt. */
	private static final double PRICE = 0.3;
	private static final double LAST = 0.25;
	private static final double NEEDED = 0.2;
	/** Under this share of the other's health there is no later to keep a bug for. */
	private static final double ENDS = 0.18;
	/** What being cut off the line costs beside what landing on them is worth: the stagger, and the bug gone twice as long. */
	private static final double CUT_COSTS = 1.6;
	/** What a blow is worth more for beginning behind them. */
	private static final double BEHIND = 1.45;
	/** Of the ways a hunter slips a line, the share a second bug bitten mid-air makes good. */
	private static final double MENDED = 0.6;
	/** What a line that is its own blow is worth, before anything is known of the other; and what one that takes both bugs costs beside one that takes one. */
	private static final double OWN = 0.95;
	private static final double BOTH = 1.5;

	private ApostleSilk() {
	}

	/** When things happen on this line. */
	public static Beat beat(final ApostleMove line) {
		return switch (line) {
			case TOW_IN -> new Beat(3, 7, 13, 20);
			case TOW_ROUND -> new Beat(3, 7, 13, 21);
			// the second bug is let go while the first still pulls
			case TOW_FOLD -> new Beat(0, 2, 4, 11);
			// out from under a blow: hardly thrown before it pulls
			case TOW_OUT -> new Beat(1, 3, 4, 11);
			case TOW_FALL -> new Beat(3, 7, 12, 19);
			case TOW_REEL -> new Beat(3, 7, 9, 16);
			case TOW_WHEEL -> new Beat(3, 7, 12, 21);
			case TOW_PASS -> new Beat(3, 6, 10, 17);
			// let go as soon as they have skidded round to it
			case TOW_RETURN -> new Beat(2, 5, 8, 15);
			default -> new Beat(0, 0, 0, 0);
		};
	}

	/** How high over the other a line that falls holds them. */
	static double over(final ApostleMove line) {
		return line == ApostleMove.TOW_WHEEL ? 7.0 : 5.0;
	}

	/** The tick such a line lets go of them at the top of it, and the tick they are down. */
	public static int drops(final ApostleMove line) {
		return line == ApostleMove.TOW_WHEEL ? 28 : 25;
	}

	public static int down(final ApostleMove line) {
		return line == ApostleMove.TOW_WHEEL ? 35 : 30;
	}

	/** The blows a line can set down in front of: those that do not cross the ground again. */
	private static boolean follows(final ApostleMove blow) {
		return blow != ApostleMove.STILL && !ApostleApproach.crosses(blow);
	}

	/** How far off the other should be for this blow, as a line sets them down: inside its band, nearer its close edge. */
	public static double stands(final ApostleMove blow) {
		return switch (blow) {
			case HILT_CHECK -> 1.9;
			case DAGGER_DANCE -> 2.2;
			case REAPER_SPIN -> 3.4;
			case SPEAR_TRIPLE -> 3.8;
			default -> 2.8;
		};
	}

	/** How the other will stand when this line is at its end, for the blow it is made for. */
	public static ApostleChoice.Situation arrival(final ApostleMove line, final ApostleChoice.Situation s, final ApostleMove blow) {
		int land = beat(line).land();
		// a wound takes longer to tend than any line takes to fly; whatever else they are doing is over by then
		PlayerAction doing = s.action() == PlayerAction.TREAT ? PlayerAction.TREAT : PlayerAction.IDLE;
		return new ApostleChoice.Situation(line == ApostleMove.TOW_REEL ? HAULED : stands(blow), s.reach(), line != ApostleMove.TOW_ROUND, doing, s.stamina(),
			Math.min(200, s.sinceSwing() + land), s.cooldown(), 0.0, s.beat(), s.serious(), s.sharp());
	}

	/** Whether this line still finds the other where it is needed when this is what they do about it, 0 to 1; {@code second} is a bug to spare. */
	public static double meets(final ApostleMove line, final Response response, final boolean second) {
		double met = switch (line) {
			case TOW_ROUND -> switch (response) {
				case STAY, JUMP -> 1.0;
				case TRADE -> 0.9;
				case STEP_LEFT, STEP_RIGHT, BACK_OFF, ROLL_BACK -> 0.8;
				case ROLL_LEFT, ROLL_RIGHT, TOW_IN -> 0.45;
				case ROLL_IN, RUN -> 0.5;
				case TOW_OUT -> 0.2;
			};
			case TOW_FALL -> switch (response) {
				case STAY, JUMP -> 1.0;
				case TRADE -> 0.9;
				case STEP_LEFT, STEP_RIGHT, BACK_OFF -> 0.5;
				case ROLL_LEFT, ROLL_RIGHT, ROLL_BACK, ROLL_IN, RUN -> 0.15;
				case TOW_OUT, TOW_IN -> 0.05;
			};
			// out from under the fall is not out from under what comes after it
			case TOW_WHEEL -> switch (response) {
				case STAY, JUMP -> 1.0;
				case TRADE, STEP_LEFT, STEP_RIGHT -> 0.8;
				case BACK_OFF, ROLL_IN -> 0.6;
				case ROLL_LEFT, ROLL_RIGHT -> 0.4;
				case ROLL_BACK, RUN -> 0.25;
				case TOW_OUT, TOW_IN -> 0.05;
			};
			// hauled in along one straight line: whoever is off it as the bug bites is not on it
			case TOW_REEL -> switch (response) {
				case STAY, BACK_OFF -> 1.0;
				case RUN -> 0.9;
				case JUMP, ROLL_BACK, ROLL_IN -> 0.7;
				case TRADE -> 0.5;
				case STEP_LEFT, STEP_RIGHT -> 0.15;
				case ROLL_LEFT, ROLL_RIGHT, TOW_OUT, TOW_IN -> 0.05;
			};
			default -> switch (response) {
				case STAY, JUMP, TRADE -> 1.0;
				case BACK_OFF -> 0.9;
				case STEP_LEFT, STEP_RIGHT -> 0.8;
				case ROLL_BACK, RUN -> 0.65;
				case ROLL_LEFT, ROLL_RIGHT, ROLL_IN -> 0.45;
				case TOW_IN -> 0.3;
				case TOW_OUT -> 0.1;
			};
		};
		boolean folds = second && (line == ApostleMove.TOW_IN || line == ApostleMove.TOW_ROUND);
		return folds ? met + (1.0 - met) * MENDED : met;
	}

	/** How likely a swing sent at this line cuts it. */
	private static double cuts(final ApostleMove line) {
		return switch (line) {
			case TOW_ROUND -> 0.35;
			case TOW_FALL, TOW_WHEEL -> 0.25;
			// that one is cut from its other end, and {@link #meets} has it already
			case TOW_REEL -> 0.0;
			default -> 0.75;
		};
	}

	/** What a bug spent now would have been worth later. */
	public static double price(final Means means) {
		double price = PRICE;
		if (means.bugs() <= 1 && means.theirBugs() > 0) {
			price += LAST;
		}
		if (means.mine() < 0.35 && means.bugs() <= 1) {
			// the last way out of a corner
			price += NEEDED;
		}
		return means.theirs() < ENDS ? price * 0.4 : price;
	}

	/**
	 * What a line is worth now, and the blow it is for; null when it is worth nothing. {@code line} is what the hunter has
	 * done about this line, {@code answers} about each blow, {@code came} the share of these lines that came to something,
	 * {@code rate} the same of each blow, and {@code allows} which blows the arms can still make.
	 */
	public static @Nullable Plan weigh(final ApostleMove line, final ApostleChoice.Situation s, final Means means, final Map<Response, Double> about,
		final Function<ApostleMove, Map<Response, Double>> answers, final double came, final ToDoubleFunction<ApostleMove> rate, final List<ApostleMove> recent,
		final Predicate<ApostleMove> allows) {
		if (means.bugs() <= 0 || means.arms() <= 0.0) {
			return null;
		}
		ApostleMove best = null;
		double most = 0.0;
		if (line.blow()) {
			// it is its own blow: judged as the great leap is
			best = line;
			most = OWN * (s.stamina() < ApostleChoice.WINDED ? 1.6 : 1.0) * (s.action() == PlayerAction.TREAT ? 1.4 : 1.0);
		} else {
			for (ApostleMove blow : ApostleChoice.BLOWS) {
				if (!follows(blow) || !allows.test(blow)) {
					continue;
				}
				ApostleChoice.Situation then = arrival(line, s, blow);
				double worth = ApostleChoice.worth(blow, then, answers.apply(blow), rate.applyAsDouble(blow), recent);
				if (!then.facing()) {
					worth *= BEHIND;
				}
				if (line == ApostleMove.TOW_REEL && ApostleChoice.first(blow) > 8) {
					// hauled in off their feet, for no longer than a quick blow takes
					worth *= 0.5;
				}
				if (worth > most) {
					most = worth;
					best = blow;
				}
			}
		}
		if (best == null) {
			return null;
		}
		double met = 0.0;
		double cut = 0.0;
		double all = 0.0;
		if (s.action() == PlayerAction.TOW) {
			// on a line of their own they have said where they are going, and have no hand for the blade
			met = 0.85;
			all = 1.0;
		} else {
			for (Map.Entry<Response, Double> answer : about.entrySet()) {
				all += answer.getValue();
				met += answer.getValue() * meets(line, answer.getKey(), means.bugs() > 1);
				cut += answer.getKey() == Response.TRADE ? answer.getValue() * cuts(line) : 0.0;
			}
		}
		if (all <= 0.0) {
			return null;
		}
		double worth = (met - cut * CUT_COSTS) / all * most * (0.5 + came) * means.arms() - price(means) * (line == ApostleMove.TOW_PASS ? BOTH : 1.0);
		return worth <= 0.0 ? null : new Plan(line, best, worth);
	}

	/**
	 * What getting out on a line is worth against a swing that is coming, beside {@link ApostleChoice#answers}: most against a
	 * heavy one, more on legs that will not roll and with nothing behind to step back onto ({@code cornered}).
	 */
	public static double out(final Means means, final boolean heavy, final double roll, final boolean cornered) {
		if (means.bugs() <= 0 || means.arms() <= 0.0) {
			return 0.0;
		}
		double worth = (heavy ? 1.5 : 0.6) * (1.0 + 0.8 * (1.0 - Math.min(1.0, roll))) * means.arms();
		if (cornered) {
			worth *= 1.5;
		}
		if (means.mine() < 0.3) {
			worth *= 1.4;
		}
		return means.bugs() == 1 && means.theirBugs() > 0 && !cornered ? worth * 0.8 : worth;
	}

	/** Whether the other has slipped a line so far that only a second bug mends it, and one is worth spending on that. */
	public static boolean folds(final double slipped, final Means means) {
		return means.bugs() > 0 && slipped > 2.2 && slipped < CARRIES * means.arms() && 0.85 > price(means);
	}

	/** Where along its way a line has the body, {@code u} of the way through its time: off hard, and set down more gently. */
	public static double along(final double u) {
		double left = 1.0 - Math.clamp(u, 0.0, 1.0);
		return 1.0 - left * Math.sqrt(left);
	}
}
