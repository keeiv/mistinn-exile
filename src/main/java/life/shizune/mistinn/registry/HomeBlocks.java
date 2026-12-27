package life.shizune.mistinn.registry;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Stream;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.block.DryingRackBlock;
import life.shizune.mistinn.block.HideRugBlock;
import life.shizune.mistinn.block.MistPineSaplingBlock;
import life.shizune.mistinn.block.QuietLampBlock;
import life.shizune.mistinn.block.WeaponRackBlock;
import life.shizune.mistinn.block.WeaponRackBlockEntity;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityType;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.ShelfBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityTypes;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/** 居所: what makes a house of a shelter out in the zone: lamps, shelves, things to put things on. */
public final class HomeBlocks {
	/** All of them, in the order they are shown. */
	private static final List<Block> SHOWN = new ArrayList<>();
	/** What is made of mist pine, shown beside its planks. */
	private static final List<Block> PINE = new ArrayList<>();
	/** 晶燈, 裂晶燈, 苔燈: lit by what is in them, from bright to dim, and dark while a signal reaches them. */
	public static final Block CRYSTAL_LAMP = lamp("crystal_lamp", MapColor.DIAMOND, SoundType.GLASS, 15);
	public static final Block RIFT_LAMP = lamp("rift_lamp", MapColor.COLOR_RED, SoundType.GLASS, 12);
	public static final Block MOSS_LAMP = lamp("moss_lamp", MapColor.WARPED_NYLIUM, SoundType.BAMBOO_WOOD, 9);

	/** 武器架: three weapons, stood where they can be seen and taken. */
	public static final Block WEAPON_RACK = shown("weapon_rack", WeaponRackBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.0F, 3.0F)
		.sound(SoundType.WOOD).noOcclusion().ignitedByLava());
	public static final BlockEntityType<WeaponRackBlockEntity> WEAPON_RACK_ENTITY = holder("weapon_rack", WeaponRackBlockEntity::new, WEAPON_RACK);

	/** 晾架: for meat to dry on. */
	public static final Block DRYING_RACK = shown("drying_rack", DryingRackBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).strength(1.5F, 3.0F)
		.sound(SoundType.WOOD).noOcclusion().ignitedByLava().randomTicks());

	/** 獸皮毯: a frostmane's pelt or a stormhide's hide, spread on the floor. */
	public static final Block FROSTMANE_RUG = rug("frostmane_rug", MapColor.SNOW);
	public static final Block FROSTMANE_MIASMA_RUG = rug("frostmane_miasma_rug", MapColor.COLOR_GREEN);
	public static final Block FROSTMANE_GOLD_RUG = rug("frostmane_gold_rug", MapColor.GOLD);
	public static final Block STORMHIDE_RUG = rug("stormhide_rug", MapColor.COLOR_BLUE);
	public static final Block STORMHIDE_MIST_RUG = rug("stormhide_mist_rug", MapColor.COLOR_GRAY);
	public static final Block STORMHIDE_WHITE_RUG = rug("stormhide_white_rug", MapColor.COLOR_LIGHT_GRAY);

	/** 霧松木塊, and with the bark off: bark on every side, as any wood has it. */
	public static final Block MIST_PINE_WOOD = pine("mist_pine_wood", RotatedPillarBlock::new, BlockBehaviour.Properties.ofLegacyCopy(MistinnBlocks.MIST_PINE_LOG));
	public static final Block STRIPPED_MIST_PINE_WOOD = pine("stripped_mist_pine_wood", RotatedPillarBlock::new,
		BlockBehaviour.Properties.ofLegacyCopy(MistinnBlocks.STRIPPED_MIST_PINE_LOG));
	/** 霧松層架: three things on it, seen from across the room, as on any shelf. */
	public static final Block MIST_PINE_SHELF = pine("mist_pine_shelf", ShelfBlock::new, BlockBehaviour.Properties.ofLegacyCopy(Blocks.PALE_OAK_SHELF));
	/** 霧松樹苗: so that a felled pine can be planted again. */
	public static final Block MIST_PINE_SAPLING = pine("mist_pine_sapling", MistPineSaplingBlock::new, BlockBehaviour.Properties.ofLegacyCopy(Blocks.SPRUCE_SAPLING));

	/** What a flower pot takes: the small plants of the zone, each as bright in the pot as it is in the ground. */
	private static final List<Block> POTTED = Stream.of(MIST_PINE_SAPLING, MistinnBlocks.JADE_GRASS, MistinnBlocks.JADE_FERN, MistinnBlocks.BLOOD_THORN,
		MistinnBlocks.DRY_TUSSOCK, MistinnBlocks.CHAIN_KELP).map(HomeBlocks::potted).toList();

	private HomeBlocks() {
	}

	public static List<Block> shown() {
		return List.copyOf(SHOWN);
	}

	public static List<Block> pine() {
		return List.copyOf(PINE);
	}

	public static List<Block> potted() {
		return POTTED;
	}

	/** Without an item of its own: it is a pot and a plant, and comes apart into the two. */
	private static Block potted(final Block plant) {
		String name = "potted_" + BuiltInRegistries.BLOCK.getKey(plant).getPath();
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, Mistinn.id(name));
		int light = plant.defaultBlockState().getLightEmission();
		return Registry.register(BuiltInRegistries.BLOCK, key,
			new FlowerPotBlock(plant, BlockBehaviour.Properties.ofLegacyCopy(Blocks.POTTED_FERN).lightLevel(state -> light).setId(key)));
	}

	private static Block pine(final String name, final Function<BlockBehaviour.Properties, Block> factory, final BlockBehaviour.Properties properties) {
		Block block = BuildingBlocks.register(name, factory, properties);
		PINE.add(block);
		return block;
	}

	private static <T extends BlockEntity> BlockEntityType<T> holder(final String name, final FabricBlockEntityTypeBuilder.Factory<T> factory, final Block block) {
		return Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Mistinn.id(name), FabricBlockEntityTypeBuilder.<T>create(factory, block).build());
	}

	private static Block rug(final String name, final MapColor colour) {
		return shown(name, HideRugBlock::new, BlockBehaviour.Properties.of().mapColor(colour).strength(0.1F).sound(SoundType.WOOL).noOcclusion().ignitedByLava()
			.pushReaction(PushReaction.POPPED));
	}

	/** The rugs, for whatever treats them all alike. */
	public static List<Block> rugs() {
		return List.of(FROSTMANE_RUG, FROSTMANE_MIASMA_RUG, FROSTMANE_GOLD_RUG, STORMHIDE_RUG, STORMHIDE_MIST_RUG, STORMHIDE_WHITE_RUG);
	}

	private static Block lamp(final String name, final MapColor colour, final SoundType sound, final int light) {
		return shown(name, QuietLampBlock::new, BlockBehaviour.Properties.of().mapColor(colour).strength(0.6F).sound(sound)
			.lightLevel(state -> state.getValue(QuietLampBlock.LIT) ? light : 0));
	}

	private static Block shown(final String name, final Function<BlockBehaviour.Properties, Block> factory, final BlockBehaviour.Properties properties) {
		Block block = BuildingBlocks.register(name, factory, properties);
		SHOWN.add(block);
		return block;
	}

	public static void init() {
		// loading the class registers the blocks above; a shelf holds things only where its block entity knows the block
		((FabricBlockEntityType) BlockEntityTypes.SHELF).addValidBlock(MIST_PINE_SHELF);
	}
}
