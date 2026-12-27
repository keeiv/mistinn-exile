package life.shizune.mistinn.test;

import life.shizune.mistinn.client.sound.Insects;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/** Crickets sing in the grass on a dry night, not by day or in the rain, and fall silent near anything hostile. */
public final class MistinnInsectsTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runCommand("gamerule advance_time false");
			world.getServer().runCommand("gamerule advance_weather false");
			world.getServer().runCommand("gamemode creative @a");
			world.getServer().runCommand("weather clear");
			world.getServer().runCommand("time set 5000");
			context.waitTicks(100);
			check(context.computeOnClient(mc -> Insects.about()) == 0, "none by day");
			world.getServer().runCommand("time set 18000");
			context.waitTicks(260);
			int sing = context.computeOnClient(mc -> Insects.singing());
			check(sing >= 3, "by night they sing in the grass: " + sing);
			world.getServer().runCommand("execute at @p run summon husk ~3 ~ ~3 {NoAI:1b}");
			context.waitTicks(20);
			int left = context.computeOnClient(mc -> Insects.singing());
			check(left < sing, "a husk among them silences those near it: " + left + " of " + sing);
			world.getServer().runCommand("kill @e[type=husk]");
			context.waitTicks(320);
			int again = context.computeOnClient(mc -> Insects.singing());
			check(again > left, "and once it is gone they begin again: " + again);
			world.getServer().runCommand("weather rain");
			context.waitTicks(140);
			check(context.computeOnClient(mc -> Insects.about()) == 0, "none in the rain");
		}
	}

	private static void check(final boolean holds, final String what) {
		if (!holds) {
			throw new AssertionError(what);
		}
	}
}
