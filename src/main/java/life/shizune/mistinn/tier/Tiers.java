package life.shizune.mistinn.tier;

import java.util.IdentityHashMap;
import java.util.Map;
import life.shizune.mistinn.registry.MistinnItems;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;

/**
 * The tier of any item. The mod's own items have fixed tiers; vanilla items follow their
 * material (iron I, gold II, emerald III, diamond IV, netherite V), a few treasures are listed,
 * and the rest fall back on vanilla rarity (common N, uncommon I, rare II, epic III).
 */
public final class Tiers {
	private static final Map<Item, Tier> FIXED = new IdentityHashMap<>();

	static {
		FIXED.put(MistinnItems.SALT, Tier.N);
		FIXED.put(MistinnItems.SALT_FANG, Tier.I);
		FIXED.put(MistinnItems.ANCHOR_BLADE, Tier.II);
		FIXED.put(MistinnItems.MIST_SPEAR, Tier.II);
		FIXED.put(MistinnItems.ORE_BELL, Tier.II);
		FIXED.put(MistinnItems.BELL_GREATSWORD, Tier.III);
		FIXED.put(MistinnItems.LANTERN_STAFF, Tier.III);
		FIXED.put(MistinnItems.TIDE_MAUL, Tier.IV);
		FIXED.put(MistinnItems.SNUFFER_HOOK, Tier.V);
		FIXED.put(MistinnItems.BELL_CLAPPER, Tier.V);
		FIXED.put(MistinnItems.RUST_RIM, Tier.V);
		FIXED.put(MistinnItems.SPLINT, Tier.N);
		FIXED.put(MistinnItems.TOURNIQUET, Tier.I);
		FIXED.put(MistinnItems.WHETSTONE, Tier.N);
		FIXED.put(MistinnItems.PAINKILLERS, Tier.III);
		// by its id alone it would pass for a piece of iron gear
		FIXED.put(MistinnItems.IRON_LIMB, Tier.III);
		FIXED.put(MistinnItems.POTENT_INJECTOR, Tier.IV);
		FIXED.put(MistinnItems.SURGERY_KIT, Tier.V);
		for (int i = 0; i < MistinnItems.ARMOR_REPAIR_KITS.size(); i++) {
			Tier kit = Tier.values()[Tier.III.ordinal() + i];
			FIXED.put(MistinnItems.ARMOR_REPAIR_KITS.get(i), kit);
			FIXED.put(MistinnItems.HELMET_REPAIR_KITS.get(i), kit);
		}
		FIXED.put(MistinnItems.GOLDEN_BELL, Tier.V);
		FIXED.put(MistinnItems.FROST_BELL, Tier.V);
		FIXED.put(MistinnItems.LAMP_OIL, Tier.II);
		FIXED.put(MistinnItems.GILT_DUST, Tier.III);
		FIXED.put(MistinnItems.RIME_SHARD, Tier.III);
		FIXED.put(MistinnItems.RUST_GOD_SALT, Tier.VI);
		FIXED.put(MistinnItems.SALT_BOMB, Tier.I);
		FIXED.put(MistinnItems.FLARE, Tier.II);
		FIXED.put(MistinnItems.FLASHBANG, Tier.II);
		FIXED.put(MistinnItems.RING_SMOKE, Tier.II);
		FIXED.put(MistinnItems.HUSHSMOKE, Tier.II);
		FIXED.put(MistinnItems.BELL_LURE, Tier.II);
		FIXED.put(life.shizune.mistinn.registry.GearBlocks.SINKSTAKE.asItem(), Tier.II);
		FIXED.put(life.shizune.mistinn.registry.GearBlocks.STORMWIRE.asItem(), Tier.II);
		FIXED.put(life.shizune.mistinn.registry.GearBlocks.BREACHING_CASK.asItem(), Tier.III);
		FIXED.put(life.shizune.mistinn.registry.GearBlocks.BLOODY_HAUNCH.asItem(), Tier.I);
		FIXED.put(MistinnItems.QUILL_WHISTLE, Tier.II);
		FIXED.put(MistinnItems.WENDRAKE_PLUME, Tier.II);
		for (int i = 0; i < life.shizune.mistinn.expedition.Salvage.KINDS.size(); i++) {
			FIXED.put(MistinnItems.SALVAGE.get(i), life.shizune.mistinn.expedition.Salvage.KINDS.get(i).tier());
		}
		FIXED.put(MistinnItems.GATE_CASSETTE, Tier.V);
		FIXED.put(MistinnItems.LAUNCH_KEY, Tier.V);
		FIXED.put(MistinnItems.SHIDA_NOTEBOOK, Tier.V);
		// cheap to make, and still tier VI: the only such piece
		FIXED.put(MistinnItems.NIGHT_VISION, Tier.VI);
		FIXED.put(MistinnItems.MOUTH_PLATE, Tier.III);
		FIXED.put(MistinnItems.FOX_TAIL, Tier.VII);
		FIXED.put(MistinnItems.MELLOW_WISH_PENDANT, Tier.VII);
		FIXED.put(MistinnItems.HUNTER_LETTER, Tier.VII);
		life.shizune.mistinn.registry.HuntItems.MELLOW_WISH_ARMOR.forEach(item -> FIXED.put(item, Tier.VII));
		// the great hunts and the forge after them
		for (Item item : new Item[] {life.shizune.mistinn.registry.HuntItems.CINDER_SCALE, life.shizune.mistinn.registry.HuntItems.GRINDMAW_SHELL}) {
			FIXED.put(item, Tier.IV);
		}
		for (Item item : new Item[] {life.shizune.mistinn.registry.HuntItems.CINDER_HEART, life.shizune.mistinn.registry.HuntItems.GRINDMAW_GIZZARD,
			life.shizune.mistinn.registry.HuntItems.CARBON_FURNACE, life.shizune.mistinn.registry.ReactorBlocks.CORE_ITEM,
			life.shizune.mistinn.registry.ReactorBlocks.GLOWING_OBSIDIAN_ITEM}) {
			FIXED.put(item, Tier.V);
		}
		life.shizune.mistinn.registry.HuntItems.RAGEHEARTS.forEach(heart -> FIXED.put(heart, Tier.VI));
		FIXED.put(life.shizune.mistinn.registry.HuntItems.CORE_SHARD, Tier.V);
		for (Item item : new Item[] {life.shizune.mistinn.registry.HuntItems.CINDER_GEM, life.shizune.mistinn.registry.HuntItems.GRINDMAW_GEM, life.shizune.mistinn.registry.HuntItems.MIST_CRYSTAL,
			life.shizune.mistinn.registry.HuntItems.CARBON_GOLD, life.shizune.mistinn.registry.HuntItems.REFINED_DIAMOND,
			life.shizune.mistinn.registry.HuntItems.CARBON_STONE_TEMPLATE, life.shizune.mistinn.registry.HuntItems.CARBON_SILVER,
			life.shizune.mistinn.registry.HuntItems.CARBON_SILVER_TEMPLATE}) {
			FIXED.put(item, Tier.VI);
		}
		// the frostsilver edition's silver, worth what gold is
		for (Item item : new Item[] {life.shizune.mistinn.registry.HuntItems.SILVER_ORE, life.shizune.mistinn.registry.HuntItems.DEEPSLATE_SILVER_ORE,
			life.shizune.mistinn.registry.HuntItems.RAW_SILVER, life.shizune.mistinn.registry.HuntItems.RAW_SILVER_BLOCK,
			life.shizune.mistinn.registry.HuntItems.SILVER_NUGGET, life.shizune.mistinn.registry.HuntItems.SILVER_INGOT,
			life.shizune.mistinn.registry.HuntItems.SILVER_BLOCK}) {
			FIXED.put(item, Tier.II);
		}
		FIXED.put(life.shizune.mistinn.registry.HuntItems.GOGGLE_BENCH, Tier.II);
		FIXED.put(life.shizune.mistinn.registry.HuntItems.HUNTERS_LEDGER, Tier.III);
		FIXED.put(life.shizune.mistinn.registry.HuntItems.UNBINDING_STAND, Tier.V);
		FIXED.put(life.shizune.mistinn.registry.HuntItems.WORKS_POST, Tier.IV);
		FIXED.put(life.shizune.mistinn.registry.HuntItems.HUNT_PLAQUE, Tier.V);
		life.shizune.mistinn.registry.HuntItems.allArmor().forEach(item -> FIXED.put(item, Tier.VI));
		life.shizune.mistinn.registry.HuntTools.all().forEach(item -> FIXED.put(item, life.shizune.mistinn.registry.HuntTools.material(item).tier));
		// what the great beasts leave: the hide, the trophy, the gem
		for (life.shizune.mistinn.hunt.BeastKind kind : life.shizune.mistinn.hunt.HuntKinds.all()) {
			FIXED.put(kind.hideItem(), Tier.IV);
			FIXED.put(kind.trophyItem(), Tier.V);
			if (kind.gemItem() != null) {
				FIXED.put(kind.gemItem(), Tier.VI);
			}
		}
		MistinnItems.WEAPONS.values().forEach(byMaterial -> byMaterial.forEach((material, item) -> FIXED.put(item, material.tier)));
		MistinnItems.SCABBARDS.forEach((material, item) -> FIXED.put(item, material.tier));
		life.shizune.mistinn.registry.BowItems.HUNTING_BOWS.forEach((material, item) -> FIXED.put(item, material.tier));
		// every line's helmets, body armour, packs and rigs, each at its own tier
		for (int i = 0; i < MistinnItems.HELMETS.size(); i++) {
			FIXED.put(MistinnItems.HELMETS.get(i), life.shizune.mistinn.gear.Gear.HELMETS.get(i).tier());
			FIXED.put(MistinnItems.ARMORS.get(i), life.shizune.mistinn.gear.Gear.ARMORS.get(i).tier());
		}
		for (int i = 0; i < MistinnItems.BACKPACKS.size(); i++) {
			FIXED.put(MistinnItems.BACKPACKS.get(i), life.shizune.mistinn.gear.Gear.BACKPACKS.get(i).tier());
		}
		for (int i = 0; i < MistinnItems.RIGS.size(); i++) {
			FIXED.put(MistinnItems.RIGS.get(i), life.shizune.mistinn.gear.Gear.RIGS.get(i).tier());
		}
		for (Tier tier : Tier.values()) {
			if (tier.ordinal() < MistinnItems.MASKS.size()) {
				FIXED.put(MistinnItems.MASKS.get(tier.ordinal()), tier);
			}
			if (tier.ordinal() < MistinnItems.LEGGINGS.size()) {
				FIXED.put(MistinnItems.LEGGINGS.get(tier.ordinal()), tier);
				FIXED.put(MistinnItems.BOOTS.get(tier.ordinal()), tier);
			}
		}
		for (Item item : new Item[] {Items.NETHER_STAR, Items.DRAGON_EGG, Items.BEACON, Items.ENCHANTED_GOLDEN_APPLE}) {
			FIXED.put(item, Tier.VI);
		}
		for (Item item : new Item[] {Items.ELYTRA, Items.TOTEM_OF_UNDYING, Items.HEAVY_CORE, Items.MACE, Items.ANCIENT_DEBRIS, Items.TRIDENT}) {
			FIXED.put(item, Tier.V);
		}
		for (Item item : new Item[] {Items.DIAMOND_ORE, Items.DEEPSLATE_DIAMOND_ORE, Items.ECHO_SHARD}) {
			FIXED.put(item, Tier.IV);
		}
	}

	private Tiers() {
	}

	public static Tier of(final ItemStack stack) {
		return stack.isEmpty() ? Tier.N : of(stack.getItem(), stack.getRarity());
	}

	public static Tier of(final Item item, final Rarity rarity) {
		Tier fixed = FIXED.get(item);
		if (fixed != null) {
			return fixed;
		}
		String name = BuiltInRegistries.ITEM.getKey(item).getPath();
		if (name.contains("netherite")) {
			return Tier.V;
		}
		if (name.contains("diamond")) {
			return Tier.IV;
		}
		if (name.contains("emerald")) {
			return Tier.III;
		}
		if (name.startsWith("golden_") || name.startsWith("gold_") || name.equals("raw_gold")) {
			return Tier.II;
		}
		if (name.startsWith("iron_") || name.equals("raw_iron") || name.startsWith("chainmail_")) {
			return Tier.I;
		}
		return switch (rarity) {
			case COMMON -> Tier.N;
			case UNCOMMON -> Tier.I;
			case RARE -> Tier.II;
			case EPIC -> Tier.III;
		};
	}
}
