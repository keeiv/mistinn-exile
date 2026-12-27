package life.shizune.mistinn.client.wendrake;

import java.util.Random;
import net.minecraft.util.Mth;

/**
 * 曳風龍的身體: what a wendrake's body is doing, tick by tick, worked out from how it is seen to move: nothing of it is
 * sent. Every value goes over into the next one and none jumps, so that one way of going runs into another. The legs
 * and the rest are laid from these for each frame by {@link WendrakeModel}.
 */
public final class WendrakeMotion {
	/** What is seen of it in one tick: blocks a tick in its own frame, degrees a tick of turn, and what it is about. */
	public static final class Sense {
		public float ahead;
		public float rise;
		public float turn;
		public boolean ground = true;
		public boolean water;
		public boolean glide;
		public boolean climb;
		public boolean resting;
		public boolean asleep;
		public boolean downed;
		public boolean ridden;
		/** The air over it: how the wind blows in its own frame, back along it and to its left, in blocks a tick. */
		public float windBack;
		public float windLeft;
		public float gust;
		public float headYaw;
		public float headPitch;
	}

	static final int PHASE = 0;
	static final int PACE = 1;
	static final int LEAN = 2;
	static final int BANK = 3;
	static final int AIR = 4;
	static final int RISE = 5;
	static final int GLIDE = 6;
	static final int CLIMB = 7;
	static final int REACH = 8;
	static final int SWIM = 9;
	static final int REST = 10;
	static final int SIT = 11;
	static final int FALLEN = 12;
	static final int DIP = 13;
	static final int CREST = 14;
	static final int RIDDEN = 15;
	static final int WING = 16;
	static final int BEAT = 17;
	static final int GUST = 18;
	static final int CRY = 19;
	static final int PECK = 20;
	static final int GREET = 21;
	static final int BLINK = 22;
	static final int YAW = 23;
	static final int PITCH = 24;
	static final int MOVES = 25;
	static final int LAID = 26;
	/** How far round its tail lags, joint by joint. */
	static final int TAIL = 27;
	/** How the joints of its two plumes lie, up and round, in its own frame. */
	static final int UP = 31;
	static final int ROUND = 41;
	static final int AGE = 51;
	static final int ALL = 52;

	/** So many texels of the model go to a block. */
	static final float TEXELS = 16.0F / WendrakeRenderer.SCALE;
	static final int JOINTS = 5;
	/** How the plumes keep their line, how they hang, and how much the air carries them. */
	private static final float[] KEEPS = {0.17F, 0.12F, 0.08F, 0.055F, 0.04F};
	private static final float HANGS = 0.05F;
	private static final float FURTHEST = 1.9F;
	private static final int PAST = 12;
	/** How long each thing it does once goes on. */
	static final int CRIES = 34;
	static final int PECKS = 26;
	static final int GREETS = 70;

	private final float[] was = new float[ALL];
	private final float[] now = new float[ALL];
	private final float[] speed = new float[ALL];
	private final float[] turns = new float[PAST];
	private final Random random;
	private float before;
	private float fell;
	private int air;
	private int blink;
	private int cry;
	private int peck;
	private int greet;
	private boolean known;

	public WendrakeMotion(final long seed) {
		this.random = new Random(seed);
		this.blink = 40 + this.random.nextInt(80);
		this.now[AGE] = this.random.nextInt(4000);
	}

	void cry() {
		this.cry = CRIES;
	}

	void peck() {
		this.peck = PECKS;
	}

	void greet() {
		this.greet = GREETS;
	}

	/** How it is between the last tick and this one. */
	float[] at(final float partial) {
		float[] out = new float[ALL];
		for (int i = 0; i < ALL; i++) {
			out[i] = Mth.lerp(partial, this.was[i], this.now[i]);
		}
		return out;
	}

	private void ease(final int what, final float to, final float up, final float down) {
		float from = this.now[what];
		this.now[what] = from + (to - from) * (to > from ? up : down);
	}

	/** After {@code to} as a weight on a spring goes after it. */
	private void spring(final int what, final float to, final float stiff, final float damp) {
		this.speed[what] = this.speed[what] * damp + (to - this.now[what]) * stiff;
		this.now[what] += this.speed[what];
	}

	/** At an even pace towards {@code to}. */
	private void step(final int what, final float to, final float up, final float down) {
		this.now[what] = Mth.approach(this.now[what], to, to > this.now[what] ? up : down);
	}

