package life.shizune.mistinn.enemy;

import life.shizune.mistinn.enemy.NoiseService.Noise;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.gameevent.GameEvent;

/**
 * 碰響: the noises that come of what a hunter does to the world rather than of a move of theirs, taken from the game's
 * own account of what stirs in it, so that one is made only when the thing has truly happened.
 *
 * <p>Coming down from a height is heard, and from further the higher it was; crouched, it is taken in the knees and
 * heard from half as far, and what is landed on tells as it does for a step ({@link Cover#ground}).
 */
public final class Clatter {
	/** A fall shorter than this, in blocks, is no more than a step down. */
	public static final double FALL = 3.0;
	/** However long the fall, the landing is heard from at most this many times as far as the shortest that counts. */
	public static final double HARDEST = 2.5;

	private Clatter() {
	}

	/** Something stirred in the world. */
	public static void stirred(final Holder<GameEvent> event, final GameEvent.Context context) {
		if (context.sourceEntity() instanceof ServerPlayer hunter && event.is(GameEvent.HIT_GROUND.key())) {
			landed(hunter);
		}
	}

	private static void landed(final ServerPlayer hunter) {
		if (hunter.fallDistance >= FALL) {
			NoiseService.emit(hunter, Noise.LANDING, Math.min(HARDEST, hunter.fallDistance / FALL));
		}
	}
}
