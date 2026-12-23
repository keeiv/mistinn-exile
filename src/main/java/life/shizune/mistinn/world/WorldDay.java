package life.shizune.mistinn.world;

import net.minecraft.server.level.ServerLevel;

/** The days of a world as hunters count them: the one they arrive on is the first, and a night belongs to the day before it. */
public final class WorldDay {
	private static final long LONG = 24000L;

	private WorldDay() {
	}

	/** Which day it is after this many ticks of the clock. */
	public static long of(final long clock) {
		return Math.floorDiv(clock, LONG) + 1L;
	}

	/** Whether the world has come to its {@code nth} day, or to that day's night. */
	public static boolean reached(final ServerLevel level, final long nth) {
		return of(level.getOverworldClockTime()) >= nth;
	}
}
