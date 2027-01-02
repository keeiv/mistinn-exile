package life.shizune.mistinn.test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.function.BiFunction;
import life.shizune.mistinn.client.hunt.DawnLetterScreen;
import life.shizune.mistinn.client.hunt.HuntersLedgerScreen;
import life.shizune.mistinn.client.hunt.LetterScreen;
import life.shizune.mistinn.client.hunt.RougeLetterScreen;
import life.shizune.mistinn.client.hunt.ThornLetterScreen;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;

/** The letters about the firstborn, on the ledger and page by page; and room for all of it in every language there is. */
public final class MistinnLettersTest implements FabricClientGameTest {
	private static final String[] KINDS = {"thorncrown", "dawnmane", "rougeveil"};
	private static final List<BiFunction<Screen, BlockPos, LetterScreen>> LETTERS = List.of(ThornLetterScreen::new, DawnLetterScreen::new, RougeLetterScreen::new);

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			context.runOnClient(MistinnLettersTest::hasRoom);
			String language = context.computeOnClient(mc -> mc.getLanguageManager().getSelected());
			for (String lang : new String[] {"en_gb", "ja_jp", "zh_tw"}) {
				speaks(context, lang);
				context.runOnClient(mc -> mc.gui.setScreen(ledger()));
				shot(context, "ledger-" + lang);
			}
			for (int i = 0; i < KINDS.length; i++) {
				int nth = i;
				context.runOnClient(mc -> mc.gui.setScreen(LETTERS.get(nth).apply(ledger(), BlockPos.ZERO)));
				shot(context, KINDS[i] + "-letter");
				context.runOnClient(mc -> ((LetterScreen) mc.gui.screen()).turn());
				shot(context, KINDS[i] + "-letter-second");
			}
			context.runOnClient(mc -> mc.gui.setScreen(null));
			speaks(context, language);
		}
	}

	private static HuntersLedgerScreen ledger() {
		return new HuntersLedgerScreen(BlockPos.ZERO, 1, 0, true);
	}

	private static void hasRoom(final Minecraft mc) {
		for (String lang : new String[] {"zh_tw", "zh_hk", "zh_cn", "ja_jp", "en_gb", "en_us"}) {
			JsonObject words = words(lang);
			for (String kind : KINDS) {
				for (int page = 0; page < 2; page++) {
					String[] passages = new String[3];
					for (int i = 0; i < 3; i++) {
						passages[i] = words.get("gui.mistinn." + kind + ".line" + (page * 3 + i + 1)).getAsString();
					}
					check(LetterScreen.fits(mc.font, passages), "page " + (page + 1) + " of the letter about the " + kind + " runs over in " + lang);
				}
			}
			int title = mc.font.width(words.get("block.mistinn.hunters_ledger").getAsString());
			check(title <= HuntersLedgerScreen.SEALED_ROOM, "the letters lie over the ledger's title in " + lang + ": " + title + " of " + HuntersLedgerScreen.SEALED_ROOM);
		}
	}

	private static void speaks(final ClientGameTestContext context, final String lang) {
		context.runOnClient(mc -> {
			mc.getLanguageManager().setSelected(lang);
			mc.reloadResourcePacks();
		});
		context.waitTicks(20);
		context.waitFor(mc -> mc.gui.overlay() == null, 1200);
	}

	private static JsonObject words(final String lang) {
		try (var in = MistinnLettersTest.class.getResourceAsStream("/assets/mistinn/lang/" + lang + ".json")) {
			return JsonParser.parseString(new String(in.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static void shot(final ClientGameTestContext context, final String name) {
		context.waitTicks(6);
		context.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix().withSize(1280, 720).withDestinationDir(Path.of("letter-shots")));
	}

	private static void check(final boolean result, final String what) {
		if (!result) {
			throw new AssertionError(what);
		}
	}
}
