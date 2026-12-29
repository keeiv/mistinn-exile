package life.shizune.mistinn.client.bow;

import life.shizune.mistinn.weapon.bow.BowDraw;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * The sight of a hunting bow being drawn: four corners about the crosshair that close in on a foe standing where an arrow
 * bites deepest ({@link BowDraw#bite}) and light up there, and under them a mark for each stage the draw has come to.
 */
public final class BowReticle implements HudElement {
	/** How far it looks for a foe, in blocks. */
	private static final double LOOK = 40.0;
	private static final int PALE = 0xB0C9C4BC;
	private static final int LIT = 0xFFF2C063;
	private static final int UNDRAWN = 0x60000000;
	/** From the middle to a corner, closed in and wide open, and the length of its arms. */
	private static final float CLOSED = 6.0F;
	private static final float OPEN = 11.0F;
	private static final int ARM = 3;

	private float open = OPEN;
	private long last;

	/** How well an arrow loosed at what is in front of this hunter would bite, 0 to 1; 0 with no foe there. */
	public static float aim(final LocalPlayer hunter) {
		HitResult ahead = ProjectileUtil.getHitResultOnViewVector(hunter, each -> each instanceof LivingEntity foe && foe.isAlive() && each != hunter, LOOK);
		if (!(ahead instanceof EntityHitResult foe)) {
			return 0.0F;
		}
		float least = BowDraw.bite(0.0);
		return Mth.clamp((BowDraw.bite(foe.getLocation().distanceTo(hunter.getEyePosition())) - least) / (BowDraw.BITE - least), 0.0F, 1.0F);
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor g, final DeltaTracker deltaTracker) {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer hunter = mc.player;
		if (hunter == null || mc.gui.hud.isHidden() || !mc.options.getCameraType().isFirstPerson() || !BowDraw.drawing(hunter)) {
			this.open = OPEN;
			return;
		}
		float aim = aim(hunter);
		long now = System.nanoTime();
		float passed = Math.min(0.1F, (now - this.last) / 1.0E9F);
		this.last = now;
		this.open = Mth.lerp(1.0F - (float) Math.exp(-14.0F * passed), this.open, Mth.lerp(aim, OPEN, CLOSED));
		int colour = aim >= 1.0F ? LIT : PALE;
		int x = g.guiWidth() / 2;
		int y = g.guiHeight() / 2;
		int out = Math.round(this.open);
		for (int side = -1; side <= 1; side += 2) {
			for (int up = -1; up <= 1; up += 2) {
				corner(g, x + side * out, y + up * out, side, up, colour);
			}
		}
		int stage = BowDraw.stage(BowDraw.drawn(hunter, deltaTracker.getGameTimeDeltaPartialTick(false)));
		// in the saddle the last is not to be had, and is not shown
		for (int i = 1; i <= BowDraw.most(hunter); i++) {
			int left = x + (i - 2) * 5 - 1;
			g.fill(left, y + 16, left + 3, y + 18, i <= stage ? i == BowDraw.FULL ? LIT : ARGB.opaque(PALE) : UNDRAWN);
		}
		BowStringClient.draw(g, hunter, x, y);
	}

	/** One corner, its arms drawn back towards the middle. */
	private static void corner(final GuiGraphicsExtractor g, final int x, final int y, final int side, final int up, final int colour) {
		int inX = x - side * (ARM - 1);
		int inY = y - up * (ARM - 1);
		g.fill(Math.min(x, inX), y, Math.max(x, inX) + 1, y + 1, colour);
		g.fill(x, Math.min(y - up, inY), x + 1, Math.max(y - up, inY) + 1, colour);
	}
}
