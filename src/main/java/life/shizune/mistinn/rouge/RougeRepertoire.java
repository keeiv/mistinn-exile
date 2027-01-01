package life.shizune.mistinn.rouge;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;

/**
 * What it may do now, out of all it can: what its body is fit for and what it has not done too lately; and what it has come to
 * think of each, by how often that has landed and how long it has been wanting to do it.
 */
final class RougeRepertoire {
	/** How many of the last things it did it bears in mind, so as not to do them over again. */
	private static final int MINDS = 8;
	/** How far a move's landing or not settles what is thought of it. */
	private static final double LEARNS = 0.3;
	/** The most it comes to want something for having waited for it, and how long that takes, in ticks. */
	private static final double WANTS = 0.45;
	private static final double LONG = 420.0;
	/** What it is worth that they have never seen a thing; less with every time they have. */
	private static final double NEW = 0.2;
	private static final RougeMove[] ALL = RougeMove.values();

	private final Rougeveil rouge;
	private final int[] ready = new int[ALL.length];
	private final int[] times = new int[ALL.length];
	private final int[] since = new int[ALL.length];
	private final double[] lands = new double[ALL.length];
	private final Deque<RougeMove> lately = new ArrayDeque<>();

	RougeRepertoire(final Rougeveil rouge) {
		this.rouge = rouge;
		Arrays.fill(this.lands, 0.5);
	}

	/** How long after it has done something it does it again, in seconds. */
	private static double again(final RougeMove move) {
		return switch (move) {
			case BITE -> 2.2;
			case CLAW_LEFT, CLAW_RIGHT -> 2.8;
			case TWICE_LEFT, TWICE_RIGHT -> 6.0;
			case LUNGE -> 4.0;
			case LASH -> 7.0;
			case POUNCE -> 4.5;
			case SWEEP_LEFT, SWEEP_RIGHT -> 13.0;
			case COIL_LEFT, COIL_RIGHT -> 16.0;
			case SHAM -> 8.0;
			case SCATTER -> 10.0;
			case VEIL -> 9.0;
			case SPRING_BACK, SLIP_LEFT, SLIP_RIGHT -> 6.0;
			case SONG -> 48.0;
			default -> 0.0;
		};
	}

	/** How long into a move the next may be begun on, in seconds, when it means to go straight on; the length of it for one that it always sees out. */
	static float out(final RougeMove move) {
		float[] when = move.when();
		float whole = move.ticks() * 0.05F;
		return switch (move) {
			case SONG, OPEN, NINE, SPENT, ROAR -> whole;
			case SCATTER -> 2.1F;
			case VEIL -> 2.1F;
			case SLIP_LEFT, SLIP_RIGHT -> 1.0F;
			case SPRING_BACK -> 1.15F;
			case LUNGE -> 2.5F;
			case POUNCE -> 2.9F;
			case SWEEP_LEFT, SWEEP_RIGHT -> 2.9F;
			case COIL_LEFT, COIL_RIGHT -> 3.6F;
			case LASH -> 2.6F;
			default -> when == null ? whole : Math.min(whole, when[1] + 0.5F);
		};
	}

	/** Once a tick: what it could be doing and is not, it wants the more. */
	void waits() {
		for (RougeMove move : ALL) {
			if (again(move) >= 6.0) {
				this.since[move.ordinal()] = this.soon(move) ? this.since[move.ordinal()] + 1 : 0;
			}
		}
	}

	/** It begins on this. */
	void did(final RougeMove move) {
		int now = this.rouge.tickCount;
		int until = now + (int) (again(move) * 20.0 * (this.rouge.open() ? 0.7 : 1.0));
		this.ready[move.ordinal()] = until;
		this.ready[move.other().ordinal()] = Math.max(this.ready[move.other().ordinal()], until - 24);
		this.times[move.ordinal()]++;
		this.since[move.ordinal()] = 0;
		this.lately.addFirst(move);
		if (this.lately.size() > MINDS) {
			this.lately.removeLast();
		}
	}

	/** It has not sung through what it began to sing: not for a good while. */
	void holds(final RougeMove move, final int ticks) {
		this.ready[move.ordinal()] = this.rouge.tickCount + ticks;
	}

	/** Whether it could do this from where it stands, if somebody were rightly placed for it. */
	boolean may(final RougeMove move) {
		return this.rouge.tickCount >= this.ready[move.ordinal()] && fit(move);
	}

	/** The same, a little later: it is to be ready by then. */
	boolean soon(final RougeMove move) {
		return this.rouge.tickCount + 40 >= this.ready[move.ordinal()] && fit(move);
	}

	/** Whether it is one it chooses of itself. */
	private static boolean fit(final RougeMove move) {
		return again(move) > 0.0;
	}

	/** How little it cares to do this, having done it lately: nothing for what it has not. */
	double tires(final RougeMove move) {
		double sum = 0.0;
		double each = 1.0;
		for (RougeMove was : this.lately) {
			if (was == move || was == move.other()) {
				sum += each;
			}
			each *= 0.8;
		}
		return sum;
	}

	/** How often it has done this in the fight. */
	int times(final RougeMove move) {
		return this.times[move.ordinal()];
	}

	/** How often this has landed, as far as it goes by: between never and always. */
	double lands(final RougeMove move) {
		return this.lands[move.ordinal()];
	}

	void came(final RougeMove move, final boolean landed) {
		for (RougeMove each : new RougeMove[] {move, move.other()}) {
			this.lands[each.ordinal()] += ((landed ? 1.0 : 0.0) - this.lands[each.ordinal()]) * (each == move ? LEARNS : LEARNS * 0.5);
		}
	}

	/** What it adds that it has waited for this, and that they have seen little of it. */
	double eager(final RougeMove move) {
		return Math.min(WANTS, this.since[move.ordinal()] / LONG * WANTS) + NEW / (1.0 + this.times(move) + (move.other() == move ? 0 : this.times(move.other())));
	}
}
