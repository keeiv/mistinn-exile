package life.shizune.mistinn.dragon;

import java.util.Arrays;
import life.shizune.mistinn.boss.PlayerAction;
import life.shizune.mistinn.boss.Response;
import org.jspecify.annotations.Nullable;

/**
 * What it has worked out about the one it is fighting and means to use against them. A ploy is no move: it is a reason to
 * like one move better than another, for as long as it goes on working. One that fails twice is put aside, and it lets it
 * be seen that it was not pleased.
 */
final class DragonPloys {
	/** The reasons there are. */
	enum Ploy {
		/** 借你的滾向: strikes not where they are but where their roll always takes them. */
		ROLL_WAY,
		/** 多貪那一刀: they always stay for one blow more, and it does not wait for them to be done. */
		GREED,
		/** 燈比你重要: they run for its lamps as they fall, so that is where it strikes. */
		LAMP_BAIT,
		/** 趕弓手: whoever keeps off and shoots is not let be there. */
		ARCHER,
		/** 架刀的人: whoever stands behind a guard is given two blows, and the second after the guard is down. */
		GUARDED,
		/** 假裝怕了: gives ground, wavers, and has something ready for whoever follows. */
		FEIGN,
		/** 喝藥的地方: has seen where they go to be healed, and has something there first. */
		PHYSIC,
		/** 藏燈: they send its lamps back, so it lets go of those they cannot see. */
		HIDDEN
	}

	/** How far a ploy is trusted as it begins, and the least and most it ever is. */
	private static final double BEGINS = 1.0;
	private static final double LEAST = 0.55;
	private static final double MOST = 1.6;
	/** How long one that has failed is let lie, in ticks. */
	private static final int LIES = 800;
	/** It gives ground on purpose no oftener than this. */
	static final int FEIGNS = 460;
	/** How near a lamp on the ground they have to be making for it to be what they are after, in blocks. */
	private static final double AFTER = 5.0;

	private final double[] trust = new double[Ploy.values().length];
	private final int[] until = new int[Ploy.values().length];
	private @Nullable Ploy tried;
	private long triedAt;

	DragonPloys() {
		Arrays.fill(this.trust, BEGINS);
	}

	boolean may(final Ploy ploy, final int now) {
		return now >= this.until[ploy.ordinal()];
	}

	/** How far it goes by this one now. */
	double trusts(final Ploy ploy) {
		return this.trust[ploy.ordinal()];
	}

	/** The best reason there is to do this just now, or none. {@code at} is where it is to be aimed, {@code after} the answer it is aimed at. */
	@Nullable Ploy reason(final DragonMove move, final DragonSight sight, final double x, final double z, final @Nullable Response after, final double chance, final @Nullable double[] lost,
		final int now) {
		DragonQuarry foe = sight.foe();
		Ploy best = null;
		double most = 0.0;
		for (Ploy ploy : Ploy.values()) {
			if (!this.may(ploy, now)) {
				continue;
			}
			boolean serves = switch (ploy) {
				case ROLL_WAY -> after != null && after.roll() && chance > 0.3;
				case GREED -> foe.does(PlayerAction.SWING) && sight.near() < 4.0 && foe.model().greed(DragonRepertoire.family(move)) > 1.5 && quick(move);
				case LAMP_BAIT -> lost != null && Math.hypot(lost[0] - x, lost[1] - z) < 2.5 && heads(sight, lost);
				case ARCHER -> (foe.draws() || sight.near() > 12.0 && foe.model().preferredDistance() > 11.0)
					&& (move == DragonMove.CHARGE || move == DragonMove.BREATH_LINE || move == DragonMove.SWOOP || sends(move));
				case GUARDED -> (foe.guards() || foe.guarded() > 0.22) && (move == DragonMove.BITES || move.side(true) == DragonMove.STAMP_LEFT || sends(move));
				case PHYSIC -> foe.heals() != null && foe.health() < 0.55F && (move == DragonMove.SHAKE || move == DragonMove.BREATH_LINE);
				case HIDDEN -> foe.returnedRunning() >= 2 && sends(move);
				case FEIGN -> false;
			};
			if (serves && this.trusts(ploy) > most) {
				most = this.trusts(ploy);
				best = ploy;
			}
		}
		return best;
	}

	/** What a move is worth more for serving it. */
	double lifts(final @Nullable Ploy ploy) {
		return ploy == null ? 0.0 : this.trusts(ploy) * switch (ploy) {
			case ROLL_WAY, HIDDEN -> 0.16;
			case GREED, ARCHER, GUARDED -> 0.24;
			case LAMP_BAIT, PHYSIC, FEIGN -> 0.3;
		};
	}

	private static boolean quick(final DragonMove move) {
		float[] when = DragonStrikes.when(move);
		return when != null && when[0] < 1.0F;
	}

	static boolean sends(final DragonMove move) {
		return move == DragonMove.SEND_LEFT || move == DragonMove.SEND_RIGHT || move == DragonMove.AIR_SEND || move == DragonMove.SLING_LEFT || move == DragonMove.SLING_RIGHT;
	}

	/** Whether they are making for a lamp that lies here, or are at it. */
	private static boolean heads(final DragonSight sight, final double[] lamp) {
		double dx = lamp[0] - sight.stand().x();
		double dz = lamp[1] - sight.stand().z();
		double far = Math.hypot(dx, dz);
		return far < 2.0 || far < AFTER && dx * sight.stand().vx() + dz * sight.stand().vz() > 0.0;
	}

	/** It goes by this one now. */
	void tries(final @Nullable Ploy ploy, final long time) {
		this.tried = ploy;
		this.triedAt = time;
	}

	@Nullable Ploy tried() {
		return this.tried;
	}

	/** What it last went by has come to something or nothing; whether it is put aside for it. */
	boolean judged(final DragonQuarry foe, final int now) {
		Ploy ploy = this.tried;
		this.tried = null;
		if (ploy == null) {
			return false;
		}
		int at = ploy.ordinal();
		if (foe.struckSince(this.triedAt)) {
			this.trust[at] = Math.min(MOST, this.trust[at] * 1.25);
			return false;
		}
		this.trust[at] *= 0.72;
		if (this.trust[at] >= LEAST) {
			return false;
		}
		this.trust[at] = 0.8;
		this.until[at] = now + LIES;
		return true;
	}

	/** Puts one off until then. */
	void waits(final Ploy ploy, final int until) {
		this.until[ploy.ordinal()] = Math.max(this.until[ploy.ordinal()], until);
	}
}
