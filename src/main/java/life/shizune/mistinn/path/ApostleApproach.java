package life.shizune.mistinn.path;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The ground 3412 is willing to cross. A wind-up the hunter drew out for nothing loses its appeal for a while.
 * Before trying again, the far edge of its reach is checked against the hunter's movement and the floor ahead.
 */
final class ApostleApproach {
	private static final int RETRY = 24;
	private static final int EXTRA_WAIT = 12;
	private static final int MOST_FAILURES = 4;
	private static final double MARGIN = 0.35;
	private static final double SAMPLE = 0.5;
	private static final double LEAP_RISE = 1.4;
	private final RustApostle self;
	private final long[] since = new long[ApostleMove.values().length];
	private final int[] misses = new int[ApostleMove.values().length];

	ApostleApproach(final RustApostle self) {
		this.self = self;
	}

	static boolean crosses(final ApostleMove move) {
		return move == ApostleMove.LEAP_CLEAVE || move == ApostleMove.SPEAR_LUNGE;
	}

	void refused(final ApostleMove move) {
		int index = move.ordinal();
		long now = this.self.level().getGameTime();
		this.misses[index] = now - this.since[index] > 180 ? 1 : Math.min(MOST_FAILURES, this.misses[index] + 1);
		this.since[index] = now;
	}

	void committed(final ApostleMove move) {
		this.misses[move.ordinal()] = 0;
	}

	/** Time to begin, with room left for the hunter's movement before the move leaves the ground. */
	boolean willing(final ApostleMove move, final Vec3 gap, final double closing, final int delay) {
		int index = move.ordinal();
		int failures = this.misses[index];
		if (failures > 0 && this.self.level().getGameTime() - this.since[index] < RETRY + (failures - 1) * EXTRA_WAIT) {
			return false;
		}
		Vec3 flat = gap.multiply(1.0, 0.0, 1.0);
		Vec3 forward = flat.normalize();
		double distance = flat.length();
		double rate = Math.clamp(closing, -0.35, 0.35);
		double later = distance - rate * delay;
		return this.self.onGround() && this.self.flesh.hurt().allows(move) && ApostleChoice.reaches(move, distance, gap.y)
			&& ApostleChoice.reaches(move, later - MARGIN, gap.y) && ApostleChoice.reaches(move, later + MARGIN, gap.y)
			&& this.crossing(move, gap, forward, ApostleActs.leapTravel(gap, forward.scale(-rate), forward));
	}

	/** Room for the real path. A lunge needs ground along the way, a leap needs room for its arc and a landing. */
	boolean crossing(final ApostleMove move, final Vec3 gap, final Vec3 forward, final double leapTravel) {
		Vec3 flat = gap.multiply(1.0, 0.0, 1.0);
		if (flat.normalize().dot(forward) < 0.85 || !ApostleChoice.reaches(move, flat.length(), gap.y)) {
			return false;
		}
		boolean leap = move == ApostleMove.LEAP_CLEAVE;
		double travel = leap ? leapTravel : Math.clamp(flat.length() - 2.0, 0.5, ApostleChoice.LUNGE_FAR - 2.0);
		if (travel < SAMPLE) {
			return false;
		}
		int steps = (int) Math.ceil(travel / SAMPLE);
		for (int i = 1; i <= steps; i++) {
			double part = i / (double) steps;
			double height = leap ? gap.y * part + LEAP_RISE * 4.0 * part * (1.0 - part) : 0.0;
			if (!this.passable(forward.scale(travel * part).add(0.0, height, 0.0), !leap || i == steps)) {
				return false;
			}
		}
		return true;
	}

	/** A few steps taken quickly along safe ground, or room for a short blow with a step behind it. */
	boolean feet(final Vec3 gap, final double distance) {
		Vec3 way = gap.multiply(1.0, 0.0, 1.0).normalize();
		for (double step = SAMPLE; step <= distance; step += SAMPLE) {
			if (!this.passable(way.scale(step), true)) {
				return false;
			}
		}
		return true;
	}

	private boolean passable(final Vec3 offset, final boolean needsFloor) {
		AABB body = this.self.getBoundingBox().deflate(0.06).move(offset);
		if (!this.self.level().noCollision(this.self, body)) {
			return false;
		}
		if (!needsFloor) {
			return true;
		}
		BlockPos feet = BlockPos.containing(this.self.position().add(offset));
		var at = this.self.level().getBlockState(feet);
		var under = this.self.level().getBlockState(feet.below());
		return at.getFluidState().isEmpty() && !at.is(BlockTags.FIRE) && !at.is(Blocks.POWDER_SNOW)
			&& !under.is(Blocks.MAGMA_BLOCK) && !under.is(Blocks.CACTUS)
			&& this.self.level().getBlockCollisions(this.self, body.move(0.0, -0.75, 0.0)).iterator().hasNext();
	}
}
