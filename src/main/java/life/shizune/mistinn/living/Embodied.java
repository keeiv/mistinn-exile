package life.shizune.mistinn.living;

import org.jspecify.annotations.Nullable;

/** A creature drawn as one hide over living bones, rather than as boxes. */
public interface Embodied {
	/** How many bones its hide follows. */
	int boneCount();

	/**
	 * Where every bone is at this moment, twelve numbers each: a three by four matrix by rows, from where the bone lay at
	 * rest to where it is now, in blocks from the creature's own feet with the axes of the world.
	 */
	void bones(float partial, float[] into);

	/** The name of its hide. */
	String hide();

	/** The picture on its hide just now: the hide's own name, unless it has changed its colours. */
	default String paint() {
		return this.hide();
	}

	/** The picture of what shines on it of itself; null for nothing. */
	default @Nullable String glow() {
		return null;
	}

	/** How brightly each of its lamps burns, 0 to 1, by the numbers the hide's faces have for them. */
	default void lamps(final float partial, final float[] into) {
	}

	/** How far from its feet any of it may be, in blocks, and how broad the shadow under it is. */
	default float reach() {
		return 9.0F;
	}

	default float shade() {
		return 2.7F;
	}

	/** Whether it is in no world, and only drawn on a page: it is lit there from the front, wherever it says it is. */
	default boolean pictured() {
		return false;
	}

	/** Which groups of faces are still on it, a bit each. */
	long groups();
}
