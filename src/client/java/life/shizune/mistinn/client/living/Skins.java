package life.shizune.mistinn.client.living;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import life.shizune.mistinn.Mistinn;
import org.jspecify.annotations.Nullable;

/** The hides, read once each from the mod's own files. */
public final class Skins {
	private static final Map<String, Skin> READ = new HashMap<>();

	private Skins() {
	}

	/** The hide of this name; null, said once in the log, if there is none to read. */
	public static @Nullable Skin of(final String name) {
		if (READ.containsKey(name)) {
			return READ.get(name);
		}
		Skin skin = null;
		try (InputStream in = Skins.class.getResourceAsStream("/assets/" + Mistinn.MOD_ID + "/hides/" + name + ".hide")) {
			if (in == null) {
				Mistinn.LOGGER.error("There is no hide called {}", name);
			} else {
				skin = Skin.read(new java.io.BufferedInputStream(in));
			}
		} catch (IOException e) {
			Mistinn.LOGGER.error("The hide {} could not be read", name, e);
		}
		READ.put(name, skin);
		return skin;
	}

	/** Puts a hide in by hand, for a test of the drawing alone. */
	public static void put(final String name, final Skin skin) {
		READ.put(name, skin);
	}
}
