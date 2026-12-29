package life.shizune.mistinn.comrade;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.Deque;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import life.shizune.mistinn.comrade.ComradeSaid.Said;
import life.shizune.mistinn.dragon.DragonOmen;
import life.shizune.mistinn.dragon.DragonPhase;
import life.shizune.mistinn.dragon.WhiteDragon;
import net.minecraft.server.level.ServerPlayer;
import org.jspecify.annotations.Nullable;

/**
 * Who says what, and when. Only one of them speaks at a time; what has to be known at once is said over anything, what is
 * only worth saying for a moment is not said late, and they talk among themselves when there is nothing else to be heard.
 * Whoever has been quiet longest is the one who speaks, and nobody says over what they said last.
 */
final class ComradeVoice {
	/** How long it is quiet between two lines, before something that might as well not be said, and before something said for the sake of it. */
	private static final int GAP = 8;
	private static final int SOON = 90;
	private static final int IDLE = 160;
	/** How long it is after the ring has gone out before there is more than what has to be said: whatever moves out there is to be heard. */
	private static final int LISTENS = 300;
	/** How long into it they first talk of something else, how long it is between, and by how much that differs from one time to the next. */
	private static final int FIRST = 520;
	private static final int BETWEEN = 760;
	private static final int[] MORE = {0, 260, 120, 380};
	/** The one thing they say to each other that has the name of something in it. */
	private static final String SOREST = "talk.mistinn.comrade.lull_acm_4.1";
	/** How long a horn is at somebody's lips before they cannot say anything any more. */
	private static final int LIPS = 6;

	/** What lets whoever is speaking be heard first, and for how long that is. */
	private static final Set<ComradeWord> LETS = EnumSet.of(ComradeWord.PLATFORM, ComradeWord.REELS);
	private static final int HEARD = 34;
	/** What somebody says who was down and is not any more. */
	private static final Set<ComradeWord> UP = EnumSet.of(ComradeWord.RISES, ComradeWord.THANKS, ComradeWord.HELPED);

	/** Something to be said: who could, what of theirs is put into it, and until when it is worth saying. */
	private record Wish(ComradeWord word, List<Comrade> by, List<String> with, long until) {
	}

	private final ComradeBand band;
	private final Map<ComradeWord, Long> said = new EnumMap<>(ComradeWord.class);
	private final Map<ComradeWho, Long> spoke = new EnumMap<>(ComradeWho.class);
	private final Deque<ComradeLines.Line> talk = new ArrayDeque<>();
	private List<String> about = List.of();
	private @Nullable Wish wish;
	/** What is being said, until when, and what it was said to: null for something they only talk about. */
	private @Nullable ComradeWord word;
	private @Nullable ComradeWho last;
	private long began;
	private long ends = -IDLE;
	private boolean talks;
	/** Whether what they talk about has to do with the fight, and is gone on with whatever happens. */
	private boolean presses;
	private long listens;
	private long lull;
	private int lulls;
	/** What came of it, for the tests: all that was said, when, and by whom. */
	final List<String> told = new ArrayList<>();
	int cut;
	int broken;

	ComradeVoice(final ComradeBand band) {
		this.band = band;
	}

	// ── Something to be said ───────────────────────────────────────

	void says(final ComradeWord what, final Comrade by, final long now) {
		this.says(what, List.of(by), List.of(), now);
	}

	/** Any of them who can. */
	void says(final ComradeWord what, final long now) {
		this.says(what, this.band.all(), List.of(), now);
	}

	/** There is this to be said, by one of these: at once if it can be, soon if it is still worth it then, or not at all. */
	void says(final ComradeWord what, final List<Comrade> by, final List<String> with, final long now) {
		Long last = this.said.get(what);
		if (last != null && now - last < what.rest || this.wish != null && now <= this.wish.until && this.wish.word.haste.compareTo(what.haste) < 0) {
			return;
		}
		this.wish = new Wish(what, by, with, now + what.keeps);
		this.wished(now);
	}

