package life.shizune.mistinn.dragon;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * What the white dragon goes through before a fight and after one, tick by tick. Whoever looks on sees these through the
 * scenes made for them, which are cut to the same ticks.
 */
final class DragonStagings {
	private DragonStagings() {
	}

	/** The whole of its opening. */
	static DragonScene opening() {
		return DragonStagings::brief;
	}

	/** Its opening for one who has seen it: it is there, it rises, it tells them so. */
	static void brief(final ServerLevel level, final WhiteDragon dragon, final int tick) {
		if (tick == 40) {
			dragon.light(DragonPhase.WHITE.lamps);
		} else if (tick == 80) {
			dragon.perform(DragonMove.ROAR);
		}
	}

	/** It stands and waits for the hunter to make the first move. */
	static void ready(final ServerLevel level, final WhiteDragon dragon, final int tick) {
		if (tick == 0 && dragon.doing() != DragonMove.NONE) {
			dragon.perform(DragonMove.NONE);
		}
		Player near = nearest(level, dragon);
		if (near != null) {
			dragon.lookAt(near);
			dragon.walks(0.0F, DragonSteps.yaw(dragon.position(), near.position()), true);
		}
	}

	/** It has done with the hunter: it looks at them a while, and goes. */
	static void leaves(final ServerLevel level, final WhiteDragon dragon, final int tick) {
		if (dragon.doing() != DragonMove.NONE) {
			return;
		}
		if (dragon.aloft()) {
			dragon.perform(DragonMove.LAND);
			return;
		}
		Player near = nearest(level, dragon);
		Vec3 away = near == null ? dragon.getLookAngle() : dragon.position().subtract(near.position());
		dragon.walks(tick < 120 ? 0.0F : 2.4F, tick < 120 && near != null ? DragonSteps.yaw(dragon.position(), near.position()) : DragonSteps.yaw(Vec3.ZERO, away), false);
	}

	private static @Nullable Player nearest(final ServerLevel level, final WhiteDragon dragon) {
		return level.getNearestPlayer(dragon, 120.0);
	}
}
