package life.shizune.mistinn.test;

import java.nio.file.Path;
import life.shizune.mistinn.registry.HuntEntities;
import life.shizune.mistinn.rouge.RougeHand;
import life.shizune.mistinn.rouge.RougeMove;
import life.shizune.mistinn.rouge.Rougeveil;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.world.entity.EntitySpawnReason;

/** The rougeveil as it is seen: shut and opened, by day and by night, from near and from far. */
public final class MistinnRougeLookTest implements FabricClientGameTest {
	private Rougeveil rouge;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		boolean hidden = context.computeOnClient(mc -> mc.gui.hud.isHidden());
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			for (String command : new String[] {"gamerule spawn_mobs false", "gamerule advance_time false", "gamerule advance_weather false", "gamemode spectator @a", "difficulty normal",
				"weather clear", "time set 1800", "tp @a 8 200.2 26 facing 0 206 4"}) {
				world.getServer().runCommand(command);
			}
			context.waitTicks(50);
			world.getServer().runCommand("fill -64 199 -64 64 199 64 mistinn:salt_crust");
			world.getServer().runOnServer(server -> {
				this.rouge = HuntEntities.ROUGEVEIL.create(server.overworld(), EntitySpawnReason.COMMAND);
				this.rouge.snapTo(0.5, 200.0, 0.5, 0.0F, 0.0F);
				server.overworld().addFreshEntity(this.rouge);
				RougeHand.bides(this.rouge, true);
			});
			context.runOnClient(mc -> {
				if (!mc.gui.hud.isHidden()) {
					mc.gui.hud.toggle();
				}
			});
			context.waitTicks(60);
			this.view(context, world, "10 200.6 30 facing 0 206.5 4", "rouge-stands");
			this.view(context, world, "32 206 -4 facing 0 205 -5", "rouge-side");
			this.view(context, world, "7 209 21 facing 0.5 209.5 11", "rouge-face");
			this.view(context, world, "-20 214 -30 facing 0 204 -8", "rouge-back");
			this.view(context, world, "9 202 9 facing 2 204 1", "rouge-near");
			world.getServer().runOnServer(server -> this.rouge.perform(RougeMove.OPEN));
			context.waitTicks(150);
			this.view(context, world, "13 203 30 facing 0 206.5 2", "rouge-open");
			context.waitTicks(160);
			world.getServer().runCommand("time set 18000");
			this.view(context, world, "10 200.6 30 facing 0 206.5 4", "rouge-night");
			world.getServer().runOnServer(server -> this.rouge.perform(RougeMove.OPEN));
			context.waitTicks(150);
			this.view(context, world, "13 203 30 facing 0 206.5 2", "rouge-open-by-night");
		} finally {
			context.runOnClient(mc -> {
				if (mc.gui.hud.isHidden() != hidden) {
					mc.gui.hud.toggle();
				}
			});
		}
	}

	private void view(final ClientGameTestContext context, final TestSingleplayerContext world, final String at, final String name) {
		world.getServer().runCommand("tp @a " + at);
		context.waitTicks(8);
		context.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix().withSize(1280, 720).withDestinationDir(Path.of("rouge-shots")));
	}
}
