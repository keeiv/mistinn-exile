package life.shizune.mistinn.client.ledger;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.fix.SaveAside;
import life.shizune.mistinn.fix.WholeFile;
import net.fabricmc.loader.api.FabricLoader;
import org.jspecify.annotations.Nullable;

/**
 * 冊子: what this game remembers of its hunter, kept in the game's own folder and not in any world, so it is
 * carried from one world to the next: every world come into (each one a drop, of its kind), every ending, every
 * fall, every tiller fallen by name, and what has been seen once and is not shown again.
 */
public final class Ledger {
	/** How far the story has gone wrong for this hunter. */
	public enum Stage {
		/** The first drop: nothing is different. */
		FIRST,
		/** Dropped before: a pause, a word. */
		AGAIN,
		/** Dropped often, or the salt sent up: the record begins to show. */
		RECORD,
		/** Many drops and an ending behind them: this time, it is wrong, and something looks back. */
		WRONG,
		/** It has been seen: everything is as it was, almost. */
		AFTER
	}

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Set<String> HUNTER_WORLDS = Set.of("story", "free", "training");
	/** The kinds of world there are. */
	private static final Set<String> MODES = Set.of("story", "free", "training", "path");
	/** The things a server may tell; nothing else is written down. */
	private static final java.util.regex.Pattern EVENTS = java.util.regex.Pattern.compile(
		"death|revive|tiller[.]wronged|ending[.](anchor|inn)|path[.](fallen[.]([0-9]|1[01])|cut|sea|sea[.]whole|thirteen)");
	/** The most worlds, and once-in-a-world events, the ledger keeps: a server cannot make it grow without end. */
	private static final int MOST_WORLDS = 4096;
	private static final int MOST_ONCE = 65536;

	/** World id to the kind of world it is. */
	private Map<String, String> worlds = new HashMap<>();
	/** World id and event, for what counts once in a world. */
	private Set<String> once = new HashSet<>();
	/** How many times each thing has happened, across every world. */
	private Map<String, Integer> counts = new HashMap<>();
	/** What has been shown once and is not shown again. */
	private Set<String> seen = new HashSet<>();

	private transient Path file;
	/** Changed since it was last written. */
	private transient boolean dirty;

	/** Where the ledger is kept: the game's folder, unless a test points it elsewhere. */
	public static Path defaultFile() {
		String override = System.getProperty("mistinn.ledger");
		return override != null ? Path.of(override) : FabricLoader.getInstance().getGameDir().resolve("mistinn").resolve("ledger.json");
	}

