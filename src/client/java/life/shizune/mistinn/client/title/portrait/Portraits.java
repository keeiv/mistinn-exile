package life.shizune.mistinn.client.title.portrait;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.client.ClientSettings;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import org.jspecify.annotations.Nullable;

/**
 * The hunter's own pictures for the title screen: transparent PNGs kept in {@code config/mistinn/portraits}, brought in
 * by dropping them on the portrait screen or by putting them in the folder. Also the choices that are not one picture's:
 * which picture stands there (or a different one each visit), whether the scene's light falls on it, how much the scene
 * moves with the pointer, and whether the hunter breathes.
 */
public final class Portraits {
	/** The largest file and the largest side accepted, so a stray photo does not fill the memory. */
	static final long MAX_BYTES = 32L * 1024 * 1024;
	public static final int MAX_SIDE = 4096;
	private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'};
	private static final String CHOICE = "portrait.choice";
	private static final String ROTATE = "portrait.rotate";
	private static final String TURN = "portrait.turn";
	private static final String LIGHT = "portrait.light";
	private static final String BREATHE = "portrait.breathe";
	private static final String PARALLAX = "portrait.parallax";
	/** How much the scene moves with the pointer at most, as a share of the painted amount. */
	public static final float MAX_PARALLAX = 2.0F;

	private Portraits() {
	}

	/** How the title screen picks its picture. */
	public enum Rotation {
		/** Always the chosen one. */
		FIXED,
		/** Each picture in the folder in turn, one per visit. */
		IN_TURN,
		/** Any picture in the folder, a different one each visit where there are two or more. */
		SHUFFLE;

		public String key() {
			return "portrait.mistinn.rotate." + name().toLowerCase(Locale.ROOT);
		}
	}

	/** What happened to one file brought in. */
	public enum Brought {
		/** Brought in, with see-through parts. */
		OK,
		/** Brought in, but nothing in it is see-through: it will stand as a box. */
		OPAQUE,
		/** Not a PNG. */
		NOT_PNG,
		/** Larger than the game takes. */
		TOO_LARGE,
		/** It could not be read or copied. */
		FAILED;

		public String key() {
			return "portrait.mistinn.brought." + name().toLowerCase(Locale.ROOT);
		}

		public boolean in() {
			return this == OK || this == OPAQUE;
		}
	}

	/** The folder the pictures are kept in; made when first asked for. */
	public static Path folder() {
		Path folder = FabricLoader.getInstance().getConfigDir().resolve("mistinn").resolve("portraits");
		try {
			Files.createDirectories(folder);
		} catch (IOException e) {
			Mistinn.LOGGER.warn("Could not make the portraits folder", e);
		}
		return folder;
	}

	/** The pictures in the folder, by file name, in name order. */
	public static List<String> files() {
		List<String> names = new ArrayList<>();
		try (DirectoryStream<Path> stream = Files.newDirectoryStream(folder(), "*.{png,PNG}")) {
			for (Path path : stream) {
				if (Files.isRegularFile(path)) {
					names.add(path.getFileName().toString());
				}
			}
		} catch (IOException e) {
			Mistinn.LOGGER.warn("Could not list the portraits", e);
		}
		names.sort(String.CASE_INSENSITIVE_ORDER);
		return names;
	}

	/** Copies a picture into the folder under a name of its own, and says how it went and, if it went in, its name. */
	public static Result bring(final Path from) {
		try {
			if (!Files.isRegularFile(from)) {
				return new Result(Brought.FAILED, null);
			}
			if (Files.size(from) > MAX_BYTES) {
				return new Result(Brought.TOO_LARGE, null);
			}
			byte[] head = new byte[PNG.length];
			try (InputStream in = Files.newInputStream(from)) {
				if (in.readNBytes(head, 0, head.length) != head.length || !java.util.Arrays.equals(head, PNG)) {
					return new Result(Brought.NOT_PNG, null);
				}
			}
			PortraitImages.Shape shape = PortraitImages.shape(from);
			if (shape.width() > MAX_SIDE || shape.height() > MAX_SIDE) {
				return new Result(Brought.TOO_LARGE, null);
			}
			String name = freeName(from.getFileName().toString());
			Files.copy(from, folder().resolve(name));
			return new Result(shape.seeThrough() ? Brought.OK : Brought.OPAQUE, name);
		} catch (IOException | RuntimeException e) {
			Mistinn.LOGGER.warn("Could not bring in the portrait {}", from, e);
			return new Result(Brought.FAILED, null);
		}
	}

