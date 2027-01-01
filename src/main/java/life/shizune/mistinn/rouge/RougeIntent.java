package life.shizune.mistinn.rouge;

import life.shizune.mistinn.boss.PlayerAction;
import life.shizune.mistinn.wits.Quarry;

/**
 * What it is about at the moment, which colours all it chooses. Each is wanted so much by how things stand and by what it has
 * made of whoever it is minding, and by nothing else; it keeps to one for a while, and leaves it only for one that is wanted a
 * good deal more.
 */
enum RougeIntent {
	/** 觀: to have a look at them, and find out what they do about things. */
	COURTS,
	/** 誘: they go by what they are shown, and it sees to it that they are shown something. */
	TEMPTS,
	/** 催: they wait until it is there; so it is there before that, or comes a second time. */
	HURRIES,
	/** 擾: to let them have no peace to be healed in. */
	HARRIES,
	/** 耗: they are short of breath already. */
	TIRES,
	/** 避: it has been seen through, and would rather not be again at once. */
	WARY,
	/** 息: to draw breath. */
	BREATHES;

	/** How long it keeps to one at least, in ticks, and how much more another has to be wanted. */
	private static final int KEEPS = 30;
	private static final double MORE = 1.15;

	/** All that it goes by in wanting one thing or another: {@code early} is how much of the time they answer as soon as they see anything, 0 to 1. */
	record Needs(RougeSight sight, double early, double sore, boolean breathing) {
	}

	/** How much this is wanted as things stand, 0 to 1 and a little over. */
	double wanted(final Needs now) {
		RougeSight sight = now.sight();
		Quarry foe = sight.foe();
		return switch (this) {
			case COURTS -> Math.max(0.0, 0.62 - foe.model().answered() * 0.06);
			case TEMPTS -> 0.25 + 0.55 * now.early();
			case HURRIES -> 0.25 + 0.55 * (1.0 - now.early());
			case HARRIES -> foe.does(PlayerAction.TREAT) ? 0.97 : 0.0;
			case TIRES -> sight.pressed() ? 0.66 : 0.0;
			case WARY -> now.sore() * 0.85;
			case BREATHES -> now.breathing() ? 0.9 : 0.0;
		};
	}

	/** The one it goes on with: the one it has, unless that has had its time and another is wanted a good deal more. */
	static RougeIntent next(final RougeIntent has, final int held, final Needs now) {
		RougeIntent most = has;
		double best = has.wanted(now) * MORE;
		for (RougeIntent each : values()) {
			double wanted = each.wanted(now);
			if (wanted > best) {
				best = wanted;
				most = each;
			}
		}
		// what will not wait is not waited with
		return held >= KEEPS || most == HARRIES && best >= 0.9 || most == BREATHES ? most : has;
	}

	/** How far from them it likes to be while it is about this, in blocks from its feet. */
	double keeps() {
		return switch (this) {
			case BREATHES, WARY -> 21.0;
			case COURTS -> 18.0;
			case TEMPTS -> 16.0;
			case HURRIES, TIRES -> 14.0;
			case HARRIES -> 12.0;
		};
	}

	/** What a move is worth to it over and above what it does, while it is about this. */
	double favours(final RougeMove move) {
		RougeMove left = move.side(true);
		boolean forks = move.fork() > 0.0F;
		return switch (this) {
			case COURTS -> forks ? 0.5 : move == RougeMove.BITE || left == RougeMove.CLAW_LEFT ? 0.12 : move == RougeMove.SONG ? -0.4 : 0.0;
			case TEMPTS -> forks ? 0.7 : 0.0;
			case HURRIES -> move == RougeMove.BITE || left == RougeMove.CLAW_LEFT || left == RougeMove.TWICE_LEFT ? 0.3 : move == RougeMove.SCATTER || left == RougeMove.COIL_LEFT ? 0.26 : 0.0;
			case HARRIES -> switch (move) {
				case LUNGE, POUNCE, VEIL, SCATTER, BITE -> 0.45;
				case SPRING_BACK, SLIP_LEFT, SLIP_RIGHT, SONG -> -0.8;
				default -> 0.0;
			};
			case TIRES -> left == RougeMove.TWICE_LEFT || left == RougeMove.COIL_LEFT || move == RougeMove.SCATTER || left == RougeMove.SWEEP_LEFT ? 0.24
				: move == RougeMove.SPRING_BACK ? -0.3 : 0.0;
			case WARY -> left == RougeMove.SLIP_LEFT || move == RougeMove.SPRING_BACK || move == RougeMove.VEIL ? 0.36 : move == RougeMove.SCATTER || move == RougeMove.SONG ? 0.24
				: forks ? -0.2 : 0.0;
			case BREATHES -> move == RougeMove.SPRING_BACK || move == RougeMove.SONG ? 0.2 : -0.5;
		};
	}
}
