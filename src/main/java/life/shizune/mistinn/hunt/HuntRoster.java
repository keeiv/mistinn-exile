package life.shizune.mistinn.hunt;

import java.util.List;
import net.minecraft.tags.BiomeTags;

import static life.shizune.mistinn.hunt.BeastElement.EARTH;
import static life.shizune.mistinn.hunt.BeastElement.FIRE;
import static life.shizune.mistinn.hunt.BeastElement.BLAST;
import static life.shizune.mistinn.hunt.BeastElement.ICE;
import static life.shizune.mistinn.hunt.BeastElement.MIST;
import static life.shizune.mistinn.hunt.BeastElement.PARALYSIS;
import static life.shizune.mistinn.hunt.BeastElement.POISON;
import static life.shizune.mistinn.hunt.BeastElement.SLEEP;
import static life.shizune.mistinn.hunt.BeastElement.THUNDER;
import static life.shizune.mistinn.hunt.BeastElement.WATER;
import static life.shizune.mistinn.hunt.BeastKind.Rank.ELDER;
import static life.shizune.mistinn.hunt.BeastKind.Rank.RARE;
import static life.shizune.mistinn.hunt.BeastKind.Rank.SUBSPECIES;
import static life.shizune.mistinn.hunt.BeastKind.Use.GIZZARD;
import static life.shizune.mistinn.hunt.BeastKind.Use.HEART;
import static life.shizune.mistinn.hunt.HuntSpawns.Arrival.DIG;
import static life.shizune.mistinn.hunt.HuntSpawns.Arrival.ROAM;

/**
 * Who the great beasts are, body by body: each body's kind, its subspecies and its rare kin. Sizes are blocks at a beast's
 * ordinary size; health before its rank is weighed in.
 */
final class HuntRoster {
	private HuntRoster() {
	}

