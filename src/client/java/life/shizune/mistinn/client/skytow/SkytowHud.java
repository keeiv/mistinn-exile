package life.shizune.mistinn.client.skytow;

import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.skytow.Skytow;
import life.shizune.mistinn.skytow.SkytowService;
import life.shizune.mistinn.stamina.StaminaService;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/**
 * The case's bugs, just left of the stamina bar, the nearest first: a bug at home is drawn whole, one still out is
 * drawn as its empty place filling up from the bottom as it comes back. A wild bug, while it stays, is the furthest and
 * glows warm.
 */
public final class SkytowHud implements HudElement {
	private static final Identifier FULL = Mistinn.id("hud/skytow_bug_full");
	private static final Identifier EMPTY = Mistinn.id("hud/skytow_bug_empty");
	/** The wild bug, glowing the warm gold of the firefly bush it came out of. */
	private static final Identifier WILD = Mistinn.id("hud/skytow_bug_wild_full");
	private static final int SIZE = 9;
	private static final int GAP = 2;

	@Override
	public void extractRenderState(final GuiGraphicsExtractor g, final DeltaTracker deltaTracker) {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc.player;
		if (player == null || !StaminaService.applies(player) || mc.gui.hud.isHidden()) {
			return;
		}
		Skytow bugs = Skytow.of(player);
		if (bugs.held() <= 0) {
			return;
		}
		// the ones still out, the nearest home first, after those already in the case
		List<Integer> away = new ArrayList<>(bugs.away());
		away.sort(null);
		int right = g.guiWidth() / 2 - 91 - GAP;
		int y = g.guiHeight() - 41;
		for (int i = 0; i < bugs.held(); i++) {
			int x = right - (i + 1) * SIZE - i * GAP;
			int out = i - bugs.ready();
			// the wild bug, while it stays, is the furthest out and glows warm, as it did in its bush
			Identifier full = bugs.wild() > 0 && i == bugs.held() - 1 ? WILD : FULL;
			if (out < 0) {
				g.blitSprite(RenderPipelines.GUI_TEXTURED, full, x, y, SIZE, SIZE);
				continue;
			}
			g.blitSprite(RenderPipelines.GUI_TEXTURED, EMPTY, x, y, SIZE, SIZE);
			int left = out < away.size() ? away.get(out) : SkytowService.BACK_TICKS;
			int filled = Math.round(SIZE * (1.0F - Math.min(1.0F, left / (float) SkytowService.BACK_TICKS)));
			if (filled > 0) {
				g.blitSprite(RenderPipelines.GUI_TEXTURED, full, SIZE, SIZE, 0, SIZE - filled, x, y + SIZE - filled, SIZE, filled);
			}
		}
	}
}
