package life.shizune.mistinn.dawn;

import life.shizune.mistinn.boss.PlayerAction;
import life.shizune.mistinn.wits.Quarry;

/**
 * What it is about at the moment, which colours all it chooses. They are the places there are in a pack, and it takes
 * whichever is wanting. Each is wanted so much by how things stand, and by nothing else; it keeps to one for a while, and
 * leaves it only for one that is wanted a good deal more.
 */
enum DawnIntent {
	/** 窺: to go round them, and find out what they do about things. */
	STALK,
	/** 趕: to have them go where there is nowhere left to go. */
	DRIVE,
	/** 圍: to have a print of its own on every side of them. */
	RING,
	/** 擾: to let them have no peace to be healed in, nor to sharpen anything. */
	HARRY,
	/** 耗: they are short of breath already, and it sees to it that they stay so. */
	TIRE,
	/** 收: all of it is in place. */
	CLOSE,
	/** 續: it is dark, and has to run for its light. */
	RELIGHT,
	/** 避: one of its lights is out, and it does not mean to lose a second. */
	WARY,
	/** 登: somebody has gone where they think it cannot follow. */
	CLIMB,
	/** 息: to draw breath, and look. */
	BREATHE;

	/** How long it keeps to one at least, in ticks, and how much more another has to be wanted. */
	private static final int KEEPS = 26;
	private static final double MORE = 1.15;
	/** The least light there is any going on with. */
	private static final float LOW = 1.2F;

	/** All that it goes by in wanting one thing or another. */
	record Needs(DawnSight sight, int stage, double sore, boolean breathing) {
	}

	/** How much this is wanted as things stand, 0 to 1 and a little over. */
	double wanted(final Needs now) {
		DawnSight sight = now.sight();
		Quarry foe = sight.foe();
		double closed = sight.closed();
		return switch (this) {
			case STALK -> Math.max(0.0, 0.56 - foe.model().answered() * 0.05);
			case DRIVE -> sight.wall() < DawnSight.LOOKS ? 0.30 + (DawnSight.LOOKS - sight.wall()) * 0.034 : 0.18;
			case RING -> sight.light() >= LOW ? 0.40 + 0.22 * (1.0 - closed) : 0.0;
			case HARRY -> foe.does(PlayerAction.TREAT) ? 0.97 : foe.health() < 0.5F && sight.near() > 7.0 ? 0.66 : 0.0;
			case TIRE -> sight.pressed() ? 0.62 : 0.0;
			case CLOSE -> closed * (sight.burning() ? 0.95 : 0.72) + (now.stage() >= 3 ? 0.14 : 0.0);
			case RELIGHT -> sight.burning() || sight.light() >= LOW ? 0.0 : sight.up() ? 1.2 : 0.58;
			case WARY -> now.sore() * 0.9;
			case CLIMB -> sight.up() ? 0.99 : 0.0;
			case BREATHE -> now.breathing() ? 0.9 : 0.0;
		};
	}

	/** The one it goes on with: the one it has, unless that has had its time and another is wanted a good deal more. */
	static DawnIntent next(final DawnIntent has, final int held, final Needs now) {
		DawnIntent most = has;
		double best = has.wanted(now) * MORE;
		for (DawnIntent each : values()) {
			double wanted = each.wanted(now);
			if (wanted > best) {
				best = wanted;
				most = each;
			}
		}
		// what will not wait is not waited with
		return held >= KEEPS || most == HARRY && best >= 0.9 || most == BREATHE || most == CLIMB || most == RELIGHT && now.sight().up() ? most : has;
	}

	/** How far from them it likes to be while it is about this, in blocks. */
	double keeps() {
		return switch (this) {
			case BREATHE, RELIGHT -> 21.0;
			case WARY -> 18.0;
			case STALK, RING -> 16.0;
			case CLIMB -> 16.0;
			case TIRE, DRIVE -> 13.0;
			case HARRY, CLOSE -> 11.0;
		};
	}

	/** Whether it goes about them rather than at them, and how fast, in metres a second. */
	float prowls() {
		return switch (this) {
			case RELIGHT -> 12.0F;
			case RING, CLOSE -> 10.0F;
			case WARY -> 9.5F;
			case STALK, DRIVE, TIRE -> 8.5F;
			case BREATHE -> 3.0F;
			case HARRY, CLIMB -> 0.0F;
		};
	}

	/** What a print laid where it closes the ring is worth to it while it is about this. */
	double rings() {
		return switch (this) {
			case RING -> 1.0;
			case STALK, DRIVE -> 0.55;
			case CLOSE, HARRY, TIRE -> 0.35;
			default -> 0.2;
		};
	}

	/** What a move is worth to it over and above what it does, while it is about this. */
	double favours(final DawnMove move) {
		DawnMove left = move.side(true);
		return switch (this) {
			case STALK -> move == DawnMove.BITE || left == DawnMove.CLAW_LEFT || left == DawnMove.PASS_LEFT ? 0.2 : move == DawnMove.DAYBREAK_RISE ? -0.6 : 0.0;
			case DRIVE -> move == DawnMove.RUSH || left == DawnMove.CLAWS_LEFT || move == DawnMove.HOOK || move == DawnMove.SMASH ? 0.22 : move == DawnMove.SPRING_BACK ? -0.4 : 0.0;
			case RING -> left == DawnMove.PASS_LEFT ? 0.34 : move == DawnMove.RUSH || move == DawnMove.RETURN ? 0.24 : left == DawnMove.SLIP_LEFT ? 0.1 : 0.0;
			case HARRY -> switch (move) {
				case RETURN, POUNCE, RUSH, PASS_LEFT, PASS_RIGHT, BITE -> 0.45;
				case SPRING_BACK, SLIP_LEFT, SLIP_RIGHT, IGNITE -> -0.8;
				default -> 0.0;
			};
			case TIRE -> left == DawnMove.CLAWS_LEFT || left == DawnMove.PASS_LEFT || move == DawnMove.RETURN || move == DawnMove.BITE ? 0.2 : move == DawnMove.SPRING_BACK ? -0.3 : 0.0;
			case CLOSE -> switch (move) {
				case PACK -> 0.6;
				case DAYBREAK_RISE -> 0.5;
				case RETURN -> 0.25;
				case SPRING_BACK -> -0.4;
				default -> 0.0;
			};
			case RELIGHT -> left == DawnMove.PASS_LEFT || move == DawnMove.RUSH ? 0.3 : move == DawnMove.SPRING_BACK ? 0.15 : -0.1;
			case WARY -> left == DawnMove.SLIP_LEFT || move == DawnMove.SPRING_BACK ? 0.42 : move == DawnMove.FLARE || left == DawnMove.SICKLE_LEFT ? 0.2 : move == DawnMove.SMASH
				|| move == DawnMove.SICKLE_DOWN ? -0.3 : 0.0;
			case CLIMB -> move == DawnMove.TREAD ? 0.8 : 0.0;
			case BREATHE -> move == DawnMove.SPRING_BACK ? 0.3 : -0.5;
		};
	}
}
