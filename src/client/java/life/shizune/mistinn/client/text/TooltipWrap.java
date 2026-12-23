package life.shizune.mistinn.client.text;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;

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
		if (lines.stream().allMatch(line -> whole(font, line, wide))) {
			return lines;
		}
		List<Component> out = at(font, lines, wide);
		for (int tried = wide + 40; out.size() * ROW > height - FRAME && tried <= most; tried += 40) {
			out = at(font, lines, tried);
		}
		return out;
	}

	/** Whether a line is drawn as it is: short enough, and not broken by hand (the game draws such a break as a box). */
	private static boolean whole(final Font font, final Component line, final int wide) {
		return font.width(line) <= wide && line.getString().indexOf('\n') < 0;
	}

	private static List<Component> at(final Font font, final List<Component> lines, final int wide) {
		List<Component> out = new ArrayList<>();
		for (Component line : lines) {
			if (whole(font, line, wide)) {
				out.add(line);
			} else {
				out.addAll(LineBreak.wrap(font, line, wide));
			}
		}
		return out;
	}
}
