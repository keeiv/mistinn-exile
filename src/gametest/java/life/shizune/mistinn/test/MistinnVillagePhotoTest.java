package life.shizune.mistinn.test;

import java.nio.file.Path;
import java.util.Set;
import java.util.function.Consumer;
import life.shizune.mistinn.client.duel.DuelClient;
import life.shizune.mistinn.duel.DuelGround;
import life.shizune.mistinn.duel.DuelService;
import life.shizune.mistinn.duel.DuelVillage;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.GraphicsPreset;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * Photos of 神火村 in a real head-on world, from where a hunter stands in it, HUD hidden. Runs only in photo mode
 * (-PphotoMode -PonlyTest=MistinnVillagePhotoTest), where Sodium, Iris and the shader pack placed in the run folder
 * light it; writes to photos/village-*.png.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnVillagePhotoTest implements FabricClientGameTest {
	/** The eye, from the square's middle, then the point it looks at. */
	private static final double[][] VIEWS = {
		{0.5, 2.62, 80.5, 0.5, 4.0, 60.5},
		{0.5, 2.62, 49.5, 0.5, 3.5, 34.5},
		{0.5, 2.62, 30.5, 0.5, 4.0, 10.5},
		{0.5, 2.62, 9.5, 0.5, 9.0, -20.5},
		{-3.5, 2.62, 1.5, -7.5, 2.4, -4.5},
		{3.5, 2.62, 1.5, 7.5, 3.2, -5.5},
		{0.5, 5.62, -17.5, 0.5, 6.0, -26.5},
		{31.5, 5.62, -20.5, 46.5, 12.0, -20.5},
		{-31.5, 2.62, 2.5, -56.5, 12.0, 4.5},
		{0.5, 2.62, 4.5, -50.5, 22.0, 20.5},
		{0.5, 2.62, 4.5, 50.5, 22.0, 20.5},
		{24.5, 14.62, -24.5, 0.5, 4.0, 20.5},
		{-11.5, 2.62, 27.5, -17.5, 2.6, 24.5},
		{-2.5, 2.62, 39.5, -8.5, 2.4, 37.5},
		{0.5, 2.62, 76.5, 0.5, 3.0, 90.5},
		{-15.5, 2.62, -1.5, -22.5, 2.4, -6.5},
		{0.5, 2.62, 18.5, 0.5, 2.8, 30.5},
	};

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass()) || !Boolean.getBoolean("mistinn.photo")) {
			return;
		}
		context.runOnClient(mc -> {
			mc.options.graphicsPreset().set(GraphicsPreset.FABULOUS);
			mc.options.renderDistance().set(16);
			mc.getWindow().setWindowed(1920, 1080);
		});
		context.runOnClient(DuelClient::createWorld);
		context.waitFor(mc -> mc.player != null && mc.player.level().dimension().equals(DuelGround.KEY) && mc.player.hasAttached(DuelService.STATE), 2400);
		// with Sodium and Iris the chunk checks never report done: wait for the village to load and the shaders to settle
		context.waitTicks(600);
		server(context, player -> player.setNoGravity(true));
		context.runOnClient(mc -> mc.gui.hud.toggle());
		try {
			for (int i = 0; i < VIEWS.length; i++) {
				double[] v = VIEWS[i];
				double dx = v[3] - v[0];
				double dy = v[4] - v[1];
				double dz = v[5] - v[2];
				float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
				float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz)));
				server(context, player -> {
					player.teleportTo(player.level(), DuelVillage.ORIGIN.getX() + v[0], DuelVillage.ORIGIN.getY() + v[1] - player.getEyeHeight(), DuelVillage.ORIGIN.getZ() + v[2],
						Set.of(), yaw, pitch, true);
					player.setDeltaMovement(Vec3.ZERO);
				});
				context.waitTicks(i == 0 ? 200 : 120);
				context.takeScreenshot(TestScreenshotOptions.of("village-" + (i < 9 ? "0" : "") + (i + 1)).disableCounterPrefix().withDestinationDir(Path.of("photos")));
			}
		} finally {
			context.runOnClient(mc -> mc.gui.hud.toggle());
			closeWorld(context);
		}
	}

	private static void server(final ClientGameTestContext context, final Consumer<ServerPlayer> action) {
		net.minecraft.client.server.IntegratedServer server = context.computeOnClient(Minecraft::getSingleplayerServer);
		java.util.concurrent.CompletableFuture<Void> done = server.submit(() -> action.accept(server.getPlayerList().getPlayers().getFirst()));
		context.waitFor(mc -> done.isDone(), 400);
		done.join();
	}

	private static void closeWorld(final ClientGameTestContext context) {
		net.minecraft.client.server.IntegratedServer previous = context.computeOnClient(Minecraft::getSingleplayerServer);
		context.runOnClient(mc -> {
			if (mc.level != null) {
				mc.level.disconnect(ClientLevel.DEFAULT_QUIT_MESSAGE);
				mc.disconnectWithSavingScreen();
			}
		});
		context.waitFor(mc -> mc.level == null && (previous == null || !previous.getRunningThread().isAlive()), 2400);
		context.setScreen(TitleScreen::new);
	}
}
