package life.shizune.mistinn.thorn;

import life.shizune.mistinn.boss.PlayerAction;

/**
 * What it is about at the moment, which colours all it chooses. Each is wanted so much by how things stand, and by nothing
 * else; it keeps to one for a while, and leaves it only for one that is wanted a good deal more.
 */
enum ThornIntent {
	/** 窺伺: to find out what they do about things. */
	PROBE,
	/** 壓制: to be on them while they are hard pressed. */
	PRESS,
	/** 驅趕: to have something at their back. */
	CORNER,
	/** 斷補: to let them have no peace to be healed in. */
	DENY,
	/** 護棘: one place is cut already, and it does not mean to lose a second. */
	GUARD,
	/** 養棘: to have its thorns up again, and home again. */
	THORNS,
	/** 拖落: somebody has gone where they think it cannot follow. */
	PLUCK,
	/** 換氣: to draw breath, and look. */
	BREATHE,
	/** 葬: it is black all over, or there is nothing left to keep back. */
	BURY;

	/** How long it keeps to one at least, in ticks, and how much more another has to be wanted. */
	private static final int KEEPS = 24;
	private static final double MORE = 1.15;

	/** All that it goes by in wanting one thing or another: {@code bare} is how much of its thorns is wanting, 0 to 1. */
	record Needs(ThornSight sight, int stage, int stakes, double bare, double sore, boolean ripe, boolean breathing) {
	}

	/** How much this is wanted as things stand, 0 to 1 and a little over. */
	double wanted(final Needs now) {
		ThornSight sight = now.sight();
		ThornQuarry foe = sight.foe();
		return switch (this) {
			case PROBE -> Math.max(0.0, 0.58 - foe.model().answered() * 0.05);
			case PRESS -> 0.36 + (sight.pressed() ? 0.32 : 0.0) + (foe.busy() && sight.near() < 6.0 ? 0.08 : 0.0);
			case CORNER -> sight.wall() < ThornSight.LOOKS ? 0.34 + (ThornSight.LOOKS - sight.wall()) * 0.035 : 0.0;
			case DENY -> foe.does(PlayerAction.TREAT) ? 0.97 : foe.health() < 0.5F && sight.near() > 7.0 ? 0.68 : 0.0;
			case GUARD -> now.sore() * 0.9;
			case THORNS -> now.stakes() * 0.09 + now.bare() * 0.62;
			case PLUCK -> sight.up() ? 0.99 : 0.0;
			case BREATHE -> now.breathing() ? 0.9 : 0.0;
			case BURY -> now.ripe() ? 0.86 : now.stage() >= 3 ? 0.7 : 0.0;
		};
	}

	/** The one it goes on with: the one it has, unless that has had its time and another is wanted a good deal more. */
	static ThornIntent next(final ThornIntent has, final int held, final Needs now) {
		ThornIntent most = has;
		double best = has.wanted(now) * MORE;
		for (ThornIntent each : values()) {
			double wanted = each.wanted(now);
			if (wanted > best) {
				best = wanted;
				most = each;
			}
		}
		// what will not wait is not waited with: a hunter who has just begun on a dose, or a breath it has to take
		return held >= KEEPS || most == DENY && best >= 0.9 || most == BREATHE || most == PLUCK ? most : has;
	}

	/** How far ahead of its feet it likes to have them while it is about this, in blocks. */
	double keeps() {
		return switch (this) {
			case BREATHE -> 20.0;
			case THORNS, GUARD -> 17.0;
			case PROBE -> 15.0;
			case CORNER -> 11.5;
			case PLUCK -> 16.0;
			case DENY, PRESS, BURY -> 10.0;
		};
	}

	/** Whether it goes about them rather than at them. */
	boolean prowls() {
		return this == BREATHE || this == PROBE || this == GUARD || this == THORNS;
	}

	/** What a move is worth to it over and above what it does, while it is about this. */
	double favours(final ThornMove move) {
		return switch (this) {
			case PROBE -> switch (move) {
				case SNAP, RAKE_LEFT, RAKE_RIGHT, SLAM_LEFT, SLAM_RIGHT -> 0.22;
				case FUNERAL -> -0.5;
				default -> 0.0;
			};
			case PRESS -> switch (move) {
				case SNAP, RAKE_LEFT, RAKE_RIGHT, SLAM_LEFT, SLAM_RIGHT -> 0.15;
				case BACKSTEP, RECALL -> -0.3;
				default -> 0.0;
			};
			case CORNER -> switch (move) {
				case RAKE_LEFT, RAKE_RIGHT, GORE, TAIL_ROUND_LEFT, TAIL_ROUND_RIGHT, SLAMS -> 0.25;
				case BACKSTEP -> -0.5;
				default -> 0.0;
			};
			case DENY -> switch (move) {
				case CHARGE, POUNCE, TAIL_ROUND_LEFT, TAIL_ROUND_RIGHT, SNAP -> 0.45;
				case BACKSTEP, BRISTLES, RECALL, SIDESTEP_LEFT, SIDESTEP_RIGHT -> -0.8;
				default -> 0.0;
			};
			case GUARD -> switch (move) {
				case SIDESTEP_LEFT, SIDESTEP_RIGHT, BACKSTEP -> 0.45;
				case TAIL_ROUND_LEFT, TAIL_ROUND_RIGHT, BRISTLES -> 0.22;
				case SLAMS, TAIL_DOWN -> -0.3;
				default -> 0.0;
			};
			case THORNS -> switch (move) {
				case BRISTLES -> 0.55;
				case RECALL -> 0.5;
				case BACKSTEP -> 0.15;
				default -> 0.0;
			};
			case PLUCK -> move == ThornMove.SOAR ? 0.8 : 0.0;
			case BREATHE -> move == ThornMove.BACKSTEP ? 0.3 : -0.5;
			case BURY -> switch (move) {
				case FUNERAL -> 0.9;
				case SLAMS, CHARGE, POUNCE, GORE -> 0.2;
				case BACKSTEP -> -0.5;
				default -> 0.0;
			};
		};
	}
}
