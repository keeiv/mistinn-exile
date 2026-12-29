package life.shizune.mistinn.test;

import com.mojang.blaze3d.platform.InputConstants;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Stream;
import life.shizune.mistinn.client.comrade.ComradeStore;
import life.shizune.mistinn.client.comrade.ComradeWords;
import life.shizune.mistinn.client.duel.DuelClient;
import life.shizune.mistinn.client.duel.DuelCompanyScreen;
import life.shizune.mistinn.client.duel.DuelSelectScreen;
import life.shizune.mistinn.comrade.ComradeArm;
import life.shizune.mistinn.comrade.ComradeLines;
import life.shizune.mistinn.comrade.ComradePick;
import life.shizune.mistinn.comrade.ComradeWho;
import life.shizune.mistinn.duel.Duel;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/**
 * 同行: nobody comes who is not asked. By hand: 3412 is asked and brings three, a fourth is refused until one is put down; each
 * of the two from the village brings one, and taking the other changes it; what the server is told is what the page shows; R
 * asks nobody again. The page is looked at in every language that is written by hand, and on a small window.
 */
@SuppressWarnings("UnstableApiUsage")
public class MistinnDuelCompanyTest implements FabricClientGameTest {
	private static final Path SHOTS = Path.of("company-shots");

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		context.getInput().resizeWindow(1280, 720);
		speaks(context, "zh_tw");
		context.runOnClient(mc -> ComradeStore.get().clear());
		context.waitTicks(60);
		context.runOnClient(DuelClient::createWorld);
		context.waitFor(mc -> mc.player != null && mc.level != null, 2400);
		DuelBoard.list(context);
		context.waitTicks(20);
		fits(context, "zh_tw");
		context.setScreen(() -> new DuelCompanyScreen(new DuelSelectScreen(Duel.WHITE_DRAGON)));
		context.waitTicks(20);
		shot(context, "0-nobody");
		MistinnDuelTest.check(told(context).isEmpty(), "nobody comes who is not asked");

		// 3412 first, as they always come, and then for the ones they are given
		context.getInput().pressKey(InputConstants.KEY_RETURN);
		context.waitTicks(6);
		shot(context, "1-asked");
		MistinnDuelTest.check(told(context).equals(Map.of(ComradeWho.APOSTLE, List.of(ComradeArm.LONGSWORD, ComradeArm.HORN, ComradeArm.GREATSWORD))),
			"3412 comes with the long sword, the horn and the great sword");
		context.getInput().pressKey(InputConstants.KEY_DOWN);
		context.getInput().pressKey(InputConstants.KEY_RETURN);
		context.waitTicks(4);
		shot(context, "2-full");
		MistinnDuelTest.check(told(context).get(ComradeWho.APOSTLE).size() == 3, "and with no fourth");
		// the great sword down, the straight blade up
		context.getInput().pressKey(InputConstants.KEY_RIGHT);
		context.getInput().pressKey(InputConstants.KEY_RETURN);
		context.getInput().pressKey(InputConstants.KEY_LEFT);
		context.getInput().pressKey(InputConstants.KEY_RETURN);
		context.waitTicks(6);
		MistinnDuelTest.check(told(context).equals(Map.of(ComradeWho.APOSTLE, List.of(ComradeArm.LONGSWORD, ComradeArm.HORN, ComradeArm.BLADE))), "one put down makes room for one more");
		shot(context, "3-blade");

