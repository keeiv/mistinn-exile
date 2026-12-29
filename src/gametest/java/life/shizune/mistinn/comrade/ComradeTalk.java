package life.shizune.mistinn.comrade;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import net.minecraft.server.level.ServerPlayer;

/** What those who come along say, asked of the one who decides it with a clock of the test's own. */
public final class ComradeTalk {
	private static final Pattern PLACE = Pattern.compile("%(\\d\\$)?s");

	private final ComradeBand band;
	private final ComradeVoice voice;
	private long now = 100000L;

	public ComradeTalk(final ComradeSpar spar) {
		this.band = spar.band;
		this.voice = new ComradeVoice(this.band);
	}

	/** So many ticks go by. */
	public void waits(final int ticks) {
		for (int i = 0; i < ticks; i++) {
			this.voice.tick(++this.now);
		}
	}

	public void says(final ComradeWord word) {
		this.voice.says(word, this.now);
	}

	public void comes() {
		this.voice.comes(this.now);
	}

	/** What has been said so far, by the names of it. */
	public List<String> said() {
		return this.voice.told.stream().map(line -> line.split(" ")[1].replace("talk.mistinn.comrade.", "")).toList();
	}

	/** And what has been said in the fight itself. */
	public static List<String> said(final ComradeSpar spar) {
		return spar.band.voice().told.stream().map(line -> line.split(" ")[1].replace("talk.mistinn.comrade.", "")).toList();
	}

	/** Lines that were said over one another without there being anything to say at once. */
	public static List<String> over(final ComradeSpar spar) {
		List<String> wrong = new ArrayList<>();
		long ends = 0L;
		String before = "";
		for (String each : spar.band.voice().told) {
			String[] part = each.split(" ");
			String word = part[1].replace("talk.mistinn.comrade.", "").split("\\.")[0];
			boolean now = Stream.of(ComradeWord.values()).anyMatch(one -> one.id.equals(word) && one.haste == ComradeWord.Haste.NOW);
			// whoever is up again has done with saying that they are down
			boolean up = before.equals("fell") && List.of("rises", "thanks", "helped").contains(word);
			if (Long.parseLong(part[0]) < ends && !now && !up) {
				wrong.add(each + " is said before " + ends);
			}
			ends = Long.parseLong(part[0]) + Long.parseLong(part[2]);
			before = word;
		}
		return wrong;
	}

	/** So many turns of one thing said by one of them. */
	public List<String> turns(final ComradeWord word, final ComradeWho who, final int count) {
		List<String> all = new ArrayList<>();
		String name = word.id + "." + who.id;
		for (int i = 0; i < count; i++) {
			ComradeLines.Line line = ComradeLog.turn(this.band.hunter(), name);
			all.add(line == null ? "nothing" : line.key());
			ComradeLog.counts(this.band.hunter(), name);
		}
		return all;
	}

	/** They were out with the hunter, and it was won or lost. */
	public static void went(final ServerPlayer hunter, final boolean won) {
		ComradeLog.ended(hunter, List.of(ComradeWho.CLARE, ComradeWho.MAREN), won);
	}

	/** Everything that is wrong with the lines as they are written: ones without words in a language, words nobody says, places for something that is not put there. */
	public static List<String> unwritten(final Map<String, Map<String, String>> languages) {
		List<String> wrong = new ArrayList<>();
		Set<String> keys = new HashSet<>();
		Set<String> names = new TreeSet<>(ComradeLines.named(""));
		for (String name : names) {
			for (ComradeLines.Line line : ComradeLines.of(name)) {
				String key = line.key();
				if (name.startsWith("home_")) {
					String[] part = name.split("_");
					key = "staff.mistinn." + ("c".equals(part[1]) ? "godfire_quest" : "godfire_hall") + ".dragon_" + part[2] + "_" + key.substring(key.lastIndexOf('.') + 1) + ".0";
				}
				keys.add(key);
				Set<Integer> places = new HashSet<>();
				for (Map.Entry<String, Map<String, String>> language : languages.entrySet()) {
					String words = language.getValue().get(key);
					if (words == null || words.isBlank()) {
						wrong.add(key + " has no words in " + language.getKey());
						continue;
					}
					Matcher found = PLACE.matcher(words);
					int count = 0;
					while (found.find()) {
						count++;
					}
					places.add(count);
				}
				if (places.size() > 1) {
					wrong.add(key + " has more put into it in one language than in another");
				}
			}
		}
		for (Map.Entry<String, Map<String, String>> language : languages.entrySet()) {
			for (String key : language.getValue().keySet()) {
				if (key.startsWith("talk.mistinn.comrade.") && !key.startsWith("talk.mistinn.comrade.part.") && !key.startsWith("talk.mistinn.comrade.arm.") && !keys.contains(key)) {
					wrong.add(key + " is written in " + language.getKey() + " and never said");
				}
			}
		}
		for (ComradeWord word : ComradeWord.values()) {
			if (Stream.of(ComradeWho.values()).noneMatch(who -> names.contains(word.id + "." + who.id))) {
				wrong.add("nobody has anything to say to " + word);
			}
			Stream.of(ComradeWho.values()).forEach(who -> names.remove(word.id + "." + who.id));
		}
		// and of what is left there is a time for each: as they come and go, between times, on the page they are asked on, in the village
		Set<String> about = new HashSet<>();
		for (String of : List.of("a", "c", "m", "ac", "am", "cm", "acm")) {
			about.addAll(List.of("come_" + of + "_first", "come_" + of + "_again", "dark_" + of, "won_" + of, "lost_" + of));
		}
		names.removeIf(name -> about.contains(name) || name.matches("(won|lost)_[acm]_\\d|lull_[acm]+_\\d|(ask|stay)_[acm]|arms_a_[123]|arms_c_(bow|horn)|arms_m_(shield|horn)|home_[cm]_(won|lost)"));
		names.forEach(name -> wrong.add("there is no time at which anybody would say " + name));
		for (String each : about) {
			boolean one = each.matches("(won|lost)_[acm]");
			if (one ? ComradeLines.named(each + "_").isEmpty() : ComradeLines.of(each).isEmpty()) {
				wrong.add("there is nothing for " + each);
			}
		}
		return wrong;
	}
}
