package life.shizune.mistinn.registry;

import java.util.List;
import java.util.Map;
import life.shizune.mistinn.tool.ThrowableToolItem;
import life.shizune.mistinn.weapon.ElementArrowItem;
import life.shizune.mistinn.weapon.WeaponMaterial;
import net.fabricmc.fabric.api.item.v1.BlockTransformerHelper;
import net.fabricmc.fabric.api.item.v1.DefaultItemComponentEvents;
import net.fabricmc.fabric.api.registry.FlammableBlockRegistry;
import net.fabricmc.fabric.api.registry.LandPathTypeRegistry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.dispenser.BoatDispenseItemBehavior;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.Compostable;
import net.minecraft.world.item.component.CookingFuel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.levelgen.feature.stateproviders.CopyPropertiesProvider;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.storage.loot.providers.number.floats.ContextFloatProviders;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProvider;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;

/**
 * What the game does with any wood and any plant, for the mod's own: wood burns in a furnace as long as the game's own
 * piece of the same shape, plants go into a composter, an axe takes the bark off a mist pine log, and a dispenser looses
 * the arrows, throws what is thrown and sets the boats afloat; a plant that pricks is walked round. Added beside the game's lists, never over them, so another
 * mod's wood keeps its place there.
 */
public final class PlainUses {
	/** How long each burns. */
	private static final Map<ResourceKey<ContextIntProvider>, List<Item>> FUEL = Map.of(
		ContextIntProviders.COOKING_TIME_WOOD_BLOCKS, List.of(MistinnItems.MIST_PINE_LOG, MistinnItems.STRIPPED_MIST_PINE_LOG, MistinnItems.MIST_PINE_PLANKS,
			MistinnItems.MIST_PINE_STAIRS, MistinnItems.MIST_PINE_FENCE, MistinnItems.MIST_PINE_FENCE_GATE, MistinnItems.MIST_PINE_TRAPDOOR,
			MistinnItems.MIST_PINE_PRESSURE_PLATE, MistinnItems.CHARRED_LOG, MistinnItems.UDASRU_TIMBER, HomeBlocks.MIST_PINE_WOOD.asItem(),
			HomeBlocks.STRIPPED_MIST_PINE_WOOD.asItem(), HomeBlocks.MIST_PINE_SHELF.asItem(), HomeBlocks.WEAPON_RACK.asItem(), HomeBlocks.DRYING_RACK.asItem(), FieldBlocks.BARRICADE.asItem()),
		ContextIntProviders.COOKING_TIME_WOOD_SLABS, List.of(MistinnItems.MIST_PINE_SLAB),
		ContextIntProviders.COOKING_TIME_WOOD_ITEMS_LARGE, List.of(MistinnItems.MIST_PINE_DOOR, MistinnItems.MIST_PINE_SIGN),
		ContextIntProviders.COOKING_TIME_WOOD_ITEMS_EXTRA_SMALL, List.of(MistinnItems.MIST_PINE_BUTTON),
		ContextIntProviders.COOKING_TIME_HANGING_SIGNS, List.of(MistinnItems.MIST_PINE_HANGING_SIGN),
		ContextIntProviders.COOKING_TIME_BOATS, List.of(MistinnItems.MIST_PINE_BOAT, MistinnItems.MIST_PINE_CHEST_BOAT),
		ContextIntProviders.COOKING_TIME_DRY_PLANTS, List.of(MistinnItems.DRY_TUSSOCK, HomeBlocks.MIST_PINE_SAPLING.asItem()));
	/** How much each fills a composter. */
	private static final Map<ResourceKey<ContextIntProvider>, List<Item>> COMPOST = Map.of(
		ContextIntProviders.COMPOSTABLE_LOW, List.of(HomeBlocks.MIST_PINE_SAPLING.asItem(), MistinnItems.MIST_PINE_LEAVES, MistinnItems.JADE_GRASS, MistinnItems.DRY_TUSSOCK,
			MistinnItems.CRIMSON_MOSS_CARPET, MistinnItems.LANTERN_MOSS, MistinnItems.CHAIN_KELP),
		ContextIntProviders.COMPOSTABLE_LOW_MEDIUM, List.of(MistinnItems.MIST_REED, MistinnItems.LANTERN_REED),
		ContextIntProviders.COMPOSTABLE_MEDIUM, List.of(MistinnItems.JADE_FERN, MistinnItems.CRIMSON_MOSS, MistinnItems.DAMP_FOOD));

