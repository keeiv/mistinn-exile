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
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** 建材: the stairs, slabs and walls cut from the mod's own stones, each family kept with the stone it is cut from. */
public final class BuildingBlocks {
	/** Each stone, and what is cut from it in the order it is shown. */
	private static final Map<Block, List<Block>> CUT = new LinkedHashMap<>();

	static {
		cut(MistinnBlocks.VEIN_STONE_POLISHED, "vein_stone_polished", false);
		cut(MistinnBlocks.VEIN_STONE_BRICKS, "vein_stone_brick", true);
		cut(MistinnBlocks.SALT_CINDER_BRICKS, "salt_cinder_brick", true);
		cut(MistinnBlocks.RUST_TIDE_BRICKS, "rust_tide_brick", true);
	}

	private BuildingBlocks() {
	}

	/** What is cut from this stone; nothing, if it is not one of these. */
	public static List<Block> cutFrom(final Block stone) {
		return CUT.getOrDefault(stone, List.of());
	}

	/** Every shape there is. */
	public static List<Block> shapes() {
		return CUT.values().stream().flatMap(List::stream).toList();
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
