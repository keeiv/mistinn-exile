package life.shizune.mistinn.client.sound;

import life.shizune.mistinn.registry.MistinnSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * The ears after a blast. A blast close by leaves the hunter half deaf: every sound in the world comes dull and low, as
 * through cotton, with a high ringing over it, and the hearing comes back slowly, the low notes first. How hard it hits
 * goes by how big the blast was, how near, and what stood between: a charge behind a stone wall is a thud, not a
 * deafening. A flashbang's bang counts as a blast where it goes off.
 *
 * <p>Only what the world sounds like is dulled; the screens' clicks, the voice in the radio and the music are left as
 * they are. Part of the acoustics: switched off with them, and nothing on a sound device without the effects extension.
 */
public final class Deafness {
	/** The weakest blast that deafens at all, and the weakest that rings. */
	private static final float LEAST = 0.08F;
	private static final float RINGS = 0.3F;
	/** How long the worst is held, and how long the hearing takes to come back after, in ticks, at full strength. */
	private static final int HOLD = 30;
	private static final int RECOVER = 170;
	/** How far a blast deafens, in its own radii, and how much the blocks between take off it, per solid block. */
	private static final float REACH = 4.0F;
	private static final float WALLED = 0.45F;
	/** Blasts smaller than this (a wind charge's gust, a salt burst) are loud, not deafening. */
	private static final float SMALLEST = 1.5F;

	/** When the last blast hit (game time), how hard, and how long it takes to wear off. */
	private static long struck = Long.MIN_VALUE;
	private static float strength;
	private static int length;

	private Deafness() {
	}

	/** A blast of a radius went off at a point, with so many solid blocks between it and the hunter's ears. */
	public static void blast(final Minecraft mc, final Vec3 at, final float radius, final float depth) {
		if (mc.player == null || radius < SMALLEST) {
			return;
		}
		double far = mc.player.getEyePosition().distanceTo(at);
		float near = Mth.clamp(1.0F - (float) far / (radius * REACH), 0.0F, 1.0F);
		// a bigger charge is louder at the same share of its reach, up to a point
		float size = Mth.clamp(radius / 4.0F, 0.4F, 1.5F);
		hit(mc, near * near * size * (float) Math.exp(-WALLED * Math.max(0.0F, depth)), true);
	}

	/**
	 * The ears take a blow of a strength (nought to one and a half), ringing after it unless something else already
	 * rings for it; a weaker one over a fading one changes nothing.
	 */
	public static void hit(final Minecraft mc, final float blow, final boolean ring) {
		if (mc.level == null || blow < LEAST || !Acoustics.enabled() || !Acoustics.ready()) {
			return;
		}
		float s = Math.min(1.0F, blow);
		if (s <= now(mc)) {
			return;
		}
		boolean quiet = now(mc) < RINGS;
		struck = mc.level.getGameTime();
		strength = s;
		length = Math.round((HOLD + RECOVER) * (0.35F + 0.65F * s));
		if (ring && quiet && s >= RINGS) {
			mc.getSoundManager().play(SimpleSoundInstance.forUI(MistinnSounds.FLASH_RINGING, 1.0F, 0.2F + 0.5F * s));
		}
	}

	/** How deaf the hunter's ears are now, by a blast or by being hunted hard ({@link life.shizune.mistinn.client.enemy.Pressure}). */
	public static float ears(final Minecraft mc) {
		return Math.max(now(mc), life.shizune.mistinn.client.enemy.Pressure.dulling());
	}

	/** How deaf the hunter is now, from nought (hearing well) to one. */
	public static float now(final Minecraft mc) {
		if (struck == Long.MIN_VALUE || mc.level == null) {
			return 0.0F;
		}
		long since = mc.level.getGameTime() - struck;
		if (since < 0L || since >= length) {
			return 0.0F;
		}
		int hold = Math.round(length * (float) HOLD / (HOLD + RECOVER));
		if (since <= hold) {
			return strength;
		}
		float t = (float) (since - hold) / Math.max(1, length - hold);
		// the hearing comes back slowly at first, then all at once
		return strength * (1.0F - t * t);
	}

	/** Forgets any blast, as on leaving a world. */
	public static void clear() {
		struck = Long.MIN_VALUE;
		strength = 0.0F;
	}
}
