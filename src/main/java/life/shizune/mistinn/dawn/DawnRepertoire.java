package life.shizune.mistinn.dawn;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import life.shizune.mistinn.boss.PlayerAction;

/**
 * What it may do now, out of all it can: what there is light for, what its body is fit for, and what it has not done too
 * lately; and what it has come to think of each, by how often that has landed and how long it has been wanting to do it.
 */
final class DawnRepertoire {
	/** How many of the last things it did it bears in mind, so as not to do them over again. */
	private static final int MINDS = 8;
	/** How far a move's landing or not settles what is thought of it. */
	private static final double LEARNS = 0.3;
	/** The most it comes to want something for having waited for it, and how long that takes, in ticks. */
	private static final double WANTS = 0.45;
	private static final double LONG = 420.0;
	/** What it is worth that they have never seen a thing; less with every time they have. */
	private static final double NEW = 0.2;
	/** What each takes out of its light. */
	static final float RETURNS = 0.6F;
	static final float CALLS = 2.0F;
	static final float FLARES = 0.8F;
	static final float TREADS = 1.2F;
	/** How much light a daybreak is thought worth. */
	private static final float BREAKS = 1.2F;
	/** It burns for a good while first, and does not think of it before there is no more than this left. */
	private static final float LATE = 4.2F;
	/** It throws its head up and its plate open for that, and does not do it under anybody's hands. */
	private static final double HEARS_OUT = 9.0;
	/** How many prints there have to be for it to be worth calling. */
	static final int CALLED = 3;

	private static final DawnMove[] ALL = DawnMove.values();
	private final Dawnmane dawn;
	private final int[] ready = new int[ALL.length];
	private final int[] times = new int[ALL.length];
	private final int[] since = new int[ALL.length];
	private final double[] lands = new double[ALL.length];
	private final Deque<DawnMove> lately = new ArrayDeque<>();

	DawnRepertoire(final Dawnmane dawn) {
		this.dawn = dawn;
		Arrays.fill(this.lands, 0.5);
	}

	/** How long after it has done something it does it again, in seconds. */
	private static double again(final DawnMove move) {
		return switch (move) {
			case BITE -> 2.2;
			case CLAW_LEFT, CLAW_RIGHT -> 2.8;
			case TEAR_LEFT, TEAR_RIGHT -> 5.0;
			case PASS_LEFT, PASS_RIGHT -> 4.6;
			case SLIP_LEFT, SLIP_RIGHT, SPRING_BACK -> 5.5;
			case RETURN -> 4.0;
			case CLAWS_LEFT, CLAWS_RIGHT, HOOK -> 8.0;
			case POUNCE, SICKLE_DOWN -> 7.0;
			case SICKLE_LEFT, SICKLE_RIGHT -> 8.5;
			case SMASH, RUSH, FLARE -> 10.0;
			case TREAD -> 8.0;
			case PACK -> 24.0;
			case DAYBREAK_RISE -> 40.0;
			default -> 0.0;
		};
	}

	/** How long into a move the next may be begun on, in seconds, when it means to go straight on; the length of it for one that it always sees out. */
	static float out(final DawnMove move) {
		float[] when = move.when();
		float whole = move.ticks() * 0.05F;
		return switch (move) {
			case SMASH, RUSH, SICKLE_DOWN, TREAD, PLUNGE, DAYBREAK_RISE, DAYBREAK, ROAR, PACK, IGNITE -> whole;
			case SLIP_LEFT, SLIP_RIGHT -> 0.95F;
			case SPRING_BACK -> 1.1F;
			case PASS_LEFT, PASS_RIGHT -> 2.0F;
			case POUNCE -> 2.7F;
			case HOOK -> 2.1F;
			case SICKLE_LEFT, SICKLE_RIGHT -> 2.6F;
			case RETURN -> 1.6F;
			case CLAWS_LEFT, CLAWS_RIGHT -> 3.3F;
			case FLARE -> 2.2F;
			default -> when == null ? whole : Math.min(whole, when[1] + 0.5F);
		};
	}

	/** One that throws the whole of it about: it is never met upon another such. */
	static boolean great(final DawnMove move) {
		return move == DawnMove.PACK || move == DawnMove.DAYBREAK_RISE || move == DawnMove.TREAD;
	}

	/** Once a tick: what it could be doing and is not, it wants the more. */
	void waits() {
		for (DawnMove move : ALL) {
			if (great(move) || move == DawnMove.SMASH || move == DawnMove.RUSH || move == DawnMove.HOOK || move == DawnMove.POUNCE || move == DawnMove.CLAWS_LEFT || move == DawnMove.SICKLE_LEFT) {
				this.since[move.ordinal()] = this.soon(move) ? this.since[move.ordinal()] + 1 : 0;
			}
		}
	}

