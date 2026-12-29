package life.shizune.mistinn.hunt;

import life.shizune.mistinn.registry.MistinnAttachments;
import org.jspecify.annotations.Nullable;

/**
 * 陷阱: what a hunter sets into the ground for a great beast to tread on. {@link BeastTraps} is what comes of it for the
 * beast. What one costs a hunter is the time it takes to set, in which nothing may lay a hand on them.
 */
public enum Trap {
	/** 陷地樁: it shakes soft ground loose, and the beast goes in to the hips. */
	SINKSTAKE("sinkstake", 180, 40),
	/** 伏雷索: a wire on four pegs with a storm wound up in its reel, on any ground there is; it is out sooner, and the beast sooner out of it. */
	STORMWIRE("stormwire", 110, 24);

	private final String id;
	private final int holds;
	private final int sets;

	Trap(final String id, final int holds, final int sets) {
		this.id = id;
		this.holds = holds;
		this.sets = sets;
	}

	/** Its id, for its block and its words. */
	public String id() {
		return this.id;
	}

	/** How long it holds a beast that has never been in one, in ticks. */
	public int holds() {
		return this.holds;
	}

	/** How long it takes to set, in ticks. */
	public int sets() {
		return this.sets;
	}

	/** What a beast in this one is marked with: the ailments come first. */
	int held() {
		return BeastAilment.values().length + this.ordinal() + 1;
	}

	/** Which one has hold of a beast now, seen on both sides; null for none. */
	public static @Nullable Trap holding(final GreatBeast beast) {
		int at = beast.getAttachedOrElse(MistinnAttachments.BEAST_HELD, 0) - BeastAilment.values().length;
		return at <= 0 || at > values().length ? null : values()[at - 1];
	}
}
