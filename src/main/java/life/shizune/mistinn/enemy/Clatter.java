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
 *
 * <p>So is a door, a gate, a hatch or the lid of a chest: eased open by one who crouches it hardly is, thrown open at a
 * run it carries furthest. One that opens by itself, by a lever or a wire, gives nobody away.
 */
public final class Clatter {
	/** A fall shorter than this, in blocks, is no more than a step down. */
	public static final double FALL = 3.0;
	/** However long the fall, the landing is heard from at most this many times as far as the shortest that counts. */
	public static final double HARDEST = 2.5;

	/** How much further a door is heard thrown open at a run, and how much less far a lid than a door. */
	public static final double THROWN_OPEN = 1.75;
	public static final double LID = 0.6;

	private Clatter() {
	}

	/** Something stirred in the world. */
	public static void stirred(final Holder<GameEvent> event, final GameEvent.Context context) {
		if (!(context.sourceEntity() instanceof ServerPlayer hunter)) {
			return;
		}
		if (event.is(GameEvent.HIT_GROUND.key())) {
			landed(hunter);
		} else if (event.is(GameEvent.BLOCK_OPEN.key()) || event.is(GameEvent.BLOCK_CLOSE.key())) {
			NoiseService.emit(hunter, Noise.DOOR, hunter.isSprinting() ? THROWN_OPEN : 1.0);
		} else if (event.is(GameEvent.CONTAINER_OPEN.key())) {
			NoiseService.emit(hunter, Noise.DOOR, LID);
		}
	}

	private static void landed(final ServerPlayer hunter) {
		if (hunter.fallDistance >= FALL) {
			NoiseService.emit(hunter, Noise.LANDING, Math.min(HARDEST, hunter.fallDistance / FALL));
		}
	}
}