		// the two from the village, with the pointer: the one, and then the other of what they know
		for (ComradeWho who : List.of(ComradeWho.CLARE, ComradeWho.MAREN)) {
			click(context, screen -> screen.centre(who, 0));
			context.waitTicks(8);
			shot(context, "4-" + who.id);
			List<ComradeArm> before = told(context).getOrDefault(who, List.of());
			click(context, screen -> screen.centre(who, 1));
			context.waitTicks(8);
			shot(context, "5-" + who.id);
			List<ComradeArm> after = told(context).getOrDefault(who, List.of());
			MistinnDuelTest.check(before.size() == 1 && after.size() == 1 && !before.equals(after), who + " brings one of the two and never both: " + before + ", " + after);
		}
		MistinnDuelTest.check(told(context).size() == 3, "all three may come");
		context.getInput().resizeWindow(854, 480);
		context.waitTicks(10);
		context.takeScreenshot(TestScreenshotOptions.of("6-small").disableCounterPrefix().withDestinationDir(SHOTS));
		context.getInput().resizeWindow(1920, 1080);
		context.waitTicks(10);
		context.takeScreenshot(TestScreenshotOptions.of("6-large").disableCounterPrefix().withDestinationDir(SHOTS));
		context.getInput().resizeWindow(1280, 720);
		for (String language : List.of("en_gb", "ja_jp")) {
			speaks(context, language);
			context.waitTicks(60);
			fits(context, language);
			for (ComradeWho who : ComradeWho.values()) {
				for (int i = -1; i < DuelCompanyScreen.known(who).size(); i++) {
					int which = i;
					point(context, screen -> screen.centre(who, which));
					context.waitTicks(2);
					if (i < 1 || DuelCompanyScreen.known(who).get(i) == ComradeArm.HORN) {
						shot(context, "7-" + language + "-" + who.id + "-" + (i + 1));
					}
				}
			}
		}
		context.getInput().pressKey(InputConstants.KEY_R);
		context.waitTicks(5);
		MistinnDuelTest.check(told(context).isEmpty(), "and nobody again");
		context.runOnClient(mc -> ComradeStore.get().save());
		MistinnDuelTest.closeWorld(context);
	}

	/** Nothing any of them says is longer than the two rows there are for it, on the smallest picture there is. */
	private static void fits(final ClientGameTestContext context, final String language) {
		List<String> wrong = context.computeOnClient(mc -> {
			List<String> over = new ArrayList<>();
			for (String name : ComradeLines.named("")) {
				for (ComradeLines.Line line : ComradeLines.of(name)) {
					if (name.startsWith("home_")) {
						continue;
					}
					List<Component> longest = name.startsWith("arms_a_")
						? DuelCompanyScreen.known(ComradeWho.APOSTLE).stream().<Component>map(arm -> Component.translatable("talk.mistinn.comrade.arm." + arm.id)).toList()
						: Stream.of("talk.mistinn.comrade.part.fore_right", "talk.mistinn.comrade.part.wing_right", "comrade.mistinn.apostle").<Component>map(Component::translatable).toList();
					Object[] with = longest.stream().sorted(Comparator.comparingInt(each -> -mc.font.width(each))).limit(3).toArray();
					Component words = Component.translatable(line.key(), with);
					boolean page = name.matches("(ask|stay|arms)_.*");
					Component all = page ? Component.translatable("duel.mistinn.company.says", Component.translatable("comrade.mistinn." + line.who().id), words) : words;
					int rows = mc.font.split(all, page ? DuelCompanyScreen.room(427) : ComradeWords.WIDE).size();
					if (rows > 2) {
						over.add(line.key() + " " + rows + ": " + all.getString());
					}
				}
			}
			return over;
		});
		MistinnDuelTest.check(wrong.isEmpty(), "in " + language + " there is no room for " + wrong);
	}

	private static void speaks(final ClientGameTestContext context, final String language) {
		context.runOnClient(mc -> {
			mc.options.languageCode = language;
			mc.getLanguageManager().setSelected(language);
			mc.reloadResourcePacks();
		});
	}

	/** What the server makes of what the page would tell it. */
	private static Map<ComradeWho, List<ComradeArm>> told(final ClientGameTestContext context) {
		context.runOnClient(mc -> ClientPlayNetworking.send(new ComradePick.Payload(ComradeStore.get().told())));
		context.waitTicks(6);
		return MistinnDuelTest.onServer(context, server -> ComradePick.of(server.getPlayerList().getPlayers().getFirst()));
	}

	private static void point(final ClientGameTestContext context, final Function<DuelCompanyScreen, double[]> where) {
		double[] spot = context.computeOnClient(mc -> {
			double[] at = where.apply((DuelCompanyScreen) Minecraft.getInstance().gui.screen());
			double scale = mc.getWindow().getGuiScale();
			return new double[] {at[0] * scale, at[1] * scale};
		});
		context.getInput().setCursorPos(spot[0], spot[1]);
	}

	private static void click(final ClientGameTestContext context, final Function<DuelCompanyScreen, double[]> where) {
		point(context, where);
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTicks(3);
	}

	private static void shot(final ClientGameTestContext context, final String name) {
		context.takeScreenshot(TestScreenshotOptions.of(name).withSize(1280, 720).disableCounterPrefix().withDestinationDir(SHOTS));
	}
}
