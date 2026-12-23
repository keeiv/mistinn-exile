package life.shizune.mistinn.dev;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import life.shizune.mistinn.elite.Affix;
import net.minecraft.server.level.ServerPlayer;

/** What a developer has set at hand for the session: how the creatures they call come, and whether the inspector is up. */
final class DevHand {
	private static final Map<UUID, DevHand> HANDS = new HashMap<>();

	/** Creatures called stand where they are put. */
	boolean still;
	boolean inspect = true;
	final Set<Affix> affixes = EnumSet.noneOf(Affix.class);

	private DevHand() {
	}

	static DevHand of(final ServerPlayer player) {
		return HANDS.computeIfAbsent(player.getUUID(), id -> new DevHand());
	}

	static void forget() {
		HANDS.clear();
	}

	List<Affix> affixes() {
		return new ArrayList<>(this.affixes);
	}
}
