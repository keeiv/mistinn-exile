package life.shizune.mistinn.bestiary;

import java.util.HashMap;
import java.util.Map;
import org.jspecify.annotations.Nullable;

/**
 * Where each creature of the bestiary is found, told to a hunter who has not met it yet, so that a line still blank says
 * where to look. Told by the lie of the land and never by a place only one kind of world has, as the great beasts are met in
 * the wilds of any world: their grounds follow {@code HuntRoster}, and a kind moved there is to be moved here.
 */
public final class Haunts {
	private static final Map<String, String> GROUNDS = new HashMap<>();

	static {
		at("mist", "salt_corpse", "lamp_thrall", "mist_shade", "gilt_moth", "mist_heron");
		at("lighthouse", "snuffer");
		at("bell", "sunken_bell");
		at("salt_works", "rust_wheel");
		at("open_sea", "pirate");
		at("roads", "bandit");
		at("rift", "rift_hound", "rift_walker", "rift_herald");
		at("terra", "crystal_lizard", "crystal_drake");
		at("dam", "gate_sentry");
		at("crown", "crystal_elder");
		at("badlands", "cinderback", "greatpincer_rust");
		at("deep", "grindmaw", "rockjaw_obsidian", "scytheweaver_silver");
		at("rocks", "rockjaw");
		at("hot", "rockjaw_magma", "dunecoil_magma", "blazegale");
		at("hills", "scorchwing");
		at("snow", "scorchwing_rime", "frostmane");
		at("storm_peaks", "scorchwing_azure", "frostmane_gold");
		at("swamp", "frostmane_miasma", "drumbelly", "drumbelly_blast");
		at("plains", "stormhide");
		at("night_shore", "stormhide_mist");
		at("storm_snow", "stormhide_white", "frostabyss");
		at("desert", "dunecoil", "greatpincer_salt", "husk");
		at("open_country", "wendrake");
		at("beach", "dunecoil_tide", "greatpincer", "salt_crab");
		at("woods", "scytheweaver", "mist_finch");
		at("night_swamp", "scytheweaver_dream", "drumbelly_jade");
		at("night_peaks", "mistcrown");
		at("fen", "lantern_toad", "lantern_lurker", "mire_leech");
		at("spires", "chalk_tortoise", "chalk_scorpion", "ochre_vulture");
		at("embers", "salt_mimic");
		at("reef", "rust_jelly");
		at("dark", "zombie", "skeleton", "spider", "creeper", "enderman");
		at("water", "drowned");
		at("sleepless", "phantom");
		at("fortress", "blaze");
		at("nether", "ghast");
		at("huts", "witch");
		at("mansion", "evoker");
		at("outpost", "pillager");
		at("monument", "guardian");
	}

	private Haunts() {
	}

	private static void at(final String ground, final String... creatures) {
		for (String creature : creatures) {
			if (GROUNDS.put(creature, ground) != null) {
				throw new IllegalStateException(creature + " has two haunts");
			}
		}
	}

	/** The words for where this creature is found, or null for one a hunter is not to be sent after. */
	public static @Nullable String key(final Bestiary.Entry entry) {
		String ground = GROUNDS.get(entry.key());
		return ground == null ? null : "bestiary.mistinn.haunt." + ground;
	}
}
