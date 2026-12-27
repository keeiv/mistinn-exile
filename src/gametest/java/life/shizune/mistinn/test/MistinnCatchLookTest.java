package life.shizune.mistinn.test;

import java.nio.file.Path;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;

/** Fish and meat hung side by side on drying racks, both ways round, and the three fish as they are carried. */
public final class MistinnCatchLookTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			for (String line : new String[] {"gamerule spawn_mobs false", "gamerule advance_time false", "gamerule random_tick_speed 0", "gamemode creative @a", "time set 3000",
				"fill -8 199 -4 8 199 12 mistinn:mist_pine_planks", "tp @a 0.5 200 0.5 0 20",
				"setblock -1 200 3 mistinn:drying_rack[axis=x,strip_1=fish,strip_2=dried_fish,strip_3=fish,strip_4=dried_fish]",
				"setblock 1 200 3 mistinn:drying_rack[axis=x,strip_1=fresh,strip_2=dried,strip_3=fish,strip_4=dried]",
				"setblock 3 200 3 mistinn:drying_rack[axis=z,strip_1=fish,strip_2=dried_fish,strip_3=dried_fish,strip_4=fish]"}) {
				world.getServer().runCommand(line);
			}
			for (String item : new String[] {"lantern_loach", "saltback", "jade_perch", "grilled_loach", "dried_saltback", "grilled_perch"}) {
				world.getServer().runCommand("give @a mistinn:" + item);
			}
			context.waitTicks(200);
			context.takeScreenshot(TestScreenshotOptions.of("racks").disableCounterPrefix().withSize(1280, 720).withDestinationDir(Path.of("catch-shots")));
		}
	}
}
