package life.shizune.mistinn.client.title.portrait;

import life.shizune.mistinn.client.ClientSettings;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

/**
 * One picture of the hunter for the title screen, and how it stands there: where its feet are (the middle of its bottom
 * edge, as a share of the screen's width and height), how tall it is (a share of the screen's height; its width follows
 * the picture's own shape, never stretched), whether it faces the other way, and the line it says in the voice box.
 * The station's own hunter is the one with no file: it stands where the scene was painted with it and cannot be moved.
 *
 * <p>Each picture's layout is kept in the client settings under its file's name, so a picture brought back after being
 * taken out stands where it stood.
 */
public final class Portrait {
	/** Where a newly brought picture stands, about where the station's hunter does: left of the terminal, feet on the deck. */
	static final float START_X = 0.3F;
	static final float START_Y = 0.98F;
	static final float START_HEIGHT = 0.78F;
	/** How small and how large a picture may be drawn, as a share of the screen's height. */
	public static final float MIN_HEIGHT = 0.2F;
	public static final float MAX_HEIGHT = 1.6F;
	/** The longest line kept for the voice box. */
	public static final int MAX_LINE = 120;

	private final @Nullable String file;
	private float x;
	private float y;
	private float height;
	private boolean flip;
	private String line;

	private Portrait(final @Nullable String file) {
		this.file = file;
		this.x = number(key("x"), START_X, 0.0F, 1.0F);
		this.y = number(key("y"), START_Y, 0.0F, 1.2F);
		this.height = number(key("height"), START_HEIGHT, MIN_HEIGHT, MAX_HEIGHT);
		this.flip = "true".equals(ClientSettings.get(key("flip")));
		String said = ClientSettings.get(key("line"));
		this.line = said == null ? "" : said;
	}

	/** The station's own hunter. */
	public static Portrait station() {
		return new Portrait(null);
	}

	/** A picture in the portraits folder, by its file's name, with its layout as last kept. */
	public static Portrait of(final String file) {
		return new Portrait(file);
	}

	private String key(final String what) {
		return "portrait." + (this.file == null ? "station" : this.file) + "." + what;
	}

	private static float number(final String key, final float fallback, final float min, final float max) {
		String text = ClientSettings.get(key);
		if (text == null) {
			return fallback;
		}
		try {
			float value = Float.parseFloat(text);
			return Float.isFinite(value) ? Mth.clamp(value, min, max) : fallback;
		} catch (NumberFormatException e) {
			return fallback;
		}
	}

	/** Keeps this picture's layout and line. */
	public void save() {
		if (this.file != null) {
			ClientSettings.put(key("x"), Float.toString(this.x));
			ClientSettings.put(key("y"), Float.toString(this.y));
			ClientSettings.put(key("height"), Float.toString(this.height));
			ClientSettings.put(key("flip"), Boolean.toString(this.flip));
		}
		ClientSettings.put(key("line"), this.line.isBlank() ? null : this.line);
	}

	/** Puts the picture back where a new one stands, the way it was drawn, its line kept. */
	public void resetLayout() {
		this.x = START_X;
		this.y = START_Y;
		this.height = START_HEIGHT;
		this.flip = false;
	}

	/** The picture's file in the portraits folder, or null for the station's own hunter. */
	public @Nullable String file() {
		return this.file;
	}

	public boolean isStation() {
		return this.file == null;
	}

	public float x() {
		return this.x;
	}

	public float y() {
		return this.y;
	}

	public float height() {
		return this.height;
	}

	public boolean flip() {
		return this.flip;
	}

	/** The line it says, or empty for the day's line. */
	public String line() {
		return this.line;
	}

	public void moveTo(final float x, final float y) {
		this.x = Mth.clamp(x, 0.0F, 1.0F);
		this.y = Mth.clamp(y, 0.0F, 1.2F);
	}

	public void setHeight(final float height) {
		this.height = Mth.clamp(height, MIN_HEIGHT, MAX_HEIGHT);
	}

	public void setFlip(final boolean flip) {
		this.flip = flip;
	}

	public void setLine(final String line) {
		String one = line.replace('\n', ' ').replace('\r', ' ').strip();
		this.line = one.length() > MAX_LINE ? one.substring(0, MAX_LINE) : one;
	}

	/** Forgets everything kept for this picture, when its file is taken out. */
	void forget() {
		for (String what : new String[] {"x", "y", "height", "flip", "line"}) {
			ClientSettings.put(key(what), null);
		}
	}
}
