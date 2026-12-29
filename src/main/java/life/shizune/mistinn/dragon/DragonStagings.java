package life.shizune.mistinn.dragon;

import life.shizune.mistinn.duel.Duel;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/**
 * What the white dragon goes through before a fight and after one, tick by tick. Whoever looks on sees these through the
 * scenes made for them, which are cut to the same ticks.
 */
final class DragonStagings {
	/** The tick of the short opening on which its voice comes. */
	private static final int ROARS = 60;

	private DragonStagings() {
	}

	/** The whole of its opening. */
	static DragonScene opening() {
		return new DragonOpening();
	}

	/** Its opening for one who has seen it: it is there, it rises, it tells them so. */
	static void brief(final ServerLevel level, final WhiteDragon dragon, final int tick) {
		if (tick == 0) {
			dragon.perform(DragonMove.KINDLES);
		} else if (tick == ROARS) {
			dragon.perform(DragonMove.ROAR);
		}
		DragonOpening.flares(level, dragon, tick + 30);
		DragonOpening.carries(level, dragon, tick - ROARS - 30);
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

	/** It comes to the one who lies there, looks at them, does nothing to them, and goes. The lamps of the place go out after it. */
	static void lost(final ServerLevel level, final WhiteDragon dragon, final int tick) {
		if (tick < DragonHunt.PLACES) {
			dragon.walks(0.0F, dragon.getYRot(), false);
		} else if (tick == DragonHunt.PLACES) {
			stands(dragon, 0.0, -17.5, 0.0F);
		} else if (tick < DragonHunt.PLACES + 78) {
			dragon.walks(2.6F, 0.0F, false);
		} else if (tick == DragonHunt.PLACES + 78) {
			dragon.walks(0.0F, 0.0F, false);
			dragon.perform(DragonMove.PEERS);
		} else if (dragon.doing() == DragonMove.NONE) {
			dragon.walks(2.6F, 128.0F, true);
		}
	}

	/** Beaten, and up once more all the same: it is put where the end of it is seen from. */
	static void beaten(final WhiteDragon dragon) {
		stands(dragon, 0.0, DragonHunt.LAY, 0.0F);
	}

	/** Puts it down here, on its feet and still: this far to the east and the south of the middle of its ground. */
	private static void stands(final WhiteDragon dragon, final double east, final double south, final float yaw) {
		dragon.settle(Duel.WHITE_DRAGON.centre().add(east, 1.0, south), yaw);
		dragon.perform(DragonMove.NONE);
	}

	private static @Nullable Player nearest(final ServerLevel level, final WhiteDragon dragon) {
		return level.getNearestPlayer(dragon, 120.0);
	}
}
