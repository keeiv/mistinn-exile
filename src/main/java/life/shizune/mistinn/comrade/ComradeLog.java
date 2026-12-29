package life.shizune.mistinn.comrade;

import com.mojang.serialization.Codec;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.station.StaffRole;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.server.level.ServerPlayer;
import org.jspecify.annotations.Nullable;

/**
 * What has been said to a hunter, and with whom they have been out before and how that went, so that nobody says over what
 * they said last time or asks after a fight there never was. It stays with the hunter from one day to the next.
 */
public final class ComradeLog {
	private static final AttachmentType<Map<String, Integer>> LOG = AttachmentRegistry.<Map<String, Integer>>create(Mistinn.id("comrade_log"), builder -> builder
		.persistent(Codec.unboundedMap(Codec.STRING, Codec.INT))
		.copyOnDeath());
	private static final String CAME = "came.";
	/** What somebody has still to say about the last time: that it was won, or lost. */
	private static final String OWES = "owes.";
	private static final int WON = 1;
	private static final int LOST = 2;
	/** That the hunter has lit a lamp of the ground for themselves. */
	static final String LAMP = "lamp";

	private ComradeLog() {
	}

	/** Loads the class with the mod, so that what is kept under it is known when a hunter comes back. */
	public static void init() {
	}

	/** How often this has been. */
	static int times(final ServerPlayer hunter, final String what) {
		return hunter.getAttachedOrElse(LOG, Map.of()).getOrDefault(what, 0);
	}

	private static void set(final ServerPlayer hunter, final String what, final int to) {
		Map<String, Integer> all = new HashMap<>(hunter.getAttachedOrElse(LOG, Map.of()));
		all.put(what, to);
		hunter.setAttached(LOG, Map.copyOf(all));
	}

	/** And once more. */
	static void counts(final ServerPlayer hunter, final String what) {
		set(hunter, what, times(hunter, what) + 1);
	}

	/** Whichever of these it is the turn of: all of them once, and then round and round again without what was only news the first time. */
	static ComradeLines.@Nullable Line turn(final ServerPlayer hunter, final String name) {
		List<ComradeLines.Line> all = ComradeLines.of(name);
		int before = times(hunter, name);
		if (before < all.size()) {
			return all.get(before);
		}
		List<ComradeLines.Line> again = all.stream().filter(line -> !line.once()).toList();
		return again.isEmpty() ? null : again.get((before - all.size()) % again.size());
	}

	// ── Who came, and how it went ──────────────────────────────────

	/** The letters these go by between them: a, c and m, in that order. */
	static String letters(final Collection<ComradeWho> all) {
		return all.stream().sorted().map(who -> who.id.substring(0, 1)).collect(Collectors.joining());
	}

	/** What they say to one another as they come: as those who have not seen it before, or as those who have. */
	static String coming(final ServerPlayer hunter, final Collection<ComradeWho> all) {
		String letters = letters(all);
		// all three speak of the last time they were three; fewer only of having been here
		boolean before = all.size() == ComradeWho.values().length ? times(hunter, CAME + letters) > 0 : all.stream().anyMatch(who -> times(hunter, CAME + who.id) > 0);
		return "come_" + letters + (before ? "_again" : "_first");
	}

	static void came(final ServerPlayer hunter, final Collection<ComradeWho> all) {
		all.forEach(who -> counts(hunter, CAME + who.id));
		if (all.size() > 1) {
			counts(hunter, CAME + letters(all));
		}
	}

	static void ended(final ServerPlayer hunter, final Collection<ComradeWho> all, final boolean won) {
		all.forEach(who -> set(hunter, OWES + who.id, won ? WON : LOST));
	}

	/** What somebody in the village opens with who was out with the hunter, the first time they are spoken to after it: null for nothing. */
	public static @Nullable String opens(final ServerPlayer hunter, final StaffRole role) {
		ComradeWho who = role == StaffRole.GODFIRE_QUEST ? ComradeWho.CLARE : role == StaffRole.GODFIRE_HALL ? ComradeWho.MAREN : null;
		int owes = who == null ? 0 : times(hunter, OWES + who.id);
		if (owes == 0) {
			return null;
		}
		String how = owes == WON ? "won" : "lost";
		String name = "home_" + who.id.charAt(0) + "_" + how;
		int turn = times(hunter, name) % Math.max(1, ComradeLines.of(name).size());
		counts(hunter, name);
		set(hunter, OWES + who.id, 0);
		return "dragon_" + how + "_" + turn;
	}
}
