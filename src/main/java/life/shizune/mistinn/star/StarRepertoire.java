package life.shizune.mistinn.star;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;

/**
 * What it may do now, out of all it can: what its body is fit for, what there is in it for, and what it has not done too
 * lately; and what it has come to think of each, by how often that has landed and how long it has been wanting to do it.
 */
final class StarRepertoire {
	/** How many of the last things it did it bears in mind, so as not to do them over again. */
	private static final int MINDS = 8;
	/** How far a move's landing or not settles what is thought of it. */
	private static final double LEARNS = 0.3;
	/** The most it comes to want something for having waited for it, and how long that takes, in ticks. */
	private static final double WANTS = 0.45;
	private static final double LONG = 420.0;
	/** What it is worth that they have never seen a thing; less with every time they have. */
	private static final double NEW = 0.2;
	private static final StarMove[] ALL = StarMove.values();

	private final Starwake star;
	private final int[] ready = new int[ALL.length];
	private final int[] times = new int[ALL.length];
	private final int[] since = new int[ALL.length];
	private final double[] lands = new double[ALL.length];
	private final Deque<StarMove> lately = new ArrayDeque<>();

	StarRepertoire(final Starwake star) {
		this.star = star;
		Arrays.fill(this.lands, 0.5);
	}

	/** How long after it has done something it does it again, in seconds; 0 for what it never begins on of itself. */
	private static double again(final StarMove move) {
		return switch (move.side(true)) {
			case STAB_LEFT -> 3.0;
			case HELD_LEFT -> 4.5;
			case BITE -> 2.4;
			case TWICE_LEFT -> 7.0;
			case SWATHE_LEFT -> 9.0;
			case DRAWN_LEFT -> 8.0;
			case RAKE_LEFT -> 5.0;
			case CRUSH -> 8.0;
			case LOOM -> 9.0;
			case TAIL_LEFT -> 11.0;
			case HOP_LEFT -> 6.0;
			case BURST -> 8.0;
			case INTAKE -> 12.0;
			case RECOIL, TAKE_OFF -> 10.0;
			case PASS, CUT, SHEAR_LEFT, DROP -> 0.5;
			default -> 0.0;
		};
	}

	/** How long into a move the next may be begun on, in seconds, when it means to go straight on; the length of it for one that it always sees out. */
	static float out(final StarMove move) {
		float[] when = move.when();
		float whole = move.ticks() * 0.05F;
		return switch (move.side(true)) {
			case STAB_LEFT -> 1.75F;
			case HELD_LEFT -> 2.5F;
			case TWICE_LEFT -> 2.4F;
			case SWATHE_LEFT -> 2.1F;
			case DRAWN_LEFT -> 2.75F;
			case RAKE_LEFT -> 2.2F;
			case CRUSH -> 2.7F;
			case LOOM -> 3.5F;
			case TAIL_LEFT -> 2.8F;
			case BURST -> 2.6F;
			case HOP_LEFT -> 1.0F;
			case BITE -> 1.3F;
			default -> when == null ? whole : Math.min(whole, when[1] + 0.5F);
		};
	}

	/** Once a tick: what it could be doing and is not, it wants the more. */
	void waits() {
		for (StarMove move : ALL) {
			if (again(move) >= 6.0) {
				this.since[move.ordinal()] = this.soon(move) ? this.since[move.ordinal()] + 1 : 0;
			}
		}
	}

	/** It begins on this. */
	void did(final StarMove move) {
		int until = this.star.tickCount + (int) (again(move) * 20.0);
		this.ready[move.ordinal()] = until;
		this.ready[move.other().ordinal()] = Math.max(this.ready[move.other().ordinal()], until - 24);
		this.times[move.ordinal()]++;
		this.since[move.ordinal()] = 0;
		this.lately.addFirst(move);
		if (this.lately.size() > MINDS) {
			this.lately.removeLast();
		}
	}

	/** Not this for so many ticks. */
	void holds(final StarMove move, final int ticks) {
		this.ready[move.ordinal()] = this.star.tickCount + ticks;
	}

	/** Whether it could do this from where it stands, if somebody were rightly placed for it. */
	boolean may(final StarMove move) {
		return this.star.tickCount >= this.ready[move.ordinal()] && this.fit(move);
	}

	/** The same, a little later: it is to be ready by then. */
	boolean soon(final StarMove move) {
		return this.star.tickCount + 40 >= this.ready[move.ordinal()] && this.fit(move);
	}

	/** Whether it is one it chooses of itself, has what that takes, and is where that is done: on the ground or in the air. */
	private boolean fit(final StarMove move) {
		if (again(move) <= 0.0 || move.costs() > this.star.gas() || move.winged() != this.star.aloft()) {
			return false;
		}
		return switch (move) {
			case STAB_LEFT, HELD_LEFT, SWATHE_LEFT, DRAWN_LEFT, TWICE_LEFT, SHEAR_LEFT -> !this.star.broken(StarPart.LEFT_BLADES);
			case STAB_RIGHT, HELD_RIGHT, SWATHE_RIGHT, DRAWN_RIGHT, TWICE_RIGHT, SHEAR_RIGHT -> !this.star.broken(StarPart.RIGHT_BLADES);
			case CRUSH, LOOM -> !this.star.broken(StarPart.LEFT_BLADES) || !this.star.broken(StarPart.RIGHT_BLADES);
			case INTAKE -> this.star.gas() < this.star.will().most();
			case RECOIL, TAKE_OFF -> this.star.will().pilot().may();
			default -> true;
		};
	}

	/** How little it cares to do this, having done it lately: nothing for what it has not. */
	double tires(final StarMove move) {
		double sum = 0.0;
		double each = 1.0;
		for (StarMove was : this.lately) {
			if (was.family().equals(move.family())) {
				sum += each;
			}
			each *= 0.8;
		}
		return sum;
	}

	/** How often it has done this in the fight. */
	int times(final StarMove move) {
		return this.times[move.ordinal()] + (move.other() == move ? 0 : this.times[move.other().ordinal()]);
	}

	/** How often this has landed, as far as it goes by: between never and always. */
	double lands(final StarMove move) {
		return this.lands[move.ordinal()];
	}

	void came(final StarMove move, final boolean landed) {
		for (StarMove each : new StarMove[] {move, move.other()}) {
			this.lands[each.ordinal()] += ((landed ? 1.0 : 0.0) - this.lands[each.ordinal()]) * (each == move ? LEARNS : LEARNS * 0.5);
		}
	}

	/** What it adds that it has waited for this, and that they have seen little of it. */
	double eager(final StarMove move) {
		return Math.min(WANTS, this.since[move.ordinal()] / LONG * WANTS) + NEW / (1.0 + this.times(move));
	}
}
