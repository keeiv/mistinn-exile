package life.shizune.mistinn.client.text;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;

/**
 * Wrapping that keeps the rules of Chinese typesetting: a closing mark (。，、」 and the like) never begins a line, and an
 * opening one (「 and the like) never ends one. Where the game's own wrapping would break there, the line ends a
 * character earlier and the rest is wrapped again from there.
 */
public final class LineBreak {
	/** The marks that close or follow what is before them, none of which may begin a line. */
	private static final String NO_START = "。，、．：；！？」』）〕】〉》…‥～.,:;!?)]}%ぁぃぅぇぉっゃゅょァィゥェォッャュョー々";
	/** The marks that open what comes after them, none of which may end a line. */
	private static final String NO_END = "「『（〔【〈《([{";

	private LineBreak() {
	}

	/** Whether a line beginning with {@code c} would break the rule. */
	public static boolean closing(final char c) {
		return NO_START.indexOf(c) >= 0;
	}

	private static boolean latin(final char c) {
		return c < 0x250 && Character.isLetterOrDigit(c);
	}

	/** {@code text} wrapped to {@code width}: each line is a piece of the text, in order, with only spaces between them. */
	public static List<String> lines(final Font font, final String text, final int width) {
		List<String> rows = new ArrayList<>();
		int from = 0;
		while (from < text.length()) {
			while (!rows.isEmpty() && from < text.length() && text.charAt(from) == ' ') {
				from++;
			}
			if (from >= text.length()) {
				break;
			}
			String rest = text.substring(from);
			int[] end = {-1};
			font.getSplitter().splitLines(rest, width, Style.EMPTY, false, (style, start, stop) -> {
				if (end[0] < 0) {
					end[0] = stop;
				}
			});
			int cut = end[0] < 0 ? rest.length() : Math.max(1, end[0]);
			int next = cut;
			while (next < rest.length() && rest.charAt(next) == ' ') {
				next++;
			}
			if (next < rest.length() && next == cut && closing(rest.charAt(next)) && cut > 1) {
				// the next line would begin with a mark: the last character that is not one comes down with it
				int back = cut - 1;
				while (back > 1 && closing(rest.charAt(back))) {
					back--;
				}
				// a word or a number comes down whole, unless it is all the line there is
				int word = back;
				while (word > 0 && latin(rest.charAt(word)) && latin(rest.charAt(word - 1))) {
					word--;
				}
				cut = word > 0 ? word : back;
			}
			// nor may this line end on an opening mark
			while (cut > 1 && cut < rest.length() && NO_END.indexOf(rest.charAt(cut - 1)) >= 0) {
				cut--;
			}
			rows.add(rest.substring(0, cut));
			from += cut;
		}
		return rows;
	}

	/** The same for styled text, each piece in its own colours; a line already broken by hand stays broken there. */
	public static List<Component> wrap(final Font font, final FormattedText text, final int width) {
		StringBuilder whole = new StringBuilder();
		List<Style> styles = new ArrayList<>();
		text.visit((style, part) -> {
			whole.append(part);
			for (int i = 0; i < part.length(); i++) {
				styles.add(style);
			}
			return Optional.empty();
		}, Style.EMPTY);
		List<Component> rows = new ArrayList<>();
		int start = 0;
		for (String paragraph : whole.toString().split("\n", -1)) {
			int from = start;
			if (paragraph.isEmpty()) {
				rows.add(Component.empty());
			}
			for (String row : lines(font, paragraph, width)) {
				// only spaces are ever left out between one row and the next
				from = whole.indexOf(row, from);
				rows.add(styled(row, styles.subList(from, from + row.length())));
				from += row.length();
			}
			start += paragraph.length() + 1;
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

	/** Whether any of these lines, wrapped the game's own way, begins or ends on a mark it may not. */
	public static boolean wrong(final List<FormattedCharSequence> rows) {
		for (int i = 0; i < rows.size(); i++) {
			int[] ends = {-1, -1};
			rows.get(i).accept((position, style, codepoint) -> {
				ends[0] = ends[0] < 0 ? codepoint : ends[0];
				ends[1] = codepoint;
				return true;
			});
			if (i > 0 && ends[0] >= 0 && NO_START.indexOf(ends[0]) >= 0 || i < rows.size() - 1 && ends[1] >= 0 && NO_END.indexOf(ends[1]) >= 0) {
				return true;
			}
		}
		return false;
	}

	/** The same, ready to draw (the text's own styling is not kept: for plain lines). */
	public static List<FormattedCharSequence> split(final Font font, final Component text, final int width) {
		List<FormattedCharSequence> out = new ArrayList<>();
		for (String row : lines(font, text.getString(), width)) {
			out.add(Component.literal(row).getVisualOrderText());
		}
		return out;
	}
}
