package life.shizune.mistinn.test;

import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.registry.HuntBlocks;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * The heightmaps that ask what stops movement (where rain falls to, where things land and spawn)
 * go by a block tag: every solid block of the mod is in it, and a column topped with one of them
 * has its top where the block is, not under it. Run with every build, so a new block cannot be left out.
 */
public final class MistinnHeightmapTagsTest {
	@GameTest(maxTicks = 20)
	public void everySolidBlockIsKnown(final GameTestHelper helper) {
		List<String> missing = new ArrayList<>();
		for (Identifier id : BuiltInRegistries.BLOCK.keySet()) {
			if (!id.getNamespace().equals(Mistinn.MOD_ID)) {
				continue;
			}
			BlockState state = BuiltInRegistries.BLOCK.getValue(id).defaultBlockState();
			// a sign is solid in name only: walked through, as vanilla's are, and kept out of the heightmaps like them
			if (state.isSolid() && !state.is(BlockTags.LEAVES) && !state.is(BlockTags.ALL_SIGNS) && !state.is(BlockTags.BLOCKS_MOTION_IN_HEIGHTMAP_NO_LEAVES)) {
				missing.add(id.toString());
			}
		}
		helper.assertTrue(missing.isEmpty(), "every solid block of the mod stops movement in the heightmaps; missing " + missing.size() + ": " + String.join(" ", missing));
		helper.succeed();
	}

	/** Rain falls to a hunter's bench, not through it. */
	@GameTest(maxTicks = 20)
	public void topsAreWhereTheBlockIs(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		// well above the roof the tests are run under
		BlockPos at = helper.absolutePos(new BlockPos(2, 40, 2));
		level.setBlock(at, HuntBlocks.HUNTERS_LEDGER.defaultBlockState(), Block.UPDATE_ALL);
		int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ());
		level.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
		helper.assertTrue(top == at.getY() + 1, "the heightmap stands on the mod's own bench: " + (top - at.getY()));
		helper.succeed();
	}
}
