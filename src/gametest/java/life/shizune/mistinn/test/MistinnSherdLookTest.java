package life.shizune.mistinn.test;

import java.nio.file.Path;
import life.shizune.mistinn.world.AnchorWreck;
import life.shizune.mistinn.world.Builder;
import life.shizune.mistinn.world.SaltCairn;
import life.shizune.mistinn.world.Watchpost;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;

/** The three sherds set in pots, and the ground round the places they are dug from. */
public final class MistinnSherdLookTest implements FabricClientGameTest {
	private static void shot(final ClientGameTestContext context, final String name) {
		context.waitTicks(30);
		context.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix().withSize(1280, 720).withDestinationDir(Path.of("sherd-shots")));
	}

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			for (String line : new String[] {"gamerule spawn_mobs false", "gamerule advance_time false", "gamemode creative @a", "time set 3000",
				"fill -8 199 -4 8 199 12 mistinn:mist_pine_planks", "tp @a 0.5 200 0.5 0 25"}) {
				world.getServer().runCommand(line);
			}
			String[] sherds = {"bell", "anchor", "heron"};
			for (int i = 0; i < sherds.length; i++) {
				String side = "{id:\"mistinn:" + sherds[i] + "_pottery_sherd\"}";
				world.getServer().runCommand("setblock " + (2 - i * 2) + " 200 3 decorated_pot[facing=north]{sherds:{front:" + side + ",left:" + side + ",right:" + side + ",back:" + side + "}}");
				world.getServer().runCommand("give @a mistinn:" + sherds[i] + "_pottery_sherd");
			}
			context.waitTicks(160);
			shot(context, "pots");
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				for (int i = 0; i < 3; i++) {
					BlockPos at = new BlockPos(60 * i, 160, 100);
					Builder ground = new Builder(level, at, RandomSource.create(5));
					ground.fill(-16, -2, -16, 16, -1, 16, Blocks.STONE);
					ground.fill(-16, 0, -16, 16, 0, 16, i == 1 ? Blocks.GRASS_BLOCK : Blocks.SAND);
					Builder b = new Builder(level, at, RandomSource.create(11));
					switch (i) {
						case 0 -> AnchorWreck.anchorWreck(b);
						case 1 -> Watchpost.watchpost(b);
						default -> SaltCairn.saltCairn(b);
					}
				}
			});
			world.getServer().runCommand("gamemode spectator @a");
			for (int i = 0; i < 3; i++) {
				world.getServer().runCommand("tp @a " + (60 * i) + " 178 84 0 48");
				context.waitTicks(60);
				shot(context, new String[] {"wreck", "watchpost", "cairn"}[i]);
			}
		}
	}
}
