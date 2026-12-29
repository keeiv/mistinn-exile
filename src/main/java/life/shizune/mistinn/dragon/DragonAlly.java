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

	/** Somebody else has struck the dragon, or sent a lamp back to it. */
	default void along(final LivingEntity by) {
	}

	/** How much more of a blow stays in this quarter of the dragon for what they have done, 1 for no more than ever. */
	default float gathers(final DragonQuarter quarter) {
		return 1.0F;
	}

	/** A lamp has come to them: how they meet it. */
	Meets meets(GhostFire fire);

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
