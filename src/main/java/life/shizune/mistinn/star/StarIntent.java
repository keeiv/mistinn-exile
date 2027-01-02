package life.shizune.mistinn.star;

import life.shizune.mistinn.boss.PlayerAction;
import life.shizune.mistinn.wits.Quarry;

/**
 * What it is about at the moment, which colours all it chooses. Each is wanted so much by how things stand and by when whoever
 * it is minding has been seen to move, and by nothing else; it keeps to one for a while, and leaves it only for one that is
 * wanted a good deal more.
 */
enum StarIntent {
	/** 量: to find out when they move. */
	MEASURES,
	/** 遲: they go as soon as they see anything; so it is not there yet when they have gone. */
	LINGERS,
	/** 疾: they wait until it is there; so it is there, and there again. */
	HURRIES,
	/** 追: they have turned to something else for a moment, and it is not as far off as they think. */
	RUNS_DOWN,
	/** 逼: they are short of breath already. */
	PRESSES,
	/** 息: to draw breath. */
	BREATHES;

	/** How long it keeps to one at least, in ticks, and how much more another has to be wanted. */
	private static final int KEEPS = 30;
	private static final double MORE = 1.15;

	/** All that it goes by in wanting one thing or another: {@code early} is how much of the time they answer as soon as they see anything, 0 to 1. */
	record Needs(StarSight sight, double early, boolean breathing) {
	}

	/** How much this is wanted as things stand, 0 to 1 and a little over. */
	double wanted(final Needs now) {
		StarSight sight = now.sight();
		Quarry foe = sight.foe();
		return switch (this) {
			case MEASURES -> Math.max(0.0, 0.62 - foe.model().answered() * 0.06);
			case LINGERS -> 0.05 + 0.8 * now.early();
			case HURRIES -> 0.2 + 0.6 * (1.0 - now.early());
			case RUNS_DOWN -> foe.does(PlayerAction.TREAT) ? 0.97 : foe.draws() && sight.near() > 10.0 ? 0.7 : 0.0;
			case PRESSES -> sight.pressed() ? 0.66 : 0.0;
			case BREATHES -> now.breathing() ? 0.9 : 0.0;
		};
	}

	/** The one it goes on with: the one it has, unless that has had its time and another is wanted a good deal more. */
	static StarIntent next(final StarIntent has, final int held, final Needs now) {
		StarIntent most = has;
		double best = has.wanted(now) * MORE;
		for (StarIntent each : values()) {
			double wanted = each.wanted(now);
			if (wanted > best) {
				best = wanted;
				most = each;
			}
		}
		// what will not wait is not waited with
		return held >= KEEPS || most == RUNS_DOWN && best >= 0.9 || most == BREATHES ? most : has;
	}

	/** How far from them it likes to be while it is about this, in blocks from its feet. */
	double keeps() {
		return switch (this) {
			case BREATHES -> 23.0;
			case MEASURES, LINGERS -> 21.0;
			case HURRIES -> 19.0;
			case PRESSES, RUNS_DOWN -> 17.0;
		};
	}

	/** What a move is worth to it over and above what it does, while it is about this. */
	double favours(final StarMove move) {
		StarMove left = move.side(true);
		boolean late = move.lights() > 0.0F;
		return switch (this) {
			case MEASURES -> left == StarMove.STAB_LEFT || move == StarMove.BITE ? 0.3 : late ? -0.3 : 0.0;
			case LINGERS -> late ? 0.6 : left == StarMove.TWICE_LEFT ? 0.1 : 0.0;
			case HURRIES -> move == StarMove.BITE || left == StarMove.STAB_LEFT || move == StarMove.PASS ? 0.2 : left == StarMove.TWICE_LEFT || left == StarMove.RAKE_LEFT
				|| left == StarMove.TAIL_LEFT ? 0.3 : late ? -0.4 : 0.0;
			case RUNS_DOWN -> switch (move) {
				case BURST -> 0.6;
				case STAB_LEFT, STAB_RIGHT, RECOIL, TAKE_OFF -> 0.25;
				case HOP_LEFT, HOP_RIGHT, INTAKE -> -0.8;
				default -> 0.0;
			};
			case PRESSES -> left == StarMove.TWICE_LEFT || left == StarMove.RAKE_LEFT || move == StarMove.BURST ? 0.24 : move == StarMove.INTAKE ? -0.2 : 0.0;
			case BREATHES -> move == StarMove.INTAKE ? 0.4 : left == StarMove.HOP_LEFT ? 0.1 : -0.5;
		};
	}
}
