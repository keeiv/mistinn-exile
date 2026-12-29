package life.shizune.mistinn.living;

import org.jspecify.annotations.Nullable;

/**
 * The move a body is making, and how it passes from one to the next. A body cannot be somewhere else all at once, nor lose
 * its way all at once: whatever the last move had it doing, place and pace both, is carried into the new one and dies away
 * under it. There is never a return to standing between two moves unless the moves themselves say so.
 */
public final class Playing {
	private final float[] now = new float[Channel.COUNT];
	private final float[] before = new float[Channel.COUNT];
	private final float[] asked = new float[Channel.COUNT];
	private final float[] next = new float[Channel.COUNT];
	private final float[] left = new float[Channel.COUNT];
	private final float[] leaving = new float[Channel.COUNT];
	private @Nullable Clip clip;
	private float moment;
	private float dying = 0.32F;
	private float since;

	/** Begins a move part of the way through it ({@code null} for none), letting go of the last over about this many seconds. */
	public void begin(final @Nullable Clip clip, final float moment, final float over) {
		float step = 1.0F / 60.0F;
		if (clip == null) {
			java.util.Arrays.fill(this.asked, 0.0F);
			java.util.Arrays.fill(this.next, 0.0F);
		} else {
			clip.sample(moment, this.asked);
			clip.sample(moment + step, this.next);
		}
		for (int c = 0; c < Channel.COUNT; c++) {
			float pace = this.since <= 0.0F ? 0.0F : (this.now[c] - this.before[c]) / this.since;
			this.left[c] = this.now[c] - this.asked[c];
			this.leaving[c] = pace - (this.next[c] - this.asked[c]) / step;
		}
		this.clip = clip;
		this.moment = moment;
		this.dying = over;
	}

	public @Nullable Clip clip() {
		return this.clip;
	}

	/** How far into the move it is, in seconds. */
	public float moment() {
		return this.moment;
	}

	/** Keeps to the time the move has really been going, if the two have come apart: gently, by running a little fast or slow. */
	public void keepTo(final float real) {
		float out = real - this.moment;
		if (Math.abs(out) > 0.5F) {
			this.begin(this.clip, real, this.dying);
		} else {
			this.moment += out * 0.06F;
		}
	}

	/** Moves on, and gives what every channel is now. */
	public float[] step(final float time) {
		System.arraycopy(this.now, 0, this.before, 0, this.now.length);
		this.since = time;
		if (this.clip == null) {
			java.util.Arrays.fill(this.asked, 0.0F);
		} else {
			this.moment += time;
			this.clip.sample(this.moment, this.asked);
		}
		// what is left of the last move dies away as a weight does that comes to rest without swinging past
		float rate = 4.0F / this.dying;
		float fade = (float) Math.exp(-rate * time);
		for (int c = 0; c < Channel.COUNT; c++) {
			float pull = this.leaving[c] + this.left[c] * rate;
			this.left[c] = fade * (this.left[c] + pull * time);
			this.leaving[c] = fade * (this.leaving[c] - pull * rate * time);
			this.now[c] = this.asked[c] + this.left[c];
		}
		return this.now;
	}
}
