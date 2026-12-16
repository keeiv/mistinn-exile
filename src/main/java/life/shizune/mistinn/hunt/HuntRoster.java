package life.shizune.mistinn.hunt;

import java.util.List;
import net.minecraft.tags.BiomeTags;

import static life.shizune.mistinn.hunt.BeastElement.EARTH;
import static life.shizune.mistinn.hunt.BeastElement.FIRE;
import static life.shizune.mistinn.hunt.BeastElement.BLAST;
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
	}
}
