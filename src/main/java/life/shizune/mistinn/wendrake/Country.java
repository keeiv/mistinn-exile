package life.shizune.mistinn.wendrake;

import it.unimi.dsi.fastutil.longs.Long2ByteOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.PriorityQueue;
import java.util.function.ToDoubleFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * The country about a wendrake as it goes over it: a body two blocks wide and two high that runs, goes up a face by its
 * claws, swims, goes over deep snow, and drops off a ledge without hurt. {@link #way} looks for the best stretch of road from where it stands
 * towards a place, no further than the ground about it is awake. Ground with sky over it is worth more to it than ground
 * without, so it does not go down holes, and comes up out of one it has fallen into.
 */
final class Country {
	/** No further than this from where it starts, across the ground. */
	static final int RANGE = 40;
	/** As far as this towards the place is a good stretch: it looks no longer. */
	private static final double STRETCH = 26.0;
	/** What a step costs over open ground, up a face, down, through water, and under a roof of ground on top of that. */
	private static final double CLIMB = 1.7;
	private static final double DROP = 0.35;
	private static final double SWIM = 0.7;
	private static final double UNDER = 1.6;
	/** How much worse a place to end up at is for being under the ground. */
	private static final double BURIED = 40.0;
	/** How much over its head is a hole, not a hollow. */
	private static final int HOLE = 4;

	private static final byte CLEAR = 1;
	private static final byte LOW = 2;
	private static final byte SOLID = 3;
	private static final byte WATER = 4;
	private static final byte HARM = 5;

	private final ServerLevel level;
	private final int tall;
	private final Long2ByteOpenHashMap known = new Long2ByteOpenHashMap();
	private final Long2ObjectOpenHashMap<Spot> spots = new Long2ObjectOpenHashMap<>();
	private final BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
	private @Nullable LevelChunk chunk;

	/** A place its body can be, named by the lowest corner of the two by two it stands on. */
	private static final class Spot {
		private final int x;
		private final int y;
		private final int z;
		private double cost;
		private double guess;
		private int climbed;
		private @Nullable Spot from;
		private boolean done;

		private Spot(final int x, final int y, final int z) {
			this.x = x;
			this.y = y;
			this.z = z;
		}
	}

	/** {@code tall} is how high it is, with whoever it carries: two of itself. */
	Country(final ServerLevel level, final int tall) {
		this.level = level;
		this.tall = tall;
	}

	/** Where the middle of its feet is when it stands at {@code corner}. */
	static Vec3 stand(final BlockPos corner) {
		return new Vec3(corner.getX() + 1.0, corner.getY(), corner.getZ() + 1.0);
	}

	/**
	 * The way from {@code from} towards {@code to}, as corners to go by one after another, or an empty list if it is shut in.
	 * {@code spots} is how many places it may look at; {@code stale} is how much it would rather not end up at a place again.
	 */
	List<BlockPos> way(final Vec3 from, final BlockPos to, final int looks, final ToDoubleFunction<BlockPos> stale) {
		Spot start = this.start(from);
		if (start == null) {
			return List.of();
		}
		PriorityQueue<Spot> open = new PriorityQueue<>((a, b) -> Double.compare(a.guess, b.guess));
		start.guess = this.left(start, to);
		double off = Math.hypot(start.x + 1.0 - to.getX() - 0.5, start.z + 1.0 - to.getZ() - 0.5);
		open.add(start);
		Spot best = null;
		double worth = Double.MAX_VALUE;
		int looked = 0;
		while (!open.isEmpty() && looked < looks) {
			Spot here = open.poll();
			if (here.done) {
				continue;
			}
			here.done = true;
			looked++;
			if (this.grounded(here.x, here.y, here.z)) {
				boolean under = this.under(here.x, here.y, here.z);
				double flat = Math.hypot(here.x + 1.0 - to.getX() - 0.5, here.z + 1.0 - to.getZ() - 0.5);
				if (flat < 1.6 && Math.abs(here.y - to.getY()) < 2 || !under && off - flat >= STRETCH) {
					best = here;
					break;
				}
				double score = this.left(here, to) + here.cost * 0.3 + (under ? BURIED : 0.0) + stale.applyAsDouble(new BlockPos(here.x, here.y, here.z));
				if (score < worth) {
					worth = score;
					best = here;
				}
			}
			this.spread(here, start, to, open);
		}
		List<BlockPos> way = new ArrayList<>();
		for (Spot step = best; step != null && step != start; step = step.from) {
			way.add(new BlockPos(step.x, step.y, step.z));
		}
		Collections.reverse(way);
		return way;
	}

	/** Whether its body can go straight from one of these places to the other over open ground, with no more than a step up or down. */
	boolean straight(final Vec3 from, final BlockPos to) {
		Vec3 end = stand(to);
		int steps = (int) Math.ceil(from.subtract(end).horizontalDistance() * 2.0);
		int y = to.getY();
		for (int i = 1; i <= steps; i++) {
			Vec3 mid = from.lerp(end, i / (double) steps);
			int x = (int) Math.floor(mid.x - 0.5);
			int z = (int) Math.floor(mid.z - 0.5);
			if (!this.fits(x, y, z) || !this.grounded(x, y, z)) {
				return false;
			}
		}
		return true;
	}

	/** Where it is, or the nearest place to it that its body goes into whole. */
	private @Nullable Spot start(final Vec3 from) {
		int x = (int) Math.floor(from.x - 0.5);
		int z = (int) Math.floor(from.z - 0.5);
		int y = (int) Math.floor(from.y + 0.3);
		Spot near = null;
		double least = Double.MAX_VALUE;
		for (int dy = 0; dy <= 1; dy++) {
			for (int dx = -1; dx <= 1; dx++) {
				for (int dz = -1; dz <= 1; dz++) {
					double off = from.distanceToSqr(x + dx + 1.0, y + dy, z + dz + 1.0);
					if (off < least && this.fits(x + dx, y + dy, z + dz)) {
						least = off;
						near = new Spot(x + dx, y + dy, z + dz);
					}
				}
			}
		}
		if (near != null) {
			this.spots.put(BlockPos.asLong(near.x, near.y, near.z), near);
		}
		return near;
	}

	private double left(final Spot spot, final BlockPos to) {
		double flat = Math.hypot(spot.x + 1.0 - to.getX() - 0.5, spot.z + 1.0 - to.getZ() - 0.5);
		return flat + (flat < RANGE ? Math.abs(spot.y - to.getY()) * 0.6 * (1.0 - flat / RANGE) : 0.0);
	}

	private void spread(final Spot here, final Spot start, final BlockPos to, final PriorityQueue<Spot> open) {
		boolean stands = this.grounded(here.x, here.y, here.z);
		boolean swims = this.wet(here.x, here.y, here.z);
		double over = this.under(here.x, here.y, here.z) ? UNDER : 0.0;
		boolean head = this.fits(here.x, here.y + 1, here.z);
		if (!stands && this.fits(here.x, here.y - 1, here.z)) {
			this.offer(here, here.x, here.y - 1, here.z, DROP, 0, to, open);
		}
		if (head && here.climbed < Wendrake.CLIMBS && (swims || this.held(here.x, here.y, here.z))) {
			this.offer(here, here.x, here.y + 1, here.z, CLIMB + over, swims ? 0 : here.climbed + 1, to, open);
		}
		for (int i = 0; i < 8; i++) {
			int dx = i < 4 ? Direction.from2DDataValue(i).getStepX() : i % 4 < 2 ? 1 : -1;
			int dz = i < 4 ? Direction.from2DDataValue(i).getStepZ() : i % 2 == 0 ? 1 : -1;
			int x = here.x + dx;
			int z = here.z + dz;
			if (Math.abs(x - start.x) > RANGE || Math.abs(z - start.z) > RANGE) {
				continue;
			}
			double far = i < 4 ? 1.0 : 1.4142;
			boolean aside = i >= 4 && (!this.fits(here.x + dx, here.y, here.z) || !this.fits(here.x, here.y, here.z + dz));
			if (this.fits(x, here.y, z)) {
				if (!aside && (stands || this.grounded(x, here.y, z))) {
					double price = far * (1.0 + (this.wet(x, here.y, z) ? SWIM : 0.0) + over);
					this.offer(here, x, here.y, z, price, stands ? 0 : here.climbed, to, open);
				}
			} else if (i < 4 && stands && head && this.fits(x, here.y + 1, z)) {
				this.offer(here, x, here.y + 1, z, 1.3 + over, 0, to, open);
			}
		}
	}

	private void offer(final Spot from, final int x, final int y, final int z, final double price, final int climbed, final BlockPos to, final PriorityQueue<Spot> open) {
		long key = BlockPos.asLong(x, y, z);
		Spot spot = this.spots.get(key);
		double cost = from.cost + price;
		if (spot != null && (spot.done || spot.cost <= cost)) {
			return;
		}
		// a new one each time, so that one already waiting is not changed under the queue
		Spot next = new Spot(x, y, z);
		next.cost = cost;
		next.climbed = climbed;
		next.from = from;
		next.guess = cost + this.left(next, to) * 1.15;
		this.spots.put(key, next);
		open.add(next);
	}

	/** Whether its whole body has room there, with nothing in it that would do it harm. */
	private boolean fits(final int x, final int y, final int z) {
		for (int i = 0; i < 4; i++) {
			byte feet = this.what(x + (i & 1), y, z + (i >> 1));
			byte head = this.what(x + (i & 1), y + 1, z + (i >> 1));
			if (feet == SOLID || feet == HARM || head != CLEAR && head != WATER || this.what(x + (i & 1), y - 1, z + (i >> 1)) == HARM) {
				return false;
			}
			for (int up = 2; up < this.tall; up++) {
				byte over = this.what(x + (i & 1), y + up, z + (i >> 1));
				if (over != CLEAR && over != WATER) {
					return false;
				}
			}
		}
		return true;
	}

	/** Whether there is something under it, or water about it. */
	private boolean grounded(final int x, final int y, final int z) {
		for (int i = 0; i < 4; i++) {
			byte feet = this.what(x + (i & 1), y, z + (i >> 1));
			byte below = this.what(x + (i & 1), y - 1, z + (i >> 1));
			if (feet == LOW || feet == WATER || below == SOLID || below == WATER) {
				return true;
			}
		}
		return false;
	}

	private boolean wet(final int x, final int y, final int z) {
		return this.what(x, y, z) == WATER || this.what(x + 1, y, z + 1) == WATER;
	}

	/** Whether there is a face beside it to get its claws into. */
	private boolean held(final int x, final int y, final int z) {
		for (int up = 0; up < 2; up++) {
			for (int i = 0; i < 2; i++) {
				if (this.what(x - 1, y + up, z + i) == SOLID || this.what(x + 2, y + up, z + i) == SOLID
					|| this.what(x + i, y + up, z - 1) == SOLID || this.what(x + i, y + up, z + 2) == SOLID) {
					return true;
				}
			}
		}
		return false;
	}

	/** Whether there is ground over it there, and not only leaves. */
	private boolean under(final int x, final int y, final int z) {
		return !this.level.dimensionType().hasCeiling() && this.top(x, z) > y + HOLE && this.top(x + 1, z + 1) > y + HOLE;
	}

	private int top(final int x, final int z) {
		LevelChunk there = this.chunk(x, z);
		return there == null ? Integer.MIN_VALUE : there.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x & 15, z & 15) + 1;
	}

	private @Nullable LevelChunk chunk(final int x, final int z) {
		int cx = SectionPos.blockToSectionCoord(x);
		int cz = SectionPos.blockToSectionCoord(z);
		if (this.chunk == null || this.chunk.getPos().x() != cx || this.chunk.getPos().z() != cz) {
			this.chunk = this.level.getChunkSource().getChunkNow(cx, cz);
		}
		return this.chunk;
	}

	private byte what(final int x, final int y, final int z) {
		long key = BlockPos.asLong(x, y, z);
		byte what = this.known.get(key);
		if (what == 0) {
			LevelChunk there = this.chunk(x, z);
			// ground that is not awake is no ground to go by
			what = there == null || y < this.level.getMinY() ? HARM : this.kind(there.getBlockState(this.at.set(x, y, z)));
			this.known.put(key, what);
		}
		return what;
	}

	private byte kind(final BlockState state) {
		if (state.isAir()) {
			return CLEAR;
		}
		if (state.getFluidState().is(FluidTags.LAVA) || state.is(BlockTags.FIRE) || state.is(BlockTags.CAMPFIRES) || state.is(Blocks.CACTUS)
			|| state.is(Blocks.SWEET_BERRY_BUSH) || state.is(Blocks.WITHER_ROSE) || state.is(Blocks.MAGMA_BLOCK) || state.is(Blocks.COBWEB)) {
			return HARM;
		}
		if (state.is(Blocks.POWDER_SNOW)) {
			// it does not sink in it
			return SOLID;
		}
		VoxelShape shape = state.getCollisionShape(this.level, this.at);
		if (shape.isEmpty()) {
			return state.getFluidState().is(FluidTags.WATER) ? WATER : CLEAR;
		}
		return shape.max(Direction.Axis.Y) <= 0.5625 ? LOW : SOLID;
	}
}