	/** What bringing one file in came to, and the name it was kept under. */
	public record Result(Brought brought, @Nullable String name) {
	}

	/** A name for the file that is safe on every system and not taken yet. */
	static String freeName(final String given) {
		String stem = given.toLowerCase(Locale.ROOT).endsWith(".png") ? given.substring(0, given.length() - 4) : given;
		StringBuilder safe = new StringBuilder();
		stem.codePoints().forEach(c -> safe.appendCodePoint(Character.isLetterOrDigit(c) || c == '-' || c == '_' ? c : '_'));
		String base = safe.isEmpty() ? "hunter" : safe.length() > 48 ? safe.substring(0, 48) : safe.toString();
		Path folder = folder();
		String name = base + ".png";
		for (int n = 2; Files.exists(folder.resolve(name)); n++) {
			name = base + "-" + n + ".png";
		}
		return name;
	}

	/** Takes a picture out of the folder and forgets its layout; the choice falls back to the station's hunter. */
	public static void remove(final String file) {
		try {
			Files.deleteIfExists(folder().resolve(file));
		} catch (IOException e) {
			Mistinn.LOGGER.warn("Could not take out the portrait {}", file, e);
		}
		Portrait.of(file).forget();
		PortraitImages.release(file);
		if (file.equals(ClientSettings.get(CHOICE))) {
			ClientSettings.put(CHOICE, null);
		}
	}

	/** The chosen picture: the station's hunter unless one in the folder was chosen and is still there. */
	public static Portrait chosen() {
		String file = ClientSettings.get(CHOICE);
		return file != null && files().contains(file) ? Portrait.of(file) : Portrait.station();
	}

	/** Chooses a picture to stand there, or the station's hunter for null. */
	public static void choose(final @Nullable String file) {
		ClientSettings.put(CHOICE, file);
	}

	/** The picture for one visit to the title screen, taking the next turn when they rotate. */
	public static Portrait forVisit() {
		List<String> files = files();
		Rotation rotation = rotation();
		if (rotation == Rotation.FIXED || files.isEmpty()) {
			return chosen();
		}
		int last = Mth.clamp(integer(ClientSettings.get(TURN), -1), -1, files.size() - 1);
		int next;
		if (rotation == Rotation.IN_TURN) {
			next = (last + 1) % files.size();
		} else {
			next = RandomSource.create().nextInt(files.size());
			if (files.size() > 1 && next == last) {
				next = (next + 1) % files.size();
			}
		}
		ClientSettings.put(TURN, Integer.toString(next));
		return Portrait.of(files.get(next));
	}

	private static int integer(final @Nullable String text, final int fallback) {
		try {
			return text == null ? fallback : Integer.parseInt(text);
		} catch (NumberFormatException e) {
			return fallback;
		}
	}

	public static Rotation rotation() {
		String text = ClientSettings.get(ROTATE);
		for (Rotation rotation : Rotation.values()) {
			if (rotation.name().equals(text)) {
				return rotation;
			}
		}
		return Rotation.FIXED;
	}

	public static void setRotation(final Rotation rotation) {
		ClientSettings.put(ROTATE, rotation == Rotation.FIXED ? null : rotation.name());
	}

	/** Whether the scene's light, warm or cold, falls on the hunter's own picture too. */
	public static boolean light() {
		return ClientSettings.on(LIGHT);
	}

	public static void setLight(final boolean on) {
		ClientSettings.set(LIGHT, on);
	}

	/** Whether the hunter breathes: a slow rise and fall, hardly seen. */
	public static boolean breathe() {
		return ClientSettings.on(BREATHE);
	}

	public static void setBreathe(final boolean on) {
		ClientSettings.set(BREATHE, on);
	}

	/** How much the scene moves with the pointer, from still (0) to twice the painted amount; 1 unless set. */
	public static float parallax() {
		try {
			String text = ClientSettings.get(PARALLAX);
			float value = text == null ? 1.0F : Float.parseFloat(text);
			return Float.isFinite(value) ? Mth.clamp(value, 0.0F, MAX_PARALLAX) : 1.0F;
		} catch (NumberFormatException e) {
			return 1.0F;
		}
	}

	public static void setParallax(final float amount) {
		float value = Mth.clamp(amount, 0.0F, MAX_PARALLAX);
		ClientSettings.put(PARALLAX, Math.abs(value - 1.0F) < 0.01F ? null : Float.toString(value));
	}

	/** Back to the station's own hunter, standing alone: no picture chosen, none taking turns. The files stay. */
	public static void restoreStation() {
		choose(null);
		setRotation(Rotation.FIXED);
	}
}
