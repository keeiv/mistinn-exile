package life.shizune.mistinn.client.body;

import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.body.UsableBody;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;

/**
 * Takes the place of the heart row for hunters: their body in small beside the hotbar ({@link BodyFigure}). A destroyed
 * head also closes in the view.
 */
public final class BodyHud implements HudElement {
	/** How far vanilla's off-hand slot reaches out from the side of the hotbar. */
	private static final int OFFHAND_SLOT = 29;

	private final HudElement vanilla;

	public BodyHud(final HudElement vanilla) {
		this.vanilla = vanilla;
	}

	public static boolean active(final LocalPlayer player) {
		return player != null && BodyService.applies(player);
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor g, final DeltaTracker deltaTracker) {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc.player;
		if (!active(player)) {
			this.vanilla.extractRenderState(g, deltaTracker);
			return;
		}
		if (UsableBody.of(player).destroyed(BodyPart.HEAD)) {
			vignette(g);
		}
		// left of the hotbar, resting on the bottom edge, and clear of the off-hand slot when that is on the left
		int offhandSlot = player.getMainArm() == net.minecraft.world.entity.HumanoidArm.RIGHT ? OFFHAND_SLOT : 0;
		int x = g.guiWidth() / 2 - 91 - offhandSlot - BodyFigure.SMALL.width - 4;
		int y = g.guiHeight() - BodyFigure.SMALL.height - 1;
		BodyFigure.SMALL.draw(g, player, x, y);
	}

	/** A dark frame closing in from all four edges; where two meet, the corners are darkest. */
	private static void vignette(final GuiGraphicsExtractor g) {
		int w = g.guiWidth();
		int h = g.guiHeight();
		int depth = Math.min(w, h) * 2 / 5;
		int dark = 0xE0000000;
		g.fillGradient(0, 0, w, depth, dark, 0);
		g.fillGradient(0, h - depth, w, h, 0, dark);
		// fillGradient only fades downwards: turn it a quarter for each side
		org.joml.Matrix3x2fStack pose = g.pose();
		pose.pushMatrix();
		pose.translate(0.0F, h);
		pose.rotate((float) (-Math.PI / 2));
		g.fillGradient(0, 0, h, depth, dark, 0);
		pose.popMatrix();
		pose.pushMatrix();
		pose.translate(w, 0.0F);
		pose.rotate((float) (Math.PI / 2));
		g.fillGradient(0, 0, h, depth, dark, 0);
		pose.popMatrix();
	}
}
