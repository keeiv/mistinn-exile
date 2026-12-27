package life.shizune.mistinn.registry;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import life.shizune.mistinn.block.QuietLampBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/** 居所: what makes a house of a shelter out in the zone: lamps, shelves, things to put things on. */
public final class HomeBlocks {
	/** All of them, in the order they are shown. */
	private static final List<Block> SHOWN = new ArrayList<>();
	/** 晶燈, 裂晶燈, 苔燈: lit by what is in them, from bright to dim, and dark while a signal reaches them. */
	public static final Block CRYSTAL_LAMP = lamp("crystal_lamp", MapColor.DIAMOND, SoundType.GLASS, 15);
	public static final Block RIFT_LAMP = lamp("rift_lamp", MapColor.COLOR_RED, SoundType.GLASS, 12);
	public static final Block MOSS_LAMP = lamp("moss_lamp", MapColor.WARPED_NYLIUM, SoundType.BAMBOO_WOOD, 9);

	private HomeBlocks() {
	}

	public static List<Block> shown() {
		return List.copyOf(SHOWN);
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
		// loading the class registers the blocks above
	}
}
