package life.shizune.mistinn.registry;

import java.util.List;
import java.util.function.Function;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.forge.CarbonArmor;
import life.shizune.mistinn.hunt.Rageheart;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.level.block.Block;

/**
 * What the great hunts and the forge after them bring: the parts the two great beasts leave, what the carbon furnace makes of
 * them, the sets past netherite, and the forge's blocks as items; and the frostsilver edition's silver, from the ore to
 * the high-carbon silver its forge makes in place of the gilded edition's high-carbon gold. Both editions carry all of it,
 * so either can trade with the other; which line a hunter can forge is their edition's
 * ({@link life.shizune.mistinn.edition.Exclusives}). The weapons of the two sets are made with the
 * other material weapons ({@link life.shizune.mistinn.weapon.WeaponMaterial}).
 */
public final class HuntItems {
	public static final Item TWIN_THORN = register("twin_thorn", Item::new, new Item.Properties().stacksTo(16).rarity(Rarity.EPIC));
	public static final Item AZURE_BLOOM = register("azure_bloom", Item::new, new Item.Properties().stacksTo(16).rarity(Rarity.EPIC));
	public static final Item UNFADING_BLOOM = register("unfading_bloom", Item::new, new Item.Properties().stacksTo(16).rarity(Rarity.EPIC));
	/** 燼甲片, 燼心炭, 燼脊玉: the cinderback's plates, the coal of its heart, and the rare gem grown in its spine. */
	public static final Item CINDER_SCALE = register("cinder_scale", Item::new, new Item.Properties().rarity(Rarity.UNCOMMON).fireResistant());
	public static final Item CINDER_HEART = register("cinder_heart", Item::new, new Item.Properties().rarity(Rarity.RARE).fireResistant());
	public static final Item CINDER_GEM = register("cinder_gem", Item::new, new Item.Properties().stacksTo(16).rarity(Rarity.EPIC).fireResistant());
	/** 磨晶殼, 研磨砂囊, 磨晶玉: the grindmaw's shell, the gizzard of grit it grinds ore in, and its rare gem. */
	public static final Item GRINDMAW_SHELL = register("grindmaw_shell", Item::new, new Item.Properties().rarity(Rarity.UNCOMMON));
	public static final Item GRINDMAW_GIZZARD = register("grindmaw_gizzard", Item::new, new Item.Properties().rarity(Rarity.RARE));
	public static final Item GRINDMAW_GEM = register("grindmaw_gem", Item::new, new Item.Properties().stacksTo(16).rarity(Rarity.EPIC));
	/** 霧蝕結晶: what the deep mist leaves in a beast it has eaten into. */
	public static final Item MIST_CRYSTAL = register("mist_crystal", Item::new, new Item.Properties().stacksTo(16).rarity(Rarity.EPIC));
	/** 焰, 霜, 雷, 瘴, 霧狂核 and their shards: what a frenzied beast's heart has hardened into ({@link Rageheart}), in the order of its kinds. */
	public static final List<Item> RAGEHEARTS = java.util.Arrays.stream(Rageheart.values())
		.map(heart -> register(heart.id(), Item::new, new Item.Properties().stacksTo(16).rarity(Rarity.EPIC).fireResistant())).toList();
	public static final Item CORE_SHARD = register("core_shard", Item::new, new Item.Properties().rarity(Rarity.RARE).fireResistant());
	/** 高碳金, 提煉鑽, 金碳石模板: what the carbon furnace makes. */
	public static final Item CARBON_GOLD = register("carbon_gold", Item::new, new Item.Properties().rarity(Rarity.RARE).fireResistant());
	public static final Item REFINED_DIAMOND = register("refined_diamond", Item::new, new Item.Properties().rarity(Rarity.RARE));
	public static final Item CARBON_STONE_TEMPLATE = register("carbon_stone_template", Item::new, new Item.Properties().rarity(Rarity.EPIC).fireResistant());

