package life.shizune.mistinn.hunt;

import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.phys.Vec3;

/**
 * A great beast with nobody to fight takes a few steps one way or another, to ground it can stand on. The way there is
 * looked for close by only: a point picked at its own height lay inside a hill as often as not, and a body this size
 * went through everywhere it could get to before giving that up, most of a tick each time.
 */
final class Stroll {
	private static final double PACE = 0.6;
	/** How much of a whole search a few steps are worth. */
	private static final float SHORT = 0.1F;

	private Stroll() {
	}

	/** Now and then, and then no further than this many blocks; most of the time it stays where it is. */
	static void now(final GreatBeast beast, final int far) {
		if (beast.tickCount % 120 != 0 || beast.getRandom().nextInt(3) != 0) {
			return;
		}
		Vec3 to = LandRandomPos.getPos(beast, far, 4);
		if (to != null) {
			go(beast, to);
		}
	}

	/** Sets off for a place near by, if there is a short way. */
	static boolean go(final GreatBeast beast, final Vec3 to) {
		PathNavigation legs = beast.getNavigation();
		legs.setMaxVisitedNodesMultiplier(SHORT);
		boolean off = legs.moveTo(to.x, to.y, to.z, PACE);
		legs.resetMaxVisitedNodesMultiplier();
		return off;
	}
}
