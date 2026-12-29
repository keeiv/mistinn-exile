package life.shizune.mistinn.registry;

import life.shizune.mistinn.Mistinn;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import life.shizune.mistinn.weapon.WeaponMaterial;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.minecraft.world.item.ItemStack;

/** The creative tab that lists the mod's items. */
public final class MistinnTab {
	public static final CreativeModeTab TAB = Registry.register(
		BuiltInRegistries.CREATIVE_MODE_TAB,
		Mistinn.id("main"),
		FabricCreativeModeTab.builder()
			.title(Component.translatable("itemGroup.mistinn"))
			.icon(() -> new ItemStack(MistinnItems.CRYSTAL_CORE))
			.displayItems((parameters, output) -> {
				output.accept(MistinnItems.ANCHOR_BLADE);
				output.accept(MistinnItems.BELL_GREATSWORD);
				output.accept(MistinnItems.MIST_SPEAR);
				output.accept(MistinnItems.SALT_FANG);
				output.accept(MistinnItems.SNUFFER_HOOK);
				output.accept(MistinnItems.LANTERN_STAFF);
				output.accept(MistinnItems.TIDE_MAUL);
				output.accept(MistinnItems.BELL_CLAPPER);
				output.accept(MistinnItems.RUST_RIM);
				for (WeaponMaterial material : WeaponMaterial.values()) {
					for (WeaponStyle style : WeaponStyle.values()) {
						output.accept(MistinnItems.WEAPONS.get(style).get(material));
					}
					output.accept(MistinnItems.SCABBARDS.get(material));
					if (material.obtainable()) {
						output.accept(BowItems.HUNTING_BOWS.get(material));
					}
				}
				HuntItems.MELLOW_WISH_ARMOR.forEach(output::accept);
				output.accept(MistinnItems.RIGS.getLast());
				output.accept(MistinnItems.BACKPACKS.getLast());
				output.accept(MistinnItems.MELLOW_WISH_PENDANT);
				output.accept(MistinnItems.HUNTER_GUIDE);
				output.accept(MistinnItems.SKYTOW_CASE);
				output.accept(MistinnItems.FOX_TAIL);
				output.accept(MistinnItems.HUNTER_LETTER);
				output.accept(MistinnItems.GOLDEN_BELL);
				output.accept(MistinnItems.ORE_BELL);
				output.accept(MistinnItems.POTENT_INJECTOR);
				output.accept(MistinnItems.SURGERY_KIT);
				output.accept(MistinnItems.PAINKILLERS);
				output.accept(MistinnItems.TOURNIQUET);
				output.accept(MistinnItems.SPLINT);
				output.accept(MistinnItems.IRON_LIMB);
				output.accept(MistinnItems.WHETSTONE);
				MistinnItems.ARMOR_REPAIR_KITS.forEach(output::accept);
				life.shizune.mistinn.registry.HuntItems.shown().forEach(output::accept);
				MistinnItems.HELMET_REPAIR_KITS.forEach(output::accept);
				output.accept(MistinnItems.LAMP_STAND);
				HomeBlocks.shown().forEach(output::accept);
				output.accept(HomeEntities.PRACTICE_POST_ITEM);
				FieldBlocks.shown().forEach(output::accept);
				GearBlocks.shown().forEach(output::accept);
				output.accept(MistinnItems.MARKER_BEACON);
				output.accept(MistinnItems.REDSTONE_SOIL);
				output.accept(MistinnItems.GRASS_REDSTONE_SOIL);
				output.accept(MistinnItems.RIFT_TURF);
				output.accept(MistinnItems.RIFT_SOIL);
				stone(output, MistinnItems.SCORCHED_STONE);
				output.accept(MistinnItems.CRIMSON_MOSS);
				output.accept(MistinnItems.CRIMSON_MOSS_CARPET);
				output.accept(MistinnItems.BLOOD_THORN);
				output.accept(MistinnItems.RIFT_CRYSTAL_BUD);
				output.accept(MistinnItems.RIFT_CRYSTAL_CLUSTER);
				output.accept(MistinnItems.RIFT_CRYSTAL_BLOCK);
				output.accept(MistinnItems.CHARRED_LOG);
				output.accept(MistinnItems.RIFT_SHARD);
				output.accept(MistinnItems.JADE_TURF);
				output.accept(MistinnItems.VEIN_SOIL);
				output.accept(MistinnItems.VEIN_STONE);
				stone(output, MistinnItems.VEIN_STONE_POLISHED);
				stone(output, MistinnItems.VEIN_STONE_BRICKS);
				output.accept(MistinnItems.VEIN_CRYSTAL_ORE);
				output.accept(MistinnItems.BLAST_ARROW);
				output.accept(MistinnItems.FROST_ARROW);
				output.accept(MistinnItems.SHOCK_ARROW);
				output.accept(MistinnItems.GILT_ARROW);
				output.accept(MistinnItems.VENOM_ARROW);
				output.accept(MistinnItems.NUMB_ARROW);
				output.accept(MistinnItems.SLUMBER_ARROW);
				output.accept(MistinnItems.DETECTOR);
				output.accept(MistinnItems.NIGHT_VISION);
				output.accept(MistinnItems.MOUTH_PLATE);
				output.accept(MistinnItems.MIST_PINE_LOG);
				output.accept(MistinnItems.MIST_PINE_PLANKS);
				output.accept(MistinnItems.MIST_PINE_STAIRS);
				output.accept(MistinnItems.MIST_PINE_SLAB);
				output.accept(MistinnItems.MIST_PINE_FENCE);
				output.accept(MistinnItems.MIST_PINE_FENCE_GATE);
				output.accept(MistinnItems.MIST_PINE_DOOR);
				output.accept(MistinnItems.MIST_PINE_TRAPDOOR);
				output.accept(MistinnItems.MIST_PINE_BUTTON);
				output.accept(MistinnItems.MIST_PINE_PRESSURE_PLATE);
				output.accept(MistinnItems.STRIPPED_MIST_PINE_LOG);
				HomeBlocks.pine().forEach(output::accept);
				output.accept(MistinnItems.MIST_PINE_SIGN);
				output.accept(MistinnItems.MIST_PINE_HANGING_SIGN);
				output.accept(MistinnItems.MIST_PINE_BOAT);
				output.accept(MistinnItems.MIST_PINE_CHEST_BOAT);
				output.accept(MistinnItems.MIST_PINE_LEAVES);
				output.accept(MistinnItems.UDASRU_STONE_BRICKS);
				output.accept(MistinnItems.UDASRU_STONE_BRICK_STAIRS);
				output.accept(MistinnItems.UDASRU_STONE_BRICK_SLAB);
				output.accept(MistinnItems.UDASRU_STONE_BRICK_WALL);
				output.accept(MistinnItems.UDASRU_ROOF_TILES);
				output.accept(MistinnItems.UDASRU_ROOF_TILE_STAIRS);
				output.accept(MistinnItems.UDASRU_ROOF_TILE_SLAB);
				output.accept(MistinnItems.UDASRU_PLASTER);
				output.accept(MistinnItems.UDASRU_TIMBER);
				stone(output, MistinnItems.SALT_CRUST);
				output.accept(MistinnItems.RUST_SOIL);
				output.accept(MistinnItems.BELL_BRONZE);
				output.accept(MistinnItems.SALT_CINDER);
				stone(output, MistinnItems.SALT_CINDER_BRICKS);
				output.accept(MistinnItems.RUST_VENT);
				output.accept(MistinnItems.SALT_STALK);
				output.accept(MistinnItems.SALT_DRIP);
				output.accept(MistinnItems.RUST_TIDE_STONE);
				stone(output, MistinnItems.RUST_TIDE_BRICKS);
				output.accept(MistinnItems.TIDE_MOSS);
				output.accept(MistinnItems.CHAIN_KELP);
				stone(output, MistinnItems.ANCHOR_IRON);
				output.accept(MistinnItems.JADE_GRASS);
				output.accept(MistinnItems.JADE_FERN);
				output.accept(MistinnItems.MIST_REED);
				output.accept(MistinnItems.FEN_PEAT);
				output.accept(MistinnItems.FEN_MIRE);
				output.accept(MistinnItems.LANTERN_MOSS);
				output.accept(MistinnItems.LANTERN_REED);
				output.accept(MistinnItems.OCHRE_GRIT);
				output.accept(MistinnItems.BANDED_CHALK);
				stone(output, MistinnItems.CHALK_STONE);
				output.accept(MistinnItems.DRY_TUSSOCK);
				output.accept(MistinnItems.CRYSTAL_SPROUT);
				output.accept(MistinnItems.TERRA_CRYSTAL_SMALL_BUD);
				output.accept(MistinnItems.TERRA_CRYSTAL_MEDIUM_BUD);
				output.accept(MistinnItems.TERRA_CRYSTAL_LARGE_BUD);
				output.accept(MistinnItems.TERRA_CRYSTAL_CLUSTER);
				output.accept(MistinnItems.TERRA_CRYSTAL_BLOCK);
				output.accept(MistinnItems.LATTICE_CRYSTAL);
				output.accept(MistinnItems.LATTICE_CRYSTAL_DIM);
				output.accept(MistinnItems.CRYSTAL_DUST);
				output.accept(MistinnItems.CRYSTAL_CORE);
				output.accept(MistinnItems.LATTICE_CHIP);
				output.accept(MistinnItems.CRYSTAL_WHETSTONE);
				output.accept(MistinnItems.RESONANCE_FORK);
				output.accept(MistinnItems.RIFT_BEACON);
				MistinnItems.SALVAGE.forEach(output::accept);
				output.accept(MistinnItems.GATE_CASSETTE);
				output.accept(MistinnItems.LAUNCH_KEY);
				output.accept(MistinnItems.SHIDA_NOTEBOOK);
				output.accept(MistinnItems.SALT);
				output.accept(MistinnItems.SALT_PIECE);
				output.accept(MistinnItems.RUST_GOD_SALT);
				output.accept(MistinnItems.LAMP_OIL);
				output.accept(MistinnItems.GILT_DUST);
				PotterySherds.all().forEach(output::accept);
				output.accept(MistinnItems.FLINTLOCK);
				output.accept(MistinnItems.FLINTLOCK_PISTOL);
				output.accept(MistinnItems.PAPER_CARTRIDGE);
				output.accept(MistinnItems.SALT_BOMB);
				output.accept(MistinnItems.FLARE);
				output.accept(MistinnItems.FLASHBANG);
				output.accept(MistinnItems.BELL_LURE);
				output.accept(MistinnItems.QUILL_WHISTLE);
				output.accept(MistinnItems.WENDRAKE_PLUME);
				output.accept(MistinnItems.RING_SMOKE);
				output.accept(MistinnItems.HUSHSMOKE);
				output.accept(MistinnItems.CANNONBALL);
				for (life.shizune.mistinn.food.StationFood food : life.shizune.mistinn.food.StationFood.values()) {
					output.accept(MistinnItems.FOODS.get(food));
				}
				output.accept(MistinnItems.DAMP_FOOD);
				MistinnItems.HELMETS.forEach(output::accept);
				MistinnItems.MASKS.forEach(output::accept);
				MistinnItems.ARMORS.forEach(output::accept);
				MistinnItems.LEGGINGS.forEach(output::accept);
				MistinnItems.BOOTS.forEach(output::accept);
				// the last of each is with its set above
				MistinnItems.RIGS.subList(0, MistinnItems.RIGS.size() - 1).forEach(output::accept);
				MistinnItems.BACKPACKS.subList(0, MistinnItems.BACKPACKS.size() - 1).forEach(output::accept);
				SpawnEggs.all().forEach(output::accept);
			})
			.build()
	);

	private MistinnTab() {
	}

	/** A stone, the stairs, slab and wall cut from it, and what it is worked into. */
	private static void stone(final CreativeModeTab.Output output, final Item stone) {
		output.accept(stone);
		BuildingBlocks.cutFrom(Block.byItem(stone)).forEach(output::accept);
		BuildingBlocks.workedFrom(Block.byItem(stone)).forEach(worked -> stone(output, worked.asItem()));
	}

	public static void init() {
		// loading the class registers the tab
	}
}
