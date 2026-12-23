package life.shizune.mistinn.test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.util.FormattedCharSequence;
import org.joml.Matrix3x2fc;
import org.joml.Vector2f;

/**
 * Notes words drawn where they cannot be read: past the edge of the screen, cut off at the side of what they are drawn in, or
 * over other words. It looks on at any run made with {@code -PtextSpills=<language>}, which puts the game in that language
 * whatever the test asks for, and writes what it saw to text-spills-&lt;language&gt;.txt in the run's folder.
 */
public final class TextSpill {
	/** The language the run is made in, or null when nothing is looked for. */
	public static final String LANGUAGE = System.getProperty("mistinn.textspills");
	/** How far, in the screen's own pixels, words may touch or stick out before it counts. */
	private static final float SLACK = 3.0F;
	/** The height of a line's letters, without the gap under them. */
	private static final float LETTERS = 8.0F;
	/** How see-through words may be and still be there to read, and how solid a panel must be to hide what is under it. */
	private static final int FAINT = 40;
	private static final int SOLID = 0xB0;
	/** What a line looks like when nobody has given it words: the key itself. */
	private static final java.util.regex.Pattern KEY = java.util.regex.Pattern.compile("(^|\\s)[a-z_]+(\\.[a-z0-9_]+){2,}(\\s|$)");

	private record Line(String text, float left, float top, float right, float bottom) {
	}

	private static final List<Line> LAYER = new ArrayList<>();
	private static final Map<String, String> SEEN = new TreeMap<>();

	private TextSpill() {
	}

	/** A new frame, or a layer over the last one: what is drawn there may cover what is under it. */
	public static void layer() {
		LAYER.clear();
	}

	/** A panel drawn over what came before it: the words it hides are not there to be drawn over any more. */
	public static void covered(final Matrix3x2fc pose, final int x0, final int y0, final int x1, final int y1, final int color) {
		if ((color >>> 24) < SOLID || LAYER.isEmpty()) {
			return;
		}
		Vector2f from = pose.transformPosition(Math.min(x0, x1), Math.min(y0, y1), new Vector2f());
		Vector2f to = pose.transformPosition(Math.max(x0, x1), Math.max(y0, y1), new Vector2f());
		LAYER.removeIf(line -> line.top >= from.y - SLACK && line.bottom <= to.y + SLACK && line.left < to.x && line.right > from.x);
	}

	public static void drawn(final Font font, final FormattedCharSequence text, final Matrix3x2fc pose, final int x, final int y, final int color,
		final ScreenRectangle scissor) {
		if ((color >>> 24) < FAINT) {
			return;
		}
		StringBuilder words = new StringBuilder();
		text.accept((index, style, letter) -> {
			words.appendCodePoint(letter);
			return true;
		});
		if (words.toString().isBlank()) {
			return;
		}
		Vector2f from = pose.transformPosition(x, y, new Vector2f());
		Vector2f to = pose.transformPosition(x + font.width(text), y + LETTERS, new Vector2f());
		Line line = new Line(words.toString(), Math.min(from.x, to.x), Math.min(from.y, to.y), Math.max(from.x, to.x), Math.max(from.y, to.y));
		Minecraft mc = Minecraft.getInstance();
		if (KEY.matcher(line.text).find()) {
			note(mc, "raw", line, "");
		}
		if (scissor != null) {
			if (line.bottom < scissor.top() + SLACK || line.top > scissor.bottom() - SLACK || line.right < scissor.left() || line.left > scissor.right()) {
				return;
			}
			if (line.left < scissor.left() - SLACK || line.right > scissor.right() + SLACK) {
				note(mc, "cut", line, "");
			}
		} else if (line.left < -SLACK || line.right > mc.getWindow().getGuiScaledWidth() + SLACK
			|| line.text.length() > SLACK && (line.top < -SLACK || line.bottom > mc.getWindow().getGuiScaledHeight() + SLACK)) {
			note(mc, "off", line, "");
		}
		for (Line other : LAYER) {
			if (!other.text.equals(line.text) && Math.min(other.right, line.right) - Math.max(other.left, line.left) > SLACK
				&& Math.min(other.bottom, line.bottom) - Math.max(other.top, line.top) > SLACK) {
				note(mc, "over", line, other.text);
			}
		}
		LAYER.add(line);
	}

	private static void note(final Minecraft mc, final String how, final Line line, final String other) {
		if (sliding()) {
			return;
		}
		Screen screen = mc.gui.screen();
		String where = screen == null ? "hud" : screen.getClass().getSimpleName();
		String key = where + "\t" + how + "\t" + plain(line.text) + (other.isEmpty() ? "" : "\t| " + plain(other));
		if (SEEN.putIfAbsent(key, "%.0f,%.0f to %.0f,%.0f".formatted(line.left, line.top, line.right, line.bottom)) == null) {
			write();
		}
	}

	/** The game's own notices slide in from past the edge; they are not cut off, only on their way. */
	private static boolean sliding() {
		return StackWalker.getInstance().walk(frames -> frames.anyMatch(frame -> frame.getClassName().contains("components.toasts")));
	}

	/** Without its numbers, so that a count going down is one finding and not a hundred. */
	private static String plain(final String text) {
		return text.replaceAll("[0-9]+", "#");
	}

	private static void write() {
		List<String> lines = new ArrayList<>();
		SEEN.forEach((key, at) -> lines.add(key + "\t" + at));
		try {
			Files.write(Path.of("text-spills-" + LANGUAGE + ".txt"), lines, StandardCharsets.UTF_8);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}
}
