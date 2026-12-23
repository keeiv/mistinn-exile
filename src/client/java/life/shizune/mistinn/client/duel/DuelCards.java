package life.shizune.mistinn.client.duel;

import life.shizune.mistinn.duel.Duel;
import life.shizune.mistinn.duel.DuelLevel;
import life.shizune.mistinn.duel.DuelService;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/**
 * The words 神火村 puts over the world: its own name as a hunter steps onto the pier, and the name of the fight as the
 * drum sends them out to it.
 */
final class DuelCards {
	private static final int EMBER = 0xE8843A;
	private static final int PAPER = 0xECE3D2;
	private static final int ASH = 0xA59A8A;

	private DuelCards() {
	}

	/** The village's name, low on the left, a line drawn under it and its telling beneath; it comes with the first sight of the place and goes. */
	static void village(final GuiGraphicsExtractor g, final Minecraft mc, final float t, final int length) {
		float in = ease(Mth.clamp((t - 12.0F) / 18.0F, 0.0F, 1.0F));
		float out = Mth.clamp((length - t) / 20.0F, 0.0F, 1.0F);
		int a = Math.round(Math.min(in, out) * 255.0F);
		if (a < 5) {
			return;
		}
		int x = g.guiWidth() / 12;
		int y = g.guiHeight() / 5;
		Component name = Component.translatable("village.mistinn.name");
		g.pose().pushMatrix();
		g.pose().translate(x - (1.0F - in) * 14.0F, y);
		g.pose().scale(3.0F, 3.0F);
		g.text(mc.font, name, 0, 0, a << 24 | PAPER, true);
		g.pose().popMatrix();
		int width = Math.round(mc.font.width(name) * 3.0F * in) + 24;
		g.fill(x, y + 30, x + width, y + 31, a << 24 | EMBER);
		DuelSteps.fitted(g, mc.font, Component.translatable("village.mistinn.under"), x, y + 37, g.guiWidth() - x - 8, a << 24 | ASH, true);
	}

	/**
	 * The sending-off: two dark bands close on the picture, the word for what is asked comes up small, the name of the
	 * one to be met large beneath it with a mark for each stroke of the drum, and with the last strokes it all goes dark.
	 */
	static void depart(final GuiGraphicsExtractor g, final Minecraft mc, final DuelService.State state, final float t) {
		Duel duel = Duel.byIndex(state.duel());
		if (duel == null) {
			return;
		}
		int w = g.guiWidth();
		int h = g.guiHeight();
		float in = ease(Mth.clamp(t / 10.0F, 0.0F, 1.0F));
		int band = Math.round(h * 0.13F * in);
		g.fill(0, 0, w, band, 0xFF000000);
		g.fill(0, h - band, w, h, 0xFF000000);
		int a = Math.max(4, Math.round(ease(Mth.clamp((t - 4.0F) / 10.0F, 0.0F, 1.0F)) * 255.0F));
		int mid = h * 2 / 5;
		Component kind = Component.translatable(duel.stage == null ? "village.mistinn.depart.trial" : "village.mistinn.depart.hunt");
		g.text(mc.font, kind, (w - mc.font.width(kind)) / 2, mid - 22, a << 24 | EMBER, true);
		Component name = duel.title();
		// a long name is kept off the edges
		float scale = life.shizune.mistinn.client.TitleFit.scale(name, 2.6F + (1.0F - ease(Mth.clamp((t - 4.0F) / 14.0F, 0.0F, 1.0F))) * 0.5F, w);
		g.pose().pushMatrix();
		g.pose().translate(w / 2.0F, mid - 8.0F);
		g.pose().scale(scale, scale);
		g.text(mc.font, name, -mc.font.width(name) / 2, 0, a << 24 | PAPER, true);
		g.pose().popMatrix();
		int half = Math.min(w / 2, Math.round(mc.font.width(name) * 1.3F * in) + 16);
		g.fill(w / 2 - half, mid + 18, w / 2 + half, mid + 19, a << 24 | EMBER);
		Component level = Component.translatable("duel.mistinn.level." + DuelLevel.byIndex(state.level()).id);
		g.text(mc.font, level, (w - mc.font.width(level)) / 2, mid + 25, a << 24 | ASH, true);
		Component word = Component.translatable("village.mistinn.depart.word");
		g.text(mc.font, word, (w - mc.font.width(word)) / 2, mid + 42, a << 24 | ASH, true);
		float dark = Mth.clamp((t - (DuelService.DEPART_TICKS - 12)) / 10.0F, 0.0F, 1.0F);
		if (dark > 0.0F) {
			g.fill(0, 0, w, h, Math.round(dark * 255.0F) << 24);
		}
	}

	private static float ease(final float t) {
		return 1.0F - (float) Math.pow(1.0F - t, 3.0);
	}
}
