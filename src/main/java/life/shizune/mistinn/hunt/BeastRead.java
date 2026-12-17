package life.shizune.mistinn.hunt;

import java.util.Map;
import life.shizune.mistinn.boss.Response;

/**
 * What a 歷戰 great beast weighs before it throws a blow, and while it is throwing one. It does not take the first blow
 * that comes to it: it turns a few over and throws the one this hunter has done worst against, a blow they stand under
 * or trade into before a blow whose recovery they have learned to step into, and not the one it threw last if another
 * is as good. And a blow begun is not always finished: a hunter who goes by the first movement of a tell, rolling before
 * the blow is on its way, sees it taken back, and another come as their roll ends.
 */
public final class BeastRead {
	/** How many blows it turns over before it throws one. */
	public static final int PICKS = 3;
	/** What the blow it threw last is marked down by: it does not come the same way twice for want of another. */
	public static final double STALE = 0.2;
	/** What a blow is worth for each time in two the hunter stands under it or trades into it. */
	public static final double STOOD = 0.5;
	/** The first tick of a move it can be taken back on, and the share of the move past which it cannot. */
	public static final int FEINT_FROM = 4;
	public static final double FEINT_BY = 0.4;
	/** How far a hunter must go by the tell before their roll is answered by taking the blow back. */
	public static final double FEINT_SURE = 0.55;
	/** How long it waits, a blow taken back, before the next: the roll's own length, about. */
	public static final int FEINT_REST = 4;

	private BeastRead() {
	}

	/**
	 * What a blow is worth against a hunter who steps into its recovery {@code punished} of the time and stands under
	 * it or trades into it {@code stood} of the time; {@code stale} if it is the blow thrown last.
	 */
	public static double worth(final double punished, final double stood, final boolean stale) {
		return 1.0 - punished + STOOD * stood - (stale ? STALE : 0.0);
	}

	/** Of a hunter's answers to a blow, the share that leave them where it falls. */
	public static double stood(final Map<Response, Double> answers) {
		double all = 0.0;
		double there = 0.0;
		for (Map.Entry<Response, Double> each : answers.entrySet()) {
			all += each.getValue();
			if (each.getKey() == Response.STAY || each.getKey() == Response.TRADE) {
				there += each.getValue();
			}
		}
		return all <= 0.0 ? 0.0 : there / all;
	}

	/**
	 * Whether a blow {@code age} ticks into its {@code time} is taken back: the hunter has rolled at its tell, is one who
	 * goes by the tell ({@code byTheTell}), the beast has not yet left its feet or begun to move, and the blow before
	 * this one was not taken back as well.
	 */
	public static boolean feint(final int age, final int time, final boolean rolled, final double byTheTell, final boolean still, final boolean again) {
		return rolled && still && !again && byTheTell >= FEINT_SURE && age >= FEINT_FROM && age < time * FEINT_BY;
	}
}
