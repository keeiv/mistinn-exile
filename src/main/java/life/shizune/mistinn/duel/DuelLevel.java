package life.shizune.mistinn.duel;

import life.shizune.mistinn.hardship.Ferocity;
import life.shizune.mistinn.path.ApostleMemory;
import life.shizune.mistinn.path.BladeBind;
import life.shizune.mistinn.path.RustApostle;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/**
 * 正面交鋒的難度: how hard a practice fight is fought, picked beside the fight itself. 切磋 is the fight as it was
 * made; 試手 is slower to see and to follow, lighter on the body and sooner over; 夢魘 fights with no thought for
 * fairness. The one who was trained whole does not play at it: {@link Duel#RUST_APOSTLE} is met at 切磋 or above, and
 * at 歷戰 once they remember enough of the hunter ({@link ApostleMemory}). Every other great one is met at 歷戰 from the
 * first: what each remembers of the hunter is only of its own fights here.
 * The ids are shared by translations.
 */
public enum DuelLevel {
	/** 試手. */
	TRIAL("trial", 0.6F, 0.75F, Ferocity.GENTLE, 40, 1.0F, 0.5F, null, 1.5F),
	/** 切磋. */
	SPAR("spar", 1.0F, 1.0F, Ferocity.MADE, DuelService.BREATH, RustApostle.SPAR_TAKEN, 0.5F, BladeBind.Terms.SPAR, 1.0F),
	/** 夢魘. */
	NIGHTMARE("nightmare", 1.5F, 1.3F, Ferocity.MERCILESS, 10, 0.6F, 1.01F, BladeBind.Terms.NIGHTMARE, 0.8F),
	/** 歷戰. */
	VETERAN("veteran", 1.6F, 1.5F, Ferocity.VETERAN, 0, 0.5F, 1.01F, BladeBind.Terms.NIGHTMARE, 0.7F);

	public final String id;
	/** What a blow takes from the hunter, times. */
	public final float taken;
	/** The other's health, times. */
	public final float health;
	/** How the other fights: a keeper's sight, thought, tempo and poise. */
	public final Ferocity ferocity;
	/** How long the other stands still once the fight is on, in ticks. */
	public final int breath;
	/** What a blow takes from the one who was trained whole, of what it would take. */
	public final float apostleTaken;
	/** The share of their health under which the one who was trained whole fights in earnest: above 1, from the first blow. */
	public final float apostleEarnest;
	/** The terms the one who was trained whole catches a blade on, null where they do not. */
	public final BladeBind.@Nullable Terms apostleBind;
	/** A great beast's rests between its moves, times: it never comes again at once at 試手. */
	public final float beastTempo;

	DuelLevel(final String id, final float taken, final float health, final Ferocity ferocity, final int breath, final float apostleTaken,
		final float apostleEarnest, final BladeBind.@Nullable Terms apostleBind, final float beastTempo) {
		this.id = id;
		this.taken = taken;
		this.health = health;
		this.ferocity = ferocity;
		this.breath = breath;
		this.apostleTaken = apostleTaken;
		this.apostleEarnest = apostleEarnest;
		this.apostleBind = apostleBind;
		this.beastTempo = beastTempo;
	}

	/** Whether this fight can be asked for at this level. */
	public boolean allows(final Duel duel) {
		return switch (this) {
			case TRIAL -> duel != Duel.RUST_APOSTLE;
			default -> true;
		};
	}

	/**
	 * Whether this hunter may ask for it against {@code duel}: every great one of the duel ground is met at 歷戰 from
	 * the first, remembering what it can; the one who was trained whole only once they remember enough of the hunter.
	 */
	public boolean earned(final Player player, final Duel duel) {
		return this != VETERAN || duel != Duel.RUST_APOSTLE || ApostleMemory.open(player);
	}

	/** The level a fight is fought at when this one is asked for: this, or the lowest the fight allows. */
	public DuelLevel fit(final Duel duel) {
		return this.allows(duel) ? this : SPAR;
	}

	/** The level saved under this number; the fight as it was made when there is none. */
	public static DuelLevel byIndex(final int index) {
		return index >= 0 && index < values().length ? values()[index] : SPAR;
	}
}
