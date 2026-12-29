package life.shizune.mistinn.comrade;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Everything those who come along ever say: who says it, and how long it stands there to be read. The words are in the
 * language files, and what is here is the same for every language: it is measured by the one that takes longest to read.
 */
public final class ComradeLines {
	private static final String FROM = "/data/mistinn/talk/comrades.lines";
	private static final Map<String, List<Line>> ALL = read();

	/** One of them: by whom, what it is called in the language files, for how many ticks, and whether it is only news once. */
	public record Line(ComradeWho who, String key, int ticks, boolean once) {
	}

	private ComradeLines() {
	}

	private static Map<String, List<Line>> read() {
		Map<String, List<Line>> all = new LinkedHashMap<>();
		try (InputStream in = ComradeLines.class.getResourceAsStream(FROM)) {
			if (in == null) {
				throw new IllegalStateException("no lines at " + FROM);
			}
			for (String row : new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8)).lines().toList()) {
				if (row.isBlank() || row.startsWith("#")) {
					continue;
				}
				String[] word = row.trim().split(" ");
				List<Line> lines = new ArrayList<>();
				for (int i = 1; i < word.length; i++) {
					String[] each = word[i].split(":");
					boolean once = each[1].endsWith("!");
					int ticks = Integer.parseInt(once ? each[1].substring(0, each[1].length() - 1) : each[1]);
					lines.add(new Line(ComradeWho.valueOf(each[0].toUpperCase(Locale.ROOT)), "talk.mistinn.comrade." + word[0] + "." + (i - 1), ticks, once));
				}
				all.put(word[0], List.copyOf(lines));
			}
		} catch (IOException e) {
			throw new IllegalStateException("lines unreadable at " + FROM, e);
		}
		return all;
	}

	/** What goes by this name, in the order it is said or taken turns with: nothing if there is no such thing. */
	public static List<Line> of(final String name) {
		return ALL.getOrDefault(name, List.of());
	}

	/** What this one has to say to this. */
	public static List<Line> of(final ComradeWord word, final ComradeWho who) {
		return of(word.id + "." + who.id);
	}

	/** The names of all that begin so, in the order they stand in. */
	public static List<String> named(final String begins) {
		return ALL.keySet().stream().filter(name -> name.startsWith(begins)).toList();
	}
}