	/** Goes on by a tick. */
	public void tick(final Sense in) {
		if (this.now[PHASE] > 64.0F || this.now[PHASE] < -64.0F) {
			this.now[PHASE] %= 1.0F;
		}
		if (this.now[AGE] > 60000.0F) {
			this.now[AGE] -= 60000.0F;
		}
		System.arraycopy(this.now, 0, this.was, 0, ALL);
		this.now[AGE] += 1.0F;
		float push = in.ahead - this.before;
		this.before = in.ahead;
		boolean stands = in.ground && !in.climb;
		this.air = stands || in.water || in.climb ? 0 : this.air + 1;
		if (stands && this.fell < -0.25F) {
			// it takes the ground on bent legs
			this.speed[DIP] += Mth.clamp(-this.fell * 5.5F, 0.0F, 6.0F);
		}
		this.fell = stands ? 0.0F : in.rise;
		this.spring(DIP, 0.0F, 0.16F, 0.62F);
		this.ease(PACE, in.ahead, 0.45F, 0.35F);
		this.ease(MOVES, Math.abs(in.ahead) > 0.012F ? 1.0F : 0.0F, 0.35F, 0.22F);
		this.spring(LEAN, Mth.clamp(push * 90.0F, -9.0F, 9.0F), 0.1F, 0.72F);
		this.spring(BANK, Mth.clamp(in.turn * Math.min(1.0F, Math.abs(in.ahead) * 3.0F) * 2.1F, -20.0F, 20.0F), 0.07F, 0.68F);
		// a step down is not a leap
		this.ease(AIR, this.air > 2 || this.air > 0 && in.rise > 0.2F ? 1.0F : 0.0F, 0.4F, 0.5F);
		this.ease(RISE, in.rise, 0.4F, 0.4F);
		this.step(GLIDE, in.glide ? 1.0F : 0.0F, 0.17F, 0.14F);
		this.step(CLIMB, in.climb ? 1.0F : 0.0F, 0.2F, 0.16F);
		this.step(SWIM, in.water && !in.ground ? 1.0F : 0.0F, 0.1F, 0.1F);
		this.step(REST, in.resting ? 1.0F : 0.0F, 0.04F, 0.06F);
		this.step(SIT, in.asleep ? 1.0F : 0.0F, 1.0F / 44.0F, 1.0F / 26.0F);
		this.step(LAID, in.asleep && this.now[SIT] > 0.9F ? 1.0F : 0.0F, 1.0F / 40.0F, 1.0F / 16.0F);
		this.step(FALLEN, in.downed ? 1.0F : 0.0F, 1.0F / 16.0F, 1.0F / 40.0F);
		this.step(RIDDEN, in.ridden ? 1.0F : 0.0F, 0.08F, 0.06F);
		this.ease(GUST, in.gust, 0.1F, 0.16F);
		float run = run(this.now[PACE]);
		this.now[PHASE] += in.ahead * TEXELS / stride(this.now[PACE]) * (1.0F - this.now[AIR] * 0.75F);
		if (this.now[SWIM] > 0.5F) {
			this.now[PHASE] += 0.035F;
		}
		this.now[REACH] += Math.abs(in.rise) * 0.55F * this.now[CLIMB];
		float spread = Math.max(this.now[GLIDE], Math.max(this.now[AIR] * 0.45F, Mth.clamp(-push * 4.0F, 0.0F, 0.45F)));
		this.spring(WING, Math.max(spread, this.greet > 0 ? 0.16F : 0.0F), 0.16F, 0.6F);
		this.now[BEAT] += 0.32F + 0.3F * Math.max(0.0F, in.rise);
		boolean calls = this.cry > 0;
		this.step(CRY, calls && this.cry > 8 ? 1.0F : 0.0F, 0.16F, 0.12F);
		this.step(PECK, this.peck > 8 ? 1.0F : 0.0F, 0.14F, 0.12F);
		this.step(GREET, this.greet > 12 ? 1.0F : 0.0F, 0.1F, 0.08F);
		this.cry = Math.max(0, this.cry - 1);
		this.peck = Math.max(0, this.peck - 1);
		this.greet = Math.max(0, this.greet - 1);
		float crest = 0.25F + 0.75F * Math.max(this.now[CRY], this.now[GREET] * 0.7F);
		if (in.ridden || run > 0.4F || in.asleep || in.downed) {
			crest = Math.min(crest, calls ? 0.7F : 0.0F);
		}
		this.spring(CREST, crest, 0.12F, 0.66F);
		this.lids(in);
		this.ease(YAW, Mth.clamp(in.headYaw, -75.0F, 75.0F) * (1.0F - this.now[SIT]), 0.3F, 0.3F);
		this.ease(PITCH, Mth.clamp(in.headPitch, -35.0F, 40.0F) * (1.0F - this.now[SIT]), 0.3F, 0.3F);
		System.arraycopy(this.turns, 0, this.turns, 1, PAST - 1);
		this.turns[0] = in.turn;
		for (int i = 0; i < 4; i++) {
			// each joint of the tail comes round a little after the one before it
			this.spring(TAIL + i, Mth.clamp(-this.turns[i * 2 + 1] * 1.7F, -16.0F, 16.0F), 0.18F, 0.55F);
		}
		this.plumes(in);
		if (!this.known) {
			// first seen as it is, not going over into it
			this.known = true;
			this.now[SIT] = in.asleep ? 1.0F : 0.0F;
			this.now[LAID] = this.now[SIT];
			this.now[FALLEN] = in.downed ? 1.0F : 0.0F;
			this.now[RIDDEN] = in.ridden ? 1.0F : 0.0F;
			this.now[REST] = in.resting ? 1.0F : 0.0F;
			System.arraycopy(this.now, 0, this.was, 0, ALL);
		}
	}

