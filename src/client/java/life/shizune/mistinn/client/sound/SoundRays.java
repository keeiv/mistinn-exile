package life.shizune.mistinn.client.sound;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Lines walked through the blocks, one block at a time, in the order a line crosses them (each step goes over whichever
 * face of the block the line reaches first). Each line makes one small walk and reuses one position, so a few hundred
 * lines a tick cost next to nothing. Read on the game's own thread only: the blocks of the client's level are
 * not to be looked at from the sound thread.
 */
final class SoundRays {
	/** Where a line cast out met a face, how far along, which way the face looks, and how much of a sound it sends back. */
	record Hit(Vec3 at, double distance, int normalX, int normalY, int normalZ, float reflect) {
		/** The line's way after coming back off the face, as a mirror sends it. */
		Vec3 bounce(final Vec3 way) {
			if (this.normalX != 0) {
				return new Vec3(-way.x, way.y, way.z);
			}
			if (this.normalY != 0) {
				return new Vec3(way.x, -way.y, way.z);
			}
			return new Vec3(way.x, way.y, -way.z);
		}

		/** A point just off the face, on the side the line came from, to set out again from. */
		Vec3 off() {
			return this.at.add(this.normalX * 0.05, this.normalY * 0.05, this.normalZ * 0.05);
		}
	}

	/** The most blocks one line crosses, however far it is asked to go. */
	private static final int MOST_STEPS = 256;

	private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
	/** The axis the last step of a walk crossed (0, 1, 2), and which way along it. */
	private int axis;
	private int step;

	/**
	 * How much the blocks between two points swallow of a sound going straight from one to the other, in whole solid
	 * blocks. The blocks the two points are in are left out: a sound does not have to get out of its own block, nor into
	 * the listener's.
	 */
	float through(final BlockGetter level, final Vec3 from, final Vec3 to) {
		float sum = 0.0F;
		Walk walk = new Walk(from, to);
		while (this.advance(walk)) {
			if (walk.x == walk.endX && walk.y == walk.endY && walk.z == walk.endZ) {
				break;
			}
			this.pos.set(walk.x, walk.y, walk.z);
			sum += Surfaces.damping(level.getBlockState(this.pos), level, this.pos);
		}
		return sum;
	}

	/** Whether nothing at all stands between two points. */
	boolean clear(final BlockGetter level, final Vec3 from, final Vec3 to) {
		return this.through(level, from, to) < 0.02F;
	}

	/** The first face a line cast out from a point along a way (of length one) meets within a reach, or null if none. */
	Hit cast(final BlockGetter level, final Vec3 from, final Vec3 way, final double reach) {
		Walk walk = new Walk(from, from.add(way.scale(reach)));
		while (this.advance(walk)) {
			this.pos.set(walk.x, walk.y, walk.z);
			BlockState state = level.getBlockState(this.pos);
			if (Surfaces.face(state, level, this.pos)) {
				double t = walk.entered;
				Vec3 at = from.add(way.scale(t * reach));
				int nx = this.axis == 0 ? -this.step : 0;
				int ny = this.axis == 1 ? -this.step : 0;
				int nz = this.axis == 2 ? -this.step : 0;
				return new Hit(at, t * reach, nx, ny, nz, Surfaces.reflect(state));
			}
		}
		return null;
	}

	/** Steps the walk into the next block; false once the line has run its length, or a walk's most blocks. */
	private boolean advance(final Walk walk) {
		if (++walk.steps > MOST_STEPS) {
			return false;
		}
		if (walk.tMaxX < walk.tMaxY && walk.tMaxX < walk.tMaxZ) {
			if (walk.tMaxX > 1.0) {
				return false;
			}
			walk.entered = walk.tMaxX;
			walk.x += walk.stepX;
			walk.tMaxX += walk.tDeltaX;
			this.axis = 0;
			this.step = walk.stepX;
		} else if (walk.tMaxY < walk.tMaxZ) {
			if (walk.tMaxY > 1.0) {
				return false;
			}
			walk.entered = walk.tMaxY;
			walk.y += walk.stepY;
			walk.tMaxY += walk.tDeltaY;
			this.axis = 1;
			this.step = walk.stepY;
		} else {
			if (walk.tMaxZ > 1.0) {
				return false;
			}
			walk.entered = walk.tMaxZ;
			walk.z += walk.stepZ;
			walk.tMaxZ += walk.tDeltaZ;
			this.axis = 2;
			this.step = walk.stepZ;
		}
		return true;
	}

	/** One line's walk: the block it is in, where it ends, and how far along (from nought to one) it next crosses each axis. */
	private static final class Walk {
		int x;
		int y;
		int z;
		final int endX;
		final int endY;
		final int endZ;
		final int stepX;
		final int stepY;
		final int stepZ;
		double tMaxX;
		double tMaxY;
		double tMaxZ;
		final double tDeltaX;
		final double tDeltaY;
		final double tDeltaZ;
		/** How far along the line it entered the block it is in, and how many blocks it has crossed. */
		double entered;
		int steps;

		Walk(final Vec3 from, final Vec3 to) {
			this.x = Mth.floor(from.x);
			this.y = Mth.floor(from.y);
			this.z = Mth.floor(from.z);
			this.endX = Mth.floor(to.x);
			this.endY = Mth.floor(to.y);
			this.endZ = Mth.floor(to.z);
			double dx = to.x - from.x;
			double dy = to.y - from.y;
			double dz = to.z - from.z;
			this.stepX = (int) Math.signum(dx);
			this.stepY = (int) Math.signum(dy);
			this.stepZ = (int) Math.signum(dz);
			this.tDeltaX = this.stepX == 0 ? Double.MAX_VALUE : 1.0 / Math.abs(dx);
			this.tDeltaY = this.stepY == 0 ? Double.MAX_VALUE : 1.0 / Math.abs(dy);
			this.tDeltaZ = this.stepZ == 0 ? Double.MAX_VALUE : 1.0 / Math.abs(dz);
			this.tMaxX = this.stepX == 0 ? Double.MAX_VALUE : (this.stepX > 0 ? this.x + 1 - from.x : from.x - this.x) * this.tDeltaX;
			this.tMaxY = this.stepY == 0 ? Double.MAX_VALUE : (this.stepY > 0 ? this.y + 1 - from.y : from.y - this.y) * this.tDeltaY;
			this.tMaxZ = this.stepZ == 0 ? Double.MAX_VALUE : (this.stepZ > 0 ? this.z + 1 - from.z : from.z - this.z) * this.tDeltaZ;
		}
	}
}
