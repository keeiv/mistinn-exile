package life.shizune.mistinn.test;

import life.shizune.mistinn.net.Latency;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

/** What a slow connection is given back when a hunter must act in time. */
public final class MistinnLatencyTest {
	/** A friend far off gets back what the line takes, up to a point; the host gets nothing. */
	@GameTest
	public void slowLines(final GameTestHelper helper) {
		helper.assertTrue(Latency.grace(0) == 0 && Latency.grace(49) == 0, "a near line needs none");
		helper.assertTrue(Latency.grace(120) == 2, "120 ms is two ticks: " + Latency.grace(120));
		helper.assertTrue(Latency.grace(900) == Latency.MOST, "a hopeless one is no armour: " + Latency.grace(900));
		helper.succeed();
	}
}
