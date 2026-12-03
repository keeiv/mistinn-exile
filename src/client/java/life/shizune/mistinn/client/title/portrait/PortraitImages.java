package life.shizune.mistinn.client.title.portrait;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import life.shizune.mistinn.Mistinn;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

/**
 * The portraits as textures: each read once from the folder, a picture taller than the window made smaller with an
 * average over each new pixel's area (so a large painting stays smooth rather than broken into sharp specks), and kept
 * until the window changes much or the picture is taken out. A picture brought down in size, or drawn smaller than it
 * is, is sampled smoothly; a small picture drawn at its size or larger keeps its pixels sharp, as pixel art wants.
 */
public final class PortraitImages {
	/** The fewest rows a picture is brought down to, however small the window. */
	private static final int MIN_ROWS = 256;
	private static final long RECHECK_NANOS = 1_000_000_000L;
	private static final Map<String, Entry> CACHE = new HashMap<>();
	/** Files that could not be read, by when they were last changed, so a file put right is read again. */
	private static final Map<String, Long> BROKEN = new HashMap<>();
	/** When each file was last changed, and when that was last looked at. */
	private static final Map<String, long[]> STAMPS = new HashMap<>();

	private PortraitImages() {
	}

	/** A picture's size and whether any of it is see-through. */
	public record Shape(int width, int height, boolean seeThrough) {
	}

	/** A picture as drawn: its texture and its size in that texture. */
	public record Image(Identifier texture, int width, int height) {
	}

	private record Entry(Identifier id, Texture texture, int width, int height, int rowsFor, boolean shrunk, long modified) {
	}

	/** A texture whose sampling can be made smooth or sharp. */
	private static final class Texture extends DynamicTexture {
		private boolean smooth;

		Texture(final String name, final NativeImage image) {
			super(() -> name, image);
		}

		void smooth(final boolean on) {
			if (on != this.smooth) {
				this.smooth = on;
				this.sampler = RenderSystem.getSamplerCache().getClampToEdge(on ? FilterMode.LINEAR : FilterMode.NEAREST);
			}
		}
	}

	/** Reads a picture's size and looks for see-through pixels (every pixel, or a fine sample of a large picture). */
	static Shape shape(final Path path) throws IOException {
		try (InputStream in = Files.newInputStream(path); NativeImage image = NativeImage.read(in)) {
			int w = image.getWidth();
			int h = image.getHeight();
			int step = Math.max(1, (int) Math.sqrt((double) w * h / 1_000_000.0));
			boolean seeThrough = false;
			for (int y = 0; y < h && !seeThrough; y += step) {
				for (int x = 0; x < w; x += step) {
					if ((image.getPixel(x, y) >>> 24) < 255) {
						seeThrough = true;
						break;
					}
				}
			}
			return new Shape(w, h, seeThrough);
		}
	}

	/**
	 * The picture ready to draw, made for the window as it is now, or null when it cannot be read; drawn this many
	 * screen pixels tall, its sampling is set to suit.
	 */
	public static @Nullable Image get(final String file, final float drawnPixels) {
		long modified = modified(file);
		Long broken = BROKEN.get(file);
		if (broken != null && broken == modified) {
			return null;
		}
		int rows = Math.max(MIN_ROWS, Minecraft.getInstance().getWindow().getHeight());
		Entry entry = CACHE.get(file);
		if (entry != null && (Math.abs(entry.rowsFor() - rows) > rows / 4 || entry.modified() != modified)) {
			release(file);
			entry = null;
		}
		if (entry == null) {
			entry = load(file, rows, modified);
			if (entry == null) {
				BROKEN.put(file, modified);
				return null;
			}
			BROKEN.remove(file);
			CACHE.put(file, entry);
		}
		entry.texture().smooth(entry.shrunk() || drawnPixels < entry.height() * 0.98F);
		return new Image(entry.id(), entry.width(), entry.height());
	}

