package life.shizune.mistinn.registry;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import life.shizune.mistinn.field.BarricadeBlock;
import life.shizune.mistinn.field.BellLineBlock;
import life.shizune.mistinn.field.SandbagsBlock;
import net.fabricmc.fabric.api.registry.LandPathTypeRegistry;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.pathfinder.PathType;

/** 野戰工事: what is set up in the open before something comes. */
public final class FieldBlocks {
	/** All of them, in the order they are shown. */
	private static final List<Block> SHOWN = new ArrayList<>();
	/** 拒馬: sharpened stakes that a charge ends on. */
	public static final Block BARRICADE = shown("barricade", BarricadeBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).strength(2.0F, 4.0F)
		.sound(SoundType.WOOD).noOcclusion().ignitedByLava());

	/** 鈴繩: small bells on a line across the ground. */
	public static final Block BELL_LINE = shown("bell_line", BellLineBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.NONE).instabreak()
		.sound(SoundType.CHAIN).noCollision().noOcclusion().pushReaction(PushReaction.POPPED));

	/** 沙包: laid half a block at a time, against blasts and what listens. */
	public static final Block SANDBAGS = shown("sandbags", SandbagsBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.SAND).strength(1.0F, 30.0F)
		.sound(SoundType.SAND).noOcclusion());

	private FieldBlocks() {
	}

	public static List<Block> shown() {
		return List.copyOf(SHOWN);
	}

	private static Block shown(final String name, final Function<BlockBehaviour.Properties, Block> factory, final BlockBehaviour.Properties properties) {
		Block block = BuildingBlocks.register(name, factory, properties);
		SHOWN.add(block);
		return block;
	}

	public static void init() {
		// creatures walk round the points as they do round a berry bush
		LandPathTypeRegistry.register(BARRICADE, PathType.DAMAGING, PathType.DAMAGING_IN_NEIGHBOR);
	}
}
