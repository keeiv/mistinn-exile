package life.shizune.mistinn.test;

import java.nio.file.Path;
import life.shizune.mistinn.client.title.MistinnTitleScreen;
import life.shizune.mistinn.client.title.TerminalTile;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;

/**
 * The title screen as each edition shows it: at 1280 by 720 in Taiwan Chinese, the gilded edition's and then the
 * frostsilver edition's, each pictured (title-gilded.png, title-frostsilver.png; {@code -Dmistinn.titlelook} keeps copies in a folder
 * past the run). Both lay out every tile of the terminal, none off the screen.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnTitleLookTest implements FabricClientGameTest {
	private static final int WIDTH = 1280;
	private static final int HEIGHT = 720;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		boolean[] reloaded = {false};
		context.runOnClient(mc -> {
			mc.getWindow().setWindowed(WIDTH, HEIGHT);
			mc.options.guiScale().set(2);
			mc.options.languageCode = "zh_tw";
			mc.getLanguageManager().setSelected("zh_tw");
			mc.reloadResourcePacks().thenRun(() -> reloaded[0] = true);
		});
		context.waitFor(mc -> reloaded[0], 6000);
		context.waitTicks(10);
		for (String edition : new String[] {"gold", "silver"}) {
			System.setProperty("mistinn.edition", edition);
			try {
				context.setScreen(MistinnTitleScreen::new);
				// past the fade the screen comes up out of
				context.waitTicks(50);
				int tiles = context.computeOnClient(mc -> {
					MistinnTitleScreen title = (MistinnTitleScreen) mc.gui.screen();
					int sw = mc.getWindow().getGuiScaledWidth();
					int sh = mc.getWindow().getGuiScaledHeight();
					for (TerminalTile tile : title.tiles()) {
						// every corner of the tile, as the cluster's turn shows it, stays on the screen
						for (float[] corner : new float[][] {{0, 0}, {tile.getWidth(), 0}, {0, tile.getHeight()}, {tile.getWidth(), tile.getHeight()}}) {
							org.joml.Vector2f at = title.onScreen(tile, corner[0], corner[1]);
							if (at.x < 0 || at.y < 0 || at.x > sw || at.y > sh) {
								throw new AssertionError("failed: a tile of the " + edition + " title screen is off the screen: " + tile.getMessage().getString());
							}
						}
					}
					return title.tiles().size();
				});
				if (tiles < 6) {
					throw new AssertionError("failed: the " + edition + " title screen lays out " + tiles + " tiles, not six or more");
				}
				String name = edition.equals("gold") ? "title-gilded" : "title-frostsilver";
				Path shot = context.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix().withDestinationDir(Path.of("photos")));
				// the run folder is cleared after the run: -Dmistinn.titlelook=<dir> keeps a copy
				String keep = System.getProperty("mistinn.titlelook");
				if (keep != null && !keep.isBlank()) {
					try {
						java.nio.file.Files.createDirectories(Path.of(keep));
						java.nio.file.Files.copy(shot, Path.of(keep, name + ".png"), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
					} catch (java.io.IOException e) {
						throw new AssertionError("failed: could not keep " + name + " in " + keep, e);
					}
				}
				System.out.println("[mistinn title] ok: the " + edition + " title screen, " + tiles + " tiles, pictured as " + name);
			} finally {
				System.clearProperty("mistinn.edition");
			}
		}
	}
}
