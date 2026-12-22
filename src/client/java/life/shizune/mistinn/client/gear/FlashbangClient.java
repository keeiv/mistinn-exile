package life.shizune.mistinn.client.gear;

import life.shizune.mistinn.gear.Flashbang;
import life.shizune.mistinn.registry.MistinnSounds;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/**
 * A flashbang in the hunter's own view: the view goes white at once and comes back over the flash's length (holding
 * white for the first third, then thinning), and the ears ring after a strong one and hear the world dull for a
 * while. Through goggles switched on the
 * glare is clamped (強光抑制): what is left is a dim blue-grey wash, and the lens marks {@code GLARE CUT} for a moment.
 *
 * <p>The game's own options are kept: with lightning flashes hidden the white is held to a pale veil, and the screen
 * effect scale lowers it further.
 */
public final class FlashbangClient implements HudElement {
	/** The flash's start (game time), its length in ticks, its strength, and whether the goggles clamped it. */
	private static long start = Long.MIN_VALUE;
	private static int length;
	private static float strength;
	private static boolean suppressed;

	/** The flash reached this hunter. A stronger one over a fading one starts again; a weaker one does not shorten it. */
	public static void flash(final Minecraft mc, final Flashbang.FlashPayload payload) {
		if (mc.level == null || mc.player == null) {
			return;
		}
		long now = mc.level.getGameTime();
		if (payload.strength() < now(mc, 0.0F)) {
			return;
		}
		start = now;
		length = Math.max(1, payload.ticks());
		strength = payload.strength();
		suppressed = payload.suppressed();
		if (!suppressed && strength >= 0.4F) {
			mc.getSoundManager().play(SimpleSoundInstance.forUI(MistinnSounds.FLASH_RINGING, 1.0F, 0.35F + 0.45F * strength));
		}
		// the bang leaves the ears dull for a while too; its ringing is the one just played
		life.shizune.mistinn.client.sound.Deafness.hit(mc, strength * 0.9F, false);
	}

	/** How white the view is now (0 to 1), before the player's own options. */
	public static float now(final Minecraft mc, final float partial) {
		if (start == Long.MIN_VALUE || mc.level == null) {
			return 0.0F;
		}
		float since = mc.level.getGameTime() + partial - start;
		if (since < 0.0F || since >= length) {
			return 0.0F;
		}
		float t = since / length;
		float left = t < 0.33F ? 1.0F : 1.0F - (t - 0.33F) / 0.67F;
		return strength * left * left;
	}

	/** How much of a white flash this player is shown: far less with the game's own lightning flashes hidden, less with its screen effects turned down. */
	public static float shown(final Minecraft mc, final float white) {
		float most = mc.options.hideLightningFlash().get() ? 0.35F : 1.0F;
		return Math.min(most, white) * Mth.lerp(mc.options.screenEffectScale().get().floatValue(), 0.4F, 1.0F);
	}

	/** Whether the last flash was clamped by the goggles (for tests). */
	public static boolean suppressed() {
		return suppressed;
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor g, final DeltaTracker deltaTracker) {
		Minecraft mc = Minecraft.getInstance();
		float partial = deltaTracker.getGameTimeDeltaPartialTick(true);
		float white = now(mc, partial);
		if (white <= 0.0F) {
			return;
		}
		float a = shown(mc, white);
		int colour = suppressed ? 0x8FA6B8 : 0xFFFFFF;
		g.fill(0, 0, g.guiWidth(), g.guiHeight(), Math.round(255 * Mth.clamp(suppressed ? a * 1.4F : a, 0.0F, 1.0F)) << 24 | colour);
		if (suppressed && mc.options.getCameraType().isFirstPerson()) {
			// the lens marks that it clamped the glare, for as long as the wash lasts
			Component mark = Component.translatable("hud.mistinn.glare_cut");
			int x = (g.guiWidth() - mc.font.width(mark)) / 2;
			int alpha = Math.round(255 * Mth.clamp(white / strength, 0.3F, 1.0F));
			g.text(mc.font, mark, x, g.guiHeight() / 2 + 18, alpha << 24 | NightVisionLens.ICE, true);
		}
	}
}
