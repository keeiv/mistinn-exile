package life.shizune.mistinn.test;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.client.TitleFit;
import life.shizune.mistinn.client.text.LineBreak;
import life.shizune.mistinn.client.text.Reading;
import life.shizune.mistinn.client.text.TooltipWrap;
import life.shizune.mistinn.registry.MistinnItems;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.client.gui.components.ComponentRenderUtils;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Words across the middle of the screen: a short title is as large as the game draws it, and a long one is drawn small enough to be read whole.
 * And tooltips: every item's, broken over as many lines as it takes to stay inside a small window, with not a word lost.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnTitleFitTest implements FabricClientGameTest {
	private static final String LONG = "The fog has come up over the shore, and the bell is ringing for whoever is still out on the road tonight";

	/** The window the game opens in, at the interface size most play at. */
	private static final int WIDE = 427;
	private static final int TALL = 240;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			context.runOnClient(mc -> {
				int room = mc.getWindow().getGuiScaledWidth();
				check(TitleFit.scale(Component.literal("Fog"), 4.0F, room) == 4.0F, "a short title is left as it is");
				check(TitleFit.scale(null, 2.0F, room) == 2.0F, "and so is none at all");
				float fit = TitleFit.scale(Component.literal(LONG), 2.0F, room);
				check(fit < 2.0F && fit * mc.font.width(LONG) <= room, "a long one keeps inside the screen: " + fit);
				mc.gui.hud.setTimes(0, 100, 0);
				mc.gui.hud.setSubtitle(Component.literal(LONG));
				mc.gui.hud.setTitle(Component.translatable("title.mistinn.dust_storm"));
			});
			context.waitTicks(5);
			context.takeScreenshot("title-fit");
			context.runOnClient(mc -> mc.gui.hud.clearTitles());
			context.runOnClient(MistinnTitleFitTest::tooltips);
			context.runOnClient(MistinnTitleFitTest::marks);
			pace();
			notices(context);
			for (Item item : List.of(MistinnItems.TOURNIQUET, MistinnItems.SURGERY_KIT, MistinnItems.ANCHOR_BLADE)) {
				context.setScreen(() -> new Shown(new ItemStack(item)));
				context.waitTicks(3);
				context.takeScreenshot("tooltip-" + BuiltInRegistries.ITEM.getKey(item).getPath());
			}
			context.setScreen(() -> null);
		}
	}

	private static void tooltips(final Minecraft mc) {
		int broken = 0;
		for (Item item : BuiltInRegistries.ITEM) {
			List<Component> told = Screen.getTooltipFromItem(mc, new ItemStack(item));
			List<Component> rows = TooltipWrap.fit(mc.font, told, WIDE, TALL);
			broken += rows.size() > told.size() ? 1 : 0;
			for (Component row : rows) {
				check(mc.font.width(row) <= WIDE - 20, item + " has a line wider than the window: " + row.getString());
			}
			check(bare(rows).equals(bare(told)), item + " loses words when its lines are broken: " + bare(rows));
			check(rows.size() * 10 <= TALL, item + " is taller than the window: " + rows.size() + " lines");
		}
		System.out.println("[mistinn tooltips] ok, broken over more lines: " + broken);
		Component two = Component.literal("red ".repeat(40)).withColor(0xFF0000).append(Component.literal("blue ".repeat(40)).withColor(0x0000FF));
		List<Component> rows = TooltipWrap.fit(mc.font, List.of(two), WIDE, TALL);
		check(rows.getFirst().getSiblings().getFirst().getStyle().getColor().getValue() == 0xFF0000
			&& rows.getLast().getSiblings().getLast().getStyle().getColor().getValue() == 0x0000FF, "each piece keeps its own colour");
	}

	/** The same thing said in two languages takes about as long to read, and no line is ever typed past its end. */
	private static void notices(final ClientGameTestContext context) {
		Component shortOne = Component.literal("Fog");
		Component longOne = Component.translatable("message.mistinn.tourniquet.done", "Left arm", 40, 5);
		context.runOnClient(mc -> {
			mc.gui.hud.setOverlayMessage(shortOne, false);
			check(left(mc) == 60, "a short notice stays as long as the game keeps it: " + left(mc));
			mc.gui.hud.setOverlayMessage(longOne, false);
			check(left(mc) > 80 && left(mc) <= 160, "a long one stays until it is read: " + left(mc));
			List<Component> rows = LineBreak.wrap(mc.font, Component.literal(LONG), 200);
			check(rows.size() > 1 && rows.stream().allMatch(row -> mc.font.width(row) <= 200), "English takes rows of its own: " + rows);
			check(bare(rows).equals(LONG.replace(" ", "")), "and loses no words: " + rows);
		});
		context.waitTicks(70);
		context.takeScreenshot("notice-long");
		context.runOnClient(mc -> {
			check(left(mc) > 0, "it is still there after three seconds");
			mc.gui.hud.setOverlayMessage(Component.literal(LONG + " " + LONG + " " + LONG), false);
		});
		context.waitTicks(3);
		context.takeScreenshot("notice-rows");
		context.runOnClient(mc -> mc.gui.hud.setOverlayMessage(shortOne, false));
	}

	/** How many ticks the line over the hotbar still has. */
	private static int left(final Minecraft mc) {
		try {
			java.lang.reflect.Field time = net.minecraft.client.gui.Hud.class.getDeclaredField("overlayMessageTime");
			time.setAccessible(true);
			return time.getInt(mc.gui.hud);
		} catch (ReflectiveOperationException e) {
			throw new AssertionError(e);
		}
	}

	private static void pace() {
		String chinese = "我昨天在田裡彎腰彎太久了，回去要早點睡。";
		String english = "I must have been bent over in the field too long yesterday. I'll go to bed early when I'm back.";
		check(Reading.weight(chinese) == chinese.length(), "a character is a character");
		check(Reading.weight(english) < chinese.length() * 2.2F, "an English line does not stand for twice as long: " + Reading.weight(english));
		for (String text : new String[] {chinese, english}) {
			check(Reading.typed(text, -1.0F, 26.0F) == 0 && Reading.typed(text, 60.0F, 26.0F) == text.length(), "from nothing to all of it");
			check(Reading.typed(text, (Reading.ticks(text, 26.0F) + 1) / 20.0F, 26.0F) == text.length(), "all of it once its time is up");
		}
		check(Reading.typed("", 1.0F, 26.0F) == 0, "nothing takes no time");
	}

	/** Every long line there is in Chinese and Japanese: wrapped by the game itself, no row begins on a full stop, and nothing is lost. */
	private static void marks(final Minecraft mc) {
		int mended = 0;
		Map<String, String> all = new HashMap<>();
		for (String language : List.of("zh_tw", "ja_jp")) {
			try (InputStream in = Mistinn.class.getResourceAsStream("/assets/mistinn/lang/" + language + ".json")) {
				Language.loadFromJson(in, (key, words) -> all.put(language + " " + key, words));
			} catch (IOException e) {
				throw new AssertionError(e);
			}
		}
		for (String key : all.keySet()) {
			String whole = all.get(key).replaceAll("%([0-9]\\$)?[sd]", "12");
			if (whole.length() < 12) {
				continue;
			}
			for (int width : new int[] {90, 127, 164}) {
				List<FormattedCharSequence> rows = mc.font.split(Component.literal(whole), width);
				check(!LineBreak.wrong(rows), key + " has a row beginning or ending on a mark at " + width);
				StringBuilder told = new StringBuilder();
				rows.forEach(row -> row.accept((position, style, codepoint) -> {
					told.appendCodePoint(codepoint);
					return true;
				}));
				check(told.toString().replace(" ", "").equals(whole.replace(" ", "").replace("\n", "")), key + " loses words at " + width + ": " + told);
				check(rows.stream().allMatch(row -> mc.font.width(row) <= width), key + " is wider than " + width);
				mended++;
			}
		}
		String belt = "綁好要 2 秒，會先止住流血最多的部位。綁久了要記得鬆開。";
		List<String> rows = LineBreak.lines(mc.font, belt, 60);
		check(rows.stream().noneMatch(row -> row.endsWith("2")) && mc.font.width(rows.getFirst()) > 40, "a number stays with what it counts, and a row is filled: " + rows);
		List<FormattedCharSequence> chat = ComponentRenderUtils.wrapComponents(Component.literal(belt), 60, mc.font);
		check(chat.size() == rows.size() && mc.font.splitIgnoringLanguage(Component.literal(belt), 60).size() == rows.size(), "and so it is in the chat and the game's own notices");
		check(ComponentRenderUtils.wrapComponents(Component.literal("the quick brown fox jumps over"), 60, mc.font).size() > 1, "English stays the game's own");
		check(mc.font.split(Component.literal("one\n\ntwo"), 100).size() == 3, "an empty line stays");
		List<String> company = LineBreak.lines(mc.font, "一二三四五六七八。", 9 * 7);
		check(company.equals(List.of("一二三四五", "六七八。")), "a last row is not left with a letter or two: " + company);
		System.out.println("[mistinn marks] ok: " + mended + " wrapped");
	}

	private static String bare(final List<Component> lines) {
		return lines.stream().map(Component::getString).collect(Collectors.joining()).replaceAll("[ \\n]", "");
	}

	/** Nothing but one item's tooltip. */
	private static final class Shown extends Screen {
		private final ItemStack stack;

		private Shown(final ItemStack stack) {
			super(Component.empty());
			this.stack = stack;
		}

		@Override
		public void extractRenderState(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
			super.extractRenderState(g, mouseX, mouseY, a);
			g.setTooltipForNextFrame(this.font, this.stack, 20, 30);
		}
	}

	private static void check(final boolean condition, final String message) {
		if (!condition) {
			throw new AssertionError(message);
		}
	}
}
