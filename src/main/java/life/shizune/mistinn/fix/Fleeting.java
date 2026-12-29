package life.shizune.mistinn.fix;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;

/**
 * What the server only keeps in mind for a while. A singleplayer game opens world after world in one process, and a
 * static collection knows nothing of that: made here, it is emptied when the world closes, and a hunter's own entry
 * goes when they leave. For the server's thread only.
 */
public final class Fleeting {
	private static final List<Map<UUID, ?>> HUNTERS = new CopyOnWriteArrayList<>();
	private static final List<Collection<?>> WORLDS = new CopyOnWriteArrayList<>();

	private Fleeting() {
	}

	public static void register() {
		ServerPlayerEvents.LEAVE.register(player -> HUNTERS.forEach(map -> map.remove(player.getUUID())));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			HUNTERS.forEach(Map::clear);
			WORLDS.forEach(Collection::clear);
		});
	}

	/** A map from each hunter to something about them, forgotten when they leave and when the world closes. */
	public static <V> Map<UUID, V> byHunter() {
		Map<UUID, V> map = new HashMap<>();
		HUNTERS.add(map);
		return map;
	}

	/** A map of things in the world to something about them, forgotten when it closes. */
	public static <K, V> Map<K, V> inWorldMap() {
		Map<K, V> map = new HashMap<>();
		// clearing the keys clears the map
		WORLDS.add(map.keySet());
		return map;
	}

	/** A list of things going on in the world, forgotten when it closes. */
	public static <T> List<T> inWorld() {
		List<T> list = new ArrayList<>();
		WORLDS.add(list);
		return list;
	}
}
