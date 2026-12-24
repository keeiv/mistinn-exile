package life.shizune.mistinn.test;

import life.shizune.mistinn.net.AtBlock;
import life.shizune.mistinn.registry.HuntBlocks;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;

/** Which blocks a hunter's packets may name. */
public final class MistinnAtBlockTest {
	@GameTest(maxTicks = 20)
	public void onlyWhatIsAtHand(final GameTestHelper helper) {
		BlockPos at = helper.absolutePos(new BlockPos(3, 2, 3));
		helper.getLevel().setBlockAndUpdate(at, HuntBlocks.HUNTERS_LEDGER.defaultBlockState());
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		hunter.snapTo(at.getX() + 1.5, at.getY(), at.getZ() + 0.5);
		helper.assertTrue(AtBlock.is(hunter, at, 8.0, HuntBlocks.HUNTERS_LEDGER), "the ledger beside them");
		helper.assertFalse(AtBlock.is(hunter, at, 8.0, HuntBlocks.UNBINDING_STAND), "which is no stand");
		// far out over ground nobody has been to: asked about, it stays unmade
		BlockPos far = at.offset(20000, 0, 20000);
		helper.assertFalse(AtBlock.is(hunter, far, 8.0, HuntBlocks.HUNTERS_LEDGER) || helper.getLevel().hasChunk(far.getX() >> 4, far.getZ() >> 4), "nothing far off is so much as looked at");
		ServerPlayer watcher = MockHunter.in(helper, GameType.SPECTATOR);
		watcher.snapTo(at.getX() + 1.5, at.getY(), at.getZ() + 0.5);
		helper.assertFalse(AtBlock.is(watcher, at, 8.0, HuntBlocks.HUNTERS_LEDGER), "nor does one who only watches use it");
		helper.succeed();
	}
}
