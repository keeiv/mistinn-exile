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
import life.shizune.mistinn.client.text.TooltipWrap;
import life.shizune.mistinn.registry.MistinnItems;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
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
		check(mc.font.split(Component.literal("one\n\ntwo"), 100).size() == 3, "an empty line stays");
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