	/** It begins on this. */
	void did(final DawnMove move) {
		int now = this.dawn.tickCount;
		double haste = this.dawn.embers().burning() ? 0.7 : 1.0;
		int until = now + (int) (again(move) * 20.0 * haste);
		this.ready[move.ordinal()] = until;
		this.ready[move.other().ordinal()] = Math.max(this.ready[move.other().ordinal()], until - 24);
		this.times[move.ordinal()]++;
		this.since[move.ordinal()] = 0;
		this.lately.addFirst(move);
		if (this.lately.size() > MINDS) {
			this.lately.removeLast();
		}
		if (great(move)) {
			for (DawnMove each : new DawnMove[] {DawnMove.PACK, DawnMove.DAYBREAK_RISE, DawnMove.TREAD}) {
				this.ready[each.ordinal()] = Math.max(this.ready[each.ordinal()], now + 140);
			}
		}
	}

	/** Whether it could do this from where it stands, if somebody were rightly placed for it. */
	boolean may(final DawnMove move) {
		return this.dawn.tickCount >= this.ready[move.ordinal()] && this.fit(move);
	}

	/** The same, a little later: it is to be ready by then. */
	boolean soon(final DawnMove move) {
		return this.dawn.tickCount + 40 >= this.ready[move.ordinal()] && this.fit(move);
	}

	/** Whether it is one it chooses of itself, and there is all there has to be for it. */
	private boolean fit(final DawnMove move) {
		DawnEmbers embers = this.dawn.embers();
		return switch (move) {
			case BITE, TEAR_LEFT, TEAR_RIGHT, CLAW_LEFT, CLAW_RIGHT, CLAWS_LEFT, CLAWS_RIGHT, SMASH, PASS_LEFT, PASS_RIGHT, POUNCE, RUSH, SICKLE_LEFT, SICKLE_RIGHT, SPRING_BACK, SLIP_LEFT,
				SLIP_RIGHT -> true;
			case HOOK -> !this.dawn.broken(DawnPart.HORN_LEFT) || !this.dawn.broken(DawnPart.HORN_RIGHT);
			case SICKLE_DOWN -> !this.dawn.broken(DawnPart.TAIL);
			case FLARE -> embers.has(FLARES);
			case RETURN -> embers.has(RETURNS) && this.dawn.prints().count() > 0;
			case PACK -> !this.dawn.will().errand().holdsBack() && embers.has(CALLS) && this.dawn.prints().count() >= CALLED;
			case TREAD -> embers.has(TREADS);
			case DAYBREAK_RISE -> embers.burning() && embers.has(BREAKS) && !embers.has(LATE);
			default -> false;
		};
	}

	/** How little it cares to do this, having done it lately: nothing for what it has not. */
	double tires(final DawnMove move) {
		double sum = 0.0;
		double each = 1.0;
		for (DawnMove was : this.lately) {
			if (was == move || was == move.other()) {
				sum += each;
			}
			each *= 0.8;
		}
		return sum;
	}

	/** How often it has done this in the fight. */
	int times(final DawnMove move) {
		return this.times[move.ordinal()];
	}

	/** How often this has landed, as far as it goes by: between never and always. */
	double lands(final DawnMove move) {
		return this.lands[move.ordinal()];
	}

	void came(final DawnMove move, final boolean landed) {
		for (DawnMove each : new DawnMove[] {move, move.other()}) {
			this.lands[each.ordinal()] += ((landed ? 1.0 : 0.0) - this.lands[each.ordinal()]) * (each == move ? LEARNS : LEARNS * 0.5);
		}
	}

	/** What it adds that it has waited for this, and that they have seen little of it. */
	double eager(final DawnMove move) {
		return Math.min(WANTS, this.since[move.ordinal()] / LONG * WANTS) + NEW / (1.0 + this.times(move) + (move.other() == move ? 0 : this.times(move.other())));
	}

	/** What doing it is worth, for one that strikes nobody by itself, but for where it leaves them. */
	double of(final DawnMove move, final DawnSight sight) {
		double round = sight.round();
		boolean left = move.name().endsWith("_LEFT");
		return switch (move) {
			case TREAD -> sight.up() ? 1.2 - Math.max(0.0, sight.far() - 14.0) * 0.08 : sight.far() > 16.0 && sight.far() < 34.0 ? 1.7 + (sight.foe().draws() ? 0.4 : 0.0) : -0.4;
			case PACK -> 0.35 + 0.12 * sight.marks().size() + 1.3 * sight.closed() - Math.max(0.0, HEARS_OUT - sight.near()) * 0.24 - (sight.up() ? 2.0 : 0.0);
			// the longer it has burned the less there is to lose by it
			case DAYBREAK_RISE -> 1.3 + (LATE - sight.light()) * 0.7 + (sight.pressed() ? 0.4 : 0.0) + (sight.foe().does(PlayerAction.TREAT) ? 0.4 : 0.0) - (sight.up() ? 4.0 : 0.0);
			// out from under somebody it cannot get at, and never merely for something to do
			case SLIP_LEFT, SLIP_RIGHT -> (left ? round < -40.0 : round > 40.0) && sight.near() < 4.0 ? 0.24 : -0.2;
			case SPRING_BACK -> sight.stand().z() < 8.0 && Math.abs(round) < 50.0 && sight.near() < 4.0 ? 0.24 : -0.3;
			default -> -0.5;
		};
	}
}
