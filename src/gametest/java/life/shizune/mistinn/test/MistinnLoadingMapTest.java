package life.shizune.mistinn.test;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import life.shizune.mistinn.client.look.StationLook;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.progress.ChunkLoadStatusView;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.status.ChunkStatus;

/**
 * The map of chunks while a world loads is the station's survey plate, not the base game's coloured squares: a world
 * half made (whole in the middle, then each stage in a ring further out, nothing yet at the edge) is drawn through the
 * base game's own call, at 1280 by 720, for each edition (loading-map-gilded.png, loading-map-frostsilver.png). The
 * drop point's cross stands in the middle in the edition's light, and a whole chunk is salt-white, not pure white.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnLoadingMapTest implements FabricClientGameTest {
	private static final int WIDTH = 1280;
	private static final int HEIGHT = 720;
	private static final int RADIUS = 11;
	private static final ChunkStatus[] RINGS = {ChunkStatus.FULL, ChunkStatus.FULL, ChunkStatus.FULL, ChunkStatus.SPAWN, ChunkStatus.LIGHT,
		ChunkStatus.FEATURES, ChunkStatus.TERRAIN, ChunkStatus.BIOMES, ChunkStatus.STRUCTURE_STARTS, ChunkStatus.EMPTY};

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		context.runOnClient(mc -> {
			mc.getWindow().setWindowed(WIDTH, HEIGHT);
			mc.options.guiScale().set(2);
		});
		context.waitTicks(5);
		for (String edition : new String[] {"gold", "silver"}) {
			System.setProperty("mistinn.edition", edition);
			try {
				context.setScreen(Plate::new);
				context.waitTicks(5);
				int accent = context.computeOnClient(mc -> StationLook.accent());
				String name = edition.equals("gold") ? "loading-map-gilded" : "loading-map-frostsilver";
				Path shot = context.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix().withDestinationDir(Path.of("photos")));
				BufferedImage image = ImageIO.read(shot.toFile());
				// the middle cell at gui scale 2: the cross sits on it, a cell beside it is whole
				int cx = image.getWidth() / 2;
				int cy = image.getHeight() / 2;
				int cross = image.getRGB(cx - 4, cy + 1) & 0xFFFFFF;
				if (!near(cross, accent)) {
					throw new AssertionError("failed: the drop point's cross is " + Integer.toHexString(cross) + ", not the " + edition + " light "
						+ Integer.toHexString(accent));
				}
				// two cells of the whole ring, far enough apart that the passing sweep can lie over one at most
				int whole = image.getRGB(cx + 9, cy + 9) & 0xFFFFFF;
				if (!near(whole, 0xE8E2D2)) {
					whole = image.getRGB(cx + 9, cy - 7) & 0xFFFFFF;
				}
				if (whole == 0xFFFFFF || !near(whole, 0xE8E2D2)) {
					throw new AssertionError("failed: a whole chunk is drawn " + Integer.toHexString(whole) + ", not salt-white");
				}
				System.out.println("[mistinn loading map] ok: the " + edition + " survey plate, pictured as " + name);
			} catch (IOException e) {
				throw new AssertionError("failed: could not read the loading map's picture", e);
			} finally {
				System.clearProperty("mistinn.edition");
			}
		}
		context.setScreen(() -> null);
	}

	private static boolean near(final int a, final int b) {
		for (int shift = 0; shift <= 16; shift += 8) {
			if (Math.abs((a >> shift & 0xFF) - (b >> shift & 0xFF)) > 6) {
				return false;
			}
		}
		return true;
	}

	/** A screen that draws only the loading map, as the loading screen calls it, and the gauge under it. */
	private static final class Plate extends Screen {
		Plate() {
			super(Component.empty());
		}

		@Override
		public void extractRenderState(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float partial) {
			g.fill(0, 0, this.width, this.height, 0xFF101214);
			LevelLoadingScreen.extractChunksForRendering(g, this.width / 2, this.height / 2, 2, 0, new HalfMade());
			StationLook.gauge(g, this.width / 2 - 100, this.height / 2 + RADIUS * 2 + 12, 200, 2, 0.6F);
		}
	}

	/** A world half made: each stage a ring further out from the middle. */
	private static final class HalfMade implements ChunkLoadStatusView {
		@Override
		public void moveTo(final ResourceKey<Level> dimension, final ChunkPos pos) {
		}

		@Override
		public ChunkStatus get(final int x, final int z) {
			int ring = Math.max(Math.abs(x - RADIUS), Math.abs(z - RADIUS));
			return RINGS[Math.min(RINGS.length - 1, ring)];
		}

		@Override
		public int radius() {
			return RADIUS;
		}
	}
}
