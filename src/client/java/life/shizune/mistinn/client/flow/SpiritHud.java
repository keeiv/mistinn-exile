package life.shizune.mistinn.client.flow;

import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.registry.MistinnSounds;
import life.shizune.mistinn.weapon.flow.FlowRules;
import life.shizune.mistinn.weapon.flow.Spirit;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/**
 * 練氣槽: a scabbard laid under the crosshair, the spirit gathered shining through it in the colour the edge has come to, and
 * the edge itself at its mouth. Not there for a hunter who has neither.
 */
public final class SpiritHud implements HudElement {
	private static final Identifier GAUGE = Mistinn.id("textures/gui/flow/longsword_gauge.png");
	private static final int W = 64;
	private static final int H = 9;
	/** Where in the scabbard the spirit shows. */
	private static final int SLOT_X = 7;
	private static final int SLOT_Y = 3;
	private static final int SLOT_W = 52;
	private static final int SLOT_H = 3;
	/** The mark of the edge, and how far before the scabbard it stands. */
	private static final int EDGE = 9;
	private static final int GAP = 2;
	/** Ticks before a step of the edge is lost in which its mark comes and goes. */
	private static final int WANING = 100;

	/** What is drawn, drawing after the spirit itself. */
	private static float shown;
	private static int level;

	/** Every tick: the edge is heard when it comes a step keener. */
	public static void tick(final Minecraft mc) {
		LocalPlayer player = mc.player;
		if (player == null) {
			shown = 0.0F;
			level = 0;
			return;
		}
		Spirit spirit = Spirit.of(player);
		if (spirit.level() > level) {
			player.level().playLocalSound(player.getX(), player.getEyeY(), player.getZ(), MistinnSounds.LONGSWORD_KEEN, net.minecraft.sounds.SoundSource.PLAYERS,
				0.7F, 0.8F + 0.12F * spirit.level(), false);
		}
		level = spirit.level();
		float gap = spirit.gauge() - shown;
		shown = Math.abs(gap) < 0.5F ? spirit.gauge() : shown + gap * 0.45F;
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor g, final DeltaTracker deltaTracker) {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc.player;
		if (player == null || mc.gui.hud.isHidden() || player.isSpectator() || !FlowRules.wields(player) || FlowRules.bare(player)) {
			return;
		}
		Spirit spirit = Spirit.of(player);
		if (shown <= 0.0F && spirit.level() == 0 && !FlowClient.moving()) {
			return;
		}
		int x = g.guiWidth() / 2 - W / 2;
		int y = g.guiHeight() / 2 + 14;
		g.blit(RenderPipelines.GUI_TEXTURED, GAUGE, x, y, 0.0F, 0.0F, W, H, W, H);
		int fill = Math.round(SLOT_W * shown / Spirit.FULL);
		if (fill > 0) {
			g.blit(RenderPipelines.GUI_TEXTURED, Mistinn.id("textures/gui/flow/longsword_spirit_" + spirit.level() + ".png"), x + SLOT_X, y + SLOT_Y,
				0.0F, 0.0F, fill, SLOT_H, SLOT_W, SLOT_H);
		}
		long left = spirit.until() - player.level().getGameTime();
		if (spirit.level() == 0 || left > WANING || left / 5 % 2 == 0) {
			g.blit(RenderPipelines.GUI_TEXTURED, Mistinn.id("textures/gui/flow/longsword_edge_" + spirit.level() + ".png"), x - EDGE - GAP, y,
				0.0F, 0.0F, EDGE, EDGE, EDGE, EDGE);
		}
	}
}
