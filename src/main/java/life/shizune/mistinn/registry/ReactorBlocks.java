package life.shizune.mistinn.registry;

import java.util.List;
import java.util.function.Function;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.reactor.NetherReactorBlock;
import life.shizune.mistinn.reactor.NetherReactorBlockEntity;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/** The nether reactor brought back: its core, the core's block entity, and the glowing obsidian its frame burns into. */
public final class ReactorBlocks {
	/** 地獄反應器核心: three diamonds and six iron, set in a frame of gold and cobblestone and tapped. */
	public static final Block CORE = register("nether_reactor_core", NetherReactorBlock::new, BlockBehaviour.Properties.of()
		.mapColor(MapColor.DIAMOND)
		.requiresCorrectToolForDrops()
		.strength(3.0F, 6.0F)
		.sound(SoundType.METAL)
		.lightLevel(state -> switch (state.getValue(NetherReactorBlock.STAGE)) {
			// ready, the lamp in its heart burns low; spent, nothing does
			case NORMAL -> 4;
			case INITIALIZED -> 15;
			case FINISHED -> 0;
		}));
	/** 發光的黑曜石: the frame of a burning reactor; it cools to obsidian, unless the core is broken out first. */
	public static final Block GLOWING_OBSIDIAN = register("glowing_obsidian", Block::new, BlockBehaviour.Properties.ofFullCopy(Blocks.OBSIDIAN)
		.mapColor(MapColor.COLOR_RED)
		.lightLevel(state -> 12));

	public static final BlockEntityType<NetherReactorBlockEntity> CORE_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
		Mistinn.id("nether_reactor_core"), FabricBlockEntityTypeBuilder.create(NetherReactorBlockEntity::new, CORE).build());

	public static final Item CORE_ITEM = item(CORE, Rarity.EPIC);
	public static final Item GLOWING_OBSIDIAN_ITEM = item(GLOWING_OBSIDIAN, Rarity.RARE);

	private ReactorBlocks() {
	}

	/** Both, as the creative tab shows them. */
	public static List<Item> all() {
		return List.of(CORE_ITEM, GLOWING_OBSIDIAN_ITEM);
	}

	private static Block register(final String name, final Function<BlockBehaviour.Properties, Block> factory, final BlockBehaviour.Properties properties) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, Mistinn.id(name));
		return Registry.register(BuiltInRegistries.BLOCK, key, factory.apply(properties.setId(key)));
	}

	private static Item item(final Block block, final Rarity rarity) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, BuiltInRegistries.BLOCK.getKey(block));
		BlockItem item = new BlockItem(block, new Item.Properties().useBlockDescriptionPrefix().rarity(rarity).setId(key));
		item.registerBlocks(Item.BY_BLOCK, item);
		return Registry.register(BuiltInRegistries.ITEM, key, item);
	}

	public static void init() {
		// loading the class registers the fields above
	}
}
