package life.shizune.mistinn.path;

import java.util.Map;
import life.shizune.mistinn.boss.PlayerAction;
import life.shizune.mistinn.boss.Response;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemUseAnimation;
import org.jspecify.annotations.Nullable;

/**
 * What a person brings to a fight besides reach and timing. A wind-up shown and not thrown, at one who always answers
 * it, so the true one finds them with the answer spent. A swing not seen for what it was, now and then. A breath that is
 * never the same length twice: short over one who is nearly down, long when it is going badly. And an eye for hands
 * that are busy with food or a bottle.
 */
public final class ApostleGuile {
	/** Ticks between one feint and the next: shown more often than this they are only wind-ups that never fall. */
	public static final int FEINT_EVERY = 110;
	/** The share of their answers that get out of a blow's way, above which it is worth showing one for nothing. */
	private static final double ANSWERS = 0.35;
	/** A wind-up shorter than this is not seen in time to fool anyone. */
	private static final int SHOWN = 5;
	/** How seldom a swing is misjudged by the sharpest eye, and how often by the dullest. */
	private static final double LAPSE = 0.3;

	private long feinted = -FEINT_EVERY;
	private int every = FEINT_EVERY;
	private @Nullable ApostleMove showing;

	/** How likely a blow is to be shown and not thrown, 0 to 1; {@code answers} is how likely each thing the other does about it is. */
	public static double feint(final ApostleMove move, final ApostleChoice.Situation s, final Map<Response, Double> answers) {
		boolean strings = move == ApostleMove.SPEAR_LUNGE || move == ApostleMove.LEAP_CLEAVE || move.hits.isEmpty();
		// one who is open, spent, busy or looking elsewhere is struck, not fooled
		if (strings || move.lock < SHOWN || !s.facing() || s.open() || s.action() == PlayerAction.TREAT || s.action() == PlayerAction.ROLL
			|| s.stamina() < ApostleChoice.WINDED) {
			return 0.0;
		}
		double all = 0.0;
		double gone = 0.0;
		for (Map.Entry<Response, Double> answer : answers.entrySet()) {
			all += answer.getValue();
			if (answer.getKey() != Response.STAY && answer.getKey() != Response.TRADE) {
				gone += answer.getValue();
			}
		}
		double share = all <= 0.0 ? 0.0 : gone / all;
		return Math.clamp(0.04 + Math.max(0.0, share - ANSWERS) * 1.1 * s.sharp(), 0.0, 0.6);
	}

	/**
	 * How long a breath between blows is, against what it would be: {@code mine} and {@code theirs} are the shares of
	 * their health each has left. One nearly down is given no time; losing, more of it is taken.
	 */
	public static double breath(final double mine, final double theirs) {
		return Math.clamp(1.0 - (mine - theirs) * 0.5 - (theirs < 0.25 ? 0.25 : 0.0), 0.55, 1.35);
	}

	/** A breath's length this once: mostly as meant, sometimes cut short, sometimes held past where the other expects the blow. */
	public static double uneven(final RandomSource random) {
		float roll = random.nextFloat();
		return roll < 0.25F ? 0.45 : roll < 0.4F ? 1.45 : 0.85 + random.nextFloat() * 0.3;
	}

	/** Whether the swing coming is not seen for what it is this once. */
	public static boolean lapse(final double sharp, final RandomSource random) {
		return random.nextFloat() < (1.0 - Math.clamp(sharp, 0.0, 1.0)) * LAPSE;
	}

	/** Whether their hands have been busy with food or a bottle for at least {@code ticks}: long enough to have been seen. */
	static boolean handsFull(final ServerPlayer target, final int ticks) {
		if (!target.isUsingItem() || target.getTicksUsingItem() < ticks) {
			return false;
		}
		ItemUseAnimation use = target.getUseItem().getUseAnimation();
		return use == ItemUseAnimation.EAT || use == ItemUseAnimation.DRINK;
	}

	/** A blow was chosen: whether it is only shown is settled here, and remembered until it would lock. */
	void choose(final ApostleMove move, final ApostleChoice.Situation s, final Map<Response, Double> answers, final long now, final RandomSource random) {
		boolean rested = now - this.feinted >= this.every;
		this.showing = rested && random.nextDouble() < feint(move, s, answers) ? move : null;
	}

	/** How many ticks have to pass between one feint and the next. */
	void every(final int ticks) {
		this.every = ticks;
	}

	/** Whether the wind-up in hand stops here, having been only for show. */
	boolean drops(final ApostleMove move, final int tick, final long now) {
		if (move != this.showing || tick != move.lock - 1) {
			return false;
		}
		this.showing = null;
		this.feinted = now;
		return true;
	}

	/** Whether the blow chosen is only to be shown. */
	boolean bluffing() {
		return this.showing != null;
	}

	/** Whether the last thing done was a feint, this many ticks ago or fewer. */
	boolean justFeinted(final long now, final int ticks) {
		return now - this.feinted <= ticks;
	}

	/** A move begins that is not the one to be shown, nor the change of arms before it: nothing is. */
	void began(final ApostleMove move) {
		if (move != this.showing && move != ApostleMove.SWAP) {
			this.showing = null;
		}
	}
}
