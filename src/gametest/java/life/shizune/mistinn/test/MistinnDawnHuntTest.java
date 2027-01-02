package life.shizune.mistinn.test;

import java.util.Set;
import life.shizune.mistinn.client.music.DawnMusic;
import life.shizune.mistinn.dawn.DawnHand;
import life.shizune.mistinn.dawn.Dawnmane;
import life.shizune.mistinn.hunt.Letter;
import life.shizune.mistinn.registry.HuntItems;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;

/** The letter about the dawnmane, answered. */
public final class MistinnDawnHuntTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		new LetterHunt(Letter.DAWNMANE, Letter.THORNCROWN, HuntItems.AZURE_BLOOM, each -> each instanceof Dawnmane dawn && DawnHand.fights(dawn), DawnMusic::current,
			Set.of(DawnMusic.FIGHT, DawnMusic.ABLAZE), DawnMusic.REQUIEM).run(context);
	}
}
