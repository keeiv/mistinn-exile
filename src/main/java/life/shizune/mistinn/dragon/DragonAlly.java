package life.shizune.mistinn.dragon;

import life.shizune.mistinn.boss.PlayerAction;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;

/**
 * Somebody who has come with the hunter against the white dragon. It minds them as it minds the hunter, only less, and all
 * that it does to a hunter it does to them; what it has to be told of them is what shows.
 */
public interface DragonAlly {
	/** Whether they are on the ground: nothing more is done to them there. */
	boolean fallen();

	/** Whether they stand behind a guard. */
	boolean guards();

	/** What they are seen to be at, if it is more than walking and striking. */
	@Nullable PlayerAction seen();

	/** Whether they stand behind a guard for somebody else, and stop what is meant for them. */
	default boolean shields() {
		return false;
	}

	/** Somebody else has done this to the dragon. */
	default void along(final LivingEntity by, final Deed what) {
	}

	/** How much more of a blow stays in this quarter of the dragon for what they have done, 1 for no more than ever. */
	default float gathers(final DragonQuarter quarter) {
		return 1.0F;
	}

	/** This much breath is roared out of them. */
	default void winded(final float breath) {
	}

	/** A lamp has come to them: how they meet it. */
	Meets meets(GhostFire fire);

	/** What others can see a hunter do to the dragon. */
	enum Deed {
		/** A blow lands on it. */
		STRIKES,
		/** One of its lamps is struck back the way it came. */
		TURNS,
		/** And has come to it, and burst on it. */
		RETURNS,
		/** One that lay on the ground is put out. */
		PUTS_OUT,
		/** A blow of its own is met at the last moment. */
		MEETS
	}

	/** The ways to meet a lamp. */
	enum Meets {
		/** It bursts on them. */
		TAKES,
		/** They are not where it came, or it was never theirs to meet. */
		PAST,
		/** It is stopped, and drops in front of them. */
		STOPS,
		/** It goes back where it came from. */
		TURNS
	}
}
