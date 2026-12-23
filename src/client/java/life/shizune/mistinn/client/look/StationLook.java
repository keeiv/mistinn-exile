package life.shizune.mistinn.client.look;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import life.shizune.mistinn.edition.Edition;
import life.shizune.mistinn.net.Mnp;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.GenericMessageScreen;
import net.minecraft.client.gui.screens.GenericWaitingScreen;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.ProgressScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/**
 * The station terminal's frame round the base game's in-between screens: the pause menu and every screen shown while a
 * world loads, saves, connects or drops. They keep their own buttons and messages (other mods add to them, and tests
 * look for them), and gain the title screen's top bar (where this is, the clock, the edition, the version) and, while
 * the hunter waits, one of the shore's sayings at the foot of the screen.
 */
public final class StationLook {
	private static final int BAR = 22;
	private static final int EDGE = 12;
	private static final int GILDED = 0xE8A93A;
	private static final int FROSTSILVER = 0x6FC3E8;
	private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm");
	private static final List<Class<? extends Screen>> TRANSIT = List.of(LevelLoadingScreen.class, GenericMessageScreen.class,
		ProgressScreen.class, ConnectScreen.class, DisconnectedScreen.class, GenericWaitingScreen.class);
	/** The saying each waiting screen shows, chosen once so it does not flicker. */
	private static final Map<Screen, Component> SAYINGS = new WeakHashMap<>();
	private static int sayingCount = -1;

	private StationLook() {
	}

	/** The edition's accent: gold for Gilded, pale blue for Frostsilver. */
	public static int accent() {
		return Edition.peek() == Edition.SILVER ? FROSTSILVER : GILDED;
	}

	/** Draws the frame over the screen, if it is one the station frames; called after the screen has drawn itself. */
	public static void frame(final Screen screen, final GuiGraphicsExtractor g, final Font font) {
		Class<?> type = screen.getClass();
		if (type == PauseScreen.class && ((PauseScreen) screen).showsPauseMenu()) {
			bar(g, font, screen.width, "RUST ANCHOR STATION // MISSION PAUSED");
		} else if (TRANSIT.contains(type)) {
			bar(g, font, screen.width, "RUST ANCHOR STATION // IN TRANSIT");
			saying(screen, g, font);
		}
	}

	/** The bar's words as far as there is room for them: all of them, or only the station's name, or what fits of it. */
	public static String fitted(final Font font, final String where, final int room) {
		if (font.width(where) <= room) {
			return where;
		}
		int cut = where.indexOf(" " + "/".repeat(2));
		return font.plainSubstrByWidth(cut < 0 ? where : where.substring(0, cut), Math.max(0, room));
	}

	/** The top bar: where this is on the left; the date and time, the edition and the version on the right. */
	public static void bar(final GuiGraphicsExtractor g, final Font font, final int width, final String where) {
		int accent = accent();
		g.fill(0, 0, width, BAR - 1, 0x90080A0E);
		g.fill(0, BAR - 1, width, BAR, 0x30FFFFFF);
		g.fill(EDGE, 9, EDGE + 2, 13, 0xFF000000 | accent);
		String right = LocalDateTime.now().format(CLOCK) + "   v" + Mnp.modVersion();
		int rightX = width - EDGE - font.width(right);
		g.text(font, right, rightX, 7, 0xFFE8E4DA, true);
		Component edition = Component.translatable("edition.mistinn." + Edition.peek().key());
		int chipW = font.width(edition) + 12;
		int chipX = rightX - 10 - chipW;
		g.text(font, fitted(font, where, chipX - 10 - EDGE - 8), EDGE + 8, 7, 0xFFC8C4BA, true);
		// a chip in the accent, its left end cut on the slant, as on the title
		for (int i = 0; i < 12; i++) {
			g.fill(chipX - i / 3, 5 + i, chipX + chipW, 6 + i, 0xFF000000 | accent);
		}
		g.text(font, edition, chipX + 5, 7, 0xFF101216, false);
	}

	/** A progress gauge: an iron rim, a dark channel, the edition's light filling it and a brighter leading edge. */
	public static void gauge(final GuiGraphicsExtractor g, final int x, final int y, final int width, final int height, final float progress) {
		int accent = accent();
		int filled = Math.round(Mth.clamp(progress, 0.0F, 1.0F) * (width - 2));
		g.fill(x - 1, y - 1, x + width + 1, y + height + 1, 0xFF08090B);
		g.fill(x, y, x + width, y + height, 0xFF3A3E46);
		g.fill(x + 1, y + 1, x + width - 1, y + height - 1, 0xFF0E1014);
		if (filled > 0) {
			g.fill(x + 1, y + 1, x + 1 + filled, y + height - 1, 0xFF000000 | darker(accent));
			g.fill(x + 1, y + 1, x + 1 + filled, y + 2, 0xFF000000 | accent);
			g.fill(x + filled, y + 1, x + 1 + filled, y + height - 1, 0xFFF2E6C8);
		}
		// ticks every tenth, as on a dial
		for (int i = 1; i < 10; i++) {
			int tx = x + i * width / 10;
			g.fill(tx, y + height - 2, tx + 1, y + height - 1, 0x60FFFFFF);
		}
	}

	private static int darker(final int rgb) {
		int r = (rgb >> 16 & 0xFF) * 3 / 5;
		int gr = (rgb >> 8 & 0xFF) * 3 / 5;
		int b = (rgb & 0xFF) * 3 / 5;
		return r << 16 | gr << 8 | b;
	}

	/** One of the shore's sayings, quiet, at the foot of a waiting screen, after a thin rule in the accent. */
	private static void saying(final Screen screen, final GuiGraphicsExtractor g, final Font font) {
		Component line = SAYINGS.computeIfAbsent(screen, s -> pick());
		if (line == null) {
			return;
		}
		int maxW = Math.min(360, screen.width - 2 * EDGE);
		List<FormattedCharSequence> lines = font.split(line, maxW);
		int y = screen.height - 18 - lines.size() * 10;
		int rule = Mth.clamp(maxW / 6, 24, 60);
		g.fill(screen.width / 2 - rule / 2, y - 8, screen.width / 2 + rule / 2, y - 7, 0xA0000000 | accent());
		for (FormattedCharSequence part : lines) {
			g.centeredText(font, part, screen.width / 2, y, 0xFFA8A49A);
			y += 10;
		}
	}

	private static Component pick() {
		if (sayingCount < 0) {
			int n = 0;
			while (Language.getInstance().has("title.mistinn.splash." + (n + 1))) {
				n++;
			}
			sayingCount = n;
		}
		return sayingCount == 0 ? null : Component.translatable("title.mistinn.splash." + (RandomSource.create().nextInt(sayingCount) + 1));
	}
}
