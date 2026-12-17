package life.shizune.mistinn.hunt;

import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;

/**
 * What one beast has been through, apart from its kind. Most have nothing to tell. A scarred one (古傷) has lived through
 * many fights: tougher, harder hitting, quicker to come again, and it pays one draw more. A mistbitten one (霧蝕) has
 * been into the deep mist and come out wrong: dark mist pours off it, its eyes burn, it is always in a rage, and it hits
 * and holds out harder still; brought down, it leaves a crystal of the mist that ate it. A 歷戰 one (veteran) has lived
 * through hunt after hunt and remembers every hunter it has fought: strongest of all, it fights with its head
 * ({@link BeastMind}), and it pays two draws more. The great beasts of the duel ground are all 歷戰; in the wild, few.
 */
public enum BeastMark {
	NONE(1.0, 1.0F, 1.0F, 0),
	SCARRED(1.4, 1.25F, 0.75F, 1),
	MISTBITTEN(1.6, 1.35F, 0.7F, 1),
	VETERAN(1.8, 1.3F, 0.6F, 2);

	/** One in this many beasts is scarred, and one in this many mistbitten (on hard, half as many again). */
	public static final int SCARRED_ONE_IN = 10;
	public static final int MISTBITTEN_ONE_IN = 36;
	/** And one in this many is 歷戰. */
	public static final int VETERAN_ONE_IN = 48;

	/** Its health, its blows and its rests between moves, against an unmarked beast's; and its extra draws. */
	public final double health;
	public final float power;
	public final float rest;
	public final int draws;

	BeastMark(final double health, final float power, final float rest, final int draws) {
		this.health = health;
		this.power = power;
		this.rest = rest;
		this.draws = draws;
	}

	/** Its id, for its words. */
	public String id() {
		return this.name().toLowerCase(java.util.Locale.ROOT);
	}

	/** What a beast born now has been through. */
	public static BeastMark roll(final RandomSource random, final DifficultyInstance difficulty) {
		boolean hard = difficulty.getDifficulty() == Difficulty.HARD;
		if (random.nextInt(hard ? VETERAN_ONE_IN * 2 / 3 : VETERAN_ONE_IN) == 0) {
			return VETERAN;
		}
		if (random.nextInt(hard ? MISTBITTEN_ONE_IN * 2 / 3 : MISTBITTEN_ONE_IN) == 0) {
			return MISTBITTEN;
		}
		if (random.nextInt(hard ? SCARRED_ONE_IN * 2 / 3 : SCARRED_ONE_IN) == 0) {
			return SCARRED;
		}
		return NONE;
	}

	/** The mark with this place in the list, or none. */
	public static BeastMark of(final int ordinal) {
		return ordinal >= 0 && ordinal < values().length ? values()[ordinal] : NONE;
	}
}
