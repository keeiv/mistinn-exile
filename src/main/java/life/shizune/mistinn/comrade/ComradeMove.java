package life.shizune.mistinn.comrade;

import java.util.List;
import org.jspecify.annotations.Nullable;

/**
 * What those who come along can do, each one a whole piece of choreography with its own clip, timed to the tick: when its
 * blows land and what they cover, when the body is thrown, from when the facing is set, from when they could already get
 * out of the way of something, and when nothing reaches them.
 */
public enum ComradeMove {
	// ── Getting out of the way ─────────────────────────────────────
	ROLL_LEFT(Kind.ROLL, "apostle/roll_left", null, 16, 0, 13, 22.0F, List.of(), List.of(new Impulse(1, 0.96, 0.0, 0.12)), 0, 11),
	ROLL_RIGHT(Kind.ROLL, "apostle/roll_right", null, 16, 0, 13, 22.0F, List.of(), List.of(new Impulse(1, 0.96, 0.0, 0.12)), 0, 11),
	GUARD(Kind.GUARD, "apostle/guard", null, 16, 16, 12, 10.0F, List.of(), List.of(), -1, -1),
	/** 見切り: back out of a blow by a hand's breadth, and forward again through the place it left. */
	FORESIGHT(Kind.ROLL, "apostle/foresight", ComradeArm.LONGSWORD, 32, 12, 24, 18.0F, List.of(new Hit(15, 4.0, 100.0F, 14.0F)),
		List.of(new Impulse(1, -0.75, 0.0, 0.06), new Impulse(12, 0.95, 0.0, 0.0)), 0, 10),
	// ── 太刀 ──────────────────────────────────────────────────────
	SWALLOW_CUT(Kind.BLOW, "apostle/swallow_cut", ComradeArm.LONGSWORD, 26, 5, 18, 12.0F, List.of(new Hit(8, 3.7, 110.0F, 8.0F), new Hit(14, 3.7, 110.0F, 10.0F)),
		List.of(new Impulse(6, 0.45, 0.0, 0.0)), -1, -1),
	FADE_CUT(Kind.BLOW, "apostle/fade_cut", ComradeArm.LONGSWORD, 24, 4, 16, 10.0F, List.of(new Hit(7, 3.8, 100.0F, 12.0F)), List.of(new Impulse(6, -0.85, 0.0, 0.06)), -1, -1),
	SPIRIT_STRING(Kind.BLOW, "apostle/spirit_string", ComradeArm.LONGSWORD, 60, 6, 44, 30.0F, List.of(new Hit(8, 3.7, 110.0F, 7.0F), new Hit(16, 3.7, 110.0F, 8.0F),
		new Hit(25, 3.8, 140.0F, 9.0F), new Hit(37, 4.4, 360.0F, 16.0F)),
		List.of(new Impulse(6, 0.42, 0.0, 0.0), new Impulse(14, 0.35, 0.0, 0.0), new Impulse(23, 0.45, 0.0, 0.0), new Impulse(34, 0.4, 0.0, 0.0)), -1, -1),
	HELM_FALL(Kind.BLOW, "apostle/helm_fall", ComradeArm.LONGSWORD, 62, 6, 50, 28.0F, List.of(new Hit(9, 4.2, 36.0F, 7.0F), new Hit(32, 3.7, 90.0F, 22.0F)),
		List.of(new Impulse(7, 0.5, 0.0, 0.0), new Impulse(15, 0.2, 0.0, 0.66)), -1, -1),
	// ── Tending themselves, and one another ───────────────────────
	INJECT(Kind.TEND, "apostle/inject", null, 32, 32, 0, 0.0F, List.of(), List.of(), -1, -1),
	SEW(Kind.TEND, "apostle/surgery", null, 60, 60, 0, 0.0F, List.of(), List.of(), -1, -1),
	WHET(Kind.TEND, "apostle/flick", null, 60, 60, 0, 0.0F, List.of(), List.of(), -1, -1),
	HELP(Kind.HELP, "apostle/surgery", null, 60, 0, 0, 0.0F, List.of(), List.of(), -1, -1),
	DOWN(Kind.DOWN, "apostle/surgery", null, 420, 0, 420, 0.0F, List.of(), List.of(), -1, -1),
	RISE(Kind.DOWN, "apostle/draw", null, 32, 32, 32, 0.0F, List.of(), List.of(), 0, 32);

	/** What sort of thing it is. */
	public enum Kind {
		ROLL, GUARD, BLOW, TEND, HELP, DOWN
	}

	/** A blow: when it lands, how far and how wide it reaches (in degrees, about the facing), and what it does. */
	public record Hit(int tick, double reach, float arc, float harm) {
	}

	/** The body thrown at a tick: forward, to the right and up, in blocks a tick; a roll's forward is the way it goes. */
	public record Impulse(int tick, double forward, double side, double up) {
	}

	private static final ComradeMove[] ALL = values();
	/** What a push along the ground comes to in the end, for each block a tick of it: the ground takes nearly half of it every tick. */
	static final double SLIDES = 2.2;
	public final Kind kind;
	public final String clip;
	/** What it is done with; null for whatever is in hand. */
	public final @Nullable ComradeArm arm;
	public final int length;
	/** Until this tick they turn after what they are at; from the other they could already be off again. */
	public final int lock;
	public final int free;
	/** What it takes of their breath. */
	public final float price;
	public final List<Hit> hits;
	public final List<Impulse> impulses;
	private final int from;
	private final int to;

	ComradeMove(final Kind kind, final String clip, final @Nullable ComradeArm arm, final int length, final int lock, final int free, final float price, final List<Hit> hits,
		final List<Impulse> impulses, final int from, final int to) {
		this.kind = kind;
		this.clip = clip;
		this.arm = arm;
		this.length = length;
		this.lock = lock;
		this.free = free;
		this.price = price;
		this.hits = hits;
		this.impulses = impulses;
		this.from = from;
		this.to = to;
	}

	/** Whether it goes to the side they turn to it. */
	boolean aside() {
		return this == ROLL_LEFT || this == ROLL_RIGHT;
	}

	/** Whether nothing reaches them at this tick of it. */
	public boolean immune(final int tick) {
		return tick >= this.from && tick < this.to;
	}

	/** How far on it has carried them along the ground by this tick, forward and to the right. */
	double[] carried(final float tick) {
		double ahead = 0.0;
		double aside = 0.0;
		for (Impulse each : this.impulses) {
			if (tick > each.tick) {
				double share = 1.0 - Math.pow(1.0 - 1.0 / SLIDES, tick - each.tick);
				ahead += each.forward * SLIDES * share;
				aside += each.side * SLIDES * share;
			}
		}
		return new double[] {ahead, aside};
	}

	/** All that its blows would do if every one of them landed. */
	float harm() {
		float sum = 0.0F;
		for (Hit each : this.hits) {
			sum += each.harm;
		}
		return sum;
	}

	public static @Nullable ComradeMove of(final int told) {
		return told <= 0 || told > ALL.length ? null : ALL[told - 1];
	}
}
