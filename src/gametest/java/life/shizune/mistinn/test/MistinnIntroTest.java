package life.shizune.mistinn.test;

import com.mojang.blaze3d.platform.InputConstants;
import java.nio.file.Path;
import life.shizune.mistinn.client.title.HydrogenIntroScreen;
import life.shizune.mistinn.client.title.IntroScreen;
import life.shizune.mistinn.client.title.MistinnTitleScreen;
import life.shizune.mistinn.client.title.TeahouseIntroScreen;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;

/**
 * The opening: once the game has loaded, the MoriTeahouse card, then Hydrogen's, then the title screen (the content
 * warning, when due, comes between; its own test covers it). Silent while it plays; any key skips a card. Stills of
 * each card at full size and on the test window; with {@code -PintroClip}, every thirtieth of a second of both cards,
 * held still for the picture, for a clip.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnIntroTest implements FabricClientGameTest {
	private static final Path PHOTOS = Path.of("photos", "intro");
	private static final int FPS = 30;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		check(context.computeOnClient(mc -> !IntroScreen.due()), "the other game tests start without the opening");
		try {
			context.runOnClient(mc -> {
				IntroScreen.test(true);
				mc.options.onboardAccessibility = false;
			});
			context.runOnClient(mc -> mc.gui.buildInitialScreens(null).run());
			context.waitFor(mc -> mc.gui.screen() instanceof TeahouseIntroScreen, 100);
			check(context.computeOnClient(mc -> mc.getSituationalMusic() == null), "the opening is silent");

			// the stills: each card with everything in, as most players see it and on the test window
			for (int[] window : new int[][] {{1920, 1080}, {854, 480}}) {
				context.getInput().resizeWindow(window[0], window[1]);
				context.runOnClient(mc -> IntroScreen.freeze(3.2F));
				context.waitTicks(5);
				context.takeScreenshot(TestScreenshotOptions.of("teahouse-" + window[0]).disableCounterPrefix().withDestinationDir(PHOTOS));
			}
			context.getInput().resizeWindow(1920, 1080);
			if (Boolean.getBoolean("mistinn.introclip")) {
				frames(context, "teahouse", 4.6F);
			}
			// on to Hydrogen's card
			context.runOnClient(mc -> ((IntroScreen) mc.gui.screen()).finish());
			context.waitFor(mc -> mc.gui.screen() instanceof HydrogenIntroScreen, 40);
			String hydrogenSize = context.computeOnClient(mc -> mc.gui.screen().width + "x" + mc.gui.screen().height);
			check(!hydrogenSize.startsWith("0x"), "Hydrogen's card is laid out on the window: " + hydrogenSize);
			// the lines still spreading out of the slit, Hα on its way
			context.getInput().resizeWindow(1920, 1080);
			context.runOnClient(mc -> IntroScreen.freeze(1.2F));
			context.waitTicks(5);
			context.takeScreenshot(TestScreenshotOptions.of("hydrogen-spread").disableCounterPrefix().withDestinationDir(PHOTOS));
			for (int[] window : new int[][] {{1920, 1080}, {854, 480}}) {
				context.getInput().resizeWindow(window[0], window[1]);
				context.runOnClient(mc -> IntroScreen.freeze(3.5F));
				context.waitTicks(5);
				context.takeScreenshot(TestScreenshotOptions.of("hydrogen-" + window[0]).disableCounterPrefix().withDestinationDir(PHOTOS));
			}
			context.getInput().resizeWindow(1920, 1080);
			if (Boolean.getBoolean("mistinn.introclip")) {
				frames(context, "hydrogen", 4.4F);
			}
			context.getInput().resizeWindow(854, 480);

			// on the clock again: a key skips the card, and after the last comes the title screen
			context.runOnClient(mc -> IntroScreen.freeze(null));
			context.runOnClient(mc -> mc.gui.buildInitialScreens(null).run());
			context.waitFor(mc -> mc.gui.screen() instanceof TeahouseIntroScreen, 100);
			// long enough on the teahouse's card that a clock started when the game made the cards would show it
			context.waitTicks(50);
			context.getInput().pressKey(InputConstants.KEY_SPACE);
			context.waitFor(mc -> mc.gui.screen() instanceof HydrogenIntroScreen, 40);
			check(true, "a key skips the teahouse's card to Hydrogen's");
			check(context.computeOnClient(mc -> ((IntroScreen) mc.gui.screen()).seconds() < 1.0F),
				"Hydrogen's card starts its clock when it comes up, not when the game made it");
			// left alone, Hydrogen's card runs out by itself and goes on to the title screen
			context.waitFor(mc -> mc.gui.screen() instanceof MistinnTitleScreen, 200);
			check(context.computeOnClient(mc -> mc.getSituationalMusic() != null), "and the title screen has its music");
		} finally {
			context.runOnClient(mc -> {
				IntroScreen.freeze(null);
				IntroScreen.test(false);
			});
			context.getInput().resizeWindow(854, 480);
		}
	}

	/** Every thirtieth of a second of the card on screen, held still for each picture. */
	private static void frames(final ClientGameTestContext context, final String card, final float length) {
		int count = Math.round(length * FPS);
		for (int i = 0; i <= count; i++) {
			float at = i / (float) FPS;
			context.runOnClient(mc -> IntroScreen.freeze(at));
			context.waitTicks(1);
			context.takeScreenshot(TestScreenshotOptions.of(String.format("%s-%03d", card, i)).disableCounterPrefix().withDestinationDir(PHOTOS.resolve("clip")));
		}
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError("failed: " + what);
		}
		System.out.println("[mistinn intro] ok: " + what);
	}
}
