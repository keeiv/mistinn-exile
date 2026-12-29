package life.shizune.mistinn.client.comrade;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import life.shizune.mistinn.comrade.ComradeArm;
import life.shizune.mistinn.comrade.ComradeLines;
import life.shizune.mistinn.comrade.ComradeWho;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/** What one of them says on the page they are asked on: to being asked, to being left behind, to what they are given to carry. */
public final class ComradeAnswers {
	/** For how long that stands there, in seconds. */
	private static final float LASTS = 4.5F;
	/** Whose turn it is of what there is to say to each. */
	private static final Map<String, Integer> TURNS = new HashMap<>();
	private @Nullable ComradeWho who;
	private @Nullable Component words;
	private long since;

	/** This one has been asked, or let go, or given something else than before. */
	public void changed(final ComradeWho one, final boolean came, final boolean comes, final List<ComradeArm> had, final List<ComradeArm> has) {
		String letter = one.id.substring(0, 1);
		if (came != comes) {
			this.says(one, (comes ? "ask_" : "stay_") + letter);
		} else if (comes && !had.equals(has)) {
			String name = one.most > 1 ? "arms_" + letter + "_" + has.size() : "arms_" + letter + "_" + has.getFirst().id;
			this.says(one, name, one.most > 1 ? has.stream().map(each -> Component.translatable("talk.mistinn.comrade.arm." + each.id)).toArray() : new Object[0]);
		}
	}

	private void says(final ComradeWho one, final String name, final Object... with) {
		List<ComradeLines.Line> lines = ComradeLines.of(name);
		if (!lines.isEmpty()) {
			this.who = one;
			this.words = Component.translatable(lines.get((TURNS.merge(name, 1, Integer::sum) - 1) % lines.size()).key(), with);
			this.since = System.nanoTime();
		}
	}

	/** What this one is saying just now, with their name before it: null for nothing. */
	public @Nullable Component said(final ComradeWho one, final long now) {
		if (this.who != one || this.words == null || now - this.since > LASTS * 1.0E9F) {
			return null;
		}
		return Component.translatable("duel.mistinn.company.says", Component.translatable("comrade.mistinn." + one.id).withColor(0xFFE0AF63), this.words);
	}

	/** Every line there is to be said here, for whoever would see that each has its place. */
	public static Stream<ComradeLines.Line> all() {
		return Stream.of("ask_", "stay_", "arms_").flatMap(begins -> ComradeLines.named(begins).stream()).flatMap(name -> ComradeLines.of(name).stream());
	}
}
