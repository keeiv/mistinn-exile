package life.shizune.mistinn.test;

import java.nio.file.Path;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;

/** Salt crabs on a beach: standing about, running from a hunter, and dug in; and what they are carried and cooked as. */
public final class MistinnCrabLookTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			for (String line : new String[] {"gamerule spawn_mobs false", "gamerule advance_time false", "gamerule advance_weather false", "gamemode spectator @a", "time set 3000",
				"fill -12 198 -4 12 198 24 stone", "fill -12 199 -4 12 199 24 sand", "fill -12 199 12 12 199 24 water", "tp @a 0.5 200.0 0.5 0 32"}) {
				world.getServer().runCommand(line);
			}
			context.waitTicks(200);
			for (int i = 0; i < 4; i++) {
				world.getServer().runCommand("summon mistinn:salt_crab " + (i * 1.1 - 1.2) + " 200 " + (3.0 + i % 2 * 0.8) + " {NoAI:1b,Rotation:[" + (170 + i * 60) + "f,0f]}");
			}
			context.waitTicks(25);
			picture(context, "crab-standing");
			world.getServer().runCommand("kill @e[type=mistinn:salt_crab]");
			context.waitTicks(50);
			world.getServer().runCommand("kill @e[type=item]");
			for (int i = 0; i < 3; i++) {
				world.getServer().runCommand("summon mistinn:salt_crab " + (i * 1.2 - 0.7) + " 200 3.4");
			}
			context.waitTicks(15);
			// a husk set down behind the camera sends them off
			world.getServer().runCommand("summon husk 0.5 200 -0.6 {NoAI:1b,Silent:1b}");
			for (int i = 0; i < 5; i++) {
				context.waitTicks(i == 0 ? 7 : 3);
				picture(context, "crab-run-" + i);
			}
			context.waitTicks(60);
			world.getServer().runCommand("execute as @p at @e[type=mistinn:salt_crab,sort=nearest,limit=1] run tp @s ~ ~-0.6 ~-2.2 0 25");
			context.waitTicks(20);
			picture(context, "crab-dug-in");
			world.getServer().runCommand("gamemode creative @a");
			world.getServer().runCommand("give @a mistinn:salt_crab");
			world.getServer().runCommand("give @a mistinn:steamed_crab");
			world.getServer().runCommand("give @a mistinn:salt_crab_spawn_egg");
			context.waitTicks(20);
			picture(context, "crab-items");
		}
	}

	private static void picture(final ClientGameTestContext context, final String name) {
		context.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix().withSize(1280, 720).withDestinationDir(Path.of("crab-shots")));
	}
}
