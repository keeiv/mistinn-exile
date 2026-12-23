package life.shizune.mistinn.client.text;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

/**
 * A tooltip's long lines broken over several, each piece in its own colours: the game draws every line of an item's
 * tooltip whole, however long, and what an item is for would run off the side of the window.
 */
public final class TooltipWrap {
	/** The widest a line may be in a window with room for it. */
	private static final int WIDEST = 240;
	private static final int NARROWEST = 150;
	/** What the frame and the game's own margin take at the sides and at the top and bottom. */
	private static final int FRAME = 20;
	private static final int ROW = 10;

	private TooltipWrap() {
	}

	/** The lines as they fit a window: no wider than half of it, unless they would then be taller than it is. */
	public static List<Component> fit(final Font font, final List<Component> lines, final int width, final int height) {
		int most = Math.max(NARROWEST, width - FRAME);
		int wide = Math.min(most, Math.clamp(width / 2, NARROWEST, WIDEST));
		if (lines.stream().allMatch(line -> font.width(line) <= wide)) {
			return lines;
		}
		List<Component> out = at(font, lines, wide);
		for (int tried = wide + 40; out.size() * ROW > height - FRAME && tried <= most; tried += 40) {
			out = at(font, lines, tried);
		}
		return out;
	}

	private static List<Component> at(final Font font, final List<Component> lines, final int wide) {
		List<Component> out = new ArrayList<>();
		for (Component line : lines) {
			if (font.width(line) <= wide) {
				out.add(line);
			} else {
				out.addAll(broken(font, line, wide));
			}
		}
		return out;
	}

	private static List<Component> broken(final Font font, final Component line, final int wide) {
		StringBuilder whole = new StringBuilder();
		List<Style> styles = new ArrayList<>();
		line.visit((style, part) -> {
			whole.append(part);
			for (int i = 0; i < part.length(); i++) {
				styles.add(style);
			}
			return Optional.empty();
		}, Style.EMPTY);
		List<Component> rows = new ArrayList<>();
		int from = 0;
		for (String row : LineBreak.lines(font, whole.toString(), wide)) {
			// only spaces are ever left out between one row and the next
			from = whole.indexOf(row, from);
			rows.add(styled(row, styles.subList(from, from + row.length())));
			from += row.length();
		}
		return rows;
	}

	/** A row put together from its runs of one style. */
	private static Component styled(final String row, final List<Style> styles) {
		MutableComponent out = Component.empty();
		int start = 0;
		for (int i = 1; i <= row.length(); i++) {
			if (i == row.length() || !styles.get(i).equals(styles.get(start))) {
				out.append(Component.literal(row.substring(start, i)).withStyle(styles.get(start)));
				start = i;
			}
		}
		return out;
	}
}
