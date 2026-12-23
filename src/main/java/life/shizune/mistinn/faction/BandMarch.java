package life.shizune.mistinn.faction;

import java.util.Comparator;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** How a band ({@link Band}) gets about: where it is bound, the way there, and what standing on a square does for it. */
final class BandMarch {
	/** Ticks on ground that is not theirs before it counts for something. */
	private static final int STAYS = 1200;
	/** How far off a band knows of another. */
	private static final double KNOWS = 72.0;
	/** Ticks between two looks at where the hunter they came to see has got to, and how long they go after one. */
	private static final int FOLLOWS = 200;
	private static final int FOLLOWED = 1800;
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
		if (band.toward != null && band.about % FOLLOWS == 0) {
			follow(level, band);
		}
		if (!band.leaving && band.post == null && meets(level, band, leader)) {
			return;
		}
		RandomSource random = level.getRandom();
		if (leader.distanceToSqr(Vec3.atCenterOf(band.bound)) < 64.0 || random.nextInt(45) == 0) {
			BlockPos next = band.leaving ? away(level, leader) : band.post != null ? band.post.somewhere(level)
				: BandGround.ground(level, leader.getBlockX() + random.nextInt(81) - 40, leader.getBlockZ() + random.nextInt(81) - 40);
			if (next != null && !BandGround.keepsOff(level, next, band.faction)) {
				band.bound = next;
			}
		}
	}

	/** A band that knows of one it has a quarrel with goes for it, or, with less than half its number, the other way. Whether it does either. */
	private static boolean meets(final ServerLevel level, final Band band, final Mob leader) {
		Band other = Bands.near(leader.position(), KNOWS).stream().filter(near -> near.stands() && !near.leaving && near.faction.hostile(band.faction))
			.min(Comparator.comparingDouble(near -> near.people.getFirst().distanceToSqr(leader))).orElse(null);
		if (other == null) {
			return false;
		}
		Mob theirs = other.people.getFirst();
		if (band.people.size() * 2 < other.people.size()) {
			band.leaving = true;
			band.bound = away(level, leader);
			return true;
		}
		if (BandGround.keepsOff(level, theirs.blockPosition(), band.faction)) {
			return false;
		}
		band.bound = theirs.blockPosition();
		return true;
	}

	/** A hunter who walks on is walked after, for a while; one who has gone home, or in among people they would fight, is let go. */
	private static void follow(final ServerLevel level, final Band band) {
		if (!(level.getPlayerByUUID(band.toward) instanceof ServerPlayer hunter) || band.about >= FOLLOWED) {
			band.toward = null;
			return;
		}
		BlockPos by = BandGround.spot(level, hunter, 0.0, 10.0, null, band.faction);
		if (by != null) {
			band.bound = by;
		}
	}

	/** Ground further from the nearest hunter than this one stands, or failing that where they stand. */
	static BlockPos away(final ServerLevel level, final Mob mob) {
		Player hunter = level.getNearestPlayer(mob, -1.0);
		if (hunter == null) {
			return mob.blockPosition();
		}
		double from = Math.atan2(mob.getZ() - hunter.getZ(), mob.getX() - hunter.getX());
		for (int turn : ROUND) {
			double angle = from + Math.toRadians(turn);
			BlockPos next = BandGround.ground(level, Mth.floor(mob.getX() + Math.cos(angle) * 40.0), Mth.floor(mob.getZ() + Math.sin(angle) * 40.0));
			if (next != null && !BandGround.keepsOff(level, next, Faction.of(mob))) {
				return next;
			}
		}
		return mob.blockPosition();
	}

	/**
	 * A band that gets no nearer to where it is bound, with nobody to fight, cannot reach it (water in the way, or a cliff):
	 * it is bound for somewhere near that it can stand on instead, and a band fighting for a square for the ground it stands on.
	 */
	static void halted(final ServerLevel level, final Band band, final Mob leader) {
		// all of them together: the one in front waits for the rest, and is not halted by that
		Vec3 bound = Vec3.atCenterOf(band.bound);
		double off = band.people.stream().mapToDouble(mob -> Math.sqrt(mob.distanceToSqr(bound))).average().orElse(0.0);
		if (off < band.nearest - 1.5 || off < 8.0 || band.fighting()) {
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
