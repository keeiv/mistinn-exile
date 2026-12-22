package life.shizune.mistinn.client.path;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import life.shizune.mistinn.path.ApostleChoice;
import life.shizune.mistinn.path.Thought;
import life.shizune.mistinn.path.ThoughtPayload;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.jspecify.annotations.Nullable;

/**
 * 3412．鏽錨使徒's mind as the program it is: the steps of {@code ApostleMind.next} in the order they are asked, each with the value it
 * has this tick, and a mark on the line that settled it. It is code in every language.
 */
final class ThoughtCode {
	/** A line of the listing, the value it has (or null), whether it is the one being run, and the share of a bar drawn after it (none below 0). */
	record Line(Component text, @Nullable Component value, boolean runs, float bar) {
	}

	private static final Pattern TOKEN = Pattern.compile("(/{2}.*)|\\b(if|return|null|true|false|void|else)\\b|\\b([A-Z][a-z]\\w*)\\b|\\b(\\w+)(?=\\()|([+-]?\\b\\d[\\d.]*\\b%?)|\\b([A-Z][A-Z_]+)\\b");
	private static final int[] COLOURS = {0x7FA66B, 0xC792D8, 0x5FC9B4, 0xDCDCAA, 0xB5CEA8, 0x6FB8E8};
	private static final int PLAIN = 0xCFD3D6;
	private static final int BLOWS = 4;

	private ThoughtCode() {
	}

	/** The listing for one tick, with the last few things decided under it. */
	static List<Line> lines(final ThoughtPayload p, final Thought now, final List<ThoughtClient.Said> log) {
		List<Line> out = new ArrayList<>();
		ApostleChoice.Situation s = p.seen();
		double threat = s == null ? 0.0 : ApostleChoice.threat(s);
		add(out, "Move think(Player you) {", "t = " + p.time(), false);
		add(out, "  Situation s = see(you);", s == null ? "null" : s.serious() ? "serious" : "", now == Thought.UNSEEN || now == Thought.APPROACH);
		if (s != null) {
			add(out, "    s.distance = " + two(s.distance()) + ";", "reach " + two(s.reach()), false);
			add(out, "    s.action = " + s.action().name() + ";", "facing " + s.facing(), false);
			add(out, "    s.stamina = " + Math.round(s.stamina()) + ";", "closing " + String.format(Locale.ROOT, "%+.2f", s.closing()), false);
			add(out, "    s.sinceSwing = " + s.sinceSwing() + ";", "cooldown " + s.cooldown() + ", beat " + s.beat(), false);
		}
		add(out, "  if (eyes.blind()) return grope();", String.valueOf(now == Thought.BLIND), now == Thought.BLIND);
		add(out, "  if (threat(s) >= " + two(ApostleChoice.ALARM) + ") return answer(s);", two(threat), now == Thought.ANSWER || now == Thought.LAPSE);
		if (!p.answers().isEmpty()) {
			StringBuilder weighed = new StringBuilder("   ");
			for (ThoughtPayload.Option option : p.answers()) {
				weighed.append(' ').append(option.name()).append(' ').append(Math.round(option.odds() * 100.0F)).append('%');
			}
			add(out, weighed.toString(), "", false);
		}
		add(out, "  if (medic.due(s)) return treat();", "hp " + two(p.health()), now == Thought.TEND);
		add(out, "  if (floored(you)) return null;", String.valueOf(now == Thought.FLOORED), now == Thought.FLOORED);
		if (now == Thought.AFTER_FLASH || now == Thought.AFTER_SMOKE || now == Thought.HIGH || now == Thought.BIND || now == Thought.FLASH) {
			add(out, "  " + switch (now) {
				case AFTER_FLASH -> "if (you.dazzled) return walkIn();";
				case AFTER_SMOKE -> "if (smoke.cleared()) return readAgain(s);";
				case HIGH -> "if (abs(rise) > HIGH) return wayRound();";
				case BIND -> "if (bind.open(you)) return BIND;";
				default -> "if (eyes.throwsNow(s)) return FLASH;";
			}, "true", true);
		}
		add(out, "  if (rush(s)) return closeIn();", "inside " + p.counts().inside(), now == Thought.RUSH);
		add(out, "  if (pause-- > 0) return walk(s);", "pause " + p.counts().pause() + (p.counts().opening() > 0 ? ", opening " + p.counts().opening() : ""), now == Thought.WAIT);
		add(out, "  Move m = blow(s, learned, recent);", p.made() != null ? p.made().name() : now == Thought.NO_FIT ? "null" : "", now == Thought.BLOW || now == Thought.BLUFF
			|| now == Thought.NO_FIT || now == Thought.LINE);
		for (ThoughtPayload.Option option : p.blows().subList(0, Math.min(BLOWS, p.blows().size()))) {
			out.add(new Line(code("    " + option.name()), code(two(option.worth()) + "  " + Math.round(option.odds() * 100.0F) + "%"), false, option.odds()));
		}
		boolean feint = now == Thought.BLUFF || now == Thought.FEINTED;
		add(out, "  if (feint(m)) return drop(m);", String.valueOf(feint), now == Thought.FEINTED || now == Thought.LET_GO);
		add(out, "  return play(" + (p.move() == null ? "null" : p.move().name()) + ");", p.move() == null ? "" : p.tick() + " / " + p.move().length, now == Thought.MOVING);
		boolean over = now == Thought.ON || now == Thought.OUT || now == Thought.FLICK || now == Thought.REST;
		add(out, "}", over ? "after(m) = " + now.name() : "", over);
		for (ThoughtClient.Said said : log) {
			add(out, "[" + said.time() + "] " + said.thought().name().toLowerCase(Locale.ROOT) + "(" + (said.move() == null ? "" : said.move().name()) + ");", "", false);
		}
		return out;
	}

	private static void add(final List<Line> out, final String code, final String value, final boolean runs) {
		out.add(new Line(code(code), value.isEmpty() ? null : code("// " + value), runs, -1.0F));
	}

	private static String two(final double value) {
		return String.format(Locale.ROOT, "%.2f", value);
	}

	/** A line of code in its colours. */
	private static Component code(final String line) {
		MutableComponent out = Component.empty();
		Matcher token = TOKEN.matcher(line);
		int at = 0;
		while (token.find()) {
			out.append(part(line.substring(at, token.start()), PLAIN));
			int kind = 1;
			while (token.group(kind) == null) {
				kind++;
			}
			out.append(part(token.group(), COLOURS[kind - 1]));
			at = token.end();
		}
		return out.append(part(line.substring(at), PLAIN));
	}

	private static Component part(final String text, final int colour) {
		return Component.literal(text).withColor(colour);
	}
}
