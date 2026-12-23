package life.shizune.mistinn.faction;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/** How a band ({@link Band}) gets about: where it is bound, the way there, and what standing on a square does for it. */
final class BandMarch {
	/** Ticks on ground that is not theirs before it counts for something. */
	private static final int STAYS = 1200;
	/** Seconds without getting nearer before a band gives a place up for somewhere it can reach. */
	private static final int HALTED = 15;
	/** The ways round tried, in degrees off the straight line, when the straight line has nothing to stand on. */
	private static final int[] ROUND = {0, 35, -35, 70, -70, 105, -105};

	private BandMarch() {
	}

	/** Ground that is not theirs, stood on long enough, is theirs or nearer to it; and when they are where they were bound, somewhere else. */
	static void stay(final ServerLevel level, final Band band, final Mob leader) {
		int x = Hold.square(leader.getX());
		int z = Hold.square(leader.getZ());
		Hold here = Territory.all(level).get(Hold.key(x, z));
		band.stood = here == null || here.heldBy(band.faction) ? 0 : band.stood + 20;
		if (band.stood >= STAYS) {
			band.stood = 0;
			Territory.pressed(level, x, z, band.faction, 1);
		}
		RandomSource random = level.getRandom();
		if (leader.distanceToSqr(Vec3.atCenterOf(band.bound)) < 64.0 || random.nextInt(45) == 0) {
			BlockPos next = BandGround.ground(level, leader.getBlockX() + random.nextInt(81) - 40, leader.getBlockZ() + random.nextInt(81) - 40);
			if (next != null && !BandGround.keepsOff(level, next, band.faction)) {
				band.bound = next;
			}
		}
	}

	/**
	 * A band that gets no nearer to where it is bound, with nobody to fight, cannot reach it (water in the way, or a cliff):
	 * it is bound for somewhere near that it can stand on instead, and a band fighting for a square for the ground it stands on.
	 */
	static void halted(final ServerLevel level, final Band band, final Mob leader) {
		// all of them together: the one in front waits for the rest, and is not halted by that
		Vec3 bound = Vec3.atCenterOf(band.bound);
		double off = band.people.stream().mapToDouble(mob -> Math.sqrt(mob.distanceToSqr(bound))).average().orElse(0.0);
		if (off < band.nearest - 1.5 || off < 8.0 || band.people.stream().anyMatch(mob -> mob.getTarget() != null)) {
			band.nearest = Math.min(band.nearest, off);
			band.halted = 0;
			return;
		}
		if (++band.halted < HALTED) {
			return;
		}
		band.halted = 0;
		band.nearest = Double.MAX_VALUE;
		RandomSource random = level.getRandom();
		for (int i = 0; i < 8; i++) {
			BlockPos next = BandGround.ground(level, leader.getBlockX() + random.nextInt(49) - 24, leader.getBlockZ() + random.nextInt(49) - 24);
			if (next != null && Math.abs(next.getY() - leader.getBlockY()) < 8 && !BandGround.keepsOff(level, next, band.faction)) {
				band.bound = next;
				return;
			}
		}
		band.bound = leader.blockPosition();
	}

	/**
	 * A dozen blocks on toward the place, over the ground: straight if there is ground that way, else round by whichever side has;
	 * round a village too, for those who would fight its people.
	 */
	static void walk(final ServerLevel level, final Mob mob, final BlockPos bound, final Faction faction) {
		double dx = bound.getX() + 0.5 - mob.getX();
		double dz = bound.getZ() + 0.5 - mob.getZ();
		double far = Math.max(1.0, Math.hypot(dx, dz));
		double step = Math.min(far, 12.0);
		for (int turn : ROUND) {
			double angle = Math.toRadians(turn);
			double x = (dx * Math.cos(angle) - dz * Math.sin(angle)) / far * step;
			double z = (dx * Math.sin(angle) + dz * Math.cos(angle)) / far * step;
			BlockPos next = BandGround.ground(level, Mth.floor(mob.getX() + x), Mth.floor(mob.getZ() + z));
			if (next != null && Math.abs(next.getY() - mob.getBlockY()) < 12 && !BandGround.keepsOff(level, next, faction)) {
				mob.getNavigation().moveTo(next.getX() + 0.5, next.getY(), next.getZ() + 0.5, 0.95);
				return;
			}
		}
	}
}
