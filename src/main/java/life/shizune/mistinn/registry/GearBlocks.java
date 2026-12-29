package life.shizune.mistinn.registry;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Function;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.hunt.Trap;
import life.shizune.mistinn.trap.CaskBlock;
import life.shizune.mistinn.trap.CaskBlockEntity;
import life.shizune.mistinn.trap.HaunchBlock;
import life.shizune.mistinn.trap.HaunchBlockEntity;
import life.shizune.mistinn.trap.LaidItem;
import life.shizune.mistinn.trap.TrapBlock;
import life.shizune.mistinn.trap.TrapBlockEntity;
import life.shizune.mistinn.trap.TrapItem;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/** 獵具: what a hunter puts down on the ground for a great beast. */
public final class GearBlocks {
	private static final List<Block> SHOWN = new ArrayList<>();

	/** 陷地樁: driven into soft ground, which gives way under a great beast. */
	public static final TrapBlock SINKSTAKE = trap(Trap.SINKSTAKE, SoundType.ROOTED_DIRT);

	/** 伏雷索: pegged out on any ground, it locks a great beast up. */
	public static final TrapBlock STORMWIRE = trap(Trap.STORMWIRE, SoundType.COPPER);

	public static final BlockEntityType<TrapBlockEntity> TRAP_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Mistinn.id("trap"),
		FabricBlockEntityTypeBuilder.create(TrapBlockEntity::new, SINKSTAKE, STORMWIRE).build());

	/** 開山藥桶: a barrel of powder, for a great beast to be standing by. */
	public static final CaskBlock BREACHING_CASK = shown("breaching_cask", CaskBlock::new, LaidItem::new, BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(1.0F)
		.sound(SoundType.WOOD).lightLevel(state -> state.getValue(CaskBlock.LIT) ? 6 : 0).noOcclusion().pushReaction(PushReaction.IMMOVEABLE), new Item.Properties().stacksTo(2));

	public static final BlockEntityType<CaskBlockEntity> CASK_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Mistinn.id("cask"),
		FabricBlockEntityTypeBuilder.create(CaskBlockEntity::new, BREACHING_CASK).build());

	/** 帶血肉餌: raw meat, for a great beast to come to. */
	public static final HaunchBlock BLOODY_HAUNCH = shown("bloody_haunch", HaunchBlock::new, LaidItem::new, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).strength(0.4F)
		.sound(SoundType.SLIME_BLOCK).noCollision().noOcclusion().pushReaction(PushReaction.POPPED), new Item.Properties().stacksTo(4));

	public static final BlockEntityType<HaunchBlockEntity> HAUNCH_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Mistinn.id("haunch"),
		FabricBlockEntityTypeBuilder.create(HaunchBlockEntity::new, BLOODY_HAUNCH).build());

	private GearBlocks() {
	}

	/** All of them, in the order they are shown. */
	public static List<Block> shown() {
		return List.copyOf(SHOWN);
	}

	private static TrapBlock trap(final Trap trap, final SoundType sound) {
		BlockBehaviour.Properties lies = BlockBehaviour.Properties.of().mapColor(MapColor.NONE).strength(0.4F).sound(sound)
			.lightLevel(state -> trap == Trap.STORMWIRE && state.getValue(TrapBlock.SPRUNG) ? 9 : 0).noCollision().noOcclusion().pushReaction(PushReaction.POPPED);
		return shown(trap.id(), properties -> new TrapBlock(trap, properties), TrapItem::new, lies, new Item.Properties().stacksTo(3));
	}

	private static <B extends Block> B shown(final String name, final Function<BlockBehaviour.Properties, B> factory, final BiFunction<B, Item.Properties, Item> held,
		final BlockBehaviour.Properties properties, final Item.Properties carried) {
		B block = Registry.register(BuiltInRegistries.BLOCK, ResourceKey.create(Registries.BLOCK, Mistinn.id(name)),
			factory.apply(properties.setId(ResourceKey.create(Registries.BLOCK, Mistinn.id(name)))));
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Mistinn.id(name));
		Item item = Registry.register(BuiltInRegistries.ITEM, key, held.apply(block, carried.useBlockDescriptionPrefix().setId(key)));
		((net.minecraft.world.item.BlockItem) item).registerBlocks(Item.BY_BLOCK, item);
		SHOWN.add(block);
		return block;
	}

	public static void init() {
		// loading the class registers them
	}
}
