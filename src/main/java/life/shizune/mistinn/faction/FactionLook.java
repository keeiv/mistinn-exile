package life.shizune.mistinn.faction;

import java.util.List;
import java.util.stream.Stream;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.weapon.WeaponMaterial;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** The people of the factions: whose they are, how they are drawn and heard, and what they fight with. */
public enum FactionLook {
	BANDIT_1("bandit_1", Faction.BANDIT, false, Voice.MAN, Arms.BLADE),
	BANDIT_2("bandit_2", Faction.BANDIT, true, Voice.WOMAN, Arms.BLADE),
	BANDIT_3("bandit_3", Faction.BANDIT, false, Voice.MAN, Arms.BOW),
	MILITIA_1("militia_1", Faction.VILLAGE, false, Voice.MAN, Arms.BLADE),
	MILITIA_2("militia_2", Faction.VILLAGE, true, Voice.WOMAN, Arms.BLADE),
	MILITIA_3("militia_3", Faction.VILLAGE, false, Voice.MAN, Arms.BOW),
	/** The sergeant, the medic, and the lookout behind the mask. */
	PATROL_1("patrol_1", Faction.STATION, false, Voice.MAN, Arms.BLADE),
	PATROL_2("patrol_2", Faction.STATION, true, Voice.WOMAN, Arms.BLADE),
	PATROL_3("patrol_3", Faction.STATION, false, Voice.MASKED, Arms.GUN);

	/** Whose voice it is; from behind a mask it could be anyone's. */
	public enum Voice {
		MAN, WOMAN, MASKED
	}

	/** How they fight: hand to hand, with a bow, or with a long gun. */
	public enum Arms {
		BLADE, BOW, GUN
	}

	public final String id;
	public final Faction faction;
	public final boolean slim;
	public final Voice voice;
	public final Arms arms;

	FactionLook(final String id, final Faction faction, final boolean slim, final Voice voice, final Arms arms) {
		this.id = id;
		this.faction = faction;
		this.slim = slim;
		this.voice = voice;
		this.arms = arms;
	}

	public Identifier texture() {
		return Mistinn.id("textures/entity/faction/" + this.id + ".png");
	}

	/** What they carry: the militia what a village has at hand, the others weapons made to be fought with. */
	public Item weapon() {
		return switch (this) {
			case BANDIT_1 -> iron(WeaponStyle.SMASH);
			case MILITIA_2 -> Items.IRON_AXE;
			case BANDIT_3, MILITIA_3 -> Items.BOW;
			case MILITIA_1 -> Items.IRON_HOE;
			case PATROL_3 -> MistinnItems.FLINTLOCK;
			default -> iron(WeaponStyle.SLASH);
		};
	}

	private static Item iron(final WeaponStyle style) {
		return MistinnItems.WEAPONS.get(style).get(WeaponMaterial.IRON);
	}

	public static List<FactionLook> of(final Faction faction) {
		return Stream.of(values()).filter(look -> look.faction == faction).toList();
	}

	public static FactionLook byIndex(final int index) {
		FactionLook[] values = values();
		return values[Math.floorMod(index, values.length)];
	}
}