	private void lids(final Sense in) {
		if (in.asleep || in.downed) {
			this.now[BLINK] = this.now[SIT] > 0.8F || in.downed ? 1.0F : 0.0F;
			return;
		}
		if (--this.blink <= 0) {
			this.blink = 50 + this.random.nextInt(110);
		}
		this.now[BLINK] = this.blink <= 3 ? 1.0F : 0.0F;
	}

	/** The two long plumes: each joint swings to where the air about it and its own weight would have it, the outer ones later. */
	private void plumes(final Sense in) {
		float back = in.windBack + in.ahead;
		float left = in.windLeft + in.turn * 0.006F;
		float up = -in.rise * 0.9F;
		float blows = Mth.sqrt(back * back + left * left + up * up);
		for (int side = 0; side < 2; side++) {
			for (int i = 0; i < JOINTS; i++) {
				float z = back + KEEPS[i];
				float x = left + (side == 0 ? -0.012F : 0.012F);
				float y = up - HANGS * (0.6F + 0.12F * i) * (1.0F - 0.95F * this.now[SIT]);
				float flat = Mth.sqrt(x * x + z * z);
				// lying on the ground they hardly stir
				float stirs = 1.0F - 0.8F * Math.max(this.now[SIT], this.now[FALLEN]);
				float flutter = (0.05F + Math.min(0.2F, blows * 0.42F)) * (0.35F + 0.2F * i)
					* Mth.sin(this.now[AGE] * (0.2F + Math.min(0.75F, blows * 1.5F)) - i * 0.95F + side * 1.7F);
				float wave = 0.7F * (0.05F + Math.min(0.2F, blows * 0.42F)) * (0.3F + 0.2F * i)
					* Mth.sin(this.now[AGE] * (0.13F + Math.min(0.5F, blows)) - i * 0.8F + side * 2.6F);
				int u = UP + side * JOINTS + i;
				int r = ROUND + side * JOINTS + i;
				float stiff = 0.2F - 0.022F * i;
				this.spring(u, Mth.clamp((float) Math.atan2(y, flat), -1.25F, 1.25F) + flutter * stirs, stiff, 0.6F);
				this.spring(r, Mth.clamp((float) Math.atan2(x, z), -FURTHEST, FURTHEST) + wave * stirs, stiff, 0.6F);
			}
		}
	}

	/** How much it is running rather than walking, and how much it is flat out, going this fast. */
	static float run(final float pace) {
		return smooth(0.13F, 0.3F, Math.abs(pace));
	}

	static float fast(final float pace) {
		return smooth(0.45F, 0.72F, Math.abs(pace));
	}

	/** How far its foot goes back under it while it is on the ground, and how much of its stride that is. */
	static float sweep(final float pace) {
		return Mth.lerp(fast(pace), Mth.lerp(run(pace), 14.0F, 25.0F), 32.0F);
	}

	static float duty(final float pace) {
		return Mth.lerp(fast(pace), Mth.lerp(run(pace), 0.62F, 0.4F), 0.31F);
	}

	private static float stride(final float pace) {
		return sweep(pace) / duty(pace);
	}

	static float smooth(final float from, final float to, final float t) {
		float part = Mth.clamp((t - from) / (to - from), 0.0F, 1.0F);
		return part * part * (3.0F - 2.0F * part);
	}
}
