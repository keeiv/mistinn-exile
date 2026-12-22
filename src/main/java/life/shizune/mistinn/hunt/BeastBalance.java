package life.shizune.mistinn.hunt;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerLevel;

/**
 * A great beast's footing against a hunter who will not give ground: too heavy for one parry to rock it back, it stumbles
 * at the third in a row, as it does over a line strung across its way.
 */
public final class BeastBalance {
	/** Parries in a row that bring it down. */
	public static final int PARRIES = 3;
	/** Ticks without one after which the count begins again. */
	public static final int FORGOTTEN = 600;

	private record Turned(int count, long last) {
	}

	private static final Map<GreatBeast, Turned> TURNED = new WeakHashMap<>();

	private BeastBalance() {
	}

	/** One of its blows was turned aside at the last moment; returns whether it went down for it. */
	public static boolean parried(final GreatBeast beast, final ServerLevel level) {
		if (BeastTrips.tripped(beast)) {
			return false;
		}
		long now = level.getGameTime();
		Turned before = TURNED.get(beast);
		int count = before == null || now - before.last() > FORGOTTEN ? 1 : before.count() + 1;
		if (count < PARRIES) {
			TURNED.put(beast, new Turned(count, now));
			return false;
		}
		TURNED.remove(beast);
		BeastTrips.trip(beast, level);
		return true;
	}
}
