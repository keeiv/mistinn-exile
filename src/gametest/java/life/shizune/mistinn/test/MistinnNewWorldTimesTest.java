package life.shizune.mistinn.test;

import java.util.Arrays;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.story.WorldMode;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/** A measure, not a check (run only when named): how long a new world of each mode takes to make, twice over. */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnNewWorldTimesTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (!Arrays.asList(System.getProperty("mistinn.only", "").split(",")).contains(getClass().getSimpleName())) {
			return;
		}
		for (String seed : new String[] {"1", "3412", "77"}) {
			for (WorldMode mode : WorldMode.values()) {
				WorldMode.choose(mode);
				long began = System.nanoTime();
				try (TestSingleplayerContext world = context.worldBuilder().setUseConsistentSettings(false).adjustSettings(s -> s.setSeed(seed)).create()) {
					Mistinn.LOGGER.info("[mistinn new] seed {} {}: {} ms", seed, mode, (System.nanoTime() - began) / 1_000_000L);
				}
			}
		}
		WorldMode.choose(null);
	}
}
