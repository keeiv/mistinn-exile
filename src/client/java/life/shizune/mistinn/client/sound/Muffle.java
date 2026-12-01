package life.shizune.mistinn.client.sound;

import net.minecraft.util.Mth;

/**
 * What stands between one sound and the listener does to it: through a wall it comes quieter and duller (a wall lets the
 * low notes through long after it has stopped the high ones), and its ring in the room is dulled less, since much of
 * what reaches the listener round a wall has come off the walls already. Under water everything is dull.
 *
 * <p>The depth in between is counted in whole solid blocks ({@link life.shizune.mistinn.sound.Surfaces}), after the best way round has been taken:
 * through a doorway or round a corner, or off a wall the listener can see. A blast close by dulls everything further
 * for a while ({@link Deafness}).
 */
public record Muffle(float gain, float gainHf, float sendGain, float sendGainHf) {
	/** Nothing in the way. */
	public static final Muffle CLEAR = new Muffle(1.0F, 1.0F, 1.0F, 1.0F);
	/** The least a sound is brought down to and the least of its high notes kept, however much is in the way. */
	private static final float QUIETEST = 0.08F;
	private static final float DULLEST = 0.01F;
	/** How much the high notes are cut under water, straight and in the ring. */
	private static final float UNDER_WATER = 0.12F;
	private static final float UNDER_WATER_RING = 0.2F;

	/** A sound with a depth of blocks in its way, heard in or out of the water. */
	public static Muffle of(final float depth, final boolean underWater) {
		float d = Math.max(0.0F, depth);
		float gain = Math.max(QUIETEST, (float) Math.exp(-0.3 * d));
		float gainHf = Math.max(DULLEST, (float) Math.exp(-1.2 * d));
		float sendGain = 1.0F - 0.35F * Mth.clamp(d / 2.0F, 0.0F, 1.0F);
		float sendGainHf = Math.max(DULLEST, (float) Math.exp(-0.4 * d));
		if (underWater) {
			gain *= 0.8F;
			gainHf *= UNDER_WATER;
			sendGainHf *= UNDER_WATER_RING;
		}
		return new Muffle(gain, gainHf, sendGain, sendGainHf);
	}

	/**
	 * The same sound through ears a blast has left deaf by a share (nought to one): quieter, and far duller, and the
	 * high notes are the last to come back.
	 */
	public Muffle deafened(final float deaf) {
		if (deaf <= 0.0F) {
			return this;
		}
		float d = Math.min(1.0F, deaf);
		float quiet = 1.0F - 0.7F * d;
		float dull = Math.max(DULLEST, 1.0F - 0.97F * (float) Math.sqrt(d));
		return new Muffle(this.gain * quiet, this.gainHf * dull, this.sendGain * quiet, this.sendGainHf * dull);
	}
}
