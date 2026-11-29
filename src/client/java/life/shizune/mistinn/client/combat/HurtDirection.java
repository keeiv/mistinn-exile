package life.shizune.mistinn.client.combat;

import java.util.ArrayDeque;
import java.util.Deque;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.phys.Vec3;

/**
 * Which way a blow came from: when this hunter is hurt by something that stands somewhere (a creature, an arrow, a blast),
 * a red arc lights round the middle of the screen on that side and fades within a second and a half, so a hit from behind
 * or from the dark is felt where it came from. Hurt by nothing with a place (a fall, fire, hunger) shows nothing.
 */
public final class HurtDirection implements HudElement {
	/** How long an arc shows, in milliseconds. */
	private static final long SHOWN = 1500L;
	/** How many arcs at most at once: the latest blows. */
	private static final int MOST = 6;
	/** How wide an arc is, in degrees round the middle. */
	private static final float SPAN = 50.0F;
	private static final int DOTS = 11;
	private static final Deque<Hit> HITS = new ArrayDeque<>();

	/** One blow: where it came from, and when (by the clock, so a paused game does not hold it on the screen). */
	private record Hit(Vec3 from, long at) {
	}

	/** This hunter was hurt: remembered if the hurt came from somewhere. */
	public static void hurt(final DamageSource source) {
		Vec3 from = source.getSourcePosition();
		LocalPlayer player = Minecraft.getInstance().player;
		if (from == null || player == null || source.getEntity() == player) {
			return;
		}
		synchronized (HITS) {
			HITS.addFirst(new Hit(from, System.currentTimeMillis()));
			while (HITS.size() > MOST) {
				HITS.removeLast();
			}
		}
	}

	/** How many blows are showing now (for the tests). */
	public static int showing() {
		long now = System.currentTimeMillis();
		synchronized (HITS) {
			return (int) HITS.stream().filter(hit -> now - hit.at() <= SHOWN).count();
		}
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor g, final DeltaTracker deltaTracker) {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc.player;
		if (player == null) {
			return;
		}
		long now = System.currentTimeMillis();
		int cx = g.guiWidth() / 2;
		int cy = g.guiHeight() / 2;
		int radius = Math.max(28, Math.min(g.guiWidth(), g.guiHeight()) / 5);
		synchronized (HITS) {
			HITS.removeIf(hit -> now - hit.at() > SHOWN);
			for (Hit hit : HITS) {
				float left = 1.0F - (float) (now - hit.at()) / SHOWN;
				double dx = hit.from().x - player.getX();
				double dz = hit.from().z - player.getZ();
				if (dx * dx + dz * dz < 0.01) {
					continue;
				}
				// the blow's bearing, turned with this hunter's view: 0 straight ahead, positive to the right
				float bearing = (float) Math.toDegrees(Math.atan2(-dx, dz));
				float turn = Mth.wrapDegrees(bearing - player.getYRot());
				arc(g, cx, cy, radius, turn, left);
			}
		}
	}

	/** An arc of dots round the middle, centred {@code turn} degrees from straight up (ahead), fading as {@code left} falls. */
	private static void arc(final GuiGraphicsExtractor g, final int cx, final int cy, final int radius, final float turn, final float left) {
		for (int i = 0; i < DOTS; i++) {
			float along = (i - (DOTS - 1) / 2.0F) / ((DOTS - 1) / 2.0F);
			float angle = (float) Math.toRadians(turn + along * SPAN / 2.0F);
			// brightest in the middle of the arc, thinning to its ends
			float weight = 1.0F - Math.abs(along) * 0.7F;
			int alpha = Math.round(220 * left * weight);
			if (alpha <= 4) {
				continue;
			}
			int x = cx + Math.round((float) Math.sin(angle) * radius);
			int y = cy - Math.round((float) Math.cos(angle) * radius);
			int size = weight > 0.8F ? 2 : 1;
			g.fill(x - size, y - size, x + size + 1, y + size + 1, alpha << 24 | 0xD8241C);
		}
	}
}
