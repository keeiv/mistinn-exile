package life.shizune.mistinn.test;

import java.nio.file.Path;
import life.shizune.mistinn.home.Fireside;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.CameraType;

/** Sits a hunter down by a campfire at night with a right click, and gets them up again with the sneak key. */
public final class MistinnFiresideLookTest implements FabricClientGameTest {
	private static void shot(final ClientGameTestContext context, final String name) {
		context.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix().withSize(1280, 720).withDestinationDir(Path.of("fireside-shots")));
	}

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			for (String line : new String[] {"gamerule spawn_mobs false", "gamerule advance_time false", "time set 13800", "fill -9 198 -9 9 199 9 grass_block",
				"fill -9 200 -9 9 206 9 air", "setblock 0 200 0 campfire", "setblock 2 200 1 oak_log[axis=x]", "setblock -3 200 2 spruce_log", "clear @a", "tp @a 0.5 200 2.9 180 30"}) {
				world.getServer().runCommand(line);
			}
			context.waitTicks(60);
			context.getInput().holdKeyFor(options -> options.keyUse, 2);
			context.waitTicks(20);
			boolean sat = context.computeOnClient(mc -> mc.player.getVehicle() instanceof Fireside);
			shot(context, "at-first");
			if (!sat) {
				throw new AssertionError("a right click on the fire sits down");
			}
			context.waitTicks(120);
			shot(context, "own");
			context.runOnClient(mc -> mc.player.setXRot(70.0F));
			context.waitTicks(10);
			shot(context, "own-down");
			context.runOnClient(mc -> {
				mc.player.setXRot(12.0F);
				mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
			});
			context.waitTicks(10);
			shot(context, "behind");
			context.runOnClient(mc -> {
				mc.player.setYRot(125.0F);
				mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
			});
			context.waitTicks(10);
			shot(context, "before");
			context.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
			context.getInput().holdKeyFor(options -> options.keyShift, 5);
			context.waitTicks(10);
			if (context.computeOnClient(mc -> mc.player.isPassenger())) {
				throw new AssertionError("and the sneak key gets up");
			}
			shot(context, "up");
		}
	}
}
