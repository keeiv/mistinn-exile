package life.shizune.mistinn.test;

import life.shizune.mistinn.world.Land;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;

/** Land a long way off: somebody looking ahead is never kept waiting for it, and somebody who has to build there is. */
public final class MistinnLandTest {
	private static boolean there(final ServerLevel level, final BlockPos at) {
		return level.getChunkSource().getChunkNow(at.getX() >> 4, at.getZ() >> 4) != null;
	}

	/** The first look finds nothing and has asked for it; a later one, the same, finds all of it. A test's ticks go by far quicker than land is made. */
	@GameTest(maxTicks = 20000)
	public void lookingAheadGetsFurtherEachTime(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos far = new BlockPos(-52_000, 64, 31_000);
		BlockPos further = far.offset(400, 0, 0);
		int[] looks = {0};
		helper.assertTrue(!there(level, far), "nobody has been there");
		helper.onEachTick(() -> {
			LevelChunk found = Land.ahead(() -> {
				looks[0]++;
				Land.round(level, far, 20);
				Land.wide(level, far, 30);
				return Land.chunk(level, further.getX() >> 4, further.getZ() >> 4);
			});
			if (looks[0] == 1) {
				helper.assertTrue(found == null && !there(level, far), "the first look does not wait for it");
			}
			if (found != null) {
				helper.assertTrue(there(level, far.offset(30, 0, 30)) && there(level, far.offset(-30, 0, -30)) && there(level, further), "all it asked to see is there");
				helper.assertTrue(looks[0] > 2, "and it was not waited for: " + looks[0] + " looks");
				helper.succeed();
				return;
			}
			Tidy.breathe();
		});
	}

	/** A look that was cut short leaves nothing behind: the next to ask for land in the ordinary way is given it at once. */
	@GameTest(maxTicks = 100)
	public void whoBuildsThereWaits(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos far = new BlockPos(-52_000, 64, 35_000);
		helper.assertTrue(Land.ahead(() -> Land.chunk(level, far.getX() >> 4, far.getZ() >> 4)) == null, "looked at from afar it is not there yet");
		helper.assertTrue(Land.chunk(level, far.getX() >> 4, far.getZ() >> 4) != null, "asked for, it is");
		BlockPos ground = far.offset(0, 0, 600);
		Land.round(level, ground, 40);
		for (int x = -40; x <= 40; x += 16) {
			for (int z = -40; z <= 40; z += 16) {
				helper.assertTrue(there(level, ground.offset(x, 0, z)), "and so is all the ground round a place");
			}
		}
		helper.succeed();
	}
}
