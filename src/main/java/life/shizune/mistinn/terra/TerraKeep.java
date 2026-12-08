package life.shizune.mistinn.terra;

import it.unimi.dsi.fastutil.longs.Long2IntMap;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jspecify.annotations.Nullable;

/**
 * What a Terra highland's lake leaves as it was, seen from one chunk: anyone's things and work, and the ground a few blocks
 * round each. Where no hunter has been yet, what lies in the rock is the world's own (a dungeon, a mine): that keeps only
 * the ground that covers it, not the mountain on top. Past the kept ground nothing drops sheer into the water: the land
 * falls away from it as the side of a hill, the higher it stands the wider its foot, and runs on down under the water.
 */
final class TerraKeep {
	/** How far past the kept ground a hill's side reaches at the most; with the ground kept, never past the next chunk. */
	static final int FOOT = 9;
	/** How far out a hill's side runs for each block it stands above the first out of the water. */
	private static final double RUN = 1.4;
	/** How long what was found in a chunk is good for, in ticks: the chunks round it are dug in the same few. */
	private static final int FRESH = 40;

	/** A chunk with a hunter near it for less than this (ticks) has no one's work in it yet. */
	private static final long UNSEEN = 200L;
	/** How much ground is left over what the world itself buried. */
	private static final int COVER = 4;

	/** A column with something in it that keeps its ground, how far round it, and up to what height. */
	private record Mark(int x, int z, int clear, int top, String why) {
	}

	private record Found(int tick, int lake, List<Mark> marks) {
	}

	private static final Map<LevelChunk, Found> FOUND = new WeakHashMap<>();

	private final ServerLevel level;
	private final TerraLake.Lake lake;
	private final List<Mark> marks = new ArrayList<>();
	/** The ground's height in the columns asked after so far: kept ground, so it stays as it is while the rest is dug. */
	private final Long2IntMap ground = new Long2IntOpenHashMap();

	private TerraKeep(final ServerLevel level, final TerraLake.Lake lake) {
		this.level = level;
		this.lake = lake;
	}

