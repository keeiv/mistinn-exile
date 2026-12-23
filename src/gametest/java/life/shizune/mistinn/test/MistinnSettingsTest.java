package life.shizune.mistinn.test;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import java.nio.file.Path;
import life.shizune.mistinn.client.ClientSettings;
import life.shizune.mistinn.client.anim.CameraSwing;
import life.shizune.mistinn.client.gear.FlashbangClient;
import life.shizune.mistinn.client.ledger.Haunting;
import life.shizune.mistinn.client.map.MinimapHud;
import life.shizune.mistinn.client.title.MistinnSettingsScreen;
import life.shizune.mistinn.stamina.RollService;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.network.chat.Component;
import org.joml.Quaternionf;

/**
 * 霧岸設定: the hunter's own switches. Turning the scares off is kept, and changing the swing camera after it does not
 * forget it (each used to write the settings file over with its own line alone); the screen opens from the title.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnSettingsTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		context.runOnClient(mc -> {
			life.shizune.mistinn.client.ContentLevel.set(life.shizune.mistinn.client.ContentLevel.NORMAL);
			CameraSwing.toggle();
		});
		// the way in from the pause menu, with a world open and the minimap put away
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			context.waitTicks(20);
			check(context.computeOnClient(MinimapHud::showing), "the minimap is up in a world");
			context.setScreen(() -> new PauseScreen(true));
			context.takeScreenshot(TestScreenshotOptions.of("pause").disableCounterPrefix().withDestinationDir(Path.of("photos", "settings")));
			context.clickScreenButton(context.computeOnClient(mc -> Component.translatable("settings.mistinn.title").getString()));
			context.waitForScreen(MistinnSettingsScreen.class);
			context.runOnClient(mc -> ClientSettings.set(ClientSettings.MINIMAP, false));
			check(context.computeOnClient(mc -> !MinimapHud.showing(mc) && MinimapHud.reserved() == 0), "put away, it leaves its corner free");
			context.setScreen(() -> null);
			context.getInput().pressKey(InputConstants.KEY_N);
			context.waitTicks(3);
			check(context.computeOnClient(MinimapHud::showing), "and the zoom key brings it back");
			context.runOnClient(mc -> mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
			float still = rolled(context, world);
			context.runOnClient(mc -> ClientSettings.set(ClientSettings.SWING_CAMERA, true));
			float moved = rolled(context, world);
			context.runOnClient(mc -> ClientSettings.set(ClientSettings.SWING_CAMERA, false));
			check(still < 8.0F && moved > 25.0F, "a roll turns the view, but hardly with the camera's motion off: " + moved + " to " + still + " degrees");
		}
		check(context.computeOnClient(mc -> !Haunting.scares()), "the scares stay off after the swing camera is changed");
		check(context.computeOnClient(mc -> !CameraSwing.enabled()), "and the swing camera keeps its own");
		context.runOnClient(mc -> mc.gui.setScreen(new MistinnSettingsScreen(mc.gui.screen())));
		context.waitTicks(10);
		context.takeScreenshot(TestScreenshotOptions.of("settings").disableCounterPrefix().withDestinationDir(Path.of("photos", "settings")));
		context.runOnClient(mc -> {
			mc.gui.screen().onClose();
			life.shizune.mistinn.client.ContentLevel.set(life.shizune.mistinn.client.ContentLevel.FULL);
			ClientSettings.set(ClientSettings.SWING_CAMERA, true);
		});
		check(context.computeOnClient(mc -> Haunting.scares() && CameraSwing.enabled()), "and both come back on");
		float open = context.computeOnClient(mc -> FlashbangClient.shown(mc, 1.0F));
		context.runOnClient(mc -> mc.options.hideLightningFlash().set(true));
		float hidden = context.computeOnClient(mc -> FlashbangClient.shown(mc, 1.0F));
		context.runOnClient(mc -> mc.options.hideLightningFlash().set(false));
		check(open > 0.9F && hidden < 0.4F, "white flashes are dimmed with the game's own hidden: " + open + " to " + hidden);
	}

	/** The furthest a roll turns the view, in degrees. */
	private static float rolled(final ClientGameTestContext context, final TestSingleplayerContext world) {
		context.waitTicks(40);
		world.getServer().runOnServer(s -> RollService.request(s.getPlayerList().getPlayers().getFirst(), 0.0F));
		float most = 0.0F;
		for (int i = 0; i < 20; i++) {
			context.waitTick();
			most = Math.max(most, context.computeOnClient(mc -> {
				PoseStack view = new PoseStack();
				CameraSwing.apply(view, 0.0F);
				return (float) Math.toDegrees(new Quaternionf().setFromNormalized(view.last().pose()).normalize().angle());
			}));
		}
		return most;
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError("failed: " + what);
		}
		System.out.println("[mistinn settings] ok: " + what);
	}
}
