package life.shizune.mistinn.hunt;

import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A great beast's way to somewhere it may not be able to get to. A search that finds nothing is the longest there is, and
 * for a body this size takes up to two ticks' time; from the same place to the same goal it finds nothing again, so it
 * is not made again until one of them has moved.
 */
final class BeastWay {
	/** How far either has to have moved, in blocks. */
	private static final double MOVED = 2.0;

	/** Where the last search that led nowhere was made from, and where it was to go. */
	private @Nullable Vec3 from;
	private Vec3 goal = Vec3.ZERO;

	/** Walks there as far as a path goes, unless that is known to be nowhere. */
	void toward(final GreatBeast beast, final Vec3 to, final double pace) {
		Vec3 here = beast.position();
		if (this.from != null && this.from.closerThan(here, MOVED) && this.goal.closerThan(to, MOVED)) {
			return;
		}
		PathNavigation legs = beast.getNavigation();
		legs.moveTo(to.x, to.y, to.z, pace);
		Path way = legs.getPath();
		// the places on a path are counted by the block its body begins at, half its width from where it is said to stand
		boolean nowhere = way == null || way.getEndNode() == null
			|| !way.canReach() && way.getEndNode().distanceTo(beast.blockPosition()) < MOVED + beast.getBbWidth() * 0.5;
		this.from = nowhere ? here : null;
		this.goal = to;
	}
}