	private PlainUses() {
	}

	public static void register() {
		BlockTransformerHelper.registerStripping(MistinnBlocks.MIST_PINE_LOG, new CopyPropertiesProvider(MistinnBlocks.STRIPPED_MIST_PINE_LOG));
		BlockTransformerHelper.registerStripping(HomeBlocks.MIST_PINE_WOOD, new CopyPropertiesProvider(HomeBlocks.STRIPPED_MIST_PINE_WOOD));
		for (Item item : BuiltInRegistries.ITEM) {
			if (item instanceof ElementArrowItem || item instanceof ThrowableToolItem) {
				DispenserBlock.registerProjectileBehavior(item);
			}
		}
		// as easily as any other wood
		FlammableBlockRegistry fire = FlammableBlockRegistry.getDefaultInstance();
		for (Block plank : List.of(MistinnBlocks.MIST_PINE_PLANKS, MistinnBlocks.MIST_PINE_STAIRS, MistinnBlocks.MIST_PINE_SLAB, MistinnBlocks.MIST_PINE_FENCE,
			MistinnBlocks.MIST_PINE_FENCE_GATE)) {
			fire.add(plank, 5, 20);
		}
		for (Block log : List.of(MistinnBlocks.MIST_PINE_LOG, MistinnBlocks.STRIPPED_MIST_PINE_LOG, HomeBlocks.MIST_PINE_WOOD,
			HomeBlocks.STRIPPED_MIST_PINE_WOOD)) {
			fire.add(log, 5, 5);
		}
		fire.add(MistinnBlocks.MIST_PINE_LEAVES, 30, 60);
		fire.add(HomeBlocks.MIST_PINE_SHELF, 30, 20);
		fire.add(HomeBlocks.WEAPON_RACK, 5, 20);
		fire.add(HomeBlocks.DRYING_RACK, 5, 20);
		fire.add(FieldBlocks.BARRICADE, 5, 20);
		HomeBlocks.rugs().forEach(rug -> fire.add(rug, 60, 20));
		// creatures walk round the rift's thorns as they do round a berry bush
		LandPathTypeRegistry.register(MistinnBlocks.BLOOD_THORN, PathType.DAMAGING, PathType.DAMAGING_IN_NEIGHBOR);
		DispenserBlock.registerBehavior(MistinnItems.MIST_PINE_BOAT, new BoatDispenseItemBehavior(MistinnEntities.MIST_PINE_BOAT));
		DispenserBlock.registerBehavior(MistinnItems.MIST_PINE_CHEST_BOAT, new BoatDispenseItemBehavior(MistinnEntities.MIST_PINE_CHEST_BOAT));
		DefaultItemComponentEvents.MODIFY.register(items -> {
			FUEL.forEach((time, wood) -> items.modify(wood, (parts, item) -> parts.set(DataComponents.COOKING_FUEL, fuel(time))));
			items.modify(MistinnItems.WEAPONS.values().stream().map(made -> made.get(WeaponMaterial.WOOD)).toList(),
				(parts, item) -> parts.set(DataComponents.COOKING_FUEL, fuel(ContextIntProviders.COOKING_TIME_WOOD_ITEMS_LARGE)));
			items.modify(List.of(MistinnItems.SCABBARDS.get(WeaponMaterial.WOOD), BowItems.HUNTING_BOWS.get(WeaponMaterial.WOOD)),
				(parts, item) -> parts.set(DataComponents.COOKING_FUEL, fuel(ContextIntProviders.COOKING_TIME_WOOD_ITEMS_LARGE)));
			COMPOST.forEach((layers, plants) -> items.modify(plants, (parts, item) -> parts.set(DataComponents.COMPOSTABLE, new Compostable(layers))));
		});
	}

	private static CookingFuel fuel(final ResourceKey<ContextIntProvider> time) {
		return new CookingFuel(time, ContextFloatProviders.COOKING_DEFAULT_SPEED_MULTIPLIER);
	}
}
