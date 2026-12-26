package life.shizune.mistinn.trial;

import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/**
 * The hardest things there are to do, on a tab of the achievements screen of their own: ten asked of the blade, ten of the
 * feet and ten of patience, each from the easier to the harder, and one for whoever has done them all. Each is an
 * advancement of the hunt's folder like any achievement, pays salt once, and teaches a skill that cannot be bought
 * ({@link Boon}). What counts toward them and where is {@link Trials}'s to say.
 */
public enum Trial {
	// ── The blade ─────────────────────────────────────────────────
	/** The deep's blind guardian, with nothing but what is in the hand, and without a scratch. */
	WARDEN(Road.BLADE, Boon.HEAR, 5000, 1),
	/** The rift's child, alone, with no armour on. */
	BARE_RIFT(Road.BLADE, Boon.BARE, 6000, 1),
	/** A great beast at the last of its frenzy, alone, in four minutes. */
	FOUR_MINUTES(Road.BLADE, Boon.OPENING_MINUTE, 6000, 1),
	/** One of the hardest, alone, without a scratch. */
	CLEAN_TEN(Road.BLADE, Boon.FIRST_NOTHING, 8000, 1),
	/** One of the hardest great beasts, alone, with a weapon that has no edge left. */
	BLUNT_TEN(Road.BLADE, Boon.DULL_TEETH, 8000, 1),
	/** Five great beasts in one run, each at the last of its frenzy. */
	FIVE_TENS(Road.BLADE, Boon.NO_PAUSE, 10000, 1),
	/** The three keepers one after another, head on, at the hardest. */
	ALL_NIGHT(Road.BLADE, Boon.AFTER_GLOW, 10000, 3),
	/** The one who was trained whole, at the hardest, with nothing to mend on. */
	EMPTY_POUCH(Road.BLADE, Boon.FEED, 12000, 1),
	/** Every name on the list, head on, at the hardest. */
	EVERY_NAME(Road.BLADE, Boon.OLD_HAND, 16000, life.shizune.mistinn.duel.Duel.values().length),
	/** The one who was trained whole, at the hardest, without a scratch. */
	NOT_A_MARK(Road.BLADE, Boon.ECHO, 20000, 1),
	// ── The feet ──────────────────────────────────────────────────
	/** The blows of four at once slipped in one roll. */
	FOUR_IN_A_ROLL(Road.FEET, Boon.AIR_ROLL, 4000, 1),
	/** Arrow after arrow knocked aside, and none let through. */
	RETURN_SENDER(Road.FEET, Boon.RETURNED, 5000, 25),
	/** Five blows on a great foe with nothing underfoot. */
	NEVER_LAND(Road.FEET, Boon.ONE_MORE_STEP, 5000, 1),
	/** Three thousand blocks from where they set out, across the Nether, on foot and unhurt. */
	NETHER_WALK(Road.FEET, Boon.COOL_HEAD, 6000, 3000),
	/** Great foes' blows turned aside whole, one after another. */
	TWENTY_PARRIES(Road.FEET, Boon.ALL_ROUND, 8000, 20),
	/** A fog tide from dusk to dawn without a scratch, and not by hiding. */
	DRY_TIDE(Road.FEET, Boon.FOG_SENSE, 10000, 1),
	/** Great foes' blows slipped, one after another. */
	FIFTY_SLIPS(Road.FEET, Boon.SLOW_WATER, 10000, 50),
	/** One of the hardest, alone, without a scratch, on nothing but a walk. */
	ONLY_WALK(Road.FEET, Boon.STROLL, 12000, 1),
	/** Twelve blows of the one who was trained whole turned aside in one fight, and the fight won. */
	TWELVE_WORDS(Road.FEET, Boon.NOTHING_THROUGH, 12000, 1),
	/** Three of the hardest in a row without a scratch. */
	THREE_CLEAN(Road.FEET, Boon.INSIDE, 16000, 3),
	// ── Patience ──────────────────────────────────────────────────
	/** Fog tides lived through. */
	TWENTY_TIDES(Road.PATIENCE, Boon.SALT_WIND, 6000, 20),
	/** Expeditions come home from, with none lost between. */
	THIRTY_TRIPS(Road.PATIENCE, Boon.LIGHT_PACK, 8000, 30),
	/** Three hundred kilometres on the hunter's own feet. */
	LONG_WAY(Road.PATIENCE, Boon.KNOW_THE_ROAD, 6000, 300_000),
	/** Two thousand brought down without once falling. */
	NEVER_DOWN(Road.PATIENCE, Boon.STUBBORN, 8000, 2000),
	/** Ten thousand brought down. */
	TEN_THOUSAND(Road.PATIENCE, Boon.SWEEP, 10000, 10_000),
	/** Three hundred great beasts. */
	THREE_HUNDRED(Road.PATIENCE, Boon.GOOD_HAUL, 12000, 300),
	/** Every road of the chart walked to its end. */
	WHOLE_CHART(Road.PATIENCE, Boon.PAST_THE_EDGE, 12000, life.shizune.mistinn.skill.SkillTree.Road.values().length),
	/** A weapon of every branch awakened whole. */
	SEVEN_AWAKE(Road.PATIENCE, Boon.CHANGING_HANDS, 12000, life.shizune.mistinn.weapon.WeaponStyle.values().length),
	/** Every kind of great beast at the last of its frenzy. */
	ALL_TENS(Road.PATIENCE, Boon.THICK_BLOOD, 16000, life.shizune.mistinn.hunt.HuntLog.crownsInAll() / 2),
	/** Every gold crown there is. */
	ALL_CROWNS(Road.PATIENCE, Boon.MEASURED, 20000, life.shizune.mistinn.hunt.HuntLog.crownsInAll()),
	/** All the rest. */
	MELLOW_WISH(null, Boon.ANSWERED, 34120, 30);

