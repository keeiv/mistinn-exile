package life.shizune.mistinn.dawn;

import java.util.Arrays;
import life.shizune.mistinn.boss.PlayerAction;
import life.shizune.mistinn.boss.Response;
import life.shizune.mistinn.wits.Quarry;
import org.jspecify.annotations.Nullable;

/**
 * What it has worked out about the hunter it is minding and means to use against them. A ploy is no move: it is a reason to
 * like one move better than another, or a way of showing one thing and meaning another, for as long as it goes on working.
 * One that fails twice is put aside.
 */
final class DawnPloys {
	/** The reasons there are. */
	enum Ploy {
		/** 借滾向: strikes not where they are but where their roll always takes them. */
		ROLL_WAY(0.18),
		/** 等收刀: they always stay for one blow more, and it does not wait for them to be done. */
		GREED(0.24),
		/** 趕弓手: whoever keeps off and shoots is not let be there. */
		ARCHER(0.3),
		/** 架刀的人: whoever stands behind a guard is given what no guard is any good against. */
		GUARDED(0.24),
		/** 繞後的人: they live at its hind legs, and it has noticed. */
		BEHIND(0.24),
		/** 誘痕: they go for its prints, and it knows which one they are going for. */
		BAIT(0.34),
		/** 假亮: two of them kindle, and it is looking at the one it means. */
		DECOY(0.12),
		/** 耗精力: they have not the breath to get out of the way twice. */
		WINDED(0.26),
		/** 舉而不落: both paws held over them until they have rolled for nothing, and then something else. */
		HOLDS(0.3);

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
	/** How much they have to have gone for its prints for it to lie in wait by one, and how near one they have to be. */
	private static final double GOES_FOR = 1.4;
	private static final double AT_IT = 4.5;

	private final Dawnmane dawn;
	private final double[] trust = new double[Ploy.values().length];
	private final int[] until = new int[Ploy.values().length];
	private @Nullable Ploy tried;
	private long triedAt;

	DawnPloys(final Dawnmane dawn) {
		this.dawn = dawn;
		Arrays.fill(this.trust, BEGINS);
	}

	boolean may(final Ploy ploy, final int now) {
		return now >= this.until[ploy.ordinal()];
	}

	/** The best reason there is to do this just now, or none. {@code after} is the answer it is aimed at, and how likely that is. */
	@Nullable Ploy reason(final DawnMove move, final DawnSight sight, final @Nullable Response after, final double chance, final int now) {
		Quarry foe = sight.foe();
		DawnMove left = move.side(true);
		Ploy best = null;
		double most = 0.0;
		for (Ploy ploy : Ploy.values()) {
			if (!this.may(ploy, now)) {
				continue;
			}
			boolean serves = switch (ploy) {
				case ROLL_WAY -> after != null && after.roll() && chance > 0.3;
				case GREED -> foe.does(PlayerAction.SWING) && sight.near() < 4.0 && foe.model().greed(move.family()) > 1.5 && quick(move);
				case ARCHER -> (foe.draws() || sight.near() > 11.0 && foe.model().preferredDistance() > 10.0)
					&& (move == DawnMove.RUSH || move == DawnMove.POUNCE || move == DawnMove.RETURN || left == DawnMove.PASS_LEFT);
				case GUARDED -> (foe.guards() || foe.guarded() > 0.22) && (move == DawnMove.SMASH || move == DawnMove.POUNCE || move == DawnMove.HOOK || left == DawnMove.PASS_LEFT);
				case BEHIND -> Math.abs(sight.round()) > 100.0 && sight.near() < 5.0 && (left == DawnMove.SICKLE_LEFT || move == DawnMove.SICKLE_DOWN || move == DawnMove.FLARE);
				case BAIT -> this.dawn.prints().hunted() > GOES_FOR && this.byOne(sight) && (move == DawnMove.POUNCE || left == DawnMove.PASS_LEFT || move == DawnMove.RUSH || move == DawnMove.BITE);
				case WINDED -> foe.pressed(sight.time()) && (left == DawnMove.CLAWS_LEFT || left == DawnMove.TEAR_LEFT || move == DawnMove.PACK);
				case DECOY, HOLDS -> false;
			};
			if (serves && this.trust[ploy.ordinal()] > most) {
				most = this.trust[ploy.ordinal()];
				best = ploy;
			}
		}
		return best;
	}

	/** Whether they are at one of its prints, or as good as. */
	private boolean byOne(final DawnSight sight) {
		return sight.marks().stream().anyMatch(each -> Math.hypot(each.x() - sight.stand().x() - sight.stand().vx() * 0.4, each.z() - sight.stand().z() - sight.stand().vz() * 0.4) < AT_IT);
	}

	/** What a move is worth more for serving it. */
	double lifts(final @Nullable Ploy ploy) {
		return ploy == null ? 0.0 : this.trust[ploy.ordinal()] * ploy.lifts;
	}

	private static boolean quick(final DawnMove move) {
		float[] when = move.when();
		return when != null && when[0] < 0.75F;
	}

	/** It goes by this one now. */
	void tries(final @Nullable Ploy ploy, final long time) {
		this.tried = ploy;
		this.triedAt = time;
	}

	/** What it last went by has come to something or nothing. */
	void judged(final Quarry foe, final int now) {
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
}
