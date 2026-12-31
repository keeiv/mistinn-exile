package life.shizune.mistinn.dawn;

import net.minecraft.util.Mth;

/**
 * 煌: the light it has gathered, which is seen in the seams of its plate, a reach of its body for each. It comes of going fast
 * and of blows that land, and never of standing still. With all six lit it can burn, and then it is spent whether it does
 * anything with it or not.
 */
final class DawnEmbers {
	/** How many there are to light. */
	static final int ALL = 6;
	/** The most it holds once a horn has gone, with the ring no longer to be closed. */
	private static final float UNRINGED = 4.0F;
	/** From how fast it is going it gathers, in metres a second, and over how many metres it gathers one. */
	private static final double QUICK = 4.5;
	private static final double METRES = 20.0;
	/** What a blow of its that lands is worth to it, and what is lost of it in a tick as it burns. */
	private static final float LANDS = 0.6F;
	private static final float BURNS_AWAY = 0.011F;
	/** How finely it is told to whoever is looking on. */
	private static final int FINE = 8;

	private final Dawnmane dawn;
	private float held = 1.0F;
	private boolean burning;

	DawnEmbers(final Dawnmane dawn) {
		this.dawn = dawn;
	}

	float held() {
		return this.held;
	}

	/** Whether it is alight, with the ring over its head closed. */
	boolean burning() {
		return this.burning;
	}

	private float most() {
		return this.ringed() ? ALL : UNRINGED;
	}

	/** Whether both its horns are whole. */
	boolean ringed() {
		return !this.dawn.broken(DawnPart.HORN_LEFT) && !this.dawn.broken(DawnPart.HORN_RIGHT);
	}

	/** Whether there is as much as it takes to burn. */
	boolean full() {
		return !this.burning && this.held >= ALL - 0.01F;
	}

	/** Once a tick, with how far it has gone in that, in its own metres. */
	void tick(final double went) {
		if (this.burning) {
			this.held -= BURNS_AWAY;
			if (this.held <= 0.0F || !this.ringed()) {
				this.burning = false;
			}
		} else if (went * 20.0 > QUICK) {
			this.held += (float) (went / METRES);
		}
		this.held = Math.clamp(this.held, 0.0F, this.most());
	}

	void landed() {
		this.held = Math.min(this.most(), this.held + LANDS);
	}

	boolean has(final float much) {
		return this.held >= much;
	}

	void spend(final float much) {
		this.held = Math.max(0.0F, this.held - much);
		this.burning &= this.held > 0.0F;
	}

	void ignite() {
		this.burning = this.ringed();
		this.held = this.burning ? ALL : this.held;
	}

	/** All of it is gone. */
	void gutter() {
		this.held = 0.0F;
		this.burning = false;
	}

	/** How it stands, in seven bits: how much there is, and whether it burns. */
	int told() {
		return Mth.floor(this.held * FINE + 0.5F) | (this.burning ? 64 : 0);
	}

	static float held(final int told) {
		return (told & 63) / (float) FINE;
	}

	static boolean burning(final int told) {
		return (told & 64) != 0;
	}
}
