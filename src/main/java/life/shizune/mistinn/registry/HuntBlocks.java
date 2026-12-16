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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;

/** The forge's two working blocks, the carbon furnace's block entity, and both windows. */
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

	public static final BlockEntityType<CarbonFurnaceBlockEntity> CARBON_FURNACE_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
		Mistinn.id("carbon_furnace"), FabricBlockEntityTypeBuilder.create(CarbonFurnaceBlockEntity::new, CARBON_FURNACE).build());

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
