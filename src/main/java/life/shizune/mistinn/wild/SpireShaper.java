package life.shizune.mistinn.wild;

import java.util.Set;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.domain.Domain;
import life.shizune.mistinn.domain.DomainService;
import life.shizune.mistinn.registry.MistinnBlocks;
import life.shizune.mistinn.terra.TerraLake;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jspecify.annotations.Nullable;

/**
 * 赭石林, the ochre spires: a dry, wind-scoured badland where a forest of tall thin chalk pillars stands over cracked
 * red-ochre grit, each pillar striped with ochre where the old strata run through it. The trees have died to bare
 * trunks; only a wiry golden grass grows. The spires stand tallest and thickest toward the middle.
 */
public final class SpireShaper implements DomainService.Shaper {
	public static final ResourceKey<Biome> SPIRES = ResourceKey.create(Registries.BIOME, Mistinn.id("ochre_spires"));

	private static final Set<Block> EARTH = Set.of(Blocks.GRASS_BLOCK, Blocks.PODZOL, Blocks.MYCELIUM, Blocks.DIRT_PATH, Blocks.MOSS_BLOCK, Blocks.DIRT,
		Blocks.COARSE_DIRT, Blocks.ROOTED_DIRT, Blocks.SAND, Blocks.RED_SAND, Blocks.GRAVEL, Blocks.CLAY, Blocks.MUD);
	private static final Set<Block> STONE = Set.of(Blocks.STONE, Blocks.GRANITE, Blocks.DIORITE, Blocks.ANDESITE, Blocks.TUFF, Blocks.CALCITE,
		Blocks.SANDSTONE, Blocks.RED_SANDSTONE, Blocks.TERRACOTTA);
	private static final int DEPTH = 4;
	/** Spires stand on a grid of cells this wide, one in some of them. */
	private static final int CELL = 9;
	/** How far apart the ochre strata run up a spire. */
	private static final int STRATA = 5;

	@Override
	public @Nullable Holder<Biome> biome(final ServerLevel level, final Domain domain, final double distance) {
		return level.registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(SPIRES);
	}

	@Override
	public void column(final ServerLevel level, final LevelChunk chunk, final Domain domain, final int x, final int z, final double distance) {
		if (chunk.getInhabitedTime() > TerraLake.LIVED_IN) {
			return;
		}
		int ground = WildService.clear(level, chunk, x, z);
		if (ground == Integer.MIN_VALUE) {
			return;
		}
		BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
		boolean grit = false;
		for (int depth = 0; depth <= DEPTH; depth++) {
			Block block = chunk.getBlockState(at.set(x, ground - depth, z)).getBlock();
			if (EARTH.contains(block)) {
				level.setBlock(at, MistinnBlocks.OCHRE_GRIT.defaultBlockState(), WildService.FLAGS);
				grit |= depth == 0;
			} else if (STONE.contains(block)) {
				level.setBlock(at, (depth > 0 && stratum(ground - depth, domain) ? MistinnBlocks.BANDED_CHALK : MistinnBlocks.CHALK_STONE).defaultBlockState(),
					WildService.FLAGS);
				grit |= depth == 0;
			}
		}
		if (!grit) {
			return;
		}
		int height = (int) Math.round(spire(domain, x, z) * (0.55 + 0.45 * (1.0 - Math.min(1.0, distance / domain.radius()))));
		if (height > 0 && room(chunk, x, ground, z, height)) {
			for (int i = 1; i <= height; i++) {
				int y = ground + i;
				level.setBlock(at.set(x, y, z), (stratum(y, domain) ? MistinnBlocks.BANDED_CHALK : MistinnBlocks.CHALK_STONE).defaultBlockState(),
					WildService.FLAGS);
			}
			return;
		}
		BlockPos above = new BlockPos(x, ground + 1, z);
		if (chunk.getBlockState(above).isAir()) {
			double roll = WildService.hash(x, z, domain.id() + 307);
			BlockState plant = roll < 0.22 ? MistinnBlocks.DRY_TUSSOCK.defaultBlockState() : roll < 0.24 ? Blocks.DEAD_BUSH.defaultBlockState() : null;
			if (plant != null) {
				level.setBlock(above, plant, WildService.FLAGS);
			}
		}
	}

	/** Whether this height is one of the ochre strata: every few blocks, the same height across the whole stand. */
	static boolean stratum(final int y, final Domain domain) {
		return Math.floorMod(y + domain.id() * 3, STRATA) == 0;
	}

	/**
	 * How tall a spire stands over this column at its fullest (0: none): spires stand in some of a grid's cells, tallest at
	 * their middle and falling away steeply to their foot, so they rise as thin pillars, a few as wide buttes.
	 */
	static int spire(final Domain domain, final int x, final int z) {
		int cx = Math.floorDiv(x, CELL);
		int cz = Math.floorDiv(z, CELL);
		int best = 0;
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				int gx = cx + dx;
				int gz = cz + dz;
				if (WildService.hash(gx * 13, gz * 29, domain.id() + 311) > 0.4) {
					continue;
				}
				double sx = gx * CELL + 3 + WildService.hash(gx, gz, domain.id() + 313) * (CELL - 6);
				double sz = gz * CELL + 3 + WildService.hash(gz, gx, domain.id() + 317) * (CELL - 6);
				int tall = 12 + (int) (WildService.hash(gx + 1, gz - 1, domain.id() + 331) * 24);
				double spread = 0.9 + WildService.hash(gx - 2, gz + 2, domain.id() + 337) * 1.5;
				double off = Math.hypot(x + 0.5 - sx, z + 0.5 - sz);
				if (off <= spread) {
					double fall = off / (spread + 0.5);
					best = Math.max(best, (int) Math.round(tall * (1.0 - fall * fall * fall)));
				}
			}
		}
		return best;
	}

	/** Whether the air over the ground is clear enough for a spire (bare trunks and growth may stand in the way: then none). */
	private static boolean room(final LevelChunk chunk, final int x, final int ground, final int z, final int height) {
		for (int i = 1; i <= height; i++) {
			BlockState state = chunk.getBlockState(new BlockPos(x, ground + i, z));
			if (!state.isAir() && !state.canBeReplaced()) {
				return false;
			}
		}
		return true;
	}
}