	/** Whether there is a voice for it now. */
	private boolean may(final Wish it, final long now) {
		if (this.word == ComradeWord.FELL && UP.contains(it.word) && it.by.stream().anyMatch(each -> each.who() == this.last)) {
			// they are up, and have done with saying that they are not
			return true;
		}
		return switch (it.word.haste) {
			case NOW -> now >= this.ends || (this.word == null || this.word.haste != ComradeWord.Haste.NOW) && (!LETS.contains(it.word) || now - this.began >= HEARD);
			case NEXT -> now >= this.ends + GAP;
			case SOON -> !this.talks && now >= this.ends + SOON && now >= this.listens;
			case IDLE -> !this.talks && now >= this.ends + IDLE && now >= this.listens;
		};
	}

	/** Whether this one could say it: on their feet, or down if that is what it is about, and with nothing at their lips. */
	private static boolean speaks(final Comrade one, final @Nullable ComradeWord what) {
		boolean lips = one.move() != null && one.move().kind == ComradeMove.Kind.PLAY && one.moveTicks() >= LIPS;
		return !one.isRemoved() && !one.leaving() && !lips && one.fallen() == (what == ComradeWord.FELL);
	}

	/** How often this one has been through all they have to say to this. */
	private int rounds(final ComradeWord what, final Comrade one) {
		return ComradeLog.times(this.band.hunter(), what.id + "." + one.who().id) / ComradeLines.of(what, one.who()).size();
	}

	private void wished(final long now) {
		Wish it = this.wish;
		if (it == null) {
			return;
		}
		if (now > it.until) {
			this.wish = null;
			return;
		}
		if (!this.may(it, now)) {
			return;
		}
		Comrade one = it.by.stream().filter(each -> speaks(each, it.word) && !ComradeLines.of(it.word, each.who()).isEmpty())
			.min(Comparator.<Comrade>comparingInt(each -> this.rounds(it.word, each)).thenComparingLong(each -> this.spoke.getOrDefault(each.who(), Long.MIN_VALUE)).thenComparing(Comrade::who))
			.orElse(null);
		if (one == null) {
			return;
		}
		String name = it.word.id + "." + one.who().id;
		ComradeLines.Line line = ComradeLog.turn(this.band.hunter(), name);
		this.wish = null;
		if (line == null) {
			return;
		}
		ComradeLog.counts(this.band.hunter(), name);
		this.said.put(it.word, now);
		if (now < this.ends) {
			this.cut++;
		}
		if (!this.talk.isEmpty()) {
			this.broken++;
		}
		this.talk.clear();
		this.talks = false;
		this.word = it.word;
		this.tells(line, it.with, now);
	}

	private void tells(final ComradeLines.Line line, final List<String> with, final long now) {
		this.began = now;
		this.ends = now + line.ticks();
		this.last = line.who();
		this.spoke.put(line.who(), now);
		this.told.add(now + " " + line.key() + " " + line.ticks());
		ComradeSaid.to(this.band.hunter(), List.of(Said.of(line, with)));
	}

	// ── Something to be talked about ───────────────────────────────

	/** They come in, and have something to say to one another about it. */
	void comes(final long now) {
		ServerPlayer hunter = this.band.hunter();
		List<ComradeWho> all = this.who();
		String name = ComradeLog.coming(hunter, all);
		ComradeLog.came(hunter, all);
		this.begins(name, List.of(), false, now);
	}

	/** The ring has gone out: those who can say something of it do, and then they listen. */
	void darkens(final long now) {
		List<ComradeWho> all = this.band.all().stream().filter(one -> speaks(one, null)).map(Comrade::who).toList();
		if (!all.isEmpty()) {
			this.begins("dark_" + ComradeLog.letters(all), List.of(), true, now);
			this.listens = now + LISTENS;
		}
	}

	private List<ComradeWho> who() {
		return this.band.all().stream().map(Comrade::who).sorted().toList();
	}

	private void begins(final String name, final List<String> with, final boolean pressing, final long now) {
		List<ComradeLines.Line> lines = ComradeLines.of(name);
		if (lines.isEmpty()) {
			return;
		}
		ComradeLog.counts(this.band.hunter(), name);
		this.talk.clear();
		this.talk.addAll(lines);
		this.about = with;
		this.talks = true;
		this.presses = pressing;
		this.goesOn(now);
	}

