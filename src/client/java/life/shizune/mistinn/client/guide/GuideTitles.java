package life.shizune.mistinn.client.guide;

import java.util.List;
import life.shizune.mistinn.hunt.HuntLog;
import life.shizune.mistinn.hunt.HuntTitle;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

/** The title a hunter goes by, at the foot of the guide's stats page: a press goes on to the next one they have earned, and past the last to none. */
public final class GuideTitles {
	/** How wide a title may be on the page, in GUI pixels. */
	public static final int WIDTH = 100;
	private static final int LEFT = 172;
	private static final int TOP = 168;

	private GuideTitles() {
	}

	/** Centre of the title, in GUI pixels. */
	static double[] centre(final int left, final int top) {
		return new double[] {left + LEFT + 64.0, top + TOP + 14.0};
	}

	static boolean clicked(final LocalPlayer player, final int left, final int top, final double mx, final double my) {
		List<HuntTitle> earned = HuntTitle.of(HuntLog.get(player));
		if (earned.isEmpty() || !HunterGuideScreen.inside(mx, my, left + LEFT, top + TOP - 2, 128, 22)) {
			return false;
		}
		int next = earned.indexOf(HuntTitle.worn(player)) + 1;
		ClientPlayNetworking.send(new HuntTitle.WearPayload(next < earned.size() ? earned.get(next).id() : ""));
		HunterGuideScreen.sound(SoundEvents.BOOK_PAGE_TURN);
		return true;
	}

	static void draw(final GuiGraphicsExtractor g, final Font font, final LocalPlayer player, final int x, final int y, final int mouseX, final int mouseY) {
		List<HuntTitle> earned = HuntTitle.of(HuntLog.get(player));
		if (earned.isEmpty()) {
			return;
		}
		HuntTitle worn = HuntTitle.worn(player);
		int px = x + LEFT;
		int py = y + TOP;
		g.text(font, Component.translatable("gui.mistinn.guide.title", earned.size(), HuntTitle.values().length), px, py, HunterGuideScreen.FADED, false);
		boolean hover = HunterGuideScreen.inside(mouseX, mouseY, px, py - 2, 128, 22);
		Component name = worn == null ? Component.translatable("gui.mistinn.guide.title.none") : worn.title();
		g.text(font, name, px, py + 11, hover ? HunterGuideScreen.RED : HunterGuideScreen.INK, false);
		g.text(font, "»", px + font.width(name) + 6, py + 11, hover ? HunterGuideScreen.RED : HunterGuideScreen.FADED, false);
	}
}
