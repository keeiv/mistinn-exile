package life.shizune.mistinn.hunt;

import java.util.Locale;
import java.util.function.Predicate;

/** 標記: what may be earned against one kind of great beast: a gold crown of either end, a swift hunt alone, and one come out of untouched. */
public enum HuntMark {
	CROWN_LARGE(HuntLog.Line::crownedLarge),
	CROWN_SMALL(HuntLog.Line::crownedSmall),
	SWIFT(line -> line.alone() > 0 && line.alone() <= HuntTitle.SWIFT_TICKS),
	UNTOUCHED(line -> line.unhurt() > 0);

	private final Predicate<HuntLog.Line> earned;

	HuntMark(final Predicate<HuntLog.Line> earned) {
		this.earned = earned;
	}

	public String id() {
		return this.name().toLowerCase(Locale.ROOT);
	}

	/** Whether what is kept of a kind earns it. */
	public boolean on(final HuntLog.Line line) {
		return this.earned.test(line);
	}
}