	/** The next of what they were saying to one another, if whoever says it still can, and there is nothing else to mind. */
	private void goesOn(final long now) {
		if (!this.talks || now < this.ends + GAP) {
			return;
		}
		ComradeLines.Line next = this.talk.peek();
		if (next == null) {
			this.talks = false;
			return;
		}
		boolean can = this.band.all().stream().anyMatch(one -> one.who() == next.who() && speaks(one, null));
		if (!can || this.band.standing() == null || !this.presses && !this.band.calm(now)) {
			this.talk.clear();
			this.talks = false;
			this.broken++;
			return;
		}
		this.talk.poll();
		this.word = null;
		this.tells(next, next.key().equals(SOREST) ? this.about : List.of(), now);
	}

	/** Whether there is nothing that wants minding: everybody up, nothing great about, and the dragon on the ground and with its strength about it. */
	private boolean quiet(final WhiteDragon dragon, final long now) {
		return this.wish == null && now >= this.ends + IDLE && this.band.calm(now) && this.band.standing() != null && this.band.all().stream().allMatch(one -> speaks(one, null))
			&& !DragonOmen.waits(dragon) && !dragon.aloft() && !dragon.reeling() && dragon.phase().ordinal() < DragonPhase.DARK.ordinal();
	}

	/** Whether this is something for them to say as things stand. */
	private boolean fits(final String name, final List<ComradeWho> all) {
		return ComradeLines.of(name).stream().allMatch(line -> all.contains(line.who())) && switch (name) {
			// what is said behind somebody's back
			case "lull_m_4" -> !all.contains(ComradeWho.CLARE);
			case "lull_am_2" -> this.band.all().stream().anyMatch(one -> one.who() == ComradeWho.APOSTLE && one.fell() > 0);
			case "lull_cm_1" -> this.band.all().stream().anyMatch(one -> one.arm() == ComradeArm.BOW);
			case "lull_acm_4" -> this.band.dragon() != null && DragonOmen.sorest(this.band.dragon()) != null;
			default -> true;
		};
	}

	/** What has been talked of least, by as many of them as there can be. */
	private void lull(final WhiteDragon dragon, final long now) {
		List<ComradeWho> all = this.who();
		Comparator<String> least = Comparator.comparingInt(each -> ComradeLog.times(this.band.hunter(), each));
		String name = ComradeLines.named("lull_").stream().filter(each -> this.fits(each, all))
			.min(least.thenComparing(each -> -ComradeLines.of(each).stream().map(ComradeLines.Line::who).distinct().count()))
			.orElse(null);
		this.lull = now + BETWEEN + MORE[this.lulls++ % MORE.length];
		if (name != null) {
			String part = DragonOmen.sorest(dragon);
			this.begins(name, part == null ? List.of() : List.of("talk.mistinn.comrade.part." + part), false, now);
		}
	}

	void tick(final long now) {
		if (this.lull == 0L) {
			this.lull = now + FIRST;
		}
		this.wished(now);
		this.goesOn(now);
		WhiteDragon dragon = this.band.dragon();
		if (dragon != null && !this.talks && now >= this.lull && this.quiet(dragon, now)) {
			this.lull(dragon, now);
		}
	}

	// ── When it is over ────────────────────────────────────────────

	/** What they say when it has been won or lost, to be heard to its end wherever the hunter is by then. */
	static void after(final ServerPlayer hunter, final Collection<ComradeWho> all, final boolean won) {
		String name = (won ? "won_" : "lost_") + ComradeLog.letters(all);
		if (all.size() == 1) {
			// one alone has more than one thing to say to it
			name = ComradeLines.named(name + "_").stream().min(Comparator.comparingInt(each -> ComradeLog.times(hunter, each))).orElse(name);
		}
		ComradeLog.counts(hunter, name);
		ComradeSaid.to(hunter, ComradeLines.of(name).stream().map(line -> Said.of(line, List.of())).collect(Collectors.toList()));
	}
}
