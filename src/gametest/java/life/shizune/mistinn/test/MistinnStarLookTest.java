package life.shizune.mistinn.test;

import java.nio.file.Path;
import life.shizune.mistinn.registry.HuntEntities;
import life.shizune.mistinn.star.Starwake;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.world.entity.EntitySpawnReason;

/** The starwake as it is seen: shut and opened, by day and by night, from near and from far. */
public final class MistinnStarLookTest implements FabricClientGameTest {
	private Starwake star;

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
				this.star = HuntEntities.STARWAKE.create(server.overworld(), EntitySpawnReason.COMMAND);
				this.star.snapTo(0.5, 200.0, 0.5, 0.0F, 0.0F);
				server.overworld().addFreshEntity(this.star);
			});
			context.runOnClient(mc -> {
				if (!mc.gui.hud.isHidden()) {
					mc.gui.hud.toggle();
				}
			});
			context.waitTicks(60);
			this.view(context, world, "13 200.6 33 facing 0 208 3", "star-stands");
			this.view(context, world, "36 207 -4 facing 0 206.5 -5", "star-side");
			this.view(context, world, "7 208 21 facing 0.5 207.5 12", "star-face");
			this.view(context, world, "-22 217 -32 facing 0 206 -6", "star-back");
			this.view(context, world, "9 201.8 11 facing 1.5 205 3", "star-near");
			world.getServer().runOnServer(server -> this.star.opens());
			context.waitTicks(80);
			this.view(context, world, "6 201.5 36 facing 0 209 2", "star-open");
			this.view(context, world, "-20 212 -30 facing 0 208 0", "star-open-back");
			context.waitTicks(120);
			world.getServer().runCommand("time set 18000");
			this.view(context, world, "13 200.6 33 facing 0 208 3", "star-night");
			world.getServer().runOnServer(server -> this.star.opens());
			context.waitTicks(80);
			this.view(context, world, "6 201.5 36 facing 0 209 2", "star-open-by-night");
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
		context.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix().withSize(1280, 720).withDestinationDir(Path.of("star-shots")));
	}
}
