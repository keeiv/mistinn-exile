package life.shizune.mistinn.client.team;

import java.util.Locale;
import life.shizune.mistinn.faction.StationAid;
import life.shizune.mistinn.team.DownService;
import life.shizune.mistinn.team.RescueService;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * 倒地 on the screen. Down: a red edge, how long they can still hold out, and who is helping. Beside a
 * downed teammate: which keys bring them back. While helping: the rescue's bar above the hotbar.
 */
public final class RescueHud implements HudElement {
	private static final int WIDTH = 160;
	private static final int LIFT = 64;
	private static final int TEXT = 0xFFEDE6D8;
	private static final int HINT = 0xFFB8B2A8;
	private static final int BLOOD = 0xFFC54242;
	private static final int HELP = 0xFF7BC77F;
	private static final int TRACK = 0xFF2A2C30;

	@Override
	public void extractRenderState(final GuiGraphicsExtractor g, final DeltaTracker deltaTracker) {
		// read off the screen, so gone while flash-blind
		if (!life.shizune.mistinn.client.gear.FlashBlindClient.sees()) {
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.level == null || mc.getDebugOverlay().showDebugScreen()) {
			return;
		}
		Font font = mc.font;
		DownService.Down own = DownService.get(mc.player);
		if (life.shizune.mistinn.dragon.DragonFalls.keeps(mc.player)) {
			// there a hunter gets up by themselves, and is told so in its own way
			return;
		}
		if (own != null) {
			this.downed(g, font, mc, own);
			return;
		}
		if (mc.gui.screen() != null) {
			return;
		}
		Player helped = RescueClient.helping(mc);
		if (helped != null) {
			DownService.Down down = DownService.get(helped);
			if (down != null) {
				Component label = Component.translatable(RescueClient.key(down.dragging() ? "dragging" : "helping"), helped.getDisplayName());
				this.bar(g, font, (g.guiWidth() - WIDTH) / 2, g.guiHeight() - LIFT - 27, label, down.progress() / (float) RescueService.RESCUE_TICKS,
					down.secondsToUp(), HELP);
			}
			return;
		}
		Player target = RescueClient.target(mc);
		if (target != null) {
			Component prompt = Component.translatable(RescueClient.key("prompt"), RescueClient.rescueKey().getTranslatedKeyMessage(),
				RescueClient.dragKey().getTranslatedKeyMessage(), target.getDisplayName());
			g.text(font, prompt, (g.guiWidth() - font.width(prompt)) / 2, g.guiHeight() / 2 + 14, TEXT, true);
		}
	}

	/** On the ground: the edge of the view reddens as the time runs out. */
	private void downed(final GuiGraphicsExtractor g, final Font font, final Minecraft mc, final DownService.Down down) {
		float left = Mth.clamp(down.left() / (float) DownService.BLEED_TICKS, 0.0F, 1.0F);
		int edge = Math.round((0.25F + 0.45F * (1.0F - left)) * 255.0F) << 24 | 0x5A0008;
		int w = g.guiWidth();
		int h = g.guiHeight();
		int band = Math.max(8, h / 10);
		g.fill(0, 0, w, band, edge);
		g.fill(0, h - band, w, h, edge);
		g.fill(0, band, band, h - band, edge);
		g.fill(w - band, band, w, h - band, edge);
		Component title = Component.translatable(RescueClient.key("title"));
		Component seconds = Component.translatable(RescueClient.key("left"), String.format(Locale.ROOT, "%.0f", Math.max(0.0F, down.left() / 20.0F)));
		LivingEntity rescuer = down.rescuer() >= 0 && mc.level.getEntity(down.rescuer()) instanceof LivingEntity living ? living : null;
		Component below = rescuer != null ? Component.translatable(RescueClient.key(down.dragging() ? "dragged_by" : "helped_by"), rescuer.getDisplayName())
			: life.shizune.mistinn.text.KeyNames.say(RescueClient.key(StationAid.near(mc.player) ? "wait_station" : mc.level.players().size() > 1 ? "wait" : "wait_alone"));
		int y = h / 2 - 34;
		// a dark of its own: the chat may reach this high, and nobody down has time to read two things at once
		int half = Math.max(Math.round(font.width(title) * 0.8F), Math.max(font.width(seconds), rescuer != null ? Math.max(WIDTH, font.width(below) + 14) : font.width(below)) / 2) + 10;
		g.fill(w / 2 - half, y - 7, w / 2 + half, y + (rescuer != null ? 68 : 49), 0xC0080A0E);
		g.pose().pushMatrix();
		g.pose().translate(w / 2.0F, y);
		g.pose().scale(1.6F, 1.6F);
		g.text(font, title, -font.width(title) / 2, 0, BLOOD, true);
		g.pose().popMatrix();
		g.text(font, seconds, (w - font.width(seconds)) / 2, y + 20, TEXT, true);
		if (rescuer != null) {
			this.bar(g, font, (w - WIDTH) / 2, y + 34, below, down.progress() / (float) RescueService.RESCUE_TICKS,
				down.secondsToUp(), HELP);
		} else {
			g.text(font, below, (w - font.width(below)) / 2, y + 34, HINT, true);
		}
	}

	private void bar(final GuiGraphicsExtractor g, final Font font, final int left, final int y, final Component label, final float share,
		final float secondsLeft, final int colour) {
		// as wide as a long name needs, about the same middle
		int width = Math.max(WIDTH, font.width(label) + 14);
		int x = left - (width - WIDTH) / 2;
		g.fill(x, y, x + width, y + 27, 0x8F080A0E);
		g.fill(x, y, x + 2, y + 27, colour);
		g.text(font, label, x + 7, y + 4, TEXT, true);
		Component seconds = Component.translatable("hud.mistinn.seconds", String.format(Locale.ROOT, "%.1f", Math.max(0.0F, secondsLeft)));
		int barX = x + 7;
		int barY = y + 17;
		int barW = width - 14 - font.width(seconds) - 5;
		g.fill(barX - 1, barY - 1, barX + barW + 1, barY + 4, 0xD9000000);
		g.fill(barX, barY, barX + barW, barY + 3, TRACK);
		g.fill(barX, barY, barX + Math.round(barW * Mth.clamp(share, 0.0F, 1.0F)), barY + 3, colour);
		g.text(font, seconds, barX + barW + 5, barY - 2, HINT, true);
	}
}
