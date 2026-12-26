package life.shizune.mistinn.client.worldmap;

import static life.shizune.mistinn.client.worldmap.WorldMapScreen.ACCENT;
import static life.shizune.mistinn.client.worldmap.WorldMapScreen.DIM;
import static life.shizune.mistinn.client.worldmap.WorldMapScreen.GOLD;
import static life.shizune.mistinn.client.worldmap.WorldMapScreen.GREY;
import static life.shizune.mistinn.client.worldmap.WorldMapScreen.MAP;
import static life.shizune.mistinn.client.worldmap.WorldMapScreen.TEXT;

import net.minecraft.client.gui.Font;
import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.story.StoryScript;
import life.shizune.mistinn.story.StoryStep;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.joml.Matrix3x2fStack;
import org.jspecify.annotations.Nullable;

/** The strip a stop opens along the bottom of the world map: its picture, its name and its words, and what its chapter asks. */
final class WorldMapSheet {
	private static final int CARD_W = 320;
	private static final int CARD_H = 180;

	/** From the strip's top to its first row of words, a row's height, and the rows for the way on and the chapter's steps. */
	private static final int HEAD = 39;
	private static final int ROW = 11;
	private static final int FOOT = 15;
	private static final int STEPS = 13;
	/** What the strip always leaves of the map, for the title and a way to click it shut. */
	private static final int SKY = 30;

	private WorldMapSheet() {
	}

	/** How high the strip is on a screen this high, unless a place has more to say. */
	private static int usual(final int height) {
		return Mth.clamp(Math.round(height * 0.38F), 104, 164);
	}

	/** How high the strip is for a place: high enough for the longest of its cards, so that it stays put as they are turned. */
	static int height(final Font font, final int width, final int height, final WorldMap.@Nullable Place place) {
		int usual = usual(height);
		return place == null ? usual : Mth.clamp(needed(font, width, height, place), usual, Math.max(usual, height - SKY));
	}

	/** How high the strip has to be for all of a place's words. */
	static int needed(final Font font, final int width, final int height, final WorldMap.Place place) {
		return needed(font, width, place, picture(0, height, wordy(font, width, height, place)));
	}

	/** Whether a place has so much to say that its picture makes way for the words: they would take most of the screen beside a whole one. */
	static boolean wordy(final Font font, final int width, final int height, final WorldMap.Place place) {
		return needed(font, width, place, picture(0, height, false)) > height * 2 / 3;
	}

	private static int needed(final Font font, final int width, final WorldMap.Place place, final int[] pic) {
		int wide = width - (pic[0] + pic[2] + 14) - 12;
		List<String> cards = WorldMapScreen.cards(place);
		int rows = 0;
		for (int i = 0; i < Math.max(1, cards.size()); i++) {
			rows = Math.max(rows, lines(place, cards.isEmpty() ? null : StoryScript.card(cards.get(i))).stream().mapToInt(line -> font.split(line, wide).size()).sum());
		}
		return HEAD + rows * ROW + FOOT + (steps(place) == null ? 0 : STEPS);
	}

	/** Where the picture goes in a strip this far down on a screen this high, whole or at half its size: left, top, width, height. */
	static int[] picture(final int top, final int height, final boolean half) {
		int ph = (usual(height) - 26) / (half ? 2 : 1);
		int pw = ph * 16 / 9;
		return new int[] {12, top + 9, pw, ph};
	}

