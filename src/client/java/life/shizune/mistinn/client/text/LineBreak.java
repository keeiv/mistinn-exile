package life.shizune.mistinn.client.text;

import it.unimi.dsi.fastutil.ints.Int2FloatFunction;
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
 * Wrapping by the rules of Chinese and Japanese typesetting. A line of characters may break between any two of them, so it
 * is filled to its width, where the game would break it early at whatever space stands beside a number. A closing mark
 * (。，、」 and the like) never begins a line, an opening one (「 and the like) never ends one, a word is not cut in two,
 * and a number stays with what it counts. A last line of a letter or two is given company from the one before it.
 */
public final class LineBreak {
	/** The marks that close or follow what is before them, none of which may begin a line. */
	private static final String NO_START = "。，、．：；！？」』）〕】〉》…‥～.,:;!?)]}%ぁぃぅぇぉっゃゅょァィゥェォッャュョー々";
	/** The marks that open what comes after them, none of which may end a line. */
	private static final String NO_END = "「『（〔【〈《([{";

	/** The fewest letters a last line is left with, where the one before it can spare some. */
	private static final int COMPANY = 4;

	private LineBreak() {
	}

	/** Whether a line beginning with {@code c} would break the rule. */
	public static boolean closing(final char c) {
		return NO_START.indexOf(c) >= 0;
	}

	/** Whether {@code c} is one of the characters a line may break beside: a Chinese character, kana, or their marks. */
	private static boolean character(final char c) {
		return c >= '\u2E80' && c <= '\u9FFF' || c >= '\uFF00' && c <= '\uFFEF' || c == '…' || c == '—';
	}

	/** Whether {@code text} is wrapped by these rules, and not the game's own: it has characters in it, and no old-style colour codes. */
	public static boolean ours(final String text) {
		return text.indexOf('§') < 0 && text.chars().anyMatch(c -> character((char) c));
	}

	/** Whether a line may end before the letter at {@code at}. */
	private static boolean breaks(final String text, final int at) {
		char before = text.charAt(at - 1);
		char after = text.charAt(at);
		if (Character.isLowSurrogate(after) || NO_END.indexOf(before) >= 0 || closing(after) || before == after && (before == '…' || before == '—')) {
			return false;
		}
		if (before == ' ' || after == ' ') {
			int last = at - 1;
			int next = at;
			while (last > 0 && text.charAt(last) == ' ') {
				last--;
			}
			while (next < text.length() - 1 && text.charAt(next) == ' ') {
				next++;
			}
			return !closing(text.charAt(next)) && !(Character.isDigit(text.charAt(last)) && character(text.charAt(next)));
		}
		return character(before) || character(after);
	}

	/** {@code text} wrapped to {@code width}: each line is a piece of the text, in order, with only spaces between them. */
	public static List<String> lines(final Font font, final String text, final int width) {
		return lines(text, width, i -> font.getSplitter().stringWidth(text.substring(i, i + 1)));
	}

	private static List<String> lines(final String text, final int width, final Int2FloatFunction wide) {
		List<String> rows = new ArrayList<>();
		int from = 0;
		int before = 0;
		int start = 0;
		while (from < text.length()) {
			before = start;
			start = from;
			int end = from;
			for (float taken = wide.get(from); end < text.length() && (end == from || taken <= width); taken += end < text.length() ? wide.get(end) : 0.0F) {
				end++;
			}
			int cut = end;
			if (end < text.length()) {
				while (cut > from && !breaks(text, cut)) {
					cut--;
				}
				// one long word, or nothing but marks: it is cut where it must be
				cut = cut <= from || text.substring(from, cut).isBlank() ? end : cut;
			}
			int last = cut;
			while (cut < text.length() && last > from + 1 && text.charAt(last - 1) == ' ') {
				last--;
			}
			rows.add(text.substring(from, last));
			from = cut;
			while (from < text.length() && text.charAt(from) == ' ') {
				from++;
			}
		}
		if (rows.size() > 1 && text.length() - start < COMPANY) {
			company(rows, text, before, start, width, wide);
		}
		return rows;
	}

	/** Moves the last break back, so that the last line is not a letter or two alone; the line before keeps the greater part of itself. */
	private static void company(final List<String> rows, final String text, final int before, final int start, final int width, final Int2FloatFunction wide) {
		int cut = text.length() - COMPANY;
		while (cut > before && !breaks(text, cut)) {
			cut--;
		}
		float taken = 0.0F;
		for (int i = cut; i < text.length(); i++) {
			taken += wide.get(i);
		}
		if (cut - before > (start - before) / 2 && taken <= width) {
			rows.set(rows.size() - 2, text.substring(before, cut).replaceAll(" +$", ""));
			rows.set(rows.size() - 1, text.substring(cut).replaceAll("^ +", ""));
		}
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
			int first = start;
			Int2FloatFunction wide = i -> letter(font, paragraph.substring(i, i + 1), styles.get(first + i));
			for (String row : lines(paragraph, width, wide)) {
				// only spaces are ever left out between one row and the next
				from = whole.indexOf(row, from);
				rows.add(styled(row, styles.subList(from, from + row.length())));
				from += row.length();
			}
			start += paragraph.length() + 1;
		}
		return rows;
	}

	private static float letter(final Font font, final String letter, final Style style) {
		// (most are plain, and need nothing made for them)
		return style.isBold() ? font.getSplitter().stringWidth(FormattedText.of(letter, style)) : font.getSplitter().stringWidth(letter);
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
