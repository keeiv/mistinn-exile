package life.shizune.mistinn.dev;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;
import org.jspecify.annotations.Nullable;

/**
 * The developer world's land. Round the spawn a paved floor with a line every sixteen blocks, to measure by; beyond it
 * grass, as level as the floor; to the south a beach and a sea that deepens slowly, for ships and landings; to the north
 * hills, for whatever has to cope with a slope. Nothing grows or stands on any of it that was not put there.
 */
public final class DevGround extends ChunkGenerator {
	public static final MapCodec<DevGround> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
		BiomeSource.CODEC.fieldOf("biome_source").forGetter(ChunkGenerator::getBiomeSource)
	).apply(i, DevGround::new));

	/** The level the floor's top blocks lie at. */
	public static final int FLOOR = 63;
	public static final int SEA_LEVEL = 63;
	/** The paved floor's edges. */
	public static final int PAVED_X = 192;
	public static final int PAVED_NORTH = -144;
	public static final int PAVED_SOUTH = 144;
	/** Where the beach begins, going south, and how deep the sea gets. */
	public static final int SHORE = 208;
	public static final int DEEPEST = 26;
	/** Blocks southward for each block the sea floor goes down. */
	private static final int FALL = 5;
	/** Where the hills begin, going north, how far they take to rise, and how high they get. */
	public static final int HILLS = -448;
	private static final int RISE = 96;
	private static final int HIGHEST = 34;

	public DevGround(final BiomeSource biomes) {
		super(biomes);
	}

	@Override
	protected MapCodec<DevGround> codec() {
		return CODEC;
	}

	/** The height of the topmost solid block of a column. */
	public static int top(final int x, final int z) {
		if (z >= SHORE) {
			return FLOOR - Math.min(DEEPEST, (z - SHORE) / FALL);
		}
		if (z < HILLS) {
			double rise = Math.min(1.0, (HILLS - z) / (double) RISE);
			double roll = 0.5 + 0.28 * Math.sin(x * 0.031) * Math.cos(z * 0.027) + 0.22 * Math.sin(x * 0.011 + z * 0.017);
			return FLOOR + (int) Math.round(HIGHEST * rise * roll);
		}
		return FLOOR;
	}

	/** What the topmost block of a column is. */
	public static BlockState cover(final int x, final int z) {
		if (z >= SHORE) {
			return Blocks.SAND.defaultBlockState();
		}
		if (Math.abs(x) <= PAVED_X && z >= PAVED_NORTH && z <= PAVED_SOUTH) {
			boolean line = Math.floorMod(x, 16) == 0 || Math.floorMod(z, 16) == 0;
			return (line ? Blocks.CONCRETE.gray() : Blocks.CONCRETE.lightGray()).defaultBlockState();
		}
		return Blocks.GRASS_BLOCK.defaultBlockState();
	}

	/** The block at this height of a column. */
	static BlockState at(final int x, final int y, final int z, final int minY) {
		int top = top(x, z);
		if (y > top) {
			return y < SEA_LEVEL ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState();
		}
		if (y == minY) {
			return Blocks.BEDROCK.defaultBlockState();
		}
		if (y == top) {
			return cover(x, z);
		}
		if (y > top - 4) {
			return (z >= SHORE ? Blocks.SANDSTONE : Blocks.DIRT).defaultBlockState();
		}
		return (y < 0 ? Blocks.DEEPSLATE : Blocks.STONE).defaultBlockState();
	}

	@Override
	public CompletableFuture<ChunkAccess> buildTerrain(final ChunkAccess chunk, final Blender blender, final RandomState random, final StructureManager structures,
		final BiomeManager biomes, final @Nullable WorldGenRegion carverBiomes, final Set<Holder<Biome>> possible) {
		Heightmap floor = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.OCEAN_FLOOR_WG);
		Heightmap surface = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.WORLD_SURFACE_WG);
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		int minX = chunk.getPos().getMinBlockX();
		int minZ = chunk.getPos().getMinBlockZ();
		for (int x = 0; x < 16; x++) {
			for (int z = 0; z < 16; z++) {
				int top = Math.max(top(minX + x, minZ + z), SEA_LEVEL - 1);
				for (int y = chunk.getMinY(); y <= top; y++) {
					BlockState state = at(minX + x, y, minZ + z, chunk.getMinY());
					chunk.setBlockState(pos.set(x, y, z), state);
					floor.update(x, y, z, state);
					surface.update(x, y, z, state);
				}
			}
		}
		return CompletableFuture.completedFuture(chunk);
	}

	/** Nothing grows of itself: what is to stand here is put here. */
	@Override
	public void applyBiomeDecoration(final WorldGenLevel level, final ChunkAccess chunk, final StructureManager structures) {
	}

	@Override
	public void spawnOriginalMobs(final WorldGenRegion region) {
	}

	@Override
	public int getSpawnHeight(final LevelHeightAccessor heights) {
		return FLOOR + 1;
	}

	@Override
	public int getGenDepth() {
		return 384;
	}

	@Override
	public int getSeaLevel() {
		return SEA_LEVEL;
	}

	@Override
	public int getMinY() {
		return -64;
	}

	@Override
	public int getBaseHeight(final int x, final int z, final Heightmap.Types type, final LevelHeightAccessor heights, final RandomState random) {
		int top = top(x, z);
		boolean throughWater = type == Heightmap.Types.OCEAN_FLOOR || type == Heightmap.Types.OCEAN_FLOOR_WG;
		return (throughWater ? top : Math.max(top, SEA_LEVEL - 1)) + 1;
	}

	@Override
	public NoiseColumn getBaseColumn(final int x, final int z, final LevelHeightAccessor heights, final RandomState random) {
		BlockState[] column = new BlockState[Math.max(top(x, z), SEA_LEVEL - 1) - heights.getMinY() + 1];
		for (int i = 0; i < column.length; i++) {
			column[i] = at(x, heights.getMinY() + i, z, heights.getMinY());
		}
		return new NoiseColumn(heights.getMinY(), column);
	}

	@Override
	public void addDebugScreenInfo(final List<String> lines, final RandomState random, final BlockPos feet, final SamplerContext sampler) {
	}
}
