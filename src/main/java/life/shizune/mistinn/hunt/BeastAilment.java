package life.shizune.mistinn.hunt;

import life.shizune.mistinn.registry.MistinnAttachments;
import org.jspecify.annotations.Nullable;

/**
 * 異常: what a hunter can put into a great beast, a little with every shot, until it tells. Poison wears its life away,
 * paralysis locks every limb of it, and sleep has it lie down where it stands. {@link BeastAilments} keeps count.
 */
public enum BeastAilment {
	POISON(BeastElement.POISON, 200),
	PARALYSIS(BeastElement.PARALYSIS, 40),
	SLEEP(BeastElement.SLEEP, 100);

	private final BeastElement element;
	private final int lasts;

	BeastAilment(final BeastElement element, final int lasts) {
		this.element = element;
		this.lasts = lasts;
	}

	/** Its id, for its words. */
	public String id() {
		return this.element.id();
	}

	/** The element it is of: its trail, its sound, and which beasts are used to it. */
	public BeastElement element() {
		return this.element;
	}

	/** How long it has a beast, in ticks. */
	public int lasts() {
		return this.lasts;
	}

	/** Whether a beast that has it can do nothing else. */
	public boolean holds() {
		return this != POISON;
	}

	/** What holds a beast now, seen on both sides; null for nothing. */
	public static @Nullable BeastAilment holding(final GreatBeast beast) {
		int at = beast.getAttachedOrElse(MistinnAttachments.BEAST_HELD, 0);
		return at <= 0 || at > values().length ? null : values()[at - 1];
	}
}
