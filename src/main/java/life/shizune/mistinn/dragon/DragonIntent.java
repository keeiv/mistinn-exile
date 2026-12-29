package life.shizune.mistinn.dragon;

import life.shizune.mistinn.boss.PlayerAction;

/**
 * What it is about at the moment, which colours all it chooses. Each is wanted so much by how things stand, and by nothing
 * else; it keeps to one for a while, and leaves it only for one that is wanted a good deal more.
 */
enum DragonIntent {
	/** 試探: to find out what they do about things. */
	PROBE,
	/** 逼牆: to have the wall behind them. */
	CORNER,
	/** 斷補: to let them have no peace to be healed in. */
	DENY,
	/** 設局: to have them somewhere it has made ready. */
	SNARE,
	/** 護傷: to keep what is hurt away from them. */
	GUARD,
	/** 索燈: to have its lamps back. */
	LAMPS,
	/** 換氣: to draw breath, and look. */
	BREATHE,
	/** 壓制: to be on them while they are hard pressed. */
	PRESS,
	/** 還: there is nothing left to keep back. */
	LAST;

	/** How long it keeps to one at least, in ticks, and how much more another has to be wanted. */
	private static final int KEEPS = 24;
	private static final double MORE = 1.15;

	/** All that it goes by in wanting one thing or another. */
	record Needs(DragonSight sight, DragonPhase phase, int lamps, int wants, int lost, int laid, double sore, int since, int answered, boolean breathing) {
	}

	/** How much this is wanted as things stand, 0 to 1 and a little over. */
	double wanted(final Needs now) {
		DragonSight sight = now.sight();
		DragonQuarry foe = sight.foe();
		return switch (this) {
			case PROBE -> Math.max(0.0, 0.62 - now.answered() * 0.05);
			case CORNER -> sight.wall() < 11.0 ? 0.35 + (11.0 - sight.wall()) * 0.045 : 0.0;
			case DENY -> foe.does(PlayerAction.TREAT) ? 0.95 : foe.health() < 0.5F && sight.near() > 7.0 ? 0.66 : 0.0;
			case SNARE -> now.laid() > 0 ? 0.6 : now.phase() != DragonPhase.WHITE && now.lamps() >= 6 ? 0.36 : 0.0;
			case GUARD -> now.sore() * 0.85;
			case LAMPS -> now.lost() == 0 ? 0.0 : 0.3 + Math.clamp((now.wants() - now.lamps()) * 0.11, 0.0, 0.5);
			case BREATHE -> now.breathing() ? 0.9 : 0.0;
			case PRESS -> 0.34 + (sight.pressed() ? 0.3 : 0.0) + (foe.busy() && sight.near() < 6.0 ? 0.08 : 0.0);
			case LAST -> now.phase() == DragonPhase.LAST ? 0.72 : 0.0;
		};
	}

	/** The one it goes on with: the one it has, unless that has had its time and another is wanted a good deal more. */
	static DragonIntent next(final DragonIntent has, final int held, final Needs now) {
		DragonIntent most = has;
		double best = has.wanted(now) * MORE;
		for (DragonIntent each : values()) {
			double wanted = each.wanted(now);
			if (wanted > best) {
				best = wanted;
				most = each;
			}
		}
		// what will not wait is not waited with: a hunter who has just begun on a dose, or a breath it has to take
		return held >= KEEPS || most == DENY && best >= 0.9 || most == BREATHE ? most : has;
	}

	/** How far from its breast it likes to have them while it is about this, in blocks ahead of its feet. */
	double keeps() {
		return switch (this) {
			case BREATHE -> 21.0;
			case GUARD -> 18.0;
			case PROBE, SNARE -> 16.0;
			case CORNER, LAMPS -> 14.0;
			case DENY, PRESS, LAST -> 12.5;
		};
	}

	/** What a move is worth to it over and above what it does, while it is about this. */
	double favours(final DragonMove move) {
		return switch (this) {
			case PROBE -> switch (move) {
				case SEND_LEFT, SEND_RIGHT, CLAW_LEFT, CLAW_RIGHT, SIDE_BITE_LEFT, SIDE_BITE_RIGHT -> 0.25;
				case BOW, LIGHT_LEFT, LIGHT_RIGHT -> -0.6;
				default -> 0.0;
			};
			case CORNER -> switch (move) {
				case TAIL_ROUND_LEFT, TAIL_ROUND_RIGHT, WING_DRAG_LEFT, WING_DRAG_RIGHT, GATE, BREATH_LINE -> 0.25;
				case BACKSTEP, LEAP_BACK -> -0.5;
				default -> 0.0;
			};
			case DENY -> switch (move) {
				case CHARGE, BREATH_LINE, SEND_LEFT, SEND_RIGHT, SLING_LEFT, SLING_RIGHT, SWOOP -> 0.45;
				case BACKSTEP, LEAP_BACK, SHAKE, DRAW_IN, TAKE_OFF -> -0.8;
				default -> 0.0;
			};
			case SNARE -> switch (move) {
				case SHAKE -> 0.75;
				case BOW, BOW_CLAWS, TAIL_ROUND_LEFT, TAIL_ROUND_RIGHT -> 0.15;
				default -> 0.0;
			};
			case GUARD -> switch (move) {
				case SIDESTEP_LEFT, SIDESTEP_RIGHT, BACKSTEP, LEAP_BACK -> 0.45;
				case TAIL_ROUND_LEFT, TAIL_ROUND_RIGHT, SEND_LEFT, SEND_RIGHT -> 0.2;
				case BELLY, REAR_FALL -> -0.3;
				default -> 0.0;
			};
			case LAMPS -> switch (move) {
				case TAKE_LAMP -> 0.7;
				case DRAW_IN -> 0.4;
				default -> 0.0;
			};
			case BREATHE -> switch (move) {
				case BACKSTEP, LEAP_BACK -> 0.3;
				default -> -0.5;
			};
			case PRESS -> switch (move) {
				case BITES, CLAW_LEFT, CLAW_RIGHT, STAMP_LEFT, STAMP_RIGHT, TOSS -> 0.15;
				case BACKSTEP, LEAP_BACK, SHAKE -> -0.3;
				default -> 0.0;
			};
			case LAST -> switch (move) {
				case BITES, STAMP_LEFT, STAMP_RIGHT, CHARGE, REAR_FALL, GATE, BOW, BOW_CLAWS -> 0.2;
				case BACKSTEP, LEAP_BACK -> -0.6;
				default -> 0.0;
			};
		};
	}
}
