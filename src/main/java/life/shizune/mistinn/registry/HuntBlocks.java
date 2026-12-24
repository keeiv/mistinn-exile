package life.shizune.mistinn.registry;

import java.util.function.Function;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.forge.GoggleBenchBlock;
import life.shizune.mistinn.forge.GoggleBenchMenu;
import life.shizune.mistinn.forge.CarbonFurnaceBlock;
import life.shizune.mistinn.forge.CarbonFurnaceBlockEntity;
import life.shizune.mistinn.forge.CarbonFurnaceMenu;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;

/**
 * The forge's two working blocks, the carbon furnace's block entity and both windows, and the silver the frostsilver
 * edition's land holds: its ore in stone and in deepslate, raw silver in a block, and silver in a block.
 */
public final class HuntBlocks {
	/** 精煉爐: makes high-carbon gold, refined diamond and the gold-carbon template, slowly. */
	public static final Block CARBON_FURNACE = register("carbon_furnace", CarbonFurnaceBlock::new, BlockBehaviour.Properties.of()
		.mapColor(MapColor.COLOR_BLACK)
		.instrument(NoteBlockInstrument.BASEDRUM)
		.requiresCorrectToolForDrops()
		.strength(5.0F, 9.0F)
		.sound(SoundType.NETHERITE_BLOCK)
		.lightLevel(state -> state.getValue(CarbonFurnaceBlock.LIT) ? 13 : 0));
	/** 盔鏡台: lashes night-vision goggles to a helmet. */
	public static final Block GOGGLE_BENCH = register("goggle_bench", GoggleBenchBlock::new, BlockBehaviour.Properties.of()
		.mapColor(MapColor.WOOD)
		.instrument(NoteBlockInstrument.BASS)
		.strength(2.5F)
		.sound(SoundType.WOOD)
		.ignitedByLava());

	public static final Block HUNTERS_LEDGER = register("hunters_ledger", life.shizune.mistinn.hunt.HuntersLedgerBlock::new, BlockBehaviour.Properties.of()
		.mapColor(MapColor.WOOD)
		.instrument(NoteBlockInstrument.BASS)
		.strength(2.5F)
		.sound(SoundType.WOOD)
		.ignitedByLava());

	public static final Block UNBINDING_STAND = register("unbinding_stand", life.shizune.mistinn.awakening.UnbindingStandBlock::new, BlockBehaviour.Properties.of()
		.mapColor(MapColor.COLOR_BLACK)
		.instrument(NoteBlockInstrument.BASEDRUM)
		.requiresCorrectToolForDrops()
		.strength(5.0F, 1200.0F)
		.sound(SoundType.NETHERITE_BLOCK));

	/** 工樁: a stake with a plan on it, for the works of a home. */
	public static final Block WORKS_POST = register("works_post", life.shizune.mistinn.work.WorksPostBlock::new, BlockBehaviour.Properties.of()
		.mapColor(MapColor.WOOD)
		.instrument(NoteBlockInstrument.BASS)
		.strength(4.0F, 1200.0F)
		.sound(SoundType.WOOD));

	/** 狩獵銘牌: one kind of beast's records, for a wall. */
	public static final Block HUNT_PLAQUE = register("hunt_plaque", life.shizune.mistinn.hunt.HuntPlaqueBlock::new, BlockBehaviour.Properties.of()
		.mapColor(MapColor.WOOD)
		.strength(1.0F)
		.sound(SoundType.WOOD)
		.noOcclusion());

	/** 銀礦: no land holds it any more (see {@link life.shizune.mistinn.edition.Vanished}). */
	public static final Block SILVER_ORE = register("silver_ore", p -> new DropExperienceBlock(ConstantInt.of(0), p),
		BlockBehaviour.Properties.ofFullCopy(Blocks.GOLD_ORE));
	public static final Block DEEPSLATE_SILVER_ORE = register("deepslate_silver_ore", p -> new DropExperienceBlock(ConstantInt.of(0), p),
		BlockBehaviour.Properties.ofFullCopy(Blocks.DEEPSLATE_GOLD_ORE));
	public static final Block RAW_SILVER_BLOCK = register("raw_silver_block", Block::new, BlockBehaviour.Properties.ofFullCopy(Blocks.RAW_GOLD_BLOCK)
		.mapColor(MapColor.METAL));
	public static final Block SILVER_BLOCK = register("silver_block", Block::new, BlockBehaviour.Properties.ofFullCopy(Blocks.GOLD_BLOCK)
		.mapColor(MapColor.METAL));

	public static final BlockEntityType<CarbonFurnaceBlockEntity> CARBON_FURNACE_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
		Mistinn.id("carbon_furnace"), FabricBlockEntityTypeBuilder.create(CarbonFurnaceBlockEntity::new, CARBON_FURNACE).build());

	public static final BlockEntityType<life.shizune.mistinn.work.WorksPostBlockEntity> WORKS_POST_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
		Mistinn.id("works_post"), FabricBlockEntityTypeBuilder.create(life.shizune.mistinn.work.WorksPostBlockEntity::new, WORKS_POST).build());

	public static final BlockEntityType<life.shizune.mistinn.hunt.HuntPlaqueBlockEntity> HUNT_PLAQUE_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
		Mistinn.id("hunt_plaque"), FabricBlockEntityTypeBuilder.create(life.shizune.mistinn.hunt.HuntPlaqueBlockEntity::new, HUNT_PLAQUE).build());

	public static final MenuType<CarbonFurnaceMenu> CARBON_FURNACE_MENU = Registry.register(BuiltInRegistries.MENU, Mistinn.id("carbon_furnace"),
		new MenuType<>(CarbonFurnaceMenu::new, FeatureFlags.VANILLA_SET));
	public static final MenuType<GoggleBenchMenu> GOGGLE_BENCH_MENU = Registry.register(BuiltInRegistries.MENU, Mistinn.id("goggle_bench"),
		new MenuType<>(GoggleBenchMenu::new, FeatureFlags.VANILLA_SET));

	private HuntBlocks() {
	}

	private static Block register(final String name, final Function<BlockBehaviour.Properties, Block> factory, final BlockBehaviour.Properties properties) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, Mistinn.id(name));
		return Registry.register(BuiltInRegistries.BLOCK, key, factory.apply(properties.setId(key)));
	}

	public static void init() {
		// loading the class registers the fields above
	}
}
