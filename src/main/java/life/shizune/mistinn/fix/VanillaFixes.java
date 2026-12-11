package life.shizune.mistinn.fix;

import com.mojang.logging.LogUtils;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;

/**
 * The switches for vanilla's faults the mod mends, one per Mojira report, kept in {@code config/mistinn-fixes.properties}
 * on whichever side runs the mend. Every mend is on unless its report is set to {@code false}; the file is written with
 * every switch the first time it is missing, so a server owner sees what can be turned off.
 */
public final class VanillaFixes {
	/** A spear's charge only remembers a target it actually reached: knocked, dismounted or hurt. */
	public static final String SPEAR_CONTACT = "MC-310858";

	/** An attack uses the item in the hand when it lands, not the one held a moment before. */
	public static final String ATTRIBUTE_SWAP = "MC-28289";

	/** Health saved above the bare maximum comes back once worn and held items have raised the maximum again. */
	public static final String HEALTH_RELOAD = "MC-17876";

	/** A drop no longer tells the server the client already knows the hand, so a swap in the same tick is sent. */
	public static final String GHOST_ITEM = "MC-240720";

	/** The client's sound pool holds many more sounds at once than vanilla's two hundred and fifty or so. */
	public static final String SOUND_LIMIT = "MC-1538";

	/** Saved data is written beside its file and moved into place, so a cut save leaves the last good file. */
	public static final String ATOMIC_SAVE = "MC-312008";

	/** Every switch, in the order the file lists them. */
	private static final List<String> ALL = List.of(SPEAR_CONTACT, ATTRIBUTE_SWAP, HEALTH_RELOAD, GHOST_ITEM, SOUND_LIMIT, ATOMIC_SAVE);

	private static final Logger LOGGER = LogUtils.getLogger();
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("mistinn-fixes.properties");
	private static volatile Properties properties;

	private VanillaFixes() {
	}

	/** Whether the mend for this report runs: on unless the file sets it to false. */
	public static boolean on(final String report) {
		return !"false".equalsIgnoreCase(load().getProperty(report, "true").trim());
	}

	/** Turns a mend on or off for this session only, as a test does to see vanilla's own behaviour; the file is left alone. */
	public static void set(final String report, final boolean on) {
		load().setProperty(report, Boolean.toString(on));
	}

	private static Properties load() {
		Properties loaded = properties;
		if (loaded != null) {
			return loaded;
		}
		synchronized (VanillaFixes.class) {
			if (properties == null) {
				Properties read = new Properties();
				if (Files.isRegularFile(FILE)) {
					try (BufferedReader in = Files.newBufferedReader(FILE)) {
						read.load(in);
					} catch (IOException e) {
						LOGGER.warn("{} could not be read; every mend stays on", FILE.getFileName(), e);
					}
				} else {
					write();
				}
				properties = read;
			}
			return properties;
		}
	}

	private static void write() {
		try {
			Files.createDirectories(FILE.getParent());
			try (BufferedWriter out = Files.newBufferedWriter(FILE)) {
				out.write("# Mistinn: vanilla faults the mod mends, by Mojira report (https://bugs.mojang.com/browse/<report>).\n");
				out.write("# Set one to false to keep vanilla's own behaviour.\n");
				for (String report : ALL) {
					out.write(report + "=true\n");
				}
			}
		} catch (IOException e) {
			LOGGER.warn("{} could not be written; every mend stays on", FILE.getFileName(), e);
		}
	}
}
