package life.shizune.mistinn.wits;

import java.util.HashMap;
import java.util.Map;
import life.shizune.mistinn.living.LivingBeast;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The lie of the land about it, as it goes by it: how high the ground is here and there, where somebody can walk, and where
 * something of its own breadth can. It is no arena that it fights in, and what it does has to have room.
 */
public final class Lie {
	/** How long it goes by what it has seen of a place, in ticks. */
	private static final int KEEPS = 60;
	private static final int UP = 9;
	private static final int DOWN = 14;
	/** What a hunter steps up, and how far they drop without a thought. */
	private static final double STEPS_UP = 1.3;
	private static final double DROPS = 7.0;
	/** What it goes up and down itself in a pace of its own, and half its breadth. */
	private static final double CLIMBS = 2.2;
	private static final double FALLS = 6.0;
	private static final double WIDE = 2.4;

	private final LivingBeast beast;
	private final Map<Long, Float> tops = new HashMap<>();
	private int since;
	/** How high up in the water it stands: without end, on the top of it, and if less than anything, on the bed. */
	private float floor = Float.POSITIVE_INFINITY;

	public Lie(final LivingBeast beast) {
		this.beast = beast;
	}

	/** How high the ground or the water is at a place, looked for about this height; not a number where there is none to stand on. */
	public float top(final double x, final double z, final double about) {
		if (this.beast.tickCount - this.since > KEEPS) {
			this.since = this.beast.tickCount;
			this.tops.clear();
		}
		int bx = (int) Math.floor(x);
		int bz = (int) Math.floor(z);
		int by = (int) Math.floor(about);
		return this.tops.computeIfAbsent(BlockPos.asLong(bx, by >> 2, bz), key -> look(this.beast.level(), bx, bz, (by >> 2 << 2) + 2, this.floor));
	}

	/** It goes about at this height in the water from now on: on the top of it if that is without end, and on the bed if it is less than anything. */
	public void stands(final float height) {
		this.floor = height;
		this.tops.clear();
	}

	private static float look(final Level level, final int x, final int z, final int about, final float floor) {
		BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos(x, about + UP, z);
		if (!level.isLoaded(at)) {
			return Float.NaN;
		}
		float best = Float.NaN;
		boolean open = false;
		boolean within = floor != Float.POSITIVE_INFINITY;
		for (int y = about + UP; y >= about - DOWN; y--) {
			at.setY(y);
			BlockState state = level.getBlockState(at);
			VoxelShape shape = state.is(BlockTags.LEAVES) ? Shapes.empty() : state.getCollisionShape(level, at);
			if (shape.isEmpty()) {
				if (state.getFluidState().is(FluidTags.LAVA)) {
					return Float.NaN;
				}
				boolean water = state.getFluidState().is(FluidTags.WATER);
				open = within || !water;
				if (water && (within ? y == Mth.floor(floor) : Float.isNaN(best))) {
					// it is as much at home in the water as on it, and a hunter can swim
					best = within ? floor : y + 0.9F;
				}
				continue;
			}
			float top = (float) (y + shape.max(Direction.Axis.Y));
			// of all it could stand on there, what is nearest to the height asked after
			if (open && (Float.isNaN(best) || Math.abs(top - about) < Math.abs(best - about))) {
				best = top;
			}
			open = false;
		}
		return best;
	}

	/** Whether a hunter can get from here to there on their own feet, straight across. */
	public boolean walks(final Vec3 from, final Vec3 to) {
		return this.goes(from, to, STEPS_UP, DROPS, 0.0);
	}

	/** Whether it can itself, with its shoulders. */
	public boolean bears(final Vec3 from, final Vec3 to) {
		return this.goes(from, to, CLIMBS, FALLS, WIDE);
	}

	/** Whether it could come down here: there is ground, no steeper than it can stand on. */
	public boolean lands(final Vec3 at) {
		float middle = this.top(at.x, at.z, at.y);
		if (Float.isNaN(middle)) {
			return false;
		}
		for (int i = 0; i < 8; i++) {
			double turn = i * Math.PI / 4.0;
			float side = this.top(at.x + Math.cos(turn) * 3.0, at.z + Math.sin(turn) * 3.0, middle);
			if (Float.isNaN(side) || Math.abs(side - middle) > 3.5F) {
				return false;
			}
		}
		return true;
	}

	private boolean goes(final Vec3 from, final Vec3 to, final double up, final double down, final double wide) {
		Vec3 way = to.subtract(from).multiply(1.0, 0.0, 1.0);
		double far = way.length();
		if (far < 0.6) {
			return true;
		}
		Vec3 ahead = way.scale(1.0 / far);
		int steps = Math.max(1, (int) Math.ceil(far / 1.2));
		double y = from.y;
		for (int i = 1; i <= steps; i++) {
			Vec3 here = from.add(ahead.scale(far * i / steps));
			float top = this.top(here.x, here.z, y);
			if (Float.isNaN(top) || top - y > up || y - top > down) {
				return false;
			}
			for (int side = -1; side <= 1 && wide > 0.0; side += 2) {
				float beside = this.top(here.x - ahead.z * wide * side, here.z + ahead.x * wide * side, top);
				if (!Float.isNaN(beside) && beside - top > up + 1.0) {
					// a wall along the one side of it
					return false;
				}
			}
			y = top;
		}
		return true;
	}

	/** How far somebody can go from here in this direction before something stops them, no further than this. */
	public double room(final Vec3 from, final double dx, final double dz, final double most) {
		for (double far = 2.0; far <= most; far += 2.0) {
			if (!this.walks(from, from.add(dx * far, 0.0, dz * far))) {
				return far - 2.0;
			}
		}
		return most;
	}

	/** Whether nothing is over it for this many blocks above its back. */
	public boolean open(final Vec3 feet, final double up) {
		BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
		for (int i = 0; i < 5; i++) {
			double x = feet.x + (i == 1 ? 3.0 : i == 2 ? -3.0 : 0.0);
			double z = feet.z + (i == 3 ? 3.0 : i == 4 ? -3.0 : 0.0);
			for (double y = feet.y + 9.0; y < feet.y + 9.0 + up; y += 1.0) {
				at.set(x, y, z);
				BlockState state = this.beast.level().getBlockState(at);
				if (!state.isAir() && !state.is(BlockTags.LEAVES)) {
					return false;
				}
			}
		}
		return true;
	}

	/** How high the water stands over somewhere under it. */
	public double surface(final Vec3 at) {
		BlockPos.MutableBlockPos here = BlockPos.containing(at.x, at.y + 0.2, at.z).mutable();
		for (int up = 0; up < 24 && this.beast.level().getFluidState(here).is(FluidTags.WATER); up++) {
			here.move(Direction.UP);
		}
		return here.getY() - 0.12;
	}

	/** How far under somewhere in the water the bed of it is. */
	public double depth(final Vec3 at) {
		BlockPos.MutableBlockPos here = BlockPos.containing(at.x, at.y + 0.2, at.z).mutable();
		for (int down = 0; down < 24 && this.beast.level().getFluidState(here).is(FluidTags.WATER); down++) {
			here.move(Direction.DOWN);
		}
		return at.y - here.getY() - 1.0;
	}

	/** Whether there is water enough here for it to swim in. */
	public boolean deep(final Vec3 at) {
		BlockPos here = BlockPos.containing(at.x, at.y + 0.2, at.z);
		Level level = this.beast.level();
		return level.getFluidState(here).is(FluidTags.WATER) && level.getFluidState(here.above()).is(FluidTags.WATER) && level.getFluidState(here.above(2)).is(FluidTags.WATER);
	}
}
