package life.shizune.mistinn.terra;

import java.util.Set;
import life.shizune.mistinn.domain.Domain;
import life.shizune.mistinn.registry.MistinnBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockItemTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;

/**
 * What a Terra highland grows, and where: its paddies and its mist pines, laid out so that no grid shows in them; and
 * the blocks the land counts as its own, which the lake may dig through.
 */
public final class TerraGrowth {
	/** What the land grows (besides logs and leaves, looked at on their own). */
	static final Set<Block> GROWN = Set.of(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.COARSE_DIRT, Blocks.ROOTED_DIRT, Blocks.PODZOL, Blocks.MYCELIUM,
		Blocks.MOSS_BLOCK, Blocks.MUD, Blocks.CLAY, Blocks.GRAVEL, Blocks.SNOW, Blocks.SNOW_BLOCK, Blocks.POWDER_SNOW, Blocks.ICE, Blocks.WATER,
		Blocks.STONE, Blocks.GRANITE, Blocks.DIORITE, Blocks.ANDESITE, Blocks.TUFF, Blocks.CALCITE, Blocks.DEEPSLATE, Blocks.SANDSTONE,
		Blocks.SHORT_GRASS, Blocks.TALL_GRASS, Blocks.FERN, Blocks.LARGE_FERN, Blocks.VINE, Blocks.SUGAR_CANE, Blocks.SWEET_BERRY_BUSH, Blocks.DEAD_BUSH,
		MistinnBlocks.JADE_TURF, MistinnBlocks.VEIN_SOIL, MistinnBlocks.VEIN_STONE, MistinnBlocks.VEIN_CRYSTAL_ORE, MistinnBlocks.JADE_GRASS,
		MistinnBlocks.JADE_FERN, MistinnBlocks.MIST_REED, MistinnBlocks.CRYSTAL_SPROUT,
		MistinnBlocks.LATTICE_CRYSTAL, MistinnBlocks.TERRA_CRYSTAL_CLUSTER, MistinnBlocks.TERRA_CRYSTAL_LARGE_BUD, MistinnBlocks.TERRA_CRYSTAL_MEDIUM_BUD,
		MistinnBlocks.TERRA_CRYSTAL_SMALL_BUD, MistinnBlocks.TERRA_CRYSTAL_BLOCK, Blocks.SEAGRASS, Blocks.TALL_SEAGRASS, Blocks.KELP, Blocks.KELP_PLANT,
		Blocks.LILY_PAD, Blocks.BROWN_MUSHROOM, Blocks.RED_MUSHROOM, Blocks.BROWN_MUSHROOM_BLOCK, Blocks.RED_MUSHROOM_BLOCK, Blocks.MUSHROOM_STEM,
		Blocks.LEAF_LITTER, Blocks.BUSH, Blocks.BAMBOO, Blocks.CACTUS, Blocks.SMOOTH_BASALT, Blocks.MAGMA_BLOCK, Blocks.GLOW_LICHEN,
		// what lies in the rock: no one's work, though it is neither stone nor ore
		Blocks.LAVA, Blocks.DRIPSTONE_BLOCK, Blocks.POINTED_DRIPSTONE, Blocks.INFESTED_STONE, Blocks.INFESTED_DEEPSLATE, Blocks.CAVE_VINES, Blocks.CAVE_VINES_PLANT,
		Blocks.BIG_DRIPLEAF, Blocks.BIG_DRIPLEAF_STEM, Blocks.SMALL_DRIPLEAF, Blocks.HANGING_ROOTS, Blocks.SPORE_BLOSSOM, Blocks.BUDDING_AMETHYST,
		// what the highland's own turning of the ground set there (an older world's land was turned before the lake came)
		MistinnBlocks.VEIN_STONE_BRICKS, MistinnBlocks.VEIN_STONE_POLISHED);
	/** What the land grows that is not ground: plants and crystal, which make no roof over the air under them. */
	static final Set<Block> GROWTH = Set.of(Blocks.SHORT_GRASS, Blocks.TALL_GRASS, Blocks.FERN, Blocks.LARGE_FERN, Blocks.VINE, Blocks.SUGAR_CANE, Blocks.SWEET_BERRY_BUSH,
		Blocks.DEAD_BUSH, Blocks.SNOW, Blocks.LILY_PAD, Blocks.BROWN_MUSHROOM, Blocks.RED_MUSHROOM, Blocks.BAMBOO, Blocks.CACTUS, Blocks.GLOW_LICHEN, MistinnBlocks.JADE_GRASS,
		MistinnBlocks.JADE_FERN, MistinnBlocks.MIST_REED, MistinnBlocks.CRYSTAL_SPROUT, MistinnBlocks.LATTICE_CRYSTAL, MistinnBlocks.TERRA_CRYSTAL_CLUSTER,
		MistinnBlocks.TERRA_CRYSTAL_LARGE_BUD, MistinnBlocks.TERRA_CRYSTAL_MEDIUM_BUD, MistinnBlocks.TERRA_CRYSTAL_SMALL_BUD, MistinnBlocks.TERRA_CRYSTAL_BLOCK);
	/** How many places in each chunk a new mist pine may stand, scattered, and how likely each is to hold one. */
	private static final int PINES = 4;
	private static final double PINE = 0.32;
	/** How wide a paddy is, roughly, and the share of the swell of the ground that is flooded. */
	private static final int PADDY = 10;
	private static final double PADDY_OVER = 0.66;

