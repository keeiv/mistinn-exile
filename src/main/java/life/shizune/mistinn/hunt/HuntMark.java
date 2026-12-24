package life.shizune.mistinn.hunt;

import java.util.Arrays;
import java.util.Locale;
import java.util.function.Predicate;
import life.shizune.mistinn.achievement.Achievement;
import life.shizune.mistinn.achievement.AchievementService;
import net.minecraft.server.level.ServerPlayer;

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

	/** Whether all of them are earned. */
	public static boolean all(final HuntLog.Line line) {
		return Arrays.stream(values()).allMatch(mark -> mark.on(line));
	}

	/** Grants whatever this line of a hunter's log is worth remembering for. */
	static void remembered(final ServerPlayer hunter, final HuntLog.Line line) {
		if (line.frenzy() > 0) {
			AchievementService.grant(hunter, Achievement.FRENZY_SLAIN);
		}
		if (line.frenzy() >= Frenzy.MOST) {
			AchievementService.grant(hunter, Achievement.FRENZY_TEN);
		}
		if (CROWN_LARGE.on(line) || CROWN_SMALL.on(line)) {
			AchievementService.grant(hunter, Achievement.GOLD_CROWN);
		}
		if (all(line)) {
			AchievementService.grant(hunter, Achievement.FOUR_MARKS);
		}
	}
}
