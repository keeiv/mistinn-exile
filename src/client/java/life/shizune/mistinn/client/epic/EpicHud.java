package life.shizune.mistinn.client.epic;

import life.shizune.mistinn.epic.EpicGoals;
import life.shizune.mistinn.epic.EpicState;
import life.shizune.mistinn.epic.EpicStep;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/**
 * The epic's panel at the top left: the part, what the epic asks now and a hint, and under them the bell towers rung
 * and the great bells (with their beasts) of the land. Under the objective, in yellow, which way and how far the place it
 * names lies: the same yellow as its marks on the map and the minimap.
 */
public class EpicHud implements HudElement {
	private static final int MARGIN = 6;
	private static final int PART = 0xFF8FC8C0;
	private static final int OBJECTIVE = 0xFFEDE6D8;
	private static final int HINT = 0xFF9A948A;
	private static final int TALLY = 0xFFD8B070;
	private static final int EDGE = 0xFF2E4A7A;
	/** The way to what the objective names: the same yellow as its marks on the maps. */
	public static final int WAY = 0xFFF2D24A;
	/** The panel as last laid out. */
	private static @Nullable Layout laidOut;

	@Override
	public void extractRenderState(final GuiGraphicsExtractor g, final DeltaTracker deltaTracker) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.gui.screen() != null || mc.getDebugOverlay().showDebugScreen()) {
			return;
		}
		EpicState state = EpicClient.state(mc);
		if (state == null) {
			return;
		}
		Font font = mc.font;
		Layout layout = layout(font, state, mc.options.languageCode, life.shizune.mistinn.client.story.StoryHud.room(g));
		Component part = layout.part();
		Component objective = layout.objective();
		Component tally = layout.tally();
		java.util.List<net.minecraft.util.FormattedCharSequence> hintRows = layout.hintRows();
		Component way = way(mc, state);
		int width = layout.width();
		if (way != null) {
			width = Math.max(width, font.width(way) + 14);
		}
		int height = 42 + hintRows.size() * 10 + (way != null ? 12 : 0);
		int x = MARGIN;
		int y = MARGIN;
		g.fill(x, y, x + width, y + height, 0x90080A0E);
		g.fill(x, y, x + 2, y + height, EDGE);
		int ty = y + 5;
		g.text(font, part, x + 7, ty, PART, true);
		ty += 12;
		g.text(font, objective, x + 7, ty, OBJECTIVE, true);
		ty += 12;
		if (way != null) {
			g.text(font, way, x + 7, ty, WAY, true);
			ty += 12;
		}
		for (net.minecraft.util.FormattedCharSequence row : hintRows) {
			g.text(font, row, x + 7, ty, HINT, false);
			ty += 10;
		}
		ty += 2;
		g.text(font, tally, x + 7, ty, TALLY, false);
	}

	/** The panel's text for the tale as it stands, laid out again only when the step, the tally or the language changes. */
	private static Layout layout(final Font font, final EpicState state, final String language, final int room) {
		EpicStep step = state.at();
		int towers = Integer.bitCount(state.towers());
		int bells = state.bellsRung();
		Layout last = laidOut;
		if (last != null && last.step() == step && last.towers() == towers && last.bells() == bells && last.language().equals(language) && last.room() == room) {
			return last;
		}
		Component part = Component.literal("◆ ").append(Component.translatable("epic.mistinn.part." + step.part));
		Component objective = Component.translatable(step.key());
		Component hint = life.shizune.mistinn.text.KeyNames.say(step.key() + ".hint");
		Component tally = Component.translatable("epic.mistinn.hud.tally", towers, 8, bells, 4);
		int width = Math.max(Math.max(font.width(part), font.width(objective)), Math.max(Math.min(font.width(hint), room), font.width(tally))) + 14;
		laidOut = new Layout(step, towers, bells, language, part, objective, tally, font.split(hint, room), width, room);
		return laidOut;
	}

	/** Which way and how far the nearest place the objective names is (and how many more), or null if it names none. */
	private static @Nullable Component way(final Minecraft mc, final EpicState state) {
		if (mc.player == null || mc.level == null || mc.level.dimension() != net.minecraft.world.level.Level.OVERWORLD) {
			return null;
		}
		java.util.List<net.minecraft.core.BlockPos> goals = EpicGoals.of(state, mc.player.getX(), mc.player.getZ());
		if (goals.isEmpty()) {
			return null;
		}
		net.minecraft.core.BlockPos nearest = goals.getFirst();
		int distance = (int) Math.round(EpicGoals.distance(nearest, mc.player.getX(), mc.player.getZ()));
		Component dir = Component.translatable("epic.mistinn.hunt.dir." + EpicGoals.direction(nearest, mc.player.getX(), mc.player.getZ()));
		if (distance < 12) {
			return Component.translatable("epic.mistinn.hud.way_here");
		}
		return goals.size() > 1 ? Component.translatable("epic.mistinn.hud.way_more", dir, distance, goals.size() - 1)
			: Component.translatable("epic.mistinn.hud.way", dir, distance);
	}

	/** What the panel shows for one step of the tale, laid out once (measuring text every frame was most of its cost). */
	private record Layout(EpicStep step, int towers, int bells, String language, Component part, Component objective, Component tally,
		java.util.List<net.minecraft.util.FormattedCharSequence> hintRows, int width, int room) {
	}
}
