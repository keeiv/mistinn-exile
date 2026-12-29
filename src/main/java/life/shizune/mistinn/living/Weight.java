package life.shizune.mistinn.living;

/**
 * One measure of a body that has weight behind it: it is drawn toward where it should be, but gathers way and must lose it
 * again. {@code pace} is how many times a second it would swing if nothing slowed it, {@code calm} how much does (1 for
 * coming to rest without swinging past).
 */
public final class Weight {
	private final float pace;
	private final float calm;
	public float at;
	public float going;

	public Weight(final float hertz, final float calm) {
		this.pace = hertz * 2.0F * (float) Math.PI;
		this.calm = calm;
	}

	/** Puts it at rest at a place. */
	public void put(final float at) {
		this.at = at;
		this.going = 0.0F;
	}

	/** Moves it on, and gives where it has come to. */
	public float toward(final float want, final float time) {
		// the implicit step: it cannot run away however long the time or stiff the pull
		float pull = this.pace * this.pace * time;
		float slow = 2.0F * this.calm * this.pace;
		this.going = (this.going + pull * (want - this.at)) / (1.0F + time * slow + time * pull);
		this.at += this.going * time;
		return this.at;
	}

	/** A knock: it is set going this much faster. */
	public void knock(final float by) {
		this.going += by;
	}
}
