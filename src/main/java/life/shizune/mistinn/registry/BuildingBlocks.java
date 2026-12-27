package life.shizune.mistinn.registry;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import life.shizune.mistinn.Mistinn;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.WaterloggedTransparentBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** 建材: what the mod's own stones are worked into, and the stairs, slabs and walls cut from them, each kept with the stone it comes from. */
public final class BuildingBlocks {
	/** Each stone as it is dug, and what it is worked into: bricks, a polished face. */
	private static final Map<Block, List<Block>> WORKED = new LinkedHashMap<>();
	/** Each stone, and what is cut from it in the order it is shown. */
	private static final Map<Block, List<Block>> CUT = new LinkedHashMap<>();
	/** 白堊岩磚, 磨製白堊岩: the pale rock of the dry heights. */
	public static final Block CHALK_POLISHED = worked(MistinnBlocks.CHALK_STONE, "chalk_polished", "chalk_polished", false);
	public static final Block CHALK_BRICKS = worked(MistinnBlocks.CHALK_STONE, "chalk_bricks", "chalk_brick", true);
	/** 焦岩磚, 磨製焦岩: what the rifts left of the rock, the embers still in the joints. */
	public static final Block SCORCHED_STONE_POLISHED = worked(MistinnBlocks.SCORCHED_STONE, "scorched_stone_polished", "scorched_stone_polished", false);
	public static final Block SCORCHED_STONE_BRICKS = worked(MistinnBlocks.SCORCHED_STONE, "scorched_stone_bricks", "scorched_stone_brick", true);
	/** 鹽磚, 鹽柱: salt pressed hard enough to build with, where the crust itself crumbles under a boot. */
	public static final Block SALT_BRICKS = made(MistinnBlocks.SALT_CRUST, "salt_bricks", Block::new, pressedSalt());
	public static final Block SALT_PILLAR = made(MistinnBlocks.SALT_CRUST, "salt_pillar", RotatedPillarBlock::new, pressedSalt());
	/** 錨鐵板, 錨鐵格柵, 錨鐵欄杆: what the great anchors left, beaten flat, pierced and drawn into bars. */
	public static final Block ANCHOR_IRON_PLATE = worked(MistinnBlocks.ANCHOR_IRON, "anchor_iron_plate", "anchor_iron_plate", false);
	public static final Block ANCHOR_IRON_GRATE = made(MistinnBlocks.ANCHOR_IRON, "anchor_iron_grate", WaterloggedTransparentBlock::new, openIron()
		.isValidSpawn(Blocks::never).isRedstoneConductor(Blocks::never).isSuffocating(Blocks::never));
	public static final Block ANCHOR_IRON_BARS = made(MistinnBlocks.ANCHOR_IRON, "anchor_iron_bars", IronBarsBlock::new, openIron());

	static {
		cut(SALT_BRICKS, "salt_brick", true);
		cut(MistinnBlocks.VEIN_STONE_POLISHED, "vein_stone_polished", false);
		cut(MistinnBlocks.VEIN_STONE_BRICKS, "vein_stone_brick", true);
		cut(MistinnBlocks.SALT_CINDER_BRICKS, "salt_cinder_brick", true);
		cut(MistinnBlocks.RUST_TIDE_BRICKS, "rust_tide_brick", true);
	}

	private BuildingBlocks() {
	}

	/** What this stone is worked into; nothing, if it is not one of these. */
	public static List<Block> workedFrom(final Block stone) {
		return WORKED.getOrDefault(stone, List.of());
	}

	/** Every worked stone there is. */
	public static List<Block> worked() {
		return WORKED.values().stream().flatMap(List::stream).toList();
	}

	/** What is cut from this stone; nothing, if it is not one of these. */
	public static List<Block> cutFrom(final Block stone) {
		return CUT.getOrDefault(stone, List.of());
	}

	/** Every shape there is. */
	public static List<Block> shapes() {
		return CUT.values().stream().flatMap(List::stream).toList();
	}

	/** A stone worked from another, as hard and as loud as it was, with what is cut from it. */
	private static Block worked(final Block raw, final String name, final String shapes, final boolean wall) {
		Block block = made(raw, name, Block::new, BlockBehaviour.Properties.ofLegacyCopy(raw));
		cut(block, shapes, wall);
		return block;
	}

	/** Anything else made of a stone, shown beside it. */
	private static Block made(final Block raw, final String name, final Function<BlockBehaviour.Properties, Block> factory,
		final BlockBehaviour.Properties properties) {
		Block block = register(name, factory, properties);
		WORKED.computeIfAbsent(raw, stone -> new ArrayList<>()).add(block);
		return block;
	}

	/** Stairs and a slab as hard and as loud as the stone itself, and a wall if it is a stone for walls. */
	private static void cut(final Block stone, final String name, final boolean wall) {
		List<Block> family = new ArrayList<>();
		family.add(register(name + "_stairs", p -> new StairBlock(stone.defaultBlockState(), p), BlockBehaviour.Properties.ofLegacyCopy(stone)));
		family.add(register(name + "_slab", SlabBlock::new, BlockBehaviour.Properties.ofLegacyCopy(stone)));
		if (wall) {
			family.add(register(name + "_wall", WallBlock::new, BlockBehaviour.Properties.ofLegacyCopy(stone).forceSolidOn()));
		}
		CUT.put(stone, List.copyOf(family));
	}

	private static BlockBehaviour.Properties pressedSalt() {
		return BlockBehaviour.Properties.ofLegacyCopy(MistinnBlocks.SALT_CRUST).requiresCorrectToolForDrops().strength(1.2F, 4.0F);
	}

	private static BlockBehaviour.Properties openIron() {
		return BlockBehaviour.Properties.ofLegacyCopy(MistinnBlocks.ANCHOR_IRON).noOcclusion();
	}

	private static Block register(final String name, final Function<BlockBehaviour.Properties, Block> factory, final BlockBehaviour.Properties properties) {
		Block block = Registry.register(BuiltInRegistries.BLOCK, ResourceKey.create(Registries.BLOCK, Mistinn.id(name)),
			factory.apply(properties.setId(ResourceKey.create(Registries.BLOCK, Mistinn.id(name)))));
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Mistinn.id(name));
		BlockItem item = new BlockItem(block, new Item.Properties().useBlockDescriptionPrefix().setId(key));
		item.registerBlocks(Item.BY_BLOCK, item);
		Registry.register(BuiltInRegistries.ITEM, key, item);
		return block;
	}

	public static void init() {
		// loading the class registers the shapes above
	}
}
