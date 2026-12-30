package life.shizune.mistinn.thorn;

import java.util.Arrays;
import life.shizune.mistinn.boss.PlayerAction;
import life.shizune.mistinn.boss.Response;
import org.jspecify.annotations.Nullable;

/**
 * What it has worked out about the hunter it is minding and means to use against them. A ploy is no move: it is a reason to
 * like one move better than another, for as long as it goes on working. One that fails twice is put aside.
 */
final class ThornPloys {
	/** The reasons there are. */
	enum Ploy {
		/** 借你的滾向: strikes not where they are but where their roll always takes them. */
		ROLL_WAY(0.18),
		/** 多貪那一刀: they always stay for one blow more, and it does not wait for them to be done. */
		GREED(0.24),
		/** 趕弓手: whoever keeps off and shoots is not let be there. */
		ARCHER(0.3),
		/** 架刀的人: whoever stands behind a guard is given what no guard is any good against. */
		GUARDED(0.24),
		/** 繞後的人: they live at its hind legs, and it has noticed. */
		BEHIND(0.24),
		/** 假裝退了: gives ground, and has something ready for whoever follows. */
		FEIGN(0.3),
		/** 舉著不落: an arm held over them until they have rolled for nothing, and then something else. */
		HOLDS(0.3),
		/** 喝藥的地方: has seen where they go to be healed, and is there first. */
		PHYSIC(0.3);

		private final double lifts;

		Ploy(final double lifts) {
			this.lifts = lifts;
		}
	}

	/** How far a ploy is trusted as it begins, and the least and most it ever is. */
	private static final double BEGINS = 1.0;
	private static final double LEAST = 0.55;
	private static final double MOST = 1.6;
	/** How long one that has failed is let lie, in ticks. */
	private static final int LIES = 700;

	private final double[] trust = new double[Ploy.values().length];
	private final int[] until = new int[Ploy.values().length];
	private @Nullable Ploy tried;
	private long triedAt;

	ThornPloys() {
		Arrays.fill(this.trust, BEGINS);
	}

	boolean may(final Ploy ploy, final int now) {
		return now >= this.until[ploy.ordinal()];
	}

	/** The best reason there is to do this just now, or none. {@code after} is the answer it is aimed at, and how likely that is. */
	@Nullable Ploy reason(final ThornMove move, final ThornSight sight, final @Nullable Response after, final double chance, final int now) {
		ThornQuarry foe = sight.foe();
		Ploy best = null;
		double most = 0.0;
		for (Ploy ploy : Ploy.values()) {
			if (!this.may(ploy, now)) {
				continue;
			}
			boolean serves = switch (ploy) {
				case ROLL_WAY -> after != null && after.roll() && chance > 0.3;
				case GREED -> foe.does(PlayerAction.SWING) && sight.near() < 4.0 && foe.model().greed(ThornRepertoire.family(move)) > 1.5 && quick(move);
				case ARCHER -> (foe.draws() || sight.near() > 11.0 && foe.model().preferredDistance() > 10.0) && (move == ThornMove.CHARGE || move == ThornMove.POUNCE || flings(move));
				case GUARDED -> (foe.guards() || foe.guarded() > 0.22) && (move.side(true) == ThornMove.SLAM_LEFT || move == ThornMove.SLAMS || move == ThornMove.POUNCE);
				case BEHIND -> Math.abs(sight.round()) > 100.0 && sight.near() < 5.0 && (flings(move) || move == ThornMove.TAIL_DOWN || move == ThornMove.BRISTLES);
				case PHYSIC -> foe.heals() != null && foe.health() < 0.55F && foe.at().distanceTo(foe.heals()) < 6.0 && (move == ThornMove.POUNCE || move == ThornMove.CHARGE);
				case FEIGN, HOLDS -> false;
			};
			if (serves && this.trust[ploy.ordinal()] > most) {
				most = this.trust[ploy.ordinal()];
				best = ploy;
			}
		}
		return best;
	}

	/** What a move is worth more for serving it. */
	double lifts(final @Nullable Ploy ploy) {
		return ploy == null ? 0.0 : this.trust[ploy.ordinal()] * ploy.lifts;
	}

	private static boolean quick(final ThornMove move) {
		float[] when = ThornStrikes.when(move);
		return when != null && when[0] < 1.0F;
	}

	/** Whether thorns leave its tail as it does this. */
	static boolean flings(final ThornMove move) {
		return move == ThornMove.TAIL_ROUND_LEFT || move == ThornMove.TAIL_ROUND_RIGHT;
	}

	/** It goes by this one now. */
	void tries(final @Nullable Ploy ploy, final long time) {
		this.tried = ploy;
		this.triedAt = time;
	}

	/** What it last went by has come to something or nothing. */
	void judged(final ThornQuarry foe, final int now) {
		Ploy ploy = this.tried;
		this.tried = null;
		if (ploy == null) {
			return;
		}
		int at = ploy.ordinal();
		if (foe.struckSince(this.triedAt)) {
			this.trust[at] = Math.min(MOST, this.trust[at] * 1.25);
			return;
		}
		this.trust[at] *= 0.72;
		if (this.trust[at] < LEAST) {
			this.trust[at] = 0.8;
			this.until[at] = now + LIES;
		}
	}

	/** Puts one off until then. */
	void waits(final Ploy ploy, final int until) {
		this.until[ploy.ordinal()] = Math.max(this.until[ploy.ordinal()], until);
	}
}
