package life.shizune.mistinn.test;

import life.shizune.mistinn.keeper.Snuffer;
import life.shizune.mistinn.registry.MistinnEntities;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;

/** The rules every Lighthouse Keeper shares, whichever moves it has. */
public final class MistinnKeeperRulesTest {
	@GameTest(maxTicks = 60)
	public void aVeteranKeepsItsName(final GameTestHelper helper) {
		Snuffer keeper = helper.spawn(MistinnEntities.SNUFFER, 4, 2, 4);
		keeper.veteran();
		String named = keeper.barName().getString();
		helper.runAfterDelay(10, () -> {
			Component bar = keeper.barName();
			helper.assertTrue(bar.getContents() instanceof TranslatableContents words && words.getKey().equals("duel.mistinn.veteran.name"),
				"its bar still says who it is: " + bar.getString() + ", was " + named);
			keeper.discard();
			helper.succeed();
		});
	}
}
