package life.shizune.mistinn.wild;

import life.shizune.mistinn.domain.Domain;
import life.shizune.mistinn.domain.DomainService;
import life.shizune.mistinn.story.WorldMode;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * The wilds: three lantern fens and three stands of ochre spires in a world, no more. Like the Terra highlands, where
 * they lie is settled once from the world's seed the first time the world is opened (old worlds too), far out from
 * spawn and clear of every other place of change; the fens never in the open sea, the spires never on water at all.
 * The land turns as its chunks load (see {@link FenShaper} and {@link SpireShaper}). The training grounds have none,
 * and neither has Udasru, whose land is drawn by hand.
 */
public final class WildService {
	/** How many of each a world holds, and how far each reaches. */
	public static final int COUNT = 3;
	public static final int RADIUS = 150;
	/** How far out from spawn they lie, and how far at the least from another place's edge. */
	public static final int NEAREST = 900;
	public static final int FARTHEST = 3000;
	public static final int GAP = 300;
	/** How far down from the top a column is looked through for its ground (past the tallest tree). */
	private static final int REACH = 40;
	static final int FLAGS = Block.UPDATE_CLIENTS;

	private WildService() {
	}

	public static void register() {
		DomainService.shaper(Domain.Kind.FEN, new FenShaper());
		DomainService.shaper(Domain.Kind.SPIRES, new SpireShaper());
		// after the highlands are planned, so a seed's highlands lie where they always did
		ServerLifecycleEvents.SERVER_STARTED.register(WildService::plan);
		WildTravel.register();
	}

	/** Settles where the world's fens and spires lie, if it has not been done. */
	public static void plan(final MinecraftServer server) {
		WorldMode mode = WorldMode.of(server);
		if (mode.drill() || mode == WorldMode.EPIC || mode == WorldMode.DEV) {
			return;
		}
		plan(server, Domain.Kind.FEN, 0x5EEDF3A1L);
		plan(server, Domain.Kind.SPIRES, 0x0C4E5B1AL);
	}

	private static void plan(final MinecraftServer server, final Domain.Kind kind, final long salt) {
		ServerLevel level = server.overworld();
		RandomSource random = RandomSource.create(level.getSeed() ^ salt);
		BlockPos spawn = level.getRespawnData().pos();
		int placed = DomainService.of(server, kind).size();
		for (int tries = 0; placed < COUNT && tries < 400; tries++) {
			double angle = random.nextDouble() * Math.PI * 2.0;
			double distance = NEAREST + random.nextDouble() * (FARTHEST - NEAREST);
			BlockPos centre = new BlockPos((int) (spawn.getX() + Math.cos(angle) * distance), level.getSeaLevel(), (int) (spawn.getZ() + Math.sin(angle) * distance));
			if (DomainService.crowded(server, centre, RADIUS, GAP) || wet(level, centre, kind == Domain.Kind.SPIRES)) {
				continue;
			}
			DomainService.add(server, kind, centre, RADIUS, Domain.Phase.SETTLED, RADIUS + DomainService.EDGE);
			placed++;
		}
	}

	/** Whether the middle, or much of the ring round it, is sea (or, for {@code rivers}, river or shore too), read from the world's plan. */
	private static boolean wet(final ServerLevel level, final BlockPos centre, final boolean rivers) {
		int wet = 0;
		for (int i = 0; i < 9; i++) {
			BlockPos at = i == 0 ? centre : centre.offset((int) (Math.cos(i * Math.PI / 4) * RADIUS * 0.6), 0, (int) (Math.sin(i * Math.PI / 4) * RADIUS * 0.6));
			Holder<Biome> biome = level.getBiome(at);
			if (biome.is(BiomeTags.IS_OCEAN) || rivers && (biome.is(BiomeTags.IS_RIVER) || biome.is(BiomeTags.IS_BEACH))) {
				if (i == 0) {
					return true;
				}
				wet++;
			}
		}
		return wet > 3;
	}

	/** Lays a wild of this kind just here, already whole (for tests and the travel command's tests). */
	public static Domain settleAt(final ServerLevel level, final Domain.Kind kind, final BlockPos centre, final int radius) {
		return DomainService.add(level.getServer(), kind, centre, radius, Domain.Phase.SETTLED, radius + DomainService.EDGE);
	}

	/**
	 * Clears what grows over a column (the trees' leaves fall, leaving their trunks standing bare; grass, flowers and
	 * snow go) and returns the height of its ground, or {@link Integer#MIN_VALUE} if water or lava lies on it or nothing
	 * is found within reach.
	 */
	static int clear(final ServerLevel level, final LevelChunk chunk, final int x, final int z) {
		int top = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x & 15, z & 15);
		BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
		for (int y = top; y > top - REACH && y > level.getMinY(); y--) {
			BlockState state = chunk.getBlockState(at.set(x, y, z));
			if (state.isAir() || state.is(BlockTags.LOGS)) {
				continue;
			}
			if (state.getBlock() instanceof LeavesBlock && !state.getValue(LeavesBlock.PERSISTENT) || growth(state)) {
				level.setBlock(at, Blocks.AIR.defaultBlockState(), FLAGS);
				continue;
			}
			return state.getFluidState().isEmpty() ? y : Integer.MIN_VALUE;
		}
		return Integer.MIN_VALUE;
	}

	/** Whether a block is something growing on the ground that the wild clears away. */
	static boolean growth(final BlockState state) {
		return state.is(BlockTags.FLOWERS) || state.is(BlockTags.SMALL_FLOWERS) || state.is(Blocks.SHORT_GRASS) || state.is(Blocks.TALL_GRASS)
			|| state.is(Blocks.FERN) || state.is(Blocks.LARGE_FERN) || state.is(Blocks.DEAD_BUSH) || state.is(Blocks.BUSH)
			|| state.is(Blocks.SHORT_DRY_GRASS) || state.is(Blocks.TALL_DRY_GRASS) || state.is(Blocks.SWEET_BERRY_BUSH)
			|| state.is(Blocks.LEAF_LITTER) || state.is(Blocks.PINK_PETALS) || state.is(Blocks.WILDFLOWERS) || state.is(Blocks.FIREFLY_BUSH)
			|| state.is(Blocks.SNOW) || state.is(Blocks.VINE);
	}

	/** A steady number in [0, 1) for a column. */
	static double hash(final int x, final int z, final int salt) {
		long h = x * 3129871L ^ z * 116129781L ^ salt * 0x9E3779B97F4A7C15L;
		h = h * h * 42317861L + h * 11L;
		h ^= h >>> 29;
		return ((h >>> 16) & 0xFFFFL) / 65536.0;
	}

	/** A smooth number in [0, 1) over the ground, changing over about {@code cell} blocks. */
	static double smooth(final int x, final int z, final int cell, final int salt) {
		int cx = Math.floorDiv(x, cell);
		int cz = Math.floorDiv(z, cell);
		double fx = (x - cx * (double) cell) / cell;
		double fz = (z - cz * (double) cell) / cell;
		fx = fx * fx * (3.0 - 2.0 * fx);
		fz = fz * fz * (3.0 - 2.0 * fz);
		double a = hash(cx, cz, salt);
		double b = hash(cx + 1, cz, salt);
		double c = hash(cx, cz + 1, salt);
		double d = hash(cx + 1, cz + 1, salt);
		return (a * (1 - fx) + b * fx) * (1 - fz) + (c * (1 - fx) + d * fx) * fz;
	}
}
