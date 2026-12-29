package life.shizune.mistinn.dragon;

import java.util.List;
import net.minecraft.world.phys.Vec3;

/**
 * The ground it is met on, as far as it has to know it: the middle, how far out its own feet go and how far out the ground
 * does, and the pillars that stand about on it.
 */
public record DragonField(Vec3 middle, double keeps, double reach, List<Vec3> pillars) {
	/** Nowhere in particular: open ground about the place it stands. */
	static DragonField open(final Vec3 middle) {
		return new DragonField(middle, 28.0, 38.0, List.of());
	}

	/** How far a place is from the edge its own feet keep within; less than nothing outside of it. */
	double room(final Vec3 at) {
		return this.keeps - at.subtract(this.middle).horizontalDistance();
	}

	/** How far somebody standing here is from the wall. */
	double wall(final Vec3 at) {
		return this.reach - at.subtract(this.middle).horizontalDistance();
	}
}