	/** 粗銀, 銀粒, 銀錠: silver from the ore, worked the way gold is. */
	public static final Item RAW_SILVER = register("raw_silver", Item::new, new Item.Properties());
	public static final Item SILVER_NUGGET = register("silver_nugget", Item::new, new Item.Properties());
	public static final Item SILVER_INGOT = register("silver_ingot", Item::new, new Item.Properties());
	/** 高碳銀, 銀碳石模板: the frostsilver forge's high-carbon metal and its template. */
	public static final Item CARBON_SILVER = register("carbon_silver", Item::new, new Item.Properties().rarity(Rarity.RARE).fireResistant());
	public static final Item CARBON_SILVER_TEMPLATE = register("carbon_silver_template", Item::new,
		new Item.Properties().rarity(Rarity.EPIC).fireResistant());

	/** The sets, each helmet, chestplate, leggings and boots in that order. */
	public static final List<Item> CARBON_GOLD_ARMOR = armor(CarbonArmor.Set.CARBON_GOLD, Rarity.RARE, "mistinn:carbon_gold_repair");
	public static final List<Item> LIBERATED_ARMOR = armor(CarbonArmor.Set.LIBERATED, Rarity.EPIC, "mistinn:liberated_repair");
	public static final List<Item> CARBON_SILVER_ARMOR = armor(CarbonArmor.Set.CARBON_SILVER, Rarity.RARE, "mistinn:carbon_silver_repair");
	public static final List<Item> LIBERATED_SILVER_ARMOR = armor(CarbonArmor.Set.LIBERATED_SILVER, Rarity.EPIC, "mistinn:liberated_silver_repair");
	/** 予願: in the creative tab and nowhere else, so not among {@link #allArmor}. */
	public static final List<Item> MELLOW_WISH_ARMOR = armor(CarbonArmor.Set.MELLOW_WISH, Rarity.EPIC, "mistinn:liberated_repair");

	public static final Item SILVER_ORE = block(HuntBlocks.SILVER_ORE, Rarity.COMMON);
	public static final Item DEEPSLATE_SILVER_ORE = block(HuntBlocks.DEEPSLATE_SILVER_ORE, Rarity.COMMON);
	public static final Item RAW_SILVER_BLOCK = block(HuntBlocks.RAW_SILVER_BLOCK, Rarity.COMMON);
	public static final Item SILVER_BLOCK = block(HuntBlocks.SILVER_BLOCK, Rarity.COMMON);

	public static final Item CARBON_FURNACE = block(HuntBlocks.CARBON_FURNACE, Rarity.RARE);
	public static final Item GOGGLE_BENCH = block(HuntBlocks.GOGGLE_BENCH, Rarity.COMMON);
	public static final Item HUNTERS_LEDGER = block(HuntBlocks.HUNTERS_LEDGER, Rarity.UNCOMMON);

	public static final Item UNBINDING_STAND = block(HuntBlocks.UNBINDING_STAND, Rarity.RARE);
	public static final Item WORKS_POST = block(HuntBlocks.WORKS_POST, Rarity.UNCOMMON);
	public static final Item HUNT_PLAQUE = block(HuntBlocks.HUNT_PLAQUE, Rarity.EPIC);
	/** What great beasts leave: their hides and plates, and what is harder to come by; their gems are in neither. */
	public static final TagKey<Item> HIDES = TagKey.create(Registries.ITEM, Mistinn.id("beast_hides"));
	public static final TagKey<Item> INNARDS = TagKey.create(Registries.ITEM, Mistinn.id("beast_innards"));

	private HuntItems() {
	}

