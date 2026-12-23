package life.shizune.mistinn.test;

import java.util.List;
import java.util.stream.Collectors;
import life.shizune.mistinn.client.TitleFit;
import life.shizune.mistinn.client.text.TooltipWrap;
import life.shizune.mistinn.registry.MistinnItems;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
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

	private static String bare(final List<Component> lines) {
		return lines.stream().map(Component::getString).collect(Collectors.joining()).replace(" ", "");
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
