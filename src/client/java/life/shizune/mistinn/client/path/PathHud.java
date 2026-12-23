package life.shizune.mistinn.client.path;

import life.shizune.mistinn.path.PathService;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import life.shizune.mistinn.path.PathChronicle;

/**
 * The way's panel at the top left, for a world walked by the crystal tillers: the chapter, what
 * the way asks now and a hint, and under them how many have fallen on it and whose turn it is.
 */
public class PathHud implements HudElement {
	private static final int MARGIN = 6;
	private static final int CHAPTER = 0xFF8FC8C0;
	private static final int OBJECTIVE = 0xFFEDE6D8;
	private static final int HINT = 0xFF9A948A;
	private static final int FALLEN = 0xFFC07A6A;
	private static final int EDGE = 0xFF3E6E68;

	@Override
	public void extractRenderState(final GuiGraphicsExtractor g, final DeltaTracker deltaTracker) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.gui.screen() != null || mc.getDebugOverlay().showDebugScreen()) {
			return;
		}
		PathService.View view = mc.player.getAttached(PathService.VIEW);
		if (view == null) {
			return;
		}
		Font font = mc.font;
		PathService.Step step = view.stage();
		Component chapter = Component.literal("◆ ").append(Component.translatable("path.mistinn.chapter." + step.chapter));
		Component objective = Component.translatable(step.key());
		Component hint = Component.translatable(step.key() + ".hint");
		Component fallen = Component.translatable("path.mistinn.hud.walker", view.fallen(), PathService.PEOPLE, PathChronicle.name(view.walker()));
		Component traits = traits(view);
		int room = life.shizune.mistinn.client.story.StoryHud.room(g);
		java.util.List<net.minecraft.util.FormattedCharSequence> hintRows = font.split(hint, room);
		int width = Math.max(Math.max(Math.max(font.width(chapter), font.width(objective)), Math.max(Math.min(font.width(hint), room), font.width(fallen))),
			font.width(traits)) + 14;
		int height = 52 + hintRows.size() * 10;
		int x = MARGIN;
		int y = MARGIN;
		g.fill(x, y, x + width, y + height, 0x90080A0E);
		g.fill(x, y, x + 2, y + height, EDGE);
		int ty = y + 5;
		g.text(font, chapter, x + 7, ty, CHAPTER, true);
		ty += 12;
		g.text(font, objective, x + 7, ty, OBJECTIVE, true);
		ty += 12;
		float partial = deltaTracker.getGameTimeDeltaPartialTick(false);
		for (net.minecraft.util.FormattedCharSequence row : hintRows) {
			line(g, font, row, x + 7, ty, HINT, partial);
			ty += 10;
		}
		ty += 2;
		line(g, font, fallen.getVisualOrderText(), x + 7, ty, FALLEN, partial);
		ty += 10;
		line(g, font, traits.getVisualOrderText(), x + 7, ty, HINT, partial);
	}

	/** One of the lower lines: it gives way to a thought that stands across it. */
	private static void line(final GuiGraphicsExtractor g, final Font font, final net.minecraft.util.FormattedCharSequence words, final int x, final int y, final int plain,
			final float partial) {
		int colour = Thoughts.behind(g, font, plain, x + font.width(words), y + 10, partial);
		if (colour != 0) {
			g.text(font, words, x, y, colour, false);
		}
	}

	/** The walker's strength and flaw, and a strength taken up at a memorial. */
	public static Component traits(final PathService.View view) {
		if (view.strength() < 0 || view.flaw() < 0) {
			return Component.empty();
		}
		net.minecraft.network.chat.MutableComponent line = Component.translatable("path.mistinn.hud.traits",
			life.shizune.mistinn.path.PathTraits.Strength.values()[view.strength()].title(), life.shizune.mistinn.path.PathTraits.Flaw.values()[view.flaw()].title());
		if (view.legacy() >= 0) {
			line.append(Component.translatable("path.mistinn.hud.legacy", life.shizune.mistinn.path.PathTraits.Strength.values()[view.legacy()].title()));
		}
		return line;
	}
}
