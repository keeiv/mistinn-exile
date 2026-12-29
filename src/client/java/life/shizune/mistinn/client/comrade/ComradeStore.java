package life.shizune.mistinn.client.comrade;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.comrade.ComradeArm;
import life.shizune.mistinn.comrade.ComradeWho;
import net.fabricmc.loader.api.FabricLoader;
import org.jspecify.annotations.Nullable;

/** Whom the hunter asks along and what each is to bring, kept in the game's own folder beside what the hunter carries. Nobody is asked until somebody is. */
public final class ComradeStore {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	/** What each of them brings who has never been told otherwise. */
	private static final Map<ComradeWho, List<ComradeArm>> FIRST = Map.of(ComradeWho.APOSTLE, List.of(ComradeArm.LONGSWORD, ComradeArm.HORN, ComradeArm.GREATSWORD),
		ComradeWho.CLARE, List.of(ComradeArm.BOW), ComradeWho.MAREN, List.of(ComradeArm.SHIELD));
	private static @Nullable ComradeStore instance;

	/** Those who are asked, and what was last chosen for each, whether they are or not. */
	private List<String> asked = new ArrayList<>();
	private Map<String, List<String>> arms = new HashMap<>();

	private ComradeStore() {
	}

	private static Path file() {
		String override = System.getProperty("mistinn.duelloadout");
		return override != null ? Path.of(override).resolveSibling("duel_company.json") : FabricLoader.getInstance().getGameDir().resolve("mistinn").resolve("duel_company.json");
	}

	public static ComradeStore get() {
		if (instance == null) {
			ComradeStore read = null;
			Path file = file();
			if (Files.isRegularFile(file)) {
				try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
					read = GSON.fromJson(reader, ComradeStore.class);
				} catch (IOException | RuntimeException e) {
					Mistinn.LOGGER.warn("Could not read {}; nobody is asked along", file, e);
				}
			}
			instance = read == null ? new ComradeStore() : read;
			if (instance.asked == null) {
				instance.asked = new ArrayList<>();
			}
			if (instance.arms == null) {
				instance.arms = new HashMap<>();
			}
		}
		return instance;
	}

	public boolean asks(final ComradeWho who) {
		return this.asked.contains(who.id);
	}

	/** How many are asked. */
	public int size() {
		return (int) List.of(ComradeWho.values()).stream().filter(this::asks).count();
	}

	/** What this one brings, or would: what is first in hand first. Anything no longer allowed is passed over. */
	public List<ComradeArm> arms(final ComradeWho who) {
		List<ComradeArm> all = new ArrayList<>();
		for (String each : this.arms.getOrDefault(who.id, List.of())) {
			for (ComradeArm arm : ComradeArm.values()) {
				if (arm.id.equals(each)) {
					all.add(arm);
				}
			}
		}
		List<ComradeArm> brings = who.brings(all);
		return brings.isEmpty() ? FIRST.get(who) : brings;
	}

	/** Asks them along, or no longer. */
	public void ask(final ComradeWho who, final boolean comes) {
		this.asked.remove(who.id);
		if (comes) {
			this.asked.add(who.id);
		}
	}

	/**
	 * Takes this one up for them or puts it down, and whether that could be done. One who brings a single thing changes it for the
	 * other; one who puts down the last of theirs stays behind; one who was staying comes with this.
	 */
	public boolean take(final ComradeWho who, final ComradeArm arm) {
		if (!who.knows(arm)) {
			return false;
		}
		List<ComradeArm> has = new ArrayList<>(this.arms(who));
		if (!this.asks(who)) {
			this.ask(who, true);
			if (has.contains(arm)) {
				return true;
			}
			has.clear();
		}
		if (who.most == 1) {
			if (has.contains(arm)) {
				this.ask(who, false);
			}
			has.clear();
			has.add(arm);
		} else if (has.contains(arm)) {
			if (has.size() == 1) {
				this.ask(who, false);
			} else {
				has.remove(arm);
			}
		} else if (has.size() >= who.most) {
			return false;
		} else {
			has.add(arm);
		}
		this.arms.put(who.id, new ArrayList<>(has.stream().map(each -> each.id).toList()));
		return true;
	}

	/** Nobody asked, and everything as it first was. */
	public void clear() {
		this.asked.clear();
		this.arms.clear();
	}

	/** For everybody in their order what they are to bring, as the server is told it. */
	public List<List<Integer>> told() {
		List<List<Integer>> all = new ArrayList<>();
		for (ComradeWho who : ComradeWho.values()) {
			all.add(this.asks(who) ? this.arms(who).stream().map(ComradeArm::ordinal).toList() : List.of());
		}
		return all;
	}

	public void save() {
		Path file = file();
		try {
			if (file.getParent() != null) {
				Files.createDirectories(file.getParent());
			}
			try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
				GSON.toJson(this, writer);
			}
		} catch (IOException | RuntimeException e) {
			Mistinn.LOGGER.warn("Could not write {}", file, e);
		}
	}
}
