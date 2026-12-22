package life.shizune.mistinn.test;

import life.shizune.mistinn.hardship.Hardship;
import life.shizune.mistinn.shore.MistShade;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;

/** Two shades about a hunter do not keep them blind: once it is given back, their sight is theirs a while. */
public final class MistinnShadeSightTest {
	@GameTest(maxTicks = 400)
	public void sightComesBack(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		ServerPlayer companion = MockHunter.in(helper, GameType.SURVIVAL);
		int respite = MistShade.respite(Hardship.of(level.getServer()));
		helper.assertTrue(MistShade.takesSight(level, hunter), "the first touch takes their sight");
		helper.assertFalse(MistShade.takesSight(level, hunter), "another shade's touch does not lengthen it");
		helper.assertTrue(MistShade.takesSight(level, companion), "a companion's sight is their own to lose");
		helper.runAfterDelay(MistShade.BLIND_TICKS + respite - 5, () -> helper.assertFalse(MistShade.takesSight(level, hunter), "nor does one soon after they see again"));
		helper.runAfterDelay(MistShade.BLIND_TICKS + respite + 1, () -> {
			helper.assertTrue(MistShade.takesSight(level, hunter), "later on it does again");
			helper.succeed();
		});
	}
}
