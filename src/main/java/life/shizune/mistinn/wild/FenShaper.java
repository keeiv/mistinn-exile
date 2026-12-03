package life.shizune.mistinn.wild;

import java.util.Set;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.domain.Domain;
import life.shizune.mistinn.domain.DomainService;
import life.shizune.mistinn.registry.MistinnBlocks;
import life.shizune.mistinn.terra.TerraLake;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jspecify.annotations.Nullable;

/**
 * 燈苔沼, the lantern fen: low ground gone to peat, where the trees have dropped their leaves and stand bare and the soil
 * holds the rain in black pools. Over the peat lies a thin moss pricked with cold light, and by the water stand lantern
 * reeds whose seed heads glow, so that on a dark night the fen shows from far off as a scatter of teal lights in the
 * mist. Its pools lie thickest toward the middle.
 */
public final class FenShaper implements DomainService.Shaper {
	public static final ResourceKey<Biome> FEN = ResourceKey.create(Registries.BIOME, Mistinn.id("lantern_fen"));

	private static final Set<Block> EARTH = Set.of(Blocks.GRASS_BLOCK, Blocks.PODZOL, Blocks.MYCELIUM, Blocks.DIRT_PATH, Blocks.MOSS_BLOCK, Blocks.DIRT,
		Blocks.COARSE_DIRT, Blocks.ROOTED_DIRT, Blocks.SAND, Blocks.GRAVEL, Blocks.CLAY, Blocks.MUD);
	private static final int DEPTH = 3;
	/** How wide a pool's patch of ground is, and how much of the fen's middle (and of its edge) lies under water. */
	private static final int POOL_CELL = 7;
	private static final double POOLS_MIDDLE = 0.42;
	private static final double POOLS_EDGE = 0.18;
	/** How far from a pool the mire reaches, how wide its patches are and how much of that ground they cover. */
	private static final int MIRE_REACH = 2;
	private static final int MIRE_CELL = 4;
	private static final double MIRE_SHARE = 0.6;
	/** How wide the moss's mats are. */
	private static final int MOSS_CELL = 5;

	@Override
	public @Nullable Holder<Biome> biome(final ServerLevel level, final Domain domain, final double distance) {
		return level.registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(FEN);
	}

	@Override
	public void column(final ServerLevel level, final LevelChunk chunk, final Domain domain, final int x, final int z, final double distance) {
		// land a hunter has lived in a while is theirs
		if (chunk.getInhabitedTime() > TerraLake.LIVED_IN) {
			return;
		}
		int ground = WildService.clear(level, chunk, x, z);
		if (ground == Integer.MIN_VALUE) {
			return;
		}
		BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
		boolean peat = false;
		for (int depth = 0; depth <= DEPTH; depth++) {
			if (EARTH.contains(chunk.getBlockState(at.set(x, ground - depth, z)).getBlock())) {
				level.setBlock(at, MistinnBlocks.FEN_PEAT.defaultBlockState(), WildService.FLAGS);
				peat |= depth == 0;
			}
		}
		if (!peat) {
			return;
		}
		if (pool(domain, x, z, distance) && held(chunk, x, ground, z)) {
			level.setBlock(at.set(x, ground, z), Blocks.WATER.defaultBlockState(), Block.UPDATE_ALL);
			return;
		}
		boolean mire = mire(domain, x, z, distance);
		if (mire) {
			level.setBlock(at.set(x, ground, z), MistinnBlocks.FEN_MIRE.defaultBlockState(), WildService.FLAGS);
		}
		grow(level, chunk, domain, x, ground, z, mire);
	}

