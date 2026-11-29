package life.shizune.mistinn.test;

import java.nio.file.Path;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.registry.MistinnItems;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.monster.zombie.Zombie;

/**
 * The game opens with the mod on it and a world can be played: the client starts and gets past its opening, a world is
 * made and drawn, a creature comes into it and the client sees it, and a few seconds go by with the mod's view and its
 * systems running. Short on purpose: it is the check CI runs on every pull request, on a machine without a graphics card.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnSmokeTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		check(BuiltInRegistries.ITEM.getKey(MistinnItems.FLASHBANG).equals(Mistinn.id("flashbang")), "the mod is loaded");
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamemode survival @a");
			world.getServer().runCommand("summon minecraft:zombie ~3 ~ ~3 {NoAI:1b,PersistenceRequired:1b}");
			context.waitTicks(60);
			check(context.computeOnClient(mc -> mc.player != null && mc.player.isAlive()), "the hunter stands in the world");
			check(context.computeOnClient(mc -> mc.level.getEntitiesOfClass(Zombie.class, mc.player.getBoundingBox().inflate(16.0)).size()) == 1,
				"the client sees the zombie that came into the world");
			context.takeScreenshot(TestScreenshotOptions.of("smoke").disableCounterPrefix().withDestinationDir(Path.of("smoke")));
		}
	}

	private static void check(final boolean ok, final String what) {
		if (!ok) {
			throw new AssertionError("failed: " + what);
		}
		Mistinn.LOGGER.info("[mistinn smoke] ok: {}", what);
	}
}