	/** How many of the places where water stands beside a fresh cut are left to fall. */
	private static final double FALLS = 0.03;

	private TerraGrowth() {
	}

	/** Whether a level stretch of a terrace is flooded as a paddy: rounded pools, each step with its own. */
	static boolean paddy(final Domain domain, final int x, final int z, final int step) {
		return swell(x, z, PADDY, domain.id() + 97 + step * 31) > PADDY_OVER;
	}

	/** A number in [0, 1) that rises and falls smoothly over the ground, a hill or a hollow every {@code cell} blocks or so. */
	static double swell(final int x, final int z, final int cell, final int salt) {
		int cx = Math.floorDiv(x, cell);
		int cz = Math.floorDiv(z, cell);
		double fx = Math.floorMod(x, cell) / (double) cell;
		double fz = Math.floorMod(z, cell) / (double) cell;
		fx = fx * fx * (3.0 - 2.0 * fx);
		fz = fz * fz * (3.0 - 2.0 * fz);
		double near = TerraShaper.hash(cx, cz, salt) * (1.0 - fx) + TerraShaper.hash(cx + 1, cz, salt) * fx;
		double far = TerraShaper.hash(cx, cz + 1, salt) * (1.0 - fx) + TerraShaper.hash(cx + 1, cz + 1, salt) * fx;
		return near * (1.0 - fz) + far * fz;
	}

