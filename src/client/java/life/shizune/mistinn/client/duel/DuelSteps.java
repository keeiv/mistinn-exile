package life.shizune.mistinn.client.duel;

import life.shizune.mistinn.client.comrade.ComradeStore;
import life.shizune.mistinn.comrade.ComradePick;
import life.shizune.mistinn.duel.Duel;
import life.shizune.mistinn.duel.DuelLoadout;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/**
 * The steps before a head-on fight (who, with what in hand, wearing what, and for the one fight others may be asked to, with
 * whom), drawn as a short numbered list with the key that goes on under it. The list of fights and every page after it
 * show it, so a hunter always sees where they are and that the next steps may be passed over.
 */
final class DuelSteps {
	static final int FOE = 0;
	static final int WEAPONS = 1;
	static final int GEAR = 2;
	static final int COMPANY = 3;
	/** What {@link #at} gives for the key under the list. */
	static final int ON = 4;
	static final int WIDE = 100;
	private static final int ROW = 12;
	private static final int GOLD = 0xE0AF63;
	private static final int PAPER = 0xECE3D2;
	private static final int FADED = 0x8E887C;
	private static final String[] IDS = {"foe", "weapons", "gear", "company"};

	private DuelSteps() {
	}

	static Component name(final int step) {
		return Component.translatable("duel.mistinn.loadout.step." + IDS[step]);
	}

	/** How many steps there are before this one. */
	static int count(final Duel duel) {
		return duel == Duel.WHITE_DRAGON ? 4 : 3;
	}

	/** How tall the list is with so many steps in it. */
	static int tall(final int count) {
		return count * ROW + 19;
	}

	/** The page of a step. */
	static Screen page(final DuelSelectScreen list, final int step) {
		return step == FOE ? list : step == COMPANY ? new DuelCompanyScreen(list) : new DuelLoadoutScreen(list, step);
	}

	/** Tells the server of all that has been chosen for this one, before it is begun. */
	static void tells(final Duel duel) {
		ClientPlayNetworking.send(new DuelLoadout.Payload(DuelLoadoutStore.get().told()));
		if (duel == Duel.WHITE_DRAGON) {
			ClientPlayNetworking.send(new ComradePick.Payload(ComradeStore.get().told()));
		}
	}

	/** Which step's row is under a point, {@link #ON} for the key under them, or -1. */
	static int at(final int count, final int right, final int top, final double x, final double y) {
		if (x < right - WIDE || x > right || y < top || y >= top + tall(count)) {
			return -1;
		}
		int row = (int) ((y - top) / ROW);
		return row < count ? row : y >= top + count * ROW + 3 ? ON : -1;
	}

	/** Where the middle of a step's row is, for a list with its right edge at {@code right}. */
	static double[] centre(final int right, final int top, final int step) {
		return new double[] {right - WIDE / 2.0, top + step * ROW + ROW / 2.0};
	}

	/** Draws the list with its right edge at {@code right}: the step the hunter is on lit, the one pointed at brighter. */
	static void draw(final GuiGraphicsExtractor g, final Font font, final int count, final int right, final int top, final int current, final int pointed, final Component on, final float in) {
		int left = right - WIDE;
		for (int i = 0; i < count; i++) {
			int y = top + i * ROW;
			boolean here = i == current;
			boolean lit = here || i == pointed;
			g.fill(left, y, right, y + ROW - 1, alpha(in * (here ? 0.85F : 0.45F)) | (here ? 0x2A2418 : 0x101418));
			if (here) {
				g.fill(left, y, left + 2, y + ROW - 1, alpha(in) | GOLD);
			}
			g.text(font, Component.literal("0" + (i + 1)), left + 6, y + 2, alpha(in * (lit ? 1.0F : 0.6F)) | (here ? GOLD : FADED), false);
			Component name = name(i);
			g.text(font, name, right - font.width(name) - 5, y + 2, alpha(in * (lit ? 1.0F : 0.7F)) | (lit ? PAPER : FADED), false);
		}
		int y = top + count * ROW + 3;
		boolean over = pointed == ON;
		g.fill(left, y, right, top + tall(count), alpha(in * (over ? 0.95F : 0.8F)) | (over ? 0x3A2E18 : 0x1A1610));
		g.fill(left, y, right, y + 1, alpha(in) | GOLD);
		g.text(font, on, left + (WIDE - font.width(on)) / 2, y + 5, alpha(in) | (over ? PAPER : GOLD), true);
	}

	/** A line drawn from {@code x} at its own size where it fits the room given, and narrowed to that room where it does not. */
	static void fitted(final GuiGraphicsExtractor g, final Font font, final Component words, final int x, final int y, final int room, final int colour, final boolean shadow) {
		int wide = font.width(words);
		if (wide <= room) {
			g.text(font, words, x, y, colour, shadow);
			return;
		}
		float squeeze = Math.max(room, 1) / (float) wide;
		g.pose().pushMatrix();
		g.pose().translate(x, y + (1.0F - squeeze) * 4.0F);
		g.pose().scale(squeeze, squeeze);
		g.text(font, words, 0, 0, colour, shadow);
		g.pose().popMatrix();
	}

	private static int alpha(final float a) {
		return Mth.clamp(Math.round(a * 255.0F), 4, 255) << 24;
	}
}
