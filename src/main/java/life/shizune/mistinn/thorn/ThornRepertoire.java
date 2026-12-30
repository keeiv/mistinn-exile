package life.shizune.mistinn.thorn;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;

/**
 * What it may do now, out of all it can: what the ground it is on allows, what its thorns and its body are fit for, and what
 * it has not done too lately. What it has done most lately it cares for least.
 */
final class ThornRepertoire {
	/** How many of the last things it did it bears in mind, so as not to do them over again. */
	private static final int MINDS = 8;

	private final Thorncrown crown;
	private final int[] ready = new int[ThornMove.values().length];
	private final int[] times = new int[ThornMove.values().length];
	private final Deque<ThornMove> lately = new ArrayDeque<>();

	ThornRepertoire(final Thorncrown crown) {
		this.crown = crown;
	}

	/** How long after it has done something it does it again, in seconds. */
	private static double again(final ThornMove move) {
		return switch (move) {
			case SNAP, LUNGE -> 2.6;
			case RAKE_LEFT, RAKE_RIGHT -> 3.6;
			case SLAM_LEFT, SLAM_RIGHT -> 4.5;
			case SIDESTEP_LEFT, SIDESTEP_RIGHT, BACKSTEP -> 6.5;
			case TAIL_DOWN -> 7.0;
			case TAIL_ROUND_LEFT, TAIL_ROUND_RIGHT -> 9.5;
			case POUNCE, GORE -> 9.0;
			case SLAMS, CHARGE -> 11.0;
			case BRISTLES -> 13.0;
			case RECALL -> 15.0;
			case SOAR -> 14.0;
			case FUNERAL -> 45.0;
			default -> 0.0;
		};
	}

	/** The name a move is learned under: whichever side it is done to, it is the same to whoever meets it. */
	static String family(final ThornMove move) {
		String name = move.name();
		String stem = name.endsWith("_LEFT") ? name.substring(0, name.length() - 5) : name.endsWith("_RIGHT") ? name.substring(0, name.length() - 6) : name;
		return "thorncrown." + stem.toLowerCase(Locale.ROOT);
	}

	/** How long into a move the next may be begun on, in seconds, when it means to go straight on; the length of it for one that it always sees out. */
	static float out(final ThornMove move) {
		float[] when = ThornStrikes.when(move);
		float whole = move.ticks() * 0.05F;
		return switch (move) {
			case SLAMS, CHARGE, TAIL_DOWN, FUNERAL, SOAR, STOOP, ROAR -> whole;
			case SIDESTEP_LEFT, SIDESTEP_RIGHT -> 1.2F;
			case BACKSTEP -> 1.4F;
			case RECALL -> 2.9F;
			case BRISTLES -> 2.4F;
			case SLAM_LEFT, SLAM_RIGHT -> 2.3F;
			case GORE -> 2.9F;
			case POUNCE -> 3.2F;
			case TAIL_ROUND_LEFT, TAIL_ROUND_RIGHT -> 3.1F;
			default -> when == null ? whole : Math.min(whole, when[1] + 0.55F);
		};
	}

	/** One that throws the whole of it about: it is never met upon another such. */
	static boolean great(final ThornMove move) {
		return move == ThornMove.FUNERAL || move == ThornMove.SOAR || move == ThornMove.RECALL;
	}

	/** It begins on this. */
	void did(final ThornMove move) {
		int now = this.crown.tickCount;
		int until = now + (int) (again(move) * 20.0);
		this.ready[move.ordinal()] = until;
		this.ready[move.other().ordinal()] = Math.max(this.ready[move.other().ordinal()], until - 24);
		this.times[move.ordinal()]++;
		this.lately.addFirst(move);
		if (this.lately.size() > MINDS) {
			this.lately.removeLast();
		}
		if (great(move)) {
			for (ThornMove each : new ThornMove[] {ThornMove.FUNERAL, ThornMove.SOAR, ThornMove.RECALL}) {
				this.ready[each.ordinal()] = Math.max(this.ready[each.ordinal()], now + 140);
			}
		}
	}

	/** Whether it could do this from where it stands, if somebody were rightly placed for it. */
	boolean may(final ThornMove move) {
		return this.crown.tickCount >= this.ready[move.ordinal()] && this.fit(move);
	}

	/** The same, a little later: it is to be ready by then. */
	boolean soon(final ThornMove move) {
		return this.crown.tickCount + 40 >= this.ready[move.ordinal()] && this.fit(move);
	}

	/** Whether it is one it chooses of itself, and there is all there has to be for it. */
	private boolean fit(final ThornMove move) {
		if (this.crown.swims() ? !move.swum() && !wet(move) : move.swum()) {
			return false;
		}
		return switch (move) {
			case SNAP, SLAM_LEFT, SLAM_RIGHT, SLAMS, RAKE_LEFT, RAKE_RIGHT, CHARGE, POUNCE, SIDESTEP_LEFT, SIDESTEP_RIGHT, BACKSTEP, LUNGE, BRISTLES, TAIL_ROUND_LEFT, TAIL_ROUND_RIGHT, SOAR -> true;
			case GORE -> !this.crown.broken(ThornPart.LEFT) || !this.crown.broken(ThornPart.RIGHT);
			case TAIL_DOWN -> !this.crown.broken(ThornPart.TAIL);
			case FUNERAL -> this.crown.wounds().ripe();
			case RECALL -> this.crown.will().stakes.count() >= 2;
			default -> false;
		};
	}

	/** What it does ashore that it can do in the water as well. */
	private static boolean wet(final ThornMove move) {
		return move == ThornMove.TAIL_ROUND_LEFT || move == ThornMove.TAIL_ROUND_RIGHT || move == ThornMove.BRISTLES || move == ThornMove.RECALL;
	}

	/** How little it cares to do this, having done it lately: nothing for what it has not. */
	double tires(final ThornMove move) {
		double sum = 0.0;
		double each = 1.0;
		for (ThornMove was : this.lately) {
			if (was == move || was == move.other()) {
				sum += each;
			}
			each *= 0.8;
		}
		return sum;
	}

	/** How often it has done this in the fight. */
	int times(final ThornMove move) {
		return this.times[move.ordinal()];
	}
}