	/** What a challenge asks for. */
	public enum Road {
		BLADE, FEET, PATIENCE;

		public final String id = this.name().toLowerCase(Locale.ROOT);

		/** Its ten, in order. */
		public List<Trial> trials() {
			return Stream.of(Trial.values()).filter(trial -> trial.road == this).toList();
		}

		public String key() {
			return "trial.mistinn.road." + this.id;
		}
	}

	/** Those that can only be met head on, in a world a hunter opens alone: nobody on another's server is asked for them. */
	private static final List<Trial> HEAD_ON = List.of(ALL_NIGHT, EMPTY_POUCH, EVERY_NAME, NOT_A_MARK, TWELVE_WORDS);
	private static final String ADVANCEMENT = "trial_";
	/** What their tab is called. */
	public static final String TAB_KEY = "advancement.mistinn.tab_trials";

	public final String id = this.name().toLowerCase(Locale.ROOT);
	/** Null for the last. */
	public final @Nullable Road road;
	public final Boon boon;
	public final int reward;
	/** How far there is to go; 1 for what is done at one go. */
	public final int goal;

	Trial(final @Nullable Road road, final Boon boon, final int reward, final int goal) {
		this.road = road;
		this.boon = boon;
		this.reward = reward;
		this.goal = goal;
	}

	/** What it is kept under among the achievements. */
	public String advancement() {
		return ADVANCEMENT + this.id;
	}

	public String key() {
		return "trial.mistinn." + this.id;
	}

	public String descriptionKey() {
		return this.key() + ".desc";
	}

	public boolean headOn() {
		return HEAD_ON.contains(this);
	}

	/** What this challenge counts in, of what is counted for it: a long walk is counted in metres and shown in kilometres. */
	private int unit() {
		return this == LONG_WAY ? 1000 : 1;
	}

	/** How far {@code count} is, as it is written on the screen; null for what is done at one go. */
	public @Nullable Component progress(final int count) {
		return this.goal <= 1 ? null
			: Component.translatable("advancements.progress", Math.min(count, this.goal) / this.unit(), this.goal / this.unit());
	}

	/** The challenge kept under this name among the achievements, or null for anything else. */
	public static @Nullable Trial of(final String advancement) {
		if (!advancement.startsWith(ADVANCEMENT)) {
			return null;
		}
		for (Trial trial : values()) {
			if (trial.advancement().equals(advancement)) {
				return trial;
			}
		}
		return null;
	}

	/** The challenge that teaches this. */
	public static Trial teaching(final Boon boon) {
		for (Trial trial : values()) {
			if (trial.boon == boon) {
				return trial;
			}
		}
		throw new IllegalStateException(boon + " is taught by nothing");
	}
}
