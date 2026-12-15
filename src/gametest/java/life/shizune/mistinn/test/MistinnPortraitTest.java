package life.shizune.mistinn.test;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import life.shizune.mistinn.client.title.MistinnTitleScreen;
import life.shizune.mistinn.client.title.portrait.Portrait;
import life.shizune.mistinn.client.title.portrait.PortraitImages;
import life.shizune.mistinn.client.title.portrait.PortraitLayer;
import life.shizune.mistinn.client.title.portrait.PortraitScreen;
import life.shizune.mistinn.client.title.portrait.Portraits;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;

/**
 * 主選單立繪: a transparent PNG dropped on the portrait screen is brought in and stands on the title screen where it was
 * put, at its own shape, saying its own line; a picture with nothing see-through comes in with a word of warning, and a
 * file that is not a PNG is turned away; dragging moves it; two pictures take turns; a picture taken out is forgotten
 * and the station's hunter comes back; a large picture is made smaller without dark fringes round its edges.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnPortraitTest implements FabricClientGameTest {
	private static final int CLEAR = 0x00000000;
	private static final int CLOAK = 0xFF3A2E2A;
	private static final int LAMP = 0xFFE0A848;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		Path drop = FabricLoader.getInstance().getGameDir().resolve("portrait-drop");
		context.runOnClient(mc -> {
			try {
				Files.createDirectories(drop);
				figure(drop.resolve("hooded hunter.png"), 96, 192);
				square(drop.resolve("box.png"));
				Files.writeString(drop.resolve("notes.png"), "not a picture");
			} catch (IOException e) {
				throw new IllegalStateException(e);
			}
			Portraits.restoreStation();
		});
		this.shrinking(context);

		// dropped on the screen: the transparent one comes in and is chosen
		context.runOnClient(mc -> mc.gui.setScreen(new PortraitScreen(new MistinnTitleScreen())));
		context.waitTicks(5);
		context.runOnClient(mc -> mc.gui.screen().onFilesDrop(List.of(drop.resolve("hooded hunter.png"))));
		String hunter = context.computeOnClient(mc -> ((PortraitScreen) mc.gui.screen()).portrait().file());
		check("hooded_hunter.png".equals(hunter), "a dropped PNG comes in under a safe name and is chosen: " + hunter);
		check(context.computeOnClient(mc -> Files.isRegularFile(Portraits.folder().resolve(hunter))), "and is kept in the portraits folder");

		// the other two: one with a warning, one turned away
		check(context.computeOnClient(mc -> Portraits.bring(drop.resolve("box.png")).brought()) == Portraits.Brought.OPAQUE,
			"a picture with nothing see-through comes in with a warning");
		check(context.computeOnClient(mc -> Portraits.bring(drop.resolve("notes.png")).brought()) == Portraits.Brought.NOT_PNG,
			"a file that is not a PNG is turned away");
		context.runOnClient(mc -> mc.gui.setScreen(new PortraitScreen(new MistinnTitleScreen())));
		context.waitTicks(5);

		// carried by hand: pressed on the picture and dragged, its feet follow
		float[] moved = context.computeOnClient(mc -> {
			PortraitScreen screen = (PortraitScreen) mc.gui.screen();
			Portrait p = screen.portrait();
			p.moveTo(0.3F, 0.95F);
			p.setHeight(0.7F);
			PortraitLayer.Placed at = PortraitLayer.place(p, screen.width, screen.height, 0.0F, 0.0F);
			double x = at.x() + at.w() / 2.0;
			double y = at.y() + at.h() / 2.0;
			MouseButtonInfo left = new MouseButtonInfo(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT, 0);
			screen.mouseClicked(new MouseButtonEvent(x, y, left), false);
			screen.mouseDragged(new MouseButtonEvent(x - screen.width * 0.1, y, left), -screen.width * 0.1, 0.0);
			screen.mouseReleased(new MouseButtonEvent(x - screen.width * 0.1, y, left));
			return new float[] {p.x(), p.y()};
		});
		check(Math.abs(moved[0] - 0.2F) < 0.03F && Math.abs(moved[1] - 0.95F) < 0.03F, "dragged a tenth of the screen left, its feet go with it: "
			+ moved[0] + ", " + moved[1]);
		context.runOnClient(mc -> {
			Portrait p = ((PortraitScreen) mc.gui.screen()).portrait();
			p.moveTo(0.27F, 0.97F);
			p.setLine("Tide's out. The lamp is mine to carry.");
		});
		context.waitTicks(20);
		context.takeScreenshot(TestScreenshotOptions.of("portrait-screen").disableCounterPrefix().withDestinationDir(Path.of("photos", "portrait")));
		context.runOnClient(mc -> mc.gui.screen().onClose());

		// the title screen: the picture where it was put, at its own shape, saying its line
		context.runOnClient(mc -> mc.gui.setScreen(new MistinnTitleScreen()));
		context.waitTicks(60);
		String standing = context.computeOnClient(mc -> ((MistinnTitleScreen) mc.gui.screen()).hunter().file());
		check(hunter.equals(standing), "the title screen shows the chosen picture: " + standing);
		float[] shape = context.computeOnClient(mc -> {
			MistinnTitleScreen screen = (MistinnTitleScreen) mc.gui.screen();
			PortraitLayer.Placed at = PortraitLayer.place(screen.hunter(), screen.width, screen.height, 0.0F, 0.0F);
			return new float[] {at.w() / (float) at.h(), at.h() / (float) screen.height};
		});
		check(Math.abs(shape[0] - 0.5F) < 0.02F, "at its own shape, never stretched to the scene's: " + shape[0]);
		check(Math.abs(shape[1] - 0.7F) < 0.02F, "and as tall as set: " + shape[1]);
		context.takeScreenshot(TestScreenshotOptions.of("portrait-title").disableCounterPrefix().withDestinationDir(Path.of("photos", "portrait")));
		this.mirrored(context, hunter);
		this.large(context, drop);

		// two pictures in turn: each visit the next
		String first = context.computeOnClient(mc -> {
			Portraits.setRotation(Portraits.Rotation.IN_TURN);
			return Portraits.forVisit().file();
		});
		String second = context.computeOnClient(mc -> Portraits.forVisit().file());
		check(first != null && second != null && !first.equals(second), "in turn, each visit brings the other picture: " + first + ", " + second);

		// taken out: forgotten, and the station's hunter is back
		context.runOnClient(mc -> {
			Portraits.setRotation(Portraits.Rotation.FIXED);
			for (String file : Portraits.files()) {
				Portraits.remove(file);
			}
		});
		check(context.computeOnClient(mc -> Portraits.files().isEmpty() && Portraits.chosen().isStation()),
			"with the pictures taken out, the station's hunter stands there again");
		check(context.computeOnClient(mc -> Portrait.of(hunter).line().isEmpty()), "and the line of a picture taken out is forgotten");
		context.runOnClient(mc -> {
			Portraits.restoreStation();
			Portraits.setLight(true);
			Portraits.setBreathe(true);
			Portraits.setParallax(1.0F);
			mc.gui.setScreen(new MistinnTitleScreen());
		});
		context.waitTicks(10);
	}

	/**
	 * Mirrored, the picture is still drawn, the other way round: the lamp in its right hand shows on the left; and a
	 * picture put in the folder by hand turns up in the panel without the screen being opened again.
	 */
	private void mirrored(final ClientGameTestContext context, final String hunter) {
		context.runOnClient(mc -> {
			// held still and unlit, so each pixel is the picture's own
			Portraits.setLight(false);
			Portraits.setBreathe(false);
			Portraits.setParallax(0.0F);
			Portraits.choose(hunter);
			Portrait p = Portrait.of(hunter);
			p.moveTo(0.3F, 0.6F);
			p.setHeight(0.5F);
			p.setFlip(true);
			p.save();
			mc.gui.setScreen(new PortraitScreen(new MistinnTitleScreen()));
		});
		context.waitTicks(10);
		Path shot = context.takeScreenshot(TestScreenshotOptions.of("portrait-mirrored").disableCounterPrefix()
			.withDestinationDir(Path.of("photos", "portrait")));
		int[] seen = context.computeOnClient(mc -> {
			PortraitScreen screen = (PortraitScreen) mc.gui.screen();
			PortraitLayer.Placed at = PortraitLayer.place(screen.portrait(), screen.width, screen.height, 0.0F, 0.0F);
			return new int[] {pixel(shot, screen.width, at, 96 - 75.5F, 116.5F), pixel(shot, screen.width, at, 75.5F, 116.5F)};
		});
		check(near(seen[0], LAMP), "mirrored, the lamp shows on the left: " + Integer.toHexString(seen[0]));
		check(near(seen[1], CLOAK), "and the cloak where the lamp was: " + Integer.toHexString(seen[1]));

		// put in the folder by hand while the screen is open
		context.runOnClient(mc -> {
			try {
				figure(Portraits.folder().resolve("late.png"), 96, 192);
			} catch (IOException e) {
				throw new IllegalStateException(e);
			}
		});
		context.waitTicks(25);
		check(context.computeOnClient(mc -> ((PortraitScreen) mc.gui.screen()).listed().contains("late.png")),
			"a picture put in the folder by hand turns up in the panel");
	}

	/** A picture taller than the window is made smaller, keeps its shape, and its colours stay its own. */
	private void large(final ClientGameTestContext context, final Path drop) {
		String big = context.computeOnClient(mc -> {
			try {
				figure(drop.resolve("tall.png"), 600, 1200);
			} catch (IOException e) {
				throw new IllegalStateException(e);
			}
			String name = Portraits.bring(drop.resolve("tall.png")).name();
			Portraits.choose(name);
			Portrait p = Portrait.of(name);
			p.moveTo(0.3F, 0.95F);
			p.setHeight(0.9F);
			p.save();
			mc.gui.setScreen(new PortraitScreen(new MistinnTitleScreen()));
			return name;
		});
		context.waitTicks(10);
		int[] size = context.computeOnClient(mc -> {
			PortraitImages.Image image = PortraitImages.get(big, 1.0F);
			return new int[] {image.width(), image.height(), mc.getWindow().getHeight()};
		});
		check(size[1] < 1200 && size[1] >= Math.min(1200, size[2]) && Math.abs(size[0] * 2 - size[1]) <= 2,
			"a picture taller than the window is made smaller and keeps its shape: " + size[0] + "x" + size[1]);
		Path shot = context.takeScreenshot(TestScreenshotOptions.of("portrait-large").disableCounterPrefix()
			.withDestinationDir(Path.of("photos", "portrait")));
		int lamp = context.computeOnClient(mc -> {
			PortraitScreen screen = (PortraitScreen) mc.gui.screen();
			PortraitLayer.Placed at = PortraitLayer.place(screen.portrait(), screen.width, screen.height, 0.0F, 0.0F);
			return pixel(shot, screen.width, at, 75.5F, 116.5F);
		});
		check(near(lamp, LAMP), "made smaller, the lamp keeps its colour: " + Integer.toHexString(lamp));
	}

	/** The screenshot's colour at a point of the figure, given on the 96 by 192 figure. */
	private static int pixel(final Path shot, final int screenWidth, final PortraitLayer.Placed at, final float fx, final float fy) {
		try (InputStream in = Files.newInputStream(shot); NativeImage image = NativeImage.read(in)) {
			float scale = image.getWidth() / (float) screenWidth;
			int x = Math.round((at.x() + fx / 96.0F * at.w()) * scale);
			int y = Math.round((at.y() + fy / 192.0F * at.h()) * scale);
			return image.getPixel(x, y);
		} catch (IOException e) {
			throw new IllegalStateException(e);
		}
	}

	private static boolean near(final int seen, final int want) {
		for (int shift = 0; shift < 24; shift += 8) {
			if (Math.abs((seen >> shift & 0xFF) - (want >> shift & 0xFF)) > 12) {
				return false;
			}
		}
		return true;
	}

	/** A large picture made smaller: a pixel half see-through keeps its own colour, not darkened by the clear half. */
	private void shrinking(final ClientGameTestContext context) {
		int[] out = context.computeOnClient(mc -> {
			// four columns, two rows: two white, then one clear, then one white; made two columns, one row
			try (NativeImage from = new NativeImage(4, 2, false)) {
				from.fillRect(0, 0, 2, 2, 0xFFFFFFFF);
				from.fillRect(2, 0, 1, 2, CLEAR);
				from.fillRect(3, 0, 1, 2, 0xFFFFFFFF);
				try (NativeImage small = PortraitImages.shrink(from, 2, 1)) {
					return new int[] {small.getPixel(0, 0), small.getPixel(1, 0)};
				}
			}
		});
		check(out[0] == 0xFFFFFFFF, "a solid white area stays solid white: " + Integer.toHexString(out[0]));
		check(out[1] >>> 24 > 120 && out[1] >>> 24 < 136 && (out[1] & 0xFFFFFF) == 0xFFFFFF,
			"half white, half clear: half see-through and still white, not grey: " + Integer.toHexString(out[1]));
	}

	/**
	 * A hooded figure on a clear ground, twice as tall as wide, with a lamp in its right hand; drawn on a 96 by 192 grid
	 * and made this size.
	 */
	private static void figure(final Path path, final int width, final int height) throws IOException {
		float k = width / 96.0F;
		try (NativeImage image = new NativeImage(width, height, false)) {
			image.fillRect(0, 0, width, height, CLEAR);
			for (int y = 0; y < height; y++) {
				float gy = y / k;
				if (gy < 10 || gy >= 186) {
					continue;
				}
				float half = (gy < 40 ? 6 + (gy - 10) / 2 : Math.min(34, 21 + (gy - 40) / 6)) * k;
				image.fillRect(Math.round(width / 2.0F - half), y, Math.round(half * 2), 1, CLOAK);
			}
			image.fillRect(Math.round(70 * k), Math.round(110 * k), Math.round(10 * k), Math.round(12 * k), LAMP);
			image.writeToFile(path);
		}
	}

	/** A picture with nothing see-through in it. */
	private static void square(final Path path) throws IOException {
		try (NativeImage image = new NativeImage(64, 64, false)) {
			image.fillRect(0, 0, 64, 64, CLOAK);
			image.writeToFile(path);
		}
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError("failed: " + what);
		}
		System.out.println("[mistinn portrait] ok: " + what);
	}
}