	/** What is kept in a chunk and in those round it. */
	static TerraKeep round(final ServerLevel level, final TerraLake.Lake lake, final ChunkPos pos) {
		TerraKeep keep = new TerraKeep(level, lake);
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				LevelChunk chunk = level.getChunkSource().getChunkNow(pos.x() + dx, pos.z() + dz);
				if (chunk != null) {
					keep.marks.addAll(marks(level, lake, chunk));
				}
			}
		}
		return keep;
	}

	private static List<Mark> marks(final ServerLevel level, final TerraLake.Lake lake, final LevelChunk chunk) {
		int now = level.getServer().getTickCount();
		Found found = FOUND.get(chunk);
		if (found == null || found.lake != lake.domain() || now - found.tick > FRESH || now < found.tick) {
			found = new Found(now, lake.domain(), look(lake, chunk));
			FOUND.put(chunk, found);
		}
		return found.marks;
	}

	/**
	 * Anyone's things (block entities) in a chunk, from a little under the lake's bed up (a dungeon far down in the rock is
	 * no one's work the lake comes near), and every column with a block in it the land did not grow. All of a chunk
	 * someone has lived in is theirs.
	 */
	private static List<Mark> look(final TerraLake.Lake lake, final LevelChunk chunk) {
		List<Mark> marks = new ArrayList<>();
		boolean unseen = chunk.getInhabitedTime() < UNSEEN;
		for (BlockPos thing : chunk.getBlockEntitiesPos()) {
			if (thing.getY() >= lake.level() - TerraLake.DEEPEST - TerraLake.KEEP_CLEAR) {
				marks.add(new Mark(thing.getX(), thing.getZ(), TerraLake.KEEP_CLEAR, unseen ? thing.getY() + COVER : Integer.MAX_VALUE,
					"a block entity at " + thing.toShortString()));
			}
		}
		boolean lived = chunk.getInhabitedTime() > TerraLake.LIVED_IN;
		BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
		ChunkPos pos = chunk.getPos();
		for (int x = pos.getMinBlockX(); x <= pos.getMaxBlockX(); x++) {
			for (int z = pos.getMinBlockZ(); z <= pos.getMaxBlockZ(); z++) {
				// (a little past the bank too: someone's house just beyond it keeps the ground beside it)
				if (TerraLake.depthPart(lake, x, z) >= TerraLake.BANK + 0.25) {
					continue;
				}
				int top = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x & 15, z & 15);
				String what = unnatural(chunk, at, x, z, lake.level() - TerraLake.DEEPEST - 1, Math.max(top, lake.level()));
				if (what != null) {
					// (the highest such block in the column, looking down it, is where the look stopped)
					marks.add(new Mark(x, z, TerraLake.MARGIN, unseen ? at.getY() + COVER : Integer.MAX_VALUE, what));
				} else if (lived) {
					marks.add(new Mark(x, z, 0, Integer.MAX_VALUE, "lived in"));
				}
			}
		}
		return marks;
	}

	/**
	 * How high the ground may stand in a column for what is kept near it: as it is ({@link Integer#MAX_VALUE}) on ground kept
	 * whole, over what the world buried no more than covers it, less and less down the hill's side past either, and
	 * {@link Integer#MIN_VALUE} where nothing is near.
	 */
	int hill(final int x, final int z) {
		int highest = Integer.MIN_VALUE;
		double wide = RUN * (0.7 + 0.6 * TerraGrowth.swell(x, z, 7, this.lake.domain() + 151));
		for (Mark mark : this.marks) {
			double past = Math.hypot(mark.x - x, mark.z - z) - mark.clear;
			if (past >= FOOT || mark.top <= highest) {
				continue;
			}
			if (past <= 0.5) {
				highest = mark.top;
				continue;
			}
			// the kept ground it falls from: where the way to it comes onto that ground
			double part = mark.clear / (past + mark.clear);
			int edge = Math.min(mark.top, this.ground(mark.x + (int) Math.round((x - mark.x) * part), mark.z + (int) Math.round((z - mark.z) * part)));
			int rise = Math.max(0, edge - this.lake.level());
			double foot = Math.clamp((rise - 1) * wide, 1.0, FOOT);
			double down = Math.min(1.0, past / foot);
			double side = 1.0 - down * down * (3.0 - 2.0 * down);
			highest = Math.max(highest, Math.min(edge, this.lake.level()) + (int) Math.floor(rise * side - Math.max(0.0, past - foot + 1.0)));
		}
		return highest;
	}

	private int ground(final int x, final int z) {
		return this.ground.computeIfAbsent(BlockPos.asLong(x, 0, z), k -> TerraShaper.groundAt(this.level, x, z));
	}

	/** For tests: why a column was not dug, or not dug as deep as the lake, as things are now (null if nothing is near). */
	static @Nullable String why(final ServerLevel level, final TerraLake.Lake lake, final int x, final int z) {
		FOUND.clear();
		for (Mark mark : round(level, lake, new ChunkPos(x >> 4, z >> 4)).marks) {
			if (Math.hypot(mark.x - x, mark.z - z) - mark.clear < FOOT) {
				return "near " + (mark.x - x) + "," + (mark.z - z) + ": " + mark.why;
			}
		}
		return null;
	}

	/**
	 * Whether every block of a column, from {@code floor} up, is one the land grew. (A cave is the land's too, even under a
	 * thin roof: a dug-out or an earthen hut has someone's things in it, a torch, a bench, a bed or a door, and those
	 * keep it.)
	 */
	static boolean grown(final LevelChunk chunk, final BlockPos.MutableBlockPos at, final int x, final int z, final int floor, final int top) {
		return unnatural(chunk, at, x, z, floor, top) == null;
	}

	/** What in a column is someone's work (see {@link #grown}), or null if nothing is. */
	private static @Nullable String unnatural(final LevelChunk chunk, final BlockPos.MutableBlockPos at, final int x, final int z, final int floor,
		final int top) {
		boolean trunk = false;
		for (int y = top; y >= floor; y--) {
			BlockState state = chunk.getBlockState(at.set(x, y, z));
			if (state.isAir()) {
				continue;
			}
			if (state.getBlock() instanceof LeavesBlock) {
				if (state.getValue(LeavesBlock.PERSISTENT)) {
					return "set leaves at " + y;
				}
				continue;
			}
			if (state.is(BlockTags.LOGS)) {
				// wood as a tree grows it: never stripped, and a standing trunk crowned with its leaves
				if (BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath().startsWith("stripped_")) {
					return "stripped wood at " + y;
				}
				if (!trunk && state.hasProperty(RotatedPillarBlock.AXIS) && state.getValue(RotatedPillarBlock.AXIS) == Direction.Axis.Y && !crowned(chunk, x, y, z)) {
					return "a bare log at " + y;
				}
				trunk = true;
				continue;
			}
			if (!TerraGrowth.natural(state)) {
				return BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath() + " at " + y;
			}
		}
		return null;
	}

	/**
	 * Whether the top of a standing trunk has a crown: leaves as a tree grows them (not set down by hand, which keep), or
	 * vines, on it or round it within two blocks (a giant's trunk may end in the middle of its crown, under open air).
	 */
	private static boolean crowned(final LevelChunk chunk, final int x, final int y, final int z) {
		BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
		for (int dy = 0; dy <= 2; dy++) {
			for (int dx = -2; dx <= 2; dx++) {
				for (int dz = -2; dz <= 2; dz++) {
					if ((dx != 0 || dz != 0 || dy != 0) && ((x + dx) >> 4) == chunk.getPos().x() && ((z + dz) >> 4) == chunk.getPos().z()) {
						BlockState crown = chunk.getBlockState(at.set(x + dx, y + dy, z + dz));
						if (crown.getBlock() instanceof LeavesBlock ? !crown.getValue(LeavesBlock.PERSISTENT) : crown.is(Blocks.VINE)) {
							return true;
						}
					}
				}
			}
		}
		return false;
	}
}
