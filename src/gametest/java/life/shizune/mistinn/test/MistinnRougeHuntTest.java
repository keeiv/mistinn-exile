package life.shizune.mistinn.test;

import java.util.Set;
import life.shizune.mistinn.client.music.RougeMusic;
import life.shizune.mistinn.hunt.Letter;
import life.shizune.mistinn.registry.HuntItems;
import life.shizune.mistinn.rouge.RougeHand;
import life.shizune.mistinn.rouge.Rougeveil;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;

/** The letter about the rougeveil, answered. */
public final class MistinnRougeHuntTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		new LetterHunt(Letter.ROUGEVEIL, Letter.DAWNMANE, HuntItems.UNFADING_BLOOM, each -> each instanceof Rougeveil rouge && RougeHand.fights(rouge), RougeMusic::current,
			Set.of(RougeMusic.FIGHT, RougeMusic.BLOOM), RougeMusic.REQUIEM).run(context);
	}
}