	/**
	 * If this column is where a new mist pine stands, grows it whole and says so. Pines are
	 * scattered, never so near the chunk's edge that their crowns would reach out of it.
	 */
	static boolean pine(final ServerLevel level, final LevelChunk chunk, final Domain domain, final int x, final int ground, final int z) {
		boolean stands = false;
		for (int i = 0; i < PINES; i++) {
			int salt = domain.id() + 61 + i * 1009;
			stands |= TerraShaper.hash(x >> 4, z >> 4, salt) < PINE
				&& (x & 15) == 2 + (int) (TerraShaper.hash(x >> 4, z >> 4, salt + 6) * 12.0) && (z & 15) == 2 + (int) (TerraShaper.hash(x >> 4, z >> 4, salt + 10) * 12.0);
		}
		if (!stands || !chunk.getBlockState(new BlockPos(x, ground, z)).is(MistinnBlocks.JADE_TURF)) {
			return false;
		}
		int height = 7 + (int) (TerraShaper.hash(x, z, domain.id() + 73) * 5);
		BlockPos base = new BlockPos(x, ground + 1, z);
		for (int i = 0; i < height; i++) {
			if (!chunk.getBlockState(base.above(i)).isAir()) {
				return false;
			}
		}
		for (int i = 0; i < height; i++) {
			level.setBlock(base.above(i), MistinnBlocks.MIST_PINE_LOG.defaultBlockState(), Block.UPDATE_CLIENTS);
		}
		// a narrow cone of needles: ring by ring from the top down, two wide then one, as pines grow
		BlockState needles = MistinnBlocks.MIST_PINE_LEAVES.defaultBlockState().setValue(LeavesBlock.DISTANCE, 1);
		level.setBlock(base.above(height), needles, Block.UPDATE_CLIENTS);
		for (int layer = 1; layer < height - 2; layer++) {
			int y = height - layer;
			int reach = layer < 2 ? 1 : (layer % 2 == 0 ? 2 : 1);
			for (int dx = -reach; dx <= reach; dx++) {
				for (int dz = -reach; dz <= reach; dz++) {
					if ((dx == 0 && dz == 0) || Math.abs(dx) + Math.abs(dz) > reach + 1 || (reach == 2 && Math.abs(dx) == 2 && Math.abs(dz) == 2)) {
						continue;
					}
					BlockPos leaf = base.offset(dx, y, dz);
					if (chunk.getBlockState(leaf).isAir()) {
						level.setBlock(leaf, needles, Block.UPDATE_CLIENTS);
					}
				}
			}
		}
		return true;
	}

	/** Ground laid open in the side of a cut: earth and stone as the highland has them, and no lava left to run out of it. */
	static void rock(final ServerLevel level, final LevelChunk chunk, final BlockPos at) {
		BlockState state = chunk.getBlockState(at);
		if (state.is(Blocks.LAVA) || state.is(BlockTags.BASE_STONE_OVERWORLD) || state.is(Blocks.GRAVEL)) {
			level.setBlock(at, MistinnBlocks.VEIN_STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
		} else if (state.is(BlockTags.DIRT) && !state.is(MistinnBlocks.JADE_TURF) && !state.is(Blocks.GRASS_BLOCK)) {
			level.setBlock(at, MistinnBlocks.VEIN_SOIL.defaultBlockState(), Block.UPDATE_CLIENTS);
		}
	}

	/**
	 * What stands beside a place just cut open is dressed the same; and a paddy or a stream cut into is banked up with turf,
	 * but for one block here and there, where a thread of water falls.
	 */
	static void dress(final ServerLevel level, final int x, final int y, final int z) {
		for (Direction side : Direction.Plane.HORIZONTAL) {
			BlockPos by = new BlockPos(x + side.getStepX(), y, z + side.getStepZ());
			LevelChunk chunk = level.getChunkSource().getChunkNow(by.getX() >> 4, by.getZ() >> 4);
			if (chunk != null) {
				rock(level, chunk, by);
				BlockState state = chunk.getBlockState(by);
				if (state.is(Blocks.WATER) && TerraShaper.hash(by.getX(), by.getZ(), 167) >= FALLS) {
					level.setBlock(by, (state.getFluidState().isSource() ? MistinnBlocks.JADE_TURF : Blocks.AIR).defaultBlockState(), Block.UPDATE_CLIENTS);
				}
			}
		}
	}

	/** Whether a block (not a log or leaves) is one the land grows, or the highland's turning set there. */
	public static boolean natural(final BlockState state) {
		return GROWN.contains(state.getBlock()) || state.is(BlockTags.SAND) || state.is(BlockTags.FLOWERS)
			|| state.is(BlockTags.DIRT) || state.is(BlockTags.BASE_STONE_OVERWORLD) || state.is(BlockItemTags.COAL_ORES.block())
			|| state.is(BlockItemTags.COPPER_ORES.block()) || state.is(BlockItemTags.IRON_ORES.block()) || state.is(BlockItemTags.GOLD_ORES.block())
			|| state.is(BlockItemTags.LAPIS_ORES.block()) || state.is(BlockItemTags.REDSTONE_ORES.block()) || state.is(BlockItemTags.EMERALD_ORES.block())
			|| state.is(BlockItemTags.DIAMOND_ORES.block());
	}
}
