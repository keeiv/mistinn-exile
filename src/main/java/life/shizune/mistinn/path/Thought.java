package life.shizune.mistinn.path;

import java.util.Locale;

/**
 * Where 3412．鏽錨使徒's mind is this tick: the branch of {@link ApostleMind} that settled what is done, as developer mode shows it.
 */
public enum Thought {
	/** Walking up, nothing drawn yet. */
	APPROACH(false),
	/** Carrying out what was already chosen. */
	MOVING(false),
	UNSEEN(false),
	BLIND(false),
	/** A swing is coming, and something is done about it. */
	ANSWER(true),
	/** One was coming, and it was not seen for what it is. */
	LAPSE(true),
	TEND(true),
	FLOORED(false),
	AFTER_FLASH(false),
	AFTER_SMOKE(false),
	HIGH(false),
	BIND(true),
	FLASH(true),
	RUSH(false),
	WAIT(false),
	NO_FIT(false),
	BLOW(true),
	/** A blow chosen only to be shown. */
	BLUFF(true),
	/** That blow dropped, as meant. */
	FEINTED(true),
	/** A blow given up: it could no longer find the other. */
	LET_GO(true),
	ON(true),
	OUT(true),
	FLICK(true),
	REST(true),
	/** A line of silk, and what is at the other end of it. */
	LINE(true);

	/** Whether it happens once, rather than going on from tick to tick. */
	public final boolean once;

	Thought(final boolean once) {
		this.once = once;
	}

	/** The line for it in plain words. */
	public String key() {
		return "thought.mistinn." + this.name().toLowerCase(Locale.ROOT);
	}

	public static Thought byIndex(final int index) {
		Thought[] values = values();
		return values[Math.floorMod(index, values.length)];
	}
}
