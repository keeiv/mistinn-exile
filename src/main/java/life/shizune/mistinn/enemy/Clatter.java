package life.shizune.mistinn.enemy;

import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.enemy.NoiseService.Noise;
import life.shizune.mistinn.tool.ThrownTool;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.throwableitemprojectile.AbstractThrownPotion;
import net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;

/**
 * 碰響: the noises that come of what a hunter does to the world rather than of a move of theirs, taken from the game's
 * own account of what stirs in it, so that one is made only when the thing has truly happened.
 *
 * <p>Coming down from a height is heard, and from further the higher it was; crouched, it is taken in the knees and
 * heard from half as far, and what is landed on tells as it does for a step ({@link Cover#ground}).
 *
 * <p>So is a door, a gate, a hatch or the lid of a chest: eased open by one who crouches it hardly is, thrown open at a
 * run it carries furthest. One that opens by itself, by a lever or a wire, gives nobody away.
 *
 * <p>An arrow, an egg or a bottle of a hunter's is heard where it comes down, not where it came from, so a shot past a
 * creature turns it the other way. It is a small sound beside a lure's or a chime arrow's, and only for one that has
 * nobody to chase.
 */
public final class Clatter {
	/** A fall shorter than this, in blocks, is no more than a step down. */
	public static final double FALL = 3.0;
	/** However long the fall, the landing is heard from at most this many times as far as the shortest that counts. */
	public static final double HARDEST = 2.5;

	/** How much further a door is heard thrown open at a run, and how much less far a lid than a door. */
	public static final double THROWN_OPEN = 1.75;
	public static final double LID = 0.6;

	/** How far off an arrow is heard striking a block, a bottle breaking and a snowball. */
	public static final double STRIKE = 7.0;
	public static final double SHATTER = 12.0;
	public static final double PAT = 4.0;

	private Clatter() {
	}

	/** Something stirred in the world. */
	public static void stirred(final ServerLevel level, final Holder<GameEvent> event, final Vec3 at, final GameEvent.Context context) {
		if (event.is(GameEvent.PROJECTILE_LAND.key())) {
			if (context.affectedState() != null && context.sourceEntity() instanceof Projectile shot && shot.getOwner() instanceof ServerPlayer hunter
				&& BodyService.applies(hunter)) {
				NoiseService.hear(level, at, strikes(shot) * Cover.ground(context.affectedState()) * Cover.rain(level, BlockPos.containing(at).above()));
			}
			return;
		}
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

	/** How far off this thing is heard coming down; none for what makes a noise of its own, or has none. */
	private static double strikes(final Projectile shot) {
		return switch (shot) {
			case ThrownTool own -> 0.0;
			case Snowball soft -> PAT;
			case AbstractThrownPotion glass -> SHATTER;
			case AbstractArrow arrow -> STRIKE;
			case ThrowableItemProjectile thrown -> STRIKE;
			default -> 0.0;
		};
	}

	private static void landed(final ServerPlayer hunter) {
		if (hunter.fallDistance >= FALL) {
			NoiseService.emit(hunter, Noise.LANDING, Math.min(HARDEST, hunter.fallDistance / FALL));
		}
	}
}
