package life.shizune.mistinn.thorn;

import java.util.Arrays;
import life.shizune.mistinn.boss.PlayerAction;

/**
 * What it thinks of the moves that strike nobody by themselves, and what it has come to think of those that do: how often
 * each has landed on the ones it is fighting, and how long it has been wanting to do the great ones.
 */
final class ThornLikes {
	/** How far a move's landing or not settles what is thought of it. */
	private static final double LEARNS = 0.3;
	/** The most it comes to want something for having waited for it, and how long that takes, in ticks. */
	private static final double WANTS = 0.5;
	private static final double LONG = 420.0;
	/** What it is worth that they have never seen a thing; less with every time they have. */
	private static final double NEW = 0.2;
	/** How far off somebody has to be for it to send thorns after them rather than come itself, and how far these go. */
	private static final double FAR = 13.0;
	private static final double FARTHEST = 44.0;

	private final Thorncrown crown;
	private final ThornRepertoire can;
	private final double[] lands = new double[ThornMove.values().length];
	private final int[] since = new int[ThornMove.values().length];

	ThornLikes(final Thorncrown crown, final ThornRepertoire can) {
		this.crown = crown;
		this.can = can;
		Arrays.fill(this.lands, 0.5);
	}

	/** How often this has landed, as far as it goes by: between never and always. */
	double lands(final ThornMove move) {
		return this.lands[move.ordinal()];
	}

	void came(final ThornMove move, final boolean landed) {
		for (ThornMove each : new ThornMove[] {move, move.other()}) {
			this.lands[each.ordinal()] += ((landed ? 1.0 : 0.0) - this.lands[each.ordinal()]) * (each == move ? LEARNS : LEARNS * 0.5);
		}
	}

	/** Once a tick: what it could be doing and is not, it wants the more. */
	void waits() {
		for (ThornMove move : ThornMove.values()) {
			if (saved(move)) {
				this.since[move.ordinal()] = this.can.soon(move) ? this.since[move.ordinal()] + 1 : 0;
			}
		}
	}

	private static boolean saved(final ThornMove move) {
		return ThornRepertoire.great(move) || move == ThornMove.SLAMS || move == ThornMove.CHARGE || move == ThornMove.POUNCE || move == ThornMove.GORE;
	}

	/** What it adds that it has waited for this, and that they have seen little of it. */
	double eager(final ThornMove move) {
		return Math.min(WANTS, this.since[move.ordinal()] / LONG * WANTS) + NEW / (1.0 + this.can.times(move) + (move.other() == move ? 0 : this.can.times(move.other())));
	}

	/** Whether thorns sent from its tail are what somebody so far off should have. */
	boolean flings(final ThornMove move, final ThornSight sight) {
		return ThornPloys.flings(move) && sight.far() > FAR && sight.far() < FARTHEST && this.crown.wounds().grown(ThornQuarter.TAIL) > 0.6F;
	}

	/** What doing it is worth, for one that strikes nobody by itself, but for where it leaves them. */
	double of(final ThornMove move, final ThornSight sight) {
		ThornQuarry foe = sight.foe();
		double round = sight.round();
		boolean left = move.name().endsWith("_LEFT");
		return switch (move) {
			case TAIL_ROUND_LEFT, TAIL_ROUND_RIGHT -> 0.34 + (foe.draws() ? 0.3 : 0.0) + (sight.up() ? 0.4 : 0.0) + (foe.does(PlayerAction.TREAT) ? 0.35 : 0.0) + (left == round > 0.0 ? 0.0 : 0.03);
			case RECALL -> 0.1 + 0.12 * Math.min(4, this.crown.will().stakes.count()) + 0.4 * Math.min(2, this.crown.will().stakes.between(foe.at())) - (sight.near() < 4.0 ? 0.25 : 0.0);
			case SOAR -> sight.up() ? 1.2 - Math.max(0.0, sight.far() - 14.0) * 0.08 : sight.far() > 15.0 && sight.far() < 34.0 ? 0.32 : -0.4;
			// out from under somebody it cannot get at, and never merely for something to do
			case SIDESTEP_LEFT, SIDESTEP_RIGHT -> (left ? round < -40.0 : round > 40.0) && sight.near() < 4.0 ? 0.26 : -0.25;
			case BACKSTEP -> sight.stand().z() < 8.0 && Math.abs(round) < 50.0 && sight.near() < 4.0 ? 0.24 : -0.3;
			default -> -0.5;
		};
	}
}