	/** When the file was last changed (-1 when it cannot be seen), looked at no more than once a second. */
	private static long modified(final String file) {
		long now = System.nanoTime();
		long[] stamp = STAMPS.get(file);
		if (stamp == null || now - stamp[1] > RECHECK_NANOS) {
			long changed;
			try {
				changed = Files.getLastModifiedTime(Portraits.folder().resolve(file)).toMillis();
			} catch (IOException e) {
				changed = -1L;
			}
			stamp = new long[] {changed, now};
			STAMPS.put(file, stamp);
		}
		return stamp[0];
	}

	private static @Nullable Entry load(final String file, final int rows, final long modified) {
		Path path = Portraits.folder().resolve(file);
		try (InputStream in = Files.newInputStream(path)) {
			NativeImage image = NativeImage.read(in);
			if (image.getWidth() > Portraits.MAX_SIDE || image.getHeight() > Portraits.MAX_SIDE) {
				image.close();
				return null;
			}
			boolean shrunk = image.getHeight() > rows;
			if (shrunk) {
				NativeImage smaller = shrink(image, Math.max(1, Math.round(image.getWidth() * (rows / (float) image.getHeight()))), rows);
				image.close();
				image = smaller;
			}
			String safe = Integer.toHexString(file.hashCode()) + "_" + file.length();
			Identifier id = Mistinn.id("portrait/" + safe.toLowerCase(Locale.ROOT));
			Texture texture = new Texture("mistinn portrait " + file, image);
			Minecraft.getInstance().getTextureManager().register(id, texture);
			return new Entry(id, texture, image.getWidth(), image.getHeight(), rows, shrunk, modified);
		} catch (IOException | RuntimeException e) {
			Mistinn.LOGGER.warn("Could not read the portrait {}", file, e);
			return null;
		}
	}

	/**
	 * A smaller copy, each new pixel the average of the old pixels under it, weighted by how much of each it covers and
	 * by their opacity (so the colour round a see-through edge does not turn dark).
	 */
	public static NativeImage shrink(final NativeImage from, final int toW, final int toH) {
		int w = from.getWidth();
		int h = from.getHeight();
		int[] pixels = from.getPixels();
		NativeImage out = new NativeImage(toW, toH, false);
		double sx = w / (double) toW;
		double sy = h / (double) toH;
		for (int ty = 0; ty < toH; ty++) {
			double y0 = ty * sy;
			double y1 = y0 + sy;
			for (int tx = 0; tx < toW; tx++) {
				double x0 = tx * sx;
				double x1 = x0 + sx;
				double a = 0;
				double r = 0;
				double g = 0;
				double b = 0;
				double area = 0;
				for (int y = (int) y0; y < Math.min(h, Math.ceil(y1)); y++) {
					double wy = Math.min(y + 1, y1) - Math.max(y, y0);
					for (int x = (int) x0; x < Math.min(w, Math.ceil(x1)); x++) {
						double cover = wy * (Math.min(x + 1, x1) - Math.max(x, x0));
						int p = pixels[y * w + x];
						double alpha = (p >>> 24) / 255.0 * cover;
						a += alpha;
						r += (p >> 16 & 0xFF) * alpha;
						g += (p >> 8 & 0xFF) * alpha;
						b += (p & 0xFF) * alpha;
						area += cover;
					}
				}
				int argb = 0;
				if (a > 0) {
					argb = (int) Math.round(a / area * 255.0) << 24 | (int) Math.round(r / a) << 16 | (int) Math.round(g / a) << 8 | (int) Math.round(b / a);
				}
				out.setPixel(tx, ty, argb);
			}
		}
		return out;
	}

	/** Lets go of a picture's texture, when it is taken out or the window has changed. */
	public static void release(final String file) {
		Entry entry = CACHE.remove(file);
		BROKEN.remove(file);
		STAMPS.remove(file);
		if (entry != null) {
			Minecraft.getInstance().getTextureManager().release(entry.id());
		}
	}
}