	/** Draws the strip; {@code at} is the screen's width and height, then the strip's top. */
	static void draw(final GuiGraphicsExtractor g, final Font font, final int[] at, final WorldMap.Place place, final int card, final int mouseX, final int mouseY) {
		int width = at[0];
		int height = at[1];
		int top = at[2];
		g.fill(0, top, width, height, 0xEC0C0E14);
		g.fill(0, top, width, top + 1, 0xFF000000 | ACCENT);

		int[] pic = picture(top, height, wordy(font, width, height, place));
		List<String> cards = WorldMapScreen.cards(place);
		StoryScript.Card shownCard = cards.isEmpty() ? null : StoryScript.card(cards.get(Math.min(card, cards.size() - 1)));
		g.fill(pic[0] - 1, pic[1] - 1, pic[0] + pic[2] + 1, pic[1] + pic[3] + 1, 0xFF1C1E24);
		if (shownCard != null && life.shizune.mistinn.client.ledger.Haunting.shown(shownCard.id())) {
			g.blit(RenderPipelines.GUI_TEXTURED, Mistinn.id(shownCard.image()), pic[0], pic[1], 0.0F, 0.0F, pic[2], pic[3], CARD_W, CARD_H, CARD_W, CARD_H);
		} else {
			// no card for this place (or none seen yet, or its picture not shown at this content level): the map itself, close up
			int cw = 160;
			int ch = 90;
			int cx = Mth.clamp((place.x0() + place.x1()) / 2 - cw / 2, 0, WorldMap.W - cw);
			int cy = Mth.clamp((place.y0() + place.y1()) / 2 - ch / 2, 0, WorldMap.H - ch);
			g.blit(RenderPipelines.GUI_TEXTURED, MAP, pic[0], pic[1], cx, cy, pic[2], pic[3], cw, ch, WorldMap.W, WorldMap.H);
		}
		if (cards.size() > 1) {
			int dots = cards.size();
			int dx = pic[0] + pic[2] / 2 - dots * 4;
			for (int i = 0; i < dots; i++) {
				g.fill(dx + i * 8, pic[1] + pic[3] + 5, dx + i * 8 + 4, pic[1] + pic[3] + 9, i == card ? 0xFF000000 | ACCENT : 0xFF4A4741);
			}
		}

		int tx = pic[0] + pic[2] + 14;
		int tw = width - tx - 12;
		int y = top + 9;
		Component chapter = place.kind() == WorldMap.Kind.STOP
			? Component.translatable(place.chapter() < 0 ? "worldmap.mistinn.chapter.training" : "story.mistinn.chapter." + place.chapter())
			: Component.translatable(WorldMap.bandOf(place).key());
		g.text(font, chapter, tx, y, GOLD, true);
		y += 12;
		Matrix3x2fStack pose = g.pose();
		pose.pushMatrix();
		pose.translate(tx, y);
		pose.scale(1.5F, 1.5F);
		g.text(font, Component.translatable(place.key()), 0, 0, TEXT, true);
		pose.popMatrix();
		y += 18;
		int row = height - 13;
		String steps = steps(place);
		int bottom = steps == null ? row - 4 : row - 15;
		for (Component line : lines(place, shownCard)) {
			for (FormattedCharSequence wrapped : font.split(line, tw)) {
				if (y + 9 > bottom) {
					break;
				}
				g.text(font, wrapped, tx, y, TEXT, true);
				y += 11;
			}
		}
		if (steps != null) {
			g.text(font, fit(font, steps, tw), tx, row - 13, DIM, false);
		}
		if (place.kind() == WorldMap.Kind.STOP) {
			Component prev = Component.translatable("worldmap.mistinn.prev");
			Component next = Component.translatable("worldmap.mistinn.next");
			boolean low = mouseY >= row - 3;
			int nx = width - 16 - font.width(next);
			int px = width - 84 - font.width(prev);
			g.text(font, prev, px, row, low && mouseX >= width - 150 && mouseX < width - 76 ? GOLD : GREY, true);
			g.text(font, next, nx, row, low && mouseX >= width - 76 ? GOLD : GREY, true);
		}
	}

	/** The text cut to the width, with an ellipsis if anything was cut. */
	private static String fit(final Font font, final String text, final int width) {
		if (font.width(text) <= width) {
			return text;
		}
		return font.plainSubstrByWidth(text, width - font.width("…")) + "…";
	}

	/** The words under a place's name: its card's lines, or a few words about it. */
	private static List<Component> lines(final WorldMap.Place place, final StoryScript.@Nullable Card card) {
		List<Component> lines = new ArrayList<>();
		if (card != null) {
			for (int i = 0; i < card.lines(); i++) {
				lines.add(Component.translatable(card.line(i)));
			}
			return lines;
		}
		for (int i = 0; Language.getInstance().has(place.about(i)); i++) {
			lines.add(Component.translatable(place.about(i)));
		}
		return lines;
	}

	/** What the stop's chapter asks of the hunter, in order. */
	private static @Nullable String steps(final WorldMap.Place place) {
		if (place.kind() != WorldMap.Kind.STOP || place.chapter() < 0) {
			return null;
		}
		StringBuilder text = new StringBuilder();
		for (StoryStep step : StoryStep.values()) {
			if (step.chapter != place.chapter() || step == StoryStep.WAIT || step == StoryStep.ENDED) {
				continue;
			}
			if (!text.isEmpty()) {
				text.append(" → ");
			}
			text.append(Component.translatable(step.key()).getString());
		}
		return text.toString();
	}
}