	static void fill(final List<BeastKind> kinds) {
		// 重足類: the heavyfoot brutes, two legs under a great head, a tail like a felled trunk
		kinds.add(BeastKind.of("rockjaw", "heavyfoot")
			.element(EARTH, null).strength(900.0, 14.0).speed(0.22).size(4.5F, 5.0F, 14.0)
			.leaves("plate", "jaw", GIZZARD)
			.met(HuntKinds.open(List.of("ochre_spires", "udasru_rust_wastes", "udasru_anchor_hills"),
				List.of(BiomeTags.IS_BADLANDS, HuntKinds.common("is_windswept"), HuntKinds.common("is_plateau"))), ROAM));
		kinds.add(BeastKind.of("rockjaw_magma", "heavyfoot").rank(SUBSPECIES)
			.element(FIRE, BLAST).strength(900.0, 14.0).speed(0.22).size(4.5F, 5.0F, 14.0)
			.leaves("plate", "core", HEART)
			.met(HuntKinds.open(List.of("salt_embers"), List.of(HuntKinds.common("is_hot/overworld"), BiomeTags.IS_BADLANDS)), ROAM));
		kinds.add(BeastKind.of("rockjaw_obsidian", "heavyfoot").rank(RARE)
			.element(EARTH, FIRE).strength(900.0, 18.0).speed(0.21).size(4.8F, 5.3F, 15.0)
			.leaves("plate", "jaw", HEART)
			.met(HuntKinds.deep(0), DIG));

		// 翼爪類: the wingclaw wyverns, walking on hind legs and folded wings, taking to the air to spit and dive
		kinds.add(BeastKind.of("scorchwing", "wingclaw")
			.element(FIRE, null).strength(760.0, 10.0).speed(0.24).size(3.5F, 4.6F, 13.0)
			.leaves("scale", "sac", HEART)
			.met(HuntKinds.open(List.of("udasru_anchor_hills", "udasru_bell_plains"), List.of(BiomeTags.IS_SAVANNA, BiomeTags.IS_HILL)), ROAM));
		kinds.add(BeastKind.of("scorchwing_rime", "wingclaw").rank(SUBSPECIES)
			.element(ICE, null).strength(760.0, 10.0).speed(0.24).size(3.5F, 4.6F, 13.0)
			.leaves("scale", "sac", GIZZARD)
			.met(HuntKinds.open(List.of("udasru_frost_ridge"), List.of(HuntKinds.common("is_snowy"), BiomeTags.IS_MOUNTAIN)), ROAM));
		kinds.add(BeastKind.of("scorchwing_azure", "wingclaw").rank(RARE)
			.element(THUNDER, FIRE).strength(760.0, 12.0).speed(0.25).size(3.7F, 4.8F, 14.0)
			.leaves("scale", "horn", HEART)
			.met(HuntKinds.storm(List.of("udasru_crystal_highland"), List.of(BiomeTags.IS_MOUNTAIN)), ROAM));

		// 毛牙類: the furfang apes, on their knuckles, rearing up to bring both fists down
		kinds.add(BeastKind.of("frostmane", "furfang")
			.element(ICE, null).strength(820.0, 12.0).speed(0.25).size(4.0F, 5.4F, 8.0)
			.leaves("pelt", "fist", GIZZARD)
			.met(HuntKinds.open(List.of("udasru_frost_ridge"), List.of(HuntKinds.common("is_snowy"), BiomeTags.IS_TAIGA)), ROAM));
		kinds.add(BeastKind.of("frostmane_miasma", "furfang").rank(SUBSPECIES)
			.element(POISON, null).strength(820.0, 12.0).speed(0.25).size(4.0F, 5.4F, 8.0)
			.leaves("pelt", "gland", GIZZARD)
			.met(HuntKinds.open(List.of("lantern_fen", "udasru_salt_marsh"), List.of(HuntKinds.common("is_swamp"))), ROAM));
		kinds.add(BeastKind.of("frostmane_gold", "furfang").rank(RARE)
			.element(THUNDER, null).strength(820.0, 14.0).speed(0.26).size(4.2F, 5.6F, 8.5)
			.leaves("pelt", "fist", HEART)
			.met(HuntKinds.storm(List.of("udasru_crystal_highland", "udasru_anchor_hills"), List.of(BiomeTags.IS_MOUNTAIN, BiomeTags.IS_HILL)), ROAM));

		// 迅牙類: the swiftfang hunters, long-legged and quick, gathering their element into their bodies
		kinds.add(BeastKind.of("stormhide", "swiftfang")
			.element(THUNDER, null).strength(680.0, 8.0).speed(0.32).size(2.8F, 4.0F, 12.0)
			.leaves("hide", "horn", HEART)
			.met(HuntKinds.open(List.of("udasru_bell_plains"), List.of(HuntKinds.common("is_plains"), BiomeTags.IS_SAVANNA)), ROAM));
		kinds.add(BeastKind.of("stormhide_mist", "swiftfang").rank(SUBSPECIES)
			.element(MIST, null).strength(680.0, 8.0).speed(0.32).size(2.8F, 4.0F, 12.0)
			.leaves("hide", "horn", GIZZARD)
			.met(HuntKinds.night(List.of("udasru_mist_rim", "udasru_shore"), List.of(BiomeTags.IS_BEACH, BiomeTags.IS_FOREST)), ROAM));
		kinds.add(BeastKind.of("stormhide_white", "swiftfang").rank(RARE)
			.element(THUNDER, ICE).strength(680.0, 10.0).speed(0.34).size(3.0F, 4.2F, 13.0)
			.leaves("hide", "horn", HEART)
			.met(HuntKinds.storm(List.of("udasru_frost_ridge"), List.of(HuntKinds.common("is_snowy"))), ROAM));

		// 長鱗類: the longscale serpents, swimming through sand and bursting up under their quarry
		kinds.add(BeastKind.of("dunecoil", "longscale")
			.element(EARTH, null).strength(1000.0, 12.0).speed(0.24).size(3.5F, 3.0F, 24.0)
			.leaves("scale", "fang", GIZZARD)
			.met(HuntKinds.open(List.of("udasru_salt_flats"), List.of(HuntKinds.common("is_desert"), BiomeTags.IS_BADLANDS)), ROAM));
		kinds.add(BeastKind.of("dunecoil_tide", "longscale").rank(SUBSPECIES)
			.element(WATER, null).strength(1000.0, 12.0).speed(0.24).size(3.5F, 3.0F, 24.0)
			.leaves("scale", "fang", GIZZARD)
			.met(HuntKinds.open(List.of("udasru_bell_bay", "udasru_shore"), List.of(BiomeTags.IS_BEACH)), ROAM));
		kinds.add(BeastKind.of("dunecoil_magma", "longscale").rank(RARE)
			.element(FIRE, null).strength(1000.0, 15.0).speed(0.25).size(3.7F, 3.2F, 26.0)
			.leaves("scale", "core", HEART)
			.met(HuntKinds.open(List.of("salt_embers"), List.of(HuntKinds.common("is_hot/overworld"))), ROAM));

		// 甲殼類: the shellback crabs, two great pincers under a spiked shell
		kinds.add(BeastKind.of("greatpincer", "shellback")
			.element(WATER, null).strength(950.0, 18.0).speed(0.2).size(5.0F, 5.0F, 9.0)
			.leaves("carapace", "claw", GIZZARD)
			.met(HuntKinds.open(List.of("rust_reef", "udasru_shore"), List.of(BiomeTags.IS_BEACH)), ROAM));
		kinds.add(BeastKind.of("greatpincer_salt", "shellback").rank(SUBSPECIES)
			.element(BLAST, null).strength(950.0, 18.0).speed(0.2).size(5.0F, 5.0F, 9.0)
			.leaves("carapace", "claw", HEART)
			.met(HuntKinds.open(List.of("salt_embers", "udasru_salt_flats"), List.of(HuntKinds.common("is_desert"))), ROAM));
		kinds.add(BeastKind.of("greatpincer_rust", "shellback").rank(RARE)
			.element(PARALYSIS, null).strength(950.0, 22.0).speed(0.21).size(5.3F, 5.3F, 10.0)
			.leaves("carapace", "claw", HEART)
			.met(HuntKinds.open(List.of("udasru_rust_wastes"), List.of(BiomeTags.IS_BADLANDS)), ROAM));

		// 節足類: the jointleg mantises, two scythes raised before the face on six arched legs
		kinds.add(BeastKind.of("scytheweaver", "jointleg")
			.element(POISON, null).strength(880.0, 17.0).speed(0.27).size(4.6F, 5.4F, 9.5)
			.leaves("chitin", "scythe", GIZZARD)
			.met(HuntKinds.open(List.of("udasru_mist_rim", "lantern_fen"), List.of(BiomeTags.IS_FOREST, BiomeTags.IS_JUNGLE)), ROAM));
		kinds.add(BeastKind.of("scytheweaver_dream", "jointleg").rank(SUBSPECIES)
			.element(SLEEP, null).strength(880.0, 17.0).speed(0.27).size(4.6F, 5.4F, 9.5)
			.leaves("chitin", "scythe", HEART)
			.met(HuntKinds.night(List.of("lantern_fen"), List.of(HuntKinds.common("is_swamp"))), ROAM));
		kinds.add(BeastKind.of("scytheweaver_silver", "jointleg").rank(RARE)
			.element(PARALYSIS, null).strength(880.0, 21.0).speed(0.29).size(4.9F, 5.7F, 10.0)
			.leaves("chitin", "scythe", HEART)
			.met(HuntKinds.deep(0), DIG));

		// 蛙躍類: the leaper toads, a drum of a throat and a tongue that reaches across a clearing
		kinds.add(BeastKind.of("drumbelly", "leaper")
			.element(POISON, null).strength(980.0, 16.0).speed(0.22).size(6.0F, 4.6F, 10.0)
			.leaves("hide", "sac", GIZZARD)
			.met(HuntKinds.open(List.of("lantern_fen"), List.of(HuntKinds.common("is_swamp"), BiomeTags.IS_RIVER)), ROAM));
		kinds.add(BeastKind.of("drumbelly_blast", "leaper").rank(SUBSPECIES)
			.element(BLAST, null).strength(980.0, 16.0).speed(0.22).size(6.0F, 4.6F, 10.0)
			.leaves("hide", "sac", HEART)
			.met(HuntKinds.open(List.of("udasru_salt_marsh"), List.of(HuntKinds.common("is_swamp"))), ROAM));
		kinds.add(BeastKind.of("drumbelly_jade", "leaper").rank(RARE)
			.element(SLEEP, POISON).strength(980.0, 19.0).speed(0.23).size(6.4F, 4.9F, 10.6)
			.leaves("hide", "sac", HEART)
			.met(HuntKinds.night(List.of("lantern_fen", "udasru_mist_rim"), List.of(HuntKinds.common("is_swamp"), BiomeTags.IS_JUNGLE)), ROAM));

		// 古龍類: the elders, of no line, the oldest and largest things in the mist
		kinds.add(BeastKind.of("mistcrown", "elder").rank(ELDER)
			.element(MIST, null).strength(1000.0, 20.0).speed(0.2).size(7.0F, 8.0F, 24.0)
			.leaves("scale", "horn", HEART)
			.met(HuntKinds.night(List.of("udasru_mist_rim"), List.of(BiomeTags.IS_MOUNTAIN, HuntKinds.common("is_plateau"))), ROAM));
		kinds.add(BeastKind.of("blazegale", "elder").rank(ELDER)
			.element(FIRE, null).strength(1000.0, 22.0).speed(0.2).size(7.0F, 8.0F, 24.0)
			.leaves("scale", "horn", HEART)
			.met(HuntKinds.open(List.of("salt_embers"), List.of(HuntKinds.common("is_hot/overworld"), BiomeTags.IS_BADLANDS)), ROAM));
		kinds.add(BeastKind.of("frostabyss", "elder").rank(ELDER)
			.element(ICE, null).strength(1000.0, 20.0).speed(0.2).size(7.0F, 8.0F, 24.0)
			.leaves("scale", "horn", HEART)
			.met(HuntKinds.storm(List.of("udasru_frost_ridge"), List.of(HuntKinds.common("is_snowy"), BiomeTags.IS_MOUNTAIN)), ROAM));
	}
}
