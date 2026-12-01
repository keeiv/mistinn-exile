package life.shizune.mistinn.client.enemy;

import life.shizune.mistinn.client.ClientSettings;
import life.shizune.mistinn.enemy.Hunted;
import life.shizune.mistinn.registry.MistinnSounds;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;

/**
 * Pressure: how hunted the hunter feels. It rises with the creatures that have them as their mark (more of them, and
 * nearer, more), with their own wounds, and a little with the dark while something is after them; it rises quickly and
 * ebbs slowly once they are safe. As it rises the hunter hears their own heart, faint and slow at first, then louder and
 * quicker; the edges of the view darken a little with each beat; past the worst of it the world's sounds dull, as
 * though heard down a tunnel (on a sound device that can, with the acoustics on).
 *
 * <p>Who is after whom only the server knows ({@link Hunted}); the rest is read here. Switched in the mod's settings
 * ({@link ClientSettings#PRESSURE}).
 */
public final class Pressure implements HudElement {
	/** How quickly it rises and ebbs, a tick. */
	private static final float RISE = 0.05F;
	private static final float EBB = 0.008F;
	/** Below this the heart is not heard; the slowest and quickest beat, in ticks. */
	private static final float HEARD = 0.3F;
	private static final int SLOWEST = 30;
	private static final int QUICKEST = 13;
	/** From here the edges of the view darken, and from here the world's sounds dull; how far they dull at most. */
	private static final float CLOSING = 0.45F;
	private static final float TUNNEL = 0.6F;
	private static final float DULLEST = 0.25F;
	/** How dark the edges get at most, and how much more just after a beat. */
	private static final float EDGE = 0.45F;
	private static final float BEAT_EDGE = 0.18F;

	private static float tension;
	private static float target;
	private static int sinceBeat;
	private static int beats;

	public Pressure() {
	}

	/** Whether it is switched on. */
	public static boolean enabled() {
		return ClientSettings.on(ClientSettings.PRESSURE);
	}

	/** How hunted the hunter feels now, nought to one. */
	public static float tension() {
		return tension;
	}

	/** What it is heading for. */
	public static float target() {
		return target;
	}

	/** How many beats have been heard since the game started. */
	public static int beats() {
		return beats;
	}

	/** How far the world's sounds are dulled by it now, as a share of deafness. */
	public static float dulling() {
		return tension <= TUNNEL ? 0.0F : (tension - TUNNEL) / (1.0F - TUNNEL) * DULLEST;
	}

	/** Each tick: what is after the hunter, their wounds and the dark, and the heart beating to it. */
	public static void tick(final Minecraft mc) {
		LocalPlayer player = mc.player;
		if (player == null || mc.level == null || !enabled() || !player.isAlive() || player.isSpectator()) {
			tension = 0.0F;
			target = 0.0F;
			sinceBeat = 0;
			return;
		}
		if (mc.isPaused()) {
			return;
		}
		target = of(player.getAttachedOrElse(Hunted.CHASE, Hunted.Chase.NONE), player.getHealth() / Math.max(1.0F, player.getMaxHealth()),
			mc.level.getMaxLocalRawBrightness(BlockPos.containing(player.getEyePosition())));
		tension += target > tension ? Math.min(RISE, target - tension) : -Math.min(EBB, tension - target);
		sinceBeat++;
		if (tension > HEARD && sinceBeat >= Math.round(Mth.lerp((tension - HEARD) / (1.0F - HEARD), SLOWEST, QUICKEST))) {
			sinceBeat = 0;
			beats++;
			float loud = 0.25F + 0.65F * (tension - HEARD) / (1.0F - HEARD);
			mc.getSoundManager().play(SimpleSoundInstance.forUI(MistinnSounds.HEARTBEAT, 0.95F + 0.1F * tension, loud));
		}
	}

	/**
	 * How hunted a hunter with these after them feels: so many creatures, the nearest so far off; their health as a share
	 * of its most; the light where their eyes are.
	 */
	public static float of(final Hunted.Chase chase, final float health, final int light) {
		float threat = 0.0F;
		if (chase.count() > 0) {
			float many = 1.0F - (float) Math.exp(-0.55 * chase.count());
			float near = Mth.clamp(1.0F - (chase.nearest() - 3.0F) / 24.0F, 0.0F, 1.0F);
			threat = many * (0.45F + 0.55F * near);
		}
		float hurt = Mth.clamp((0.5F - health) / 0.4F, 0.0F, 1.0F);
		float dark = light <= 3 ? 1.0F : light <= 7 ? 0.5F : 0.0F;
		return Mth.clamp(0.85F * threat + 0.6F * hurt + 0.15F * dark * threat, 0.0F, 1.0F);
	}

	/** The edges of the view: a soft dark closing in from every side, a little more on each beat. */
	@Override
	public void extractRenderState(final GuiGraphicsExtractor g, final DeltaTracker delta) {
		if (tension <= CLOSING || !enabled()) {
			return;
		}
		float share = Mth.clamp((tension - CLOSING) / (1.0F - CLOSING), 0.0F, 1.0F);
		float beat = Math.max(0.0F, 1.0F - (sinceBeat + delta.getGameTimeDeltaPartialTick(false)) / 8.0F);
		float alpha = share * share * (3.0F - 2.0F * share) * EDGE + share * beat * BEAT_EDGE;
		int dark = Mth.clamp(Math.round(alpha * 255.0F), 0, 255) << 24;
		int w = g.guiWidth();
		int h = g.guiHeight();
		int depth = Math.min(w, h) / 4;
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
