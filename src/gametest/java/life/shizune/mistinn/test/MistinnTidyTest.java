package life.shizune.mistinn.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;

/** The tests' own housekeeping ({@link Tidy}): what is to be done on each tick is done once on each, and what a test took is its own while it lasts. */
public final class MistinnTidyTest {
	@GameTest(maxTicks = 60)
	public void eachTickIsOnceATick(final GameTestHelper helper) {
		int[] done = new int[2];
		helper.onEachTick(() -> done[0]++);
		helper.runAfterDelay(10, () -> helper.onEachTick(() -> done[1]++));
		helper.runAfterDelay(30, () -> {
			helper.assertTrue(done[0] >= 30 && done[0] <= 31, "once on each of thirty ticks: " + done[0]);
			helper.assertTrue(done[1] >= 19 && done[1] <= 21, "and from the tick it was asked for: " + done[1]);
			helper.succeed();
		});
	}

	/** Ground two holds share is let go with the last of them, and the ground the test itself stands on never is. */
	@GameTest(maxTicks = 20)
	public void onlyWhatWasTakenIsLetGo(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper);
		ChunkPos here = ChunkPos.containing(helper.absolutePos(net.minecraft.core.BlockPos.ZERO));
		ChunkPos far = new ChunkPos(here.x() + 40, here.z() + 40);
		MockHunter.force(helper.getLevel(), far.getMiddleBlockPosition(0), 8, true);
		MockHunter.force(helper.getLevel(), far.getMiddleBlockPosition(0), 24, true);
		MockHunter.force(helper.getLevel(), helper.absolutePos(net.minecraft.core.BlockPos.ZERO), 1, true);
		helper.assertTrue(helper.getLevel().getForceLoadedChunks().contains(far.pack()), "the far ground is held");
		MockHunter.force(helper.getLevel(), far.getMiddleBlockPosition(0), 8, false);
		helper.assertTrue(!helper.getLevel().getForceLoadedChunks().contains(far.pack()), "and let go of");
		helper.assertTrue(helper.getLevel().getForceLoadedChunks().contains(here.pack()), "the test's own is the game's to let go of");
		helper.assertTrue(hunter.level() == helper.getLevel(), "the hunter is about until the end");
		helper.succeed();
	}

	/** Left in to be read by hand ({@code -Dmistinn.tidy.breaks=true}): what goes wrong on a tick fails the test. */
	@GameTest(maxTicks = 20)
	public void whatGoesWrongOnATickIsHeard(final GameTestHelper helper) {
		if (!Boolean.getBoolean("mistinn.tidy.breaks")) {
			helper.succeed();
			return;
		}
		helper.onEachTick(() -> helper.assertTrue(helper.getTick() < 5, "it is heard on tick " + helper.getTick()));
		helper.runAfterDelay(15, helper::succeed);
	}
}
