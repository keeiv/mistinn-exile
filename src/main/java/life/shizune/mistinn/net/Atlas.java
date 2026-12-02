package life.shizune.mistinn.net;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import life.shizune.mistinn.Mistinn;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;

/**
 * What the game holds, as two sides of a connection compare it: the game's own registries (not a loader's), and in
 * them every entry but a loader's own, for a loader adds its own to some and those never cross to the other.
 * Each in the order its numbers are given out: the game sends a block, an item or a creature by its number, so two
 * sides whose numbers differ read each other's world wrong. And the mod's own content, by name: two copies of the same
 * version of the mod hold the same things, whichever loader they run on.
 *
 * <p>Measured on 26.3 with both loaders: in every registry the game sends, the game's entries and the mod's get the
 * same numbers on Fabric and on NeoForge, NeoForge's own coming after them. The numbers of what never leaves the server
 * (chunk tickets, test functions, the management protocol's methods) differ, and are left out.
 */
public final class Atlas {
	/** Registries of the game's that never cross the wire, where a loader's entries may come first. */
	private static final java.util.Set<String> SERVER_ONLY = java.util.Set.of("ticket_type", "test_function", "test_instance_type",
		"incoming_rpc_methods", "outgoing_rpc_methods");

	/** The loaders' own namespaces: what a loader adds to the game's registries never crosses to the other loader. */
	private static final java.util.Set<String> LOADERS = java.util.Set.of("neoforge", "fabric", "c", "fabric-api");

	private Atlas() {
	}

	/** Whether a registry is one both sides compare: the game's own, and one the game sends. */
	private static boolean shared(final Identifier key) {
		return key.getNamespace().equals("minecraft") && !SERVER_ONLY.contains(key.getPath());
	}

	/**
	 * Whether an entry is one both sides must hold alike: anything but a loader's own (the game's, the mod's, and any
	 * other mod's, which a client on the other loader must have too, with the same numbers).
	 */
	private static boolean ours(final Identifier name) {
		return !LOADERS.contains(name.getNamespace());
	}

	/** A short digest of each registry's names in number order, by registry. */
	public static Map<Identifier, Long> orders() {
		Map<Identifier, Long> orders = new LinkedHashMap<>();
		for (Identifier key : new TreeSet<>(BuiltInRegistries.REGISTRY.keySet())) {
			Registry<?> registry = BuiltInRegistries.REGISTRY.getValue(key);
			if (registry != null && shared(key)) {
				orders.put(key, digest(names(registry).stream().filter(line -> ours(Identifier.parse(line.substring(line.indexOf('=') + 1)))).toList()));
			}
		}
		return orders;
	}

	/** A digest of every name the mod puts in the game's registries, in name order: the same mod version gives the same. */
	public static long content() {
		TreeSet<String> names = new TreeSet<>();
		for (Registry<?> registry : BuiltInRegistries.REGISTRY) {
			if (!shared(registry.key().identifier())) {
				continue;
			}
			for (Identifier name : registry.keySet()) {
				if (name.getNamespace().equals(Mistinn.MOD_ID)) {
					names.add(registry.key().identifier() + "/" + name);
				}
			}
		}
		return digest(new ArrayList<>(names));
	}

	/** A registry's names in the order of their numbers. */
	public static <T> List<String> names(final Registry<T> registry) {
		List<String> names = new ArrayList<>(registry.size());
		for (T value : registry) {
			Identifier name = registry.getKey(value);
			names.add(registry.getId(value) + "=" + name);
		}
		return names;
	}

	/** The registries whose order differs between this side's digests and the other side's. */
	public static List<Identifier> differing(final Map<Identifier, Long> theirs) {
		List<Identifier> differing = new ArrayList<>();
		Map<Identifier, Long> ours = orders();
		for (Map.Entry<Identifier, Long> entry : theirs.entrySet()) {
			Long mine = ours.get(entry.getKey());
			if (mine != null && !mine.equals(entry.getValue())) {
				differing.add(entry.getKey());
			}
		}
		return differing;
	}

	/**
	 * Writes every registry's names in number order to a folder, one file a registry, when {@code -Dmistinn.atlas=<dir>}
	 * is set: two builds' folders can then be compared line by line.
	 */
	public static void dump() {
		String to = System.getProperty("mistinn.atlas");
		if (to == null || to.isBlank()) {
			return;
		}
		try {
			Path dir = Path.of(to);
			Files.createDirectories(dir);
			for (Identifier key : BuiltInRegistries.REGISTRY.keySet()) {
				Registry<?> registry = BuiltInRegistries.REGISTRY.getValue(key);
				if (registry != null) {
					Files.write(dir.resolve(key.toString().replace(':', '.').replace('/', '.') + ".txt"), names(registry), StandardCharsets.UTF_8);
				}
			}
			Mistinn.LOGGER.info("[mistinn atlas] wrote {} registries to {}", BuiltInRegistries.REGISTRY.size(), dir);
		} catch (IOException e) {
			Mistinn.LOGGER.warn("[mistinn atlas] could not write to {}", to, e);
		}
	}

	private static long digest(final List<String> names) {
		try {
			MessageDigest sha = MessageDigest.getInstance("SHA-256");
			for (String name : names) {
				sha.update(name.getBytes(StandardCharsets.UTF_8));
				sha.update((byte) '\n');
			}
			return java.nio.ByteBuffer.wrap(sha.digest()).getLong();
		} catch (NoSuchAlgorithmException e) {
			throw new IllegalStateException(e);
		}
	}
}