	/**
	 * Whether this column is mire: much of the ground within two blocks of a pool, in patches, so that the way to the
	 * water is often but not always through it.
	 */
	static boolean mire(final Domain domain, final int x, final int z, final double distance) {
		if (WildService.smooth(x, z, MIRE_CELL, domain.id() + 229) > MIRE_SHARE) {
			return false;
		}
		for (int dx = -MIRE_REACH; dx <= MIRE_REACH; dx++) {
			for (int dz = -MIRE_REACH; dz <= MIRE_REACH; dz++) {
				if ((dx != 0 || dz != 0) && Math.abs(dx) + Math.abs(dz) <= MIRE_REACH && pool(domain, x + dx, z + dz, distance)) {
					return true;
				}
			}
		}
		return false;
	}

	/** Whether this column lies in one of the fen's pools: patches of low ground, more of them toward the middle. */
	static boolean pool(final Domain domain, final int x, final int z, final double distance) {
		double part = Math.min(1.0, distance / domain.radius());
		double share = POOLS_MIDDLE + (POOLS_EDGE - POOLS_MIDDLE) * part;
		return WildService.smooth(x, z, POOL_CELL, domain.id() + 211) < share;
	}

	/** Whether water put on this column's ground would stay: solid ground on every side at its height, within the chunk. */
	private static boolean held(final LevelChunk chunk, final int x, final int ground, final int z) {
		int lx = x & 15;
		int lz = z & 15;
		if (lx == 0 || lx == 15 || lz == 0 || lz == 15) {
			return false;
		}
		for (Direction side : Direction.Plane.HORIZONTAL) {
			BlockState beside = chunk.getBlockState(new BlockPos(x + side.getStepX(), ground, z + side.getStepZ()));
			if (!beside.is(Blocks.WATER) && (beside.isAir() || beside.canBeReplaced() || !beside.getFluidState().isEmpty())) {
				return false;
			}
		}
		return !chunk.getBlockState(new BlockPos(x, ground - 1, z)).isAir();
	}

	/** What grows on the peat: lantern reeds by the water, moss over much of the rest, the bare peat showing between. */
	private static void grow(final ServerLevel level, final LevelChunk chunk, final Domain domain, final int x, final int ground, final int z,
		final boolean mire) {
		BlockPos above = new BlockPos(x, ground + 1, z);
		if (!chunk.getBlockState(above).isAir()) {
			return;
		}
		double roll = WildService.hash(x, z, domain.id() + 223);
		boolean wet = nearWater(chunk, x, ground, z);
		if (roll < (wet ? 0.34 : 0.03) && chunk.getBlockState(above.above()).isAir()) {
			BlockState reed = MistinnBlocks.LANTERN_REED.defaultBlockState();
			level.setBlock(above, reed.setValue(DoublePlantBlock.HALF, DoubleBlockHalf.LOWER), WildService.FLAGS);
			level.setBlock(above.above(), reed.setValue(DoublePlantBlock.HALF, DoubleBlockHalf.UPPER), WildService.FLAGS);
		} else if (mire) {
			// nothing but the reeds takes root in the mire, so it shows bare and wet
			return;
		} else if (WildService.smooth(x, z, MOSS_CELL, domain.id() + 227) + (roll - 0.5) * 0.25 > 0.48) {
			// the moss lies in mats, the bare peat between them
			level.setBlock(above, MistinnBlocks.LANTERN_MOSS.defaultBlockState(), WildService.FLAGS);
		} else if (roll < 0.12) {
			level.setBlock(above, Blocks.SHORT_GRASS.defaultBlockState(), WildService.FLAGS);
		}
	}

	private static boolean nearWater(final LevelChunk chunk, final int x, final int ground, final int z) {
		for (Direction side : Direction.Plane.HORIZONTAL) {
			for (int step = 1; step <= 2; step++) {
				int nx = x + side.getStepX() * step;
				int nz = z + side.getStepZ() * step;
				if ((nx >> 4) == (x >> 4) && (nz >> 4) == (z >> 4) && chunk.getBlockState(new BlockPos(nx, ground, nz)).is(Blocks.WATER)) {
					return true;
				}
			}
		}
		return false;
	}
}
