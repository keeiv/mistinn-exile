package life.shizune.mistinn.net;

import net.minecraft.server.level.ServerPlayer;

/**
 * What a slow connection takes from a hunter, given back: a blow is seen late and answered late, and a quarter of a second
 * to meet it in is half gone to a friend playing through a relay. Never more than a few ticks, so a bad line is no armour.
 */
public final class Latency {
	/** The most that is given back, in ticks. */
	public static final int MOST = 3;
	private static final int TICK_MS = 50;

	private Latency() {
	}

	/** Ticks this hunter's timing is given beyond what the game asks; none to one playing in their own world. */
	public static int grace(final ServerPlayer player) {
		return grace(player.connection.latency());
	}

	/** The same for a round trip of so many milliseconds. */
	public static int grace(final int roundTrip) {
		return Math.max(0, Math.min(MOST, roundTrip / TICK_MS));
	}
}
