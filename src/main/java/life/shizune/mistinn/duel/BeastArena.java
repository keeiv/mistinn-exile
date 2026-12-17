package life.shizune.mistinn.duel;

import life.shizune.mistinn.world.Builder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * The places 歷戰 great beasts are met in: for each body an island of its own ground on the duel ground's sea, a floor
 * wide enough for the longest of them to turn on, a rim of the same ground, what stands on it ({@link BeastSet}), and past
 * the rim a wall and a roof of barrier that nothing breaks and nothing is thrown over. Built whole before every fight, so
 * whatever the last one left is gone.
 */
final class BeastArena {
	/** How deep the island goes under its floor, and how high over it the roof is. */
	private static final int DEPTH = 4;
	private static final int ROOF = 40;
	/** How high over the floor the last fight's leavings are cleared. */
	private static final int CLEAR = 16;

	/** A place's ground: three floor blocks (most to least), what is under it, and the rim's. */
	private record Ground(Block main, Block second, Block third, Block under, Block rim) {
	}

	private BeastArena() {
	}

	static void build(final ServerLevel level, final BeastStage stage) {
		RandomSource random = RandomSource.create(0x42454153L + stage.ordinal());
		Builder b = new Builder(level, stage.origin, random);
		Ground ground = ground(stage);
		int reach = stage.reach;
		for (int x = -reach - 2; x <= reach + 2; x++) {
			for (int z = -reach - 2; z <= reach + 2; z++) {
				double r = Math.sqrt(x * x + z * z);
				if (r > reach + 2.5) {
					continue;
				}
				b.clear(x, 1, z, x, CLEAR, z);
				if (r > reach + 1.5) {
					// the wall: from the sea to the roof, and nothing seen of it
					b.fill(x, -DEPTH, z, x, ROOF, z, Blocks.BARRIER);
					continue;
				}
				b.fill(x, -DEPTH, z, x, -1, z, ground.under());
				float roll = random.nextFloat();
				b.set(x, 0, z, r > reach - 1.0 ? ground.rim() : roll < 0.6F ? ground.main() : roll < 0.85F ? ground.second() : ground.third());
				b.set(x, ROOF, z, Blocks.BARRIER);
			}
		}
		BeastSet.of(stage).build(b);
		b.settle();
	}

	private static Ground ground(final BeastStage stage) {
		return switch (stage) {
			case HEAVYFOOT -> new Ground(Blocks.STONE, Blocks.ANDESITE, Blocks.COARSE_DIRT, Blocks.STONE, Blocks.COBBLESTONE);
			case WINGCLAW -> new Ground(Blocks.BLACKSTONE, Blocks.BASALT, Blocks.MAGMA_BLOCK, Blocks.BLACKSTONE, Blocks.POLISHED_BLACKSTONE);
			case FURFANG -> new Ground(Blocks.SNOW_BLOCK, Blocks.PACKED_ICE, Blocks.STONE, Blocks.STONE, Blocks.SNOW_BLOCK);
			case SWIFTFANG -> new Ground(Blocks.GRASS_BLOCK, Blocks.COARSE_DIRT, Blocks.MOSSY_COBBLESTONE, Blocks.DIRT, Blocks.GRASS_BLOCK);
			case LONGSCALE -> new Ground(Blocks.SAND, Blocks.SANDSTONE, Blocks.SMOOTH_SANDSTONE, Blocks.SANDSTONE, Blocks.CUT_SANDSTONE);
			case SHELLBACK -> new Ground(Blocks.SAND, Blocks.GRAVEL, Blocks.CLAY, Blocks.SANDSTONE, Blocks.GRAVEL);
			case JOINTLEG -> new Ground(Blocks.MOSS_BLOCK, Blocks.PODZOL, Blocks.ROOTED_DIRT, Blocks.DIRT, Blocks.MOSSY_COBBLESTONE);
			case LEAPER -> new Ground(Blocks.MUD, Blocks.PACKED_MUD, Blocks.MUDDY_MANGROVE_ROOTS, Blocks.MUD, Blocks.MUD_BRICKS);
			case ELDER -> new Ground(Blocks.CALCITE, Blocks.TUFF, Blocks.SMOOTH_BASALT, Blocks.TUFF, Blocks.CHISELED_TUFF_BRICKS);
			case CINDERBACK -> new Ground(Blocks.RED_SAND, Blocks.TERRACOTTA, Blocks.MAGMA_BLOCK, Blocks.RED_SANDSTONE, Blocks.DYED_TERRACOTTA.orange());
			case GRINDMAW -> new Ground(Blocks.DEEPSLATE, Blocks.TUFF, Blocks.COBBLED_DEEPSLATE, Blocks.DEEPSLATE, Blocks.POLISHED_DEEPSLATE);
		};
	}

	/** What hangs in a place's air: snow on the field, ash over the ridge, mist round the peak, embers off the badlands. */
	static void air(final ServerLevel level, final BeastStage stage, final long now) {
		if (now % 4L != 0L) {
			return;
		}
		double x = stage.origin.getX() + 0.5;
		double y = stage.origin.getY() + 4.0;
		double z = stage.origin.getZ() + 0.5;
		double spread = stage.reach * 0.6;
		switch (stage) {
			case FURFANG -> level.sendParticles(ParticleTypes.SNOWFLAKE, x, y + 6.0, z, 4, spread, 2.0, spread, 0.01);
			case WINGCLAW, CINDERBACK -> level.sendParticles(ParticleTypes.WHITE_ASH, x, y, z, 6, spread, 3.0, spread, 0.01);
			case ELDER -> level.sendParticles(ParticleTypes.CLOUD, x, y, z, 2, spread, 2.0, spread, 0.002);
			case GRINDMAW -> level.sendParticles(ParticleTypes.MYCELIUM, x, y, z, 6, spread, 3.0, spread, 0.0);
			default -> {
			}
		}
	}
}