	/**
	 * Everything here as the creative tab shows it: the parts, the forge's makings, the armour, the two blocks, the reactor.
	 * The silver is gone from it ({@link life.shizune.mistinn.edition.Vanished}).
	 */
	public static List<Item> shown() {
		List<Item> all = new java.util.ArrayList<>(List.of(CINDER_SCALE, CINDER_HEART, CINDER_GEM, GRINDMAW_SHELL, GRINDMAW_GIZZARD, GRINDMAW_GEM, MIST_CRYSTAL,
			TWIN_THORN, AZURE_BLOOM, UNFADING_BLOOM,
			CARBON_GOLD, CARBON_SILVER, REFINED_DIAMOND, CARBON_STONE_TEMPLATE, CARBON_SILVER_TEMPLATE));
		all.addAll(RAGEHEARTS);
		all.add(CORE_SHARD);
		all.addAll(allArmor());
		all.addAll(HuntTools.all());
		all.addAll(life.shizune.mistinn.hunt.HuntKinds.drops());
		all.add(CARBON_FURNACE);
		all.add(GOGGLE_BENCH);
		all.add(HUNTERS_LEDGER);
		all.add(UNBINDING_STAND);
		all.add(WORKS_POST);
		all.add(HUNT_PLAQUE);
		all.addAll(ReactorBlocks.all());
		return all;
	}

	/** Every piece of every set that can be forged. */
	public static List<Item> allArmor() {
		return java.util.stream.Stream.of(CARBON_GOLD_ARMOR, LIBERATED_ARMOR, CARBON_SILVER_ARMOR, LIBERATED_SILVER_ARMOR).flatMap(List::stream).toList();
	}

	private static List<Item> armor(final CarbonArmor.Set set, final Rarity rarity, final String repair) {
		ResourceKey<EquipmentAsset> asset = ResourceKey.create(EquipmentAssets.ROOT_ID, Mistinn.id(set.id));
		TagKey<Item> repairs = TagKey.create(Registries.ITEM, Identifier.parse(repair));
		return set.pieces.stream().map(piece -> {
			Identifier id = Mistinn.id(set.id + "." + piece.kind());
			ItemAttributeModifiers.Builder attributes = ItemAttributeModifiers.builder()
				.add(Attributes.ARMOR, new AttributeModifier(id, piece.armor(), AttributeModifier.Operation.ADD_VALUE), piece.group())
				.add(Attributes.ARMOR_TOUGHNESS, new AttributeModifier(id, piece.toughness(), AttributeModifier.Operation.ADD_VALUE), piece.group())
				.add(Attributes.KNOCKBACK_RESISTANCE, new AttributeModifier(id, piece.knockbackResistance(), AttributeModifier.Operation.ADD_VALUE), piece.group());
			if (set == CarbonArmor.Set.MELLOW_WISH) {
				// lighter on their feet with every piece, quicker of hand, and four blocks further to fall before the ground is felt
				attributes.add(Attributes.SAFE_FALL_DISTANCE, new AttributeModifier(id, 4.0, AttributeModifier.Operation.ADD_VALUE), piece.group())
					.add(Attributes.MOVEMENT_SPEED, new AttributeModifier(id, 0.05, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL), piece.group())
					.add(Attributes.ATTACK_SPEED, new AttributeModifier(id, 0.05, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL), piece.group());
			}
			return register(set.id + "_" + piece.kind(), Item::new, new Item.Properties()
				.durability(piece.durability())
				.attributes(attributes.build())
				.component(DataComponents.EQUIPPABLE, Equippable.builder(piece.slot()).setEquipSound(SoundEvents.ARMOR_EQUIP_NETHERITE).setAsset(asset).build())
				.repairable(repairs)
				.enchantable(15)
				.rarity(rarity)
				.fireResistant());
		}).toList();
	}

	private static Item block(final Block block, final Rarity rarity) {
		return register(BuiltInRegistries.BLOCK.getKey(block).getPath(), p -> new BlockItem(block, p), new Item.Properties().useBlockDescriptionPrefix().rarity(rarity));
	}

	private static Item register(final String name, final Function<Item.Properties, Item> factory, final Item.Properties properties) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Mistinn.id(name));
		Item item = factory.apply(properties.setId(key));
		if (item instanceof BlockItem blockItem) {
			blockItem.registerBlocks(Item.BY_BLOCK, item);
		}
		return Registry.register(BuiltInRegistries.ITEM, key, item);
	}

	public static void init() {
		// loading the class registers the fields above; the vanilla tools forged over come after the armour
		HuntTools.init();
		life.shizune.mistinn.hunt.HuntKinds.items((name, properties) -> register(name, Item::new, properties));
	}
}