	/** Reads the ledger at {@code file}, or starts an empty one. */
	public static Ledger load(final Path file) {
		Ledger ledger = null;
		if (Files.isRegularFile(file)) {
			try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
				ledger = GSON.fromJson(reader, Ledger.class);
			} catch (IOException | RuntimeException e) {
				Mistinn.LOGGER.warn("Could not read {}; starting it again", file, e);
			}
		}
		if (ledger == null) {
			ledger = new Ledger();
		}
		ledger.file = file;
		ledger.worlds = ledger.worlds == null ? new HashMap<>() : new HashMap<>(ledger.worlds);
		ledger.once = ledger.once == null ? new HashSet<>() : new HashSet<>(ledger.once);
		ledger.counts = ledger.counts == null ? new HashMap<>() : new HashMap<>(ledger.counts);
		ledger.seen = ledger.seen == null ? new HashSet<>() : new HashSet<>(ledger.seen);
		return ledger;
	}

	/** Writes the ledger out if it has changed since it was last written. */
	public void flush() {
		if (this.dirty) {
			this.save();
		}
	}

	/**
	 * As {@link #flush()}, but only taken down now and written behind the game's back: it is asked every few seconds while
	 * a hunter plays, and a disk busy with something else would hold up the frame.
	 */
	public void flushAside() {
		if (!this.dirty || this.file == null) {
			return;
		}
		this.dirty = false;
		String text = GSON.toJson(this);
		SaveAside.later(() -> write(this.file, text));
	}

	private void save() {
		this.dirty = false;
		if (this.file == null) {
			return;
		}
		// an earlier one may still be on its way to the same file
		SaveAside.settle();
		write(this.file, GSON.toJson(this));
	}

	private static void write(final Path file, final String text) {
		try {
			WholeFile.write(file, out -> out.write(text));
		} catch (IOException e) {
			Mistinn.LOGGER.warn("Could not write {}", file, e);
		}
	}

	/** Whether a world id is one a world could have: a UUID, nothing else. */
	private static boolean worldId(final String world) {
		try {
			return world.length() == 36 && java.util.UUID.fromString(world) != null;
		} catch (IllegalArgumentException e) {
			return false;
		}
	}

	/** The hunter came into a world: a drop, the first time. Anything that is not a world is not written down. */
	public void world(final String world, final String mode) {
		if (!worldId(world) || !MODES.contains(mode) || this.worlds.size() >= MOST_WORLDS && !this.worlds.containsKey(world)) {
			return;
		}
		if (this.worlds.putIfAbsent(world, mode) == null) {
			this.dirty = true;
		}
	}

	/** Something happened to the hunter in a world; {@code once}: only its first time there is counted. Only the known things are kept. */
	public void event(final String world, final String event, final boolean once) {
		if (!worldId(world) || !EVENTS.matcher(event).matches()) {
			return;
		}
		if (once && (this.once.size() >= MOST_ONCE || !this.once.add(world + ":" + event))) {
			return;
		}
		this.counts.merge(event, 1, (a, b) -> a < Integer.MAX_VALUE ? a + b : a);
		this.dirty = true;
	}

	/**
	 * Whether this happens for the first time in that world, marking it so: for what the client itself keeps (the
	 * hunter's own voice), not what a server tells.
	 */
	public boolean firstIn(final String world, final String what) {
		if (!worldId(world) || this.once.size() >= MOST_ONCE || !this.once.add(world + ":" + what)) {
			return false;
		}
		this.dirty = true;
		return true;
	}

	/** Whether this has already happened in that world (as {@link #firstIn} marked it). */
	public boolean happenedIn(final String world, final String what) {
		return this.once.contains(world + ":" + what);
	}

	/** The kind of world this one is, as it was told, or null. */
	public @Nullable String mode(final String world) {
		return this.worlds.get(world);
	}

	/** How many times this has happened. */
	public int count(final String event) {
		return this.counts.getOrDefault(event, 0);
	}

	/** How many times the hunter has been dropped: every story, free and training world come into. */
	public int drops() {
		return (int) this.worlds.values().stream().filter(HUNTER_WORLDS::contains).count();
	}

	/** How many worlds of this kind. */
	public int worlds(final String mode) {
		return (int) this.worlds.values().stream().filter(mode::equals).count();
	}

	/** Endings reached, of both kinds. */
	public int endings() {
		return this.count("ending.anchor") + this.count("ending.inn");
	}

	/** How many have been sent down: every drop, and one more for every time the salt went up. */
	public int sent() {
		return this.drops() + this.count("ending.anchor");
	}

	/** How many worlds this tiller (by place in the line) has fallen in. */
	public int fallen(final int walker) {
		return this.count("path.fallen." + walker);
	}

	public boolean seen(final String what) {
		return this.seen.contains(what);
	}

	/** Remembers that this has been shown (written at once: it must not be shown again). */
	public void see(final String what) {
		if (this.seen.add(what)) {
			this.save();
		}
	}

	/** Whether this hunter, sent down, chose to let others live: the salt burned in the inn more often than sent up. */
	public boolean kindStory() {
		return this.count("ending.inn") > this.count("ending.anchor");
	}

	/** Whether, on the tillers' way, they brought everyone to the sea at least once, and as often as they let the way be cut. */
	public boolean kindPath() {
		return this.count("path.sea.whole") >= 1 && this.count("path.sea.whole") >= this.count("path.cut");
	}

	/** Whether, on the tillers' way, they let the whole settlement fall more often than they brought everyone through. */
	public boolean cruelPath() {
		return this.count("path.cut") > this.count("path.sea.whole");
	}

	/** Whether, in the story, they sent the salt up and never once burned it. */
	public boolean cruelStory() {
		return this.count("ending.anchor") >= 1 && this.count("ending.inn") == 0;
	}

	/** The hunter's leaning, as the server may know it: 1 kind in the story, 2 kind on the way, 4 cruel on the way, 8 cruel in the story. */
	public int tone() {
		return (this.kindStory() ? 1 : 0) | (this.kindPath() ? 2 : 0) | (this.cruelPath() ? 4 : 0) | (this.cruelStory() ? 8 : 0);
	}

	/**
	 * The leaning, and what the hunter has done in other worlds than this one: 16 reached the story's end, 32 walked the
	 * tillers' way to its end (the sea, or the way cut). Never this world's own: coming back to it is not doing it again.
	 */
	public int tone(final String world) {
		return this.tone() | (this.elsewhere(world, "ending.") ? 16 : 0) | (this.elsewhere(world, "path.sea") || this.elsewhere(world, "path.cut") ? 32 : 0);
	}

	/** Whether something beginning so happened in a world other than this one. */
	private boolean elsewhere(final String world, final String event) {
		return this.once.stream().anyMatch(each -> !each.startsWith(world + ":") && each.substring(each.indexOf(':') + 1).startsWith(event));
	}

	/** How far the story has gone wrong. */
	public Stage stage() {
		if (this.seen("scare.snuffer")) {
			return Stage.AFTER;
		}
		int drops = this.drops();
		if (drops >= 4 && this.endings() >= 1) {
			return Stage.WRONG;
		}
		if (drops >= 3 || this.count("ending.anchor") >= 1) {
			return Stage.RECORD;
		}
		return drops >= 2 ? Stage.AGAIN : Stage.FIRST;
	}
}
