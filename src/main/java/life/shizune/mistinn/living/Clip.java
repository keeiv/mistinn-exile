package life.shizune.mistinn.living;

import java.util.Arrays;
import org.jspecify.annotations.Nullable;

/** A move of the body, drawn as what each channel should be at certain moments and passing smoothly between them. */
public final class Clip {
	public final String name;
	/** How long it goes on, in seconds; one that goes round begins again after that. */
	public final float length;
	public final boolean round;
	private final float[][] times = new float[Channel.COUNT][];
	private final float[][] values = new float[Channel.COUNT][];
	/** How steeply each channel comes to each moment, and how it leaves it: the same, but where something is struck. */
	private final float[][] slopes = new float[Channel.COUNT][];
	private final float[][] leaves = new float[Channel.COUNT][];
	/** How it leaves the ground, once that has been asked. */
	private @Nullable Leap leap;
	private boolean leapt;

	public Clip(final String name, final float length, final boolean round) {
		this.name = name;
		this.length = length;
		this.round = round;
	}

	/** Draws one channel: a moment and a value, and so on. */
	public Clip key(final Channel channel, final double... pairs) {
		int count = pairs.length / 2;
		float[] at = new float[count];
		float[] value = new float[count];
		for (int i = 0; i < count; i++) {
			at[i] = (float) pairs[i * 2];
			value[i] = (float) pairs[i * 2 + 1];
			if (i > 0 && at[i] <= at[i - 1]) {
				throw new IllegalArgumentException(this.name + " " + channel + ": " + at[i] + " s comes after " + at[i - 1]);
			}
		}
		float[] slope = new float[count];
		for (int i = 1; i < count - 1; i++) {
			float before = (value[i] - value[i - 1]) / (at[i] - at[i - 1]);
			float after = (value[i + 1] - value[i]) / (at[i + 1] - at[i]);
			// no swinging past a value that was asked for: where the way turns, it stands still for an instant
			slope[i] = before * after <= 0.0F ? 0.0F : 2.0F * before * after / (before + after);
		}
		this.times[channel.ordinal()] = at;
		this.values[channel.ordinal()] = value;
		if (this.round && count > 1 && Math.abs(value[0] - value[count - 1]) < 1.0E-4F && at[0] <= 0.0F && at[count - 1] >= this.length) {
			float before = (value[count - 1] - value[count - 2]) / (at[count - 1] - at[count - 2]);
			float after = (value[1] - value[0]) / (at[1] - at[0]);
			slope[0] = before * after <= 0.0F ? 0.0F : 2.0F * before * after / (before + after);
			slope[count - 1] = slope[0];
		}
		this.slopes[channel.ordinal()] = slope;
		this.leaves[channel.ordinal()] = slope.clone();
		return this;
	}

	/** Has a channel come to this moment at full tilt and be stopped there, as a foot is by the ground. */
	public Clip hit(final Channel channel, final double moment) {
		int c = channel.ordinal();
		for (int i = 1; i < this.times[c].length; i++) {
			if (Math.abs(this.times[c][i] - moment) < 1.0E-3) {
				this.slopes[c][i] = 2.2F * (this.values[c][i] - this.values[c][i - 1]) / (this.times[c][i] - this.times[c][i - 1]);
				this.leaves[c][i] = 0.0F;
				return this;
			}
		}
		throw new IllegalArgumentException(this.name + " " + channel + " has nothing at " + moment);
	}

	/** The same move done on the other side. */
	public Clip mirror(final String called) {
		Clip other = new Clip(called, this.length, this.round);
		for (Channel channel : Channel.values()) {
			int from = channel.ordinal();
			if (this.times[from] == null) {
				continue;
			}
			int to = channel.other().ordinal();
			float sign = channel.sided() ? -1.0F : 1.0F;
			other.times[to] = this.times[from];
			other.values[to] = scaled(this.values[from], sign);
			other.slopes[to] = scaled(this.slopes[from], sign);
			other.leaves[to] = scaled(this.leaves[from], sign);
		}
		return other;
	}

	private static float[] scaled(final float[] of, final float by) {
		float[] made = new float[of.length];
		for (int i = 0; i < of.length; i++) {
			made[i] = of[i] * by;
		}
		return made;
	}

	/** What every channel should be at this moment. */
	public void sample(final float moment, final float[] into) {
		float at = this.round ? moment % this.length : Math.min(moment, this.length);
		Arrays.fill(into, 0.0F);
		for (int c = 0; c < Channel.COUNT; c++) {
			if (this.times[c] != null) {
				into[c] = this.sample(c, at);
			}
		}
	}

	/** What one channel alone should be at this moment. */
	public float at(final Channel channel, final float moment) {
		return this.moves(channel) ? this.sample(channel.ordinal(), this.round ? moment % this.length : Math.min(moment, this.length)) : 0.0F;
	}

	/** How it leaves the ground and comes down again, or null for one that keeps to the ground or ends up in the air. */
	public @Nullable Leap leap() {
		if (!this.leapt) {
			this.leap = this.round || !this.moves(Channel.GO_UP) ? null : Leap.of(this);
			this.leapt = true;
		}
		return this.leap;
	}

	/** Whether it asks anything of this channel. */
	public boolean moves(final Channel channel) {
		return this.times[channel.ordinal()] != null;
	}

	private float sample(final int channel, final float at) {
		float[] time = this.times[channel];
		float[] value = this.values[channel];
		int last = time.length - 1;
		if (at <= time[0]) {
			return value[0];
		}
		if (at >= time[last]) {
			return value[last];
		}
		int i = 1;
		while (time[i] < at) {
			i++;
		}
		float span = time[i] - time[i - 1];
		float t = (at - time[i - 1]) / span;
		float tt = t * t;
		float ttt = tt * t;
		float[] slope = this.slopes[channel];
		return (2.0F * ttt - 3.0F * tt + 1.0F) * value[i - 1] + (ttt - 2.0F * tt + t) * span * this.leaves[channel][i - 1]
			+ (3.0F * tt - 2.0F * ttt) * value[i] + (ttt - tt) * span * slope[i];
	}
}
