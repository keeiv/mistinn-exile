package life.shizune.mistinn.client.duel;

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
import life.shizune.mistinn.duel.DuelLoadout;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/**
 * What the hunter chose to carry head on, kept in the game's own folder: a head-on world is new each visit, so the
 * choice cannot live in one. A place not written down is as the kit has it.
 */
public final class DuelLoadoutStore {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static @Nullable DuelLoadoutStore instance;

	/** Slot id to what was chosen for it: a piece's id, or {@link DuelLoadout#BARE}. */
	private Map<String, String> picks = new HashMap<>();

	private DuelLoadoutStore() {
	}

	/** Where the choice is kept: the game's folder, unless a test points it elsewhere. */
	private static Path file() {
		String override = System.getProperty("mistinn.duelloadout");
		return override != null ? Path.of(override) : FabricLoader.getInstance().getGameDir().resolve("mistinn").resolve("duel_loadout.json");
	}

	public static DuelLoadoutStore get() {
		if (instance == null) {
			DuelLoadoutStore read = null;
			Path file = file();
			if (Files.isRegularFile(file)) {
				try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
					read = GSON.fromJson(reader, DuelLoadoutStore.class);
				} catch (IOException | RuntimeException e) {
					Mistinn.LOGGER.warn("Could not read {}; the kit is as it was", file, e);
				}
			}
			instance = read == null ? new DuelLoadoutStore() : read;
			if (instance.picks == null) {
				instance.picks = new HashMap<>();
			}
		}
		return instance;
	}

	/** What a place was given: null for the kit's own, air for bare, else the piece. Anything no longer allowed reads as the kit's own. */
	public @Nullable Item chosen(final DuelLoadout.Slot slot) {
		return DuelLoadout.read(slot, this.picks.get(slot.id));
	}

	/**
	 * Gives a place a piece, leaves it bare ({@link DuelLoadout#BARE}), or hands it back to the kit (null). A pouch given
	 * a kind another pouch carries trades with it: that one takes what this one had, as one pouch to a kind allows.
	 */
	public void choose(final DuelLoadout.Slot slot, final @Nullable String pick) {
		Item before = this.carried(slot);
		this.set(slot, pick);
		Item now = this.carried(slot);
		if (!slot.pouch() || now == null || now == Items.AIR || now == before) {
			return;
		}
		for (DuelLoadout.Slot other : DuelLoadout.Slot.values()) {
			if (other != slot && other.pouch() && this.carried(other) == now) {
				this.set(other, before == null || before == Items.AIR ? DuelLoadout.BARE : before == DuelLoadout.standard(other) ? null : DuelLoadout.id(before));
			}
		}
	}

	/** Hands a place back to the kit, trading with nothing. */
	public void restore(final DuelLoadout.Slot slot) {
		this.picks.remove(slot.id);
	}

	/** What a place carries as it is told now: its own choice, or the kit's; air where it is bare. */
	public @Nullable Item carried(final DuelLoadout.Slot slot) {
		Item chosen = this.chosen(slot);
		return chosen == null ? this.standard(slot) : chosen;
	}

	/** What a place has when nothing is chosen for it: the kit's, and for the scabbard the one a long sword chosen brings. */
	public @Nullable Item standard(final DuelLoadout.Slot slot) {
		return slot == DuelLoadout.Slot.SCABBARD ? DuelLoadout.scabbardFor(this::carried) : DuelLoadout.standard(slot);
	}

	private void set(final DuelLoadout.Slot slot, final @Nullable String pick) {
		if (pick == null || pick.isEmpty() || DuelLoadout.read(slot, pick) == null) {
			this.picks.remove(slot.id);
		} else {
			this.picks.put(slot.id, pick);
		}
	}

	/** Every place back to the kit's own. */
	public void clear() {
		this.picks.clear();
	}

	/** Whether anything differs from the kit. */
	public boolean own() {
		for (DuelLoadout.Slot slot : DuelLoadout.Slot.values()) {
			if (this.chosen(slot) != null) {
				return true;
			}
		}
		return false;
	}

	/** Every place in order, as the server is told it. */
	public List<String> told() {
		List<String> told = new ArrayList<>();
		for (DuelLoadout.Slot slot : DuelLoadout.Slot.values()) {
			told.add(this.chosen(slot) == null ? DuelLoadout.STANDARD : this.picks.get(slot.id));
		}
		return told;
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
