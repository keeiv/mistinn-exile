package life.shizune.mistinn.client.still;

import net.minecraft.util.Mth;

/** One value over time: pairs of a tick and what it is then, eased from each to the next and held before and after. */
final class Track {
	private final float[] keys;

	private Track(final float... keys) {
		this.keys = keys;
	}

	static Track of(final float... keys) {
		return new Track(keys);
	}

	float at(final float t) {
		int last = this.keys.length - 2;
		if (t <= this.keys[0]) {
			return this.keys[1];
		}
		for (int i = 0; i < last; i += 2) {
			if (t < this.keys[i + 2]) {
				return Mth.lerp(ease((t - this.keys[i]) / (this.keys[i + 2] - this.keys[i])), this.keys[i + 1], this.keys[i + 3]);
			}
		}
		return this.keys[last + 1];
	}

	/** Slow, quick, slow. */
	static float ease(final float t) {
		float x = Mth.clamp(t, 0.0F, 1.0F);
		return x * x * (3.0F - 2.0F * x);
	}

	/** How far {@code t} is from {@code a} to {@code b}, 0 to 1. */
	static float part(final float t, final float a, final float b) {
		return Mth.clamp((t - a) / (b - a), 0.0F, 1.0F);
	}

	/** Always the same number for the same {@code n}, 0 to 1. */
	static float chance(final int n) {
		int h = n * 0x9E3779B9;
		h ^= h >>> 15;
		h *= 0x85EBCA6B;
		h ^= h >>> 13;
		return (h & 0xFFFFFF) / (float) 0x1000000;
	}
}
