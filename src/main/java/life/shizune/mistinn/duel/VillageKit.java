package life.shizune.mistinn.duel;

import life.shizune.mistinn.world.Builder;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;

/** The shapes 神火村 is built of: its roofs, frames, lamp posts and the small things that stand about. */
final class VillageKit {
	private VillageKit() {
	}

	/**
	 * A tiled gable roof over the rectangle, its eaves a block past it and its ridge along x ({@code alongX}) or z;
	 * the gable ends are closed with plaster. {@code y} is the eaves' height.
	 */
	static void roof(final Builder b, final int x0, final int z0, final int x1, final int z1, final int y, final boolean alongX) {
		// roofs on posts (the lookout, the smoke vent) have no framed walls to carry the eaves
		beam(b, x0, x1, y, z0);
		beam(b, x0, x1, y, z1);
		for (int z = z0 + 1; z < z1; z++) {
			b.axis(x0, y, z, Blocks.DARK_OAK_LOG, Direction.Axis.Z);
			b.axis(x1, y, z, Blocks.DARK_OAK_LOG, Direction.Axis.Z);
		}
		int lo = (alongX ? z0 : x0) - 1;
		int hi = (alongX ? z1 : x1) + 1;
		int from = (alongX ? x0 : z0) - 1;
		int to = (alongX ? x1 : z1) + 1;
		for (int i = 0; lo + i <= hi - i; i++) {
			int a = lo + i;
			int c = hi - i;
			for (int along = from; along <= to; along++) {
				if (a == c) {
					put(b, alongX, along, y + i, a, Blocks.DEEPSLATE_TILE_SLAB, null);
				} else {
					put(b, alongX, along, y + i, a, Blocks.DEEPSLATE_TILE_STAIRS, alongX ? Direction.SOUTH : Direction.EAST);
					put(b, alongX, along, y + i, c, Blocks.DEEPSLATE_TILE_STAIRS, alongX ? Direction.NORTH : Direction.WEST);
				}
				boolean end = along == from + 1 || along == to - 1;
				// the first course is the timber beam; each higher one is closed right up to both slopes
				if (end && i > 1) {
					for (int in = a; in <= c; in++) {
						put(b, alongX, along, y + i - 1, in, Blocks.CALCITE, null);
					}
				}
			}
			if (a + 1 == c) {
				// an even span closes on a pair of stairs: a line of slabs caps the seam
				for (int along = from; along <= to; along++) {
					put(b, alongX, along, y + i + 1, a, Blocks.DEEPSLATE_TILE_SLAB, null);
					put(b, alongX, along, y + i + 1, c, Blocks.DEEPSLATE_TILE_SLAB, null);
				}
			}
		}
		// the eaves turn up at the four corners
		for (int[] corner : new int[][] {{from, lo}, {from, hi}, {to, lo}, {to, hi}}) {
			put(b, alongX, corner[0], y + 1, corner[1], Blocks.DEEPSLATE_TILE_SLAB, null);
		}
	}

	private static void put(final Builder b, final boolean alongX, final int along, final int y, final int across, final Block block, final Direction facing) {
		int x = alongX ? along : across;
		int z = alongX ? across : along;
		if (facing != null) {
			b.stairs(x, y, z, block, facing, false);
		} else if (block == Blocks.DEEPSLATE_TILE_SLAB) {
			b.slab(x, y, z, block, false);
		} else {
			b.set(x, y, z, block);
		}
	}

	/**
	 * A timber-framed house: a floor, dark posts at the corners and every fourth block, plaster between them up
	 * to the roof beam. A side named in {@code open} (N, S, E, W) is left without a wall.
	 */
	static void frame(final Builder b, final int x0, final int z0, final int x1, final int z1, final int y, final int height, final Block floor, final String open) {
		b.fill(x0, y, z0, x1, y, z1, floor);
		b.clear(x0, y + 1, z0, x1, y + height + 6, z1);
		for (int x = x0; x <= x1; x++) {
			for (int z = z0; z <= z1; z++) {
				boolean north = z == z0;
				boolean south = z == z1;
				boolean west = x == x0;
				boolean east = x == x1;
				if (!north && !south && !west && !east) {
					continue;
				}
				boolean corner = (north || south) && (west || east);
				boolean post = corner || (north || south ? (x - x0) % 4 == 0 : (z - z0) % 4 == 0);
				boolean gone = !corner && (north && open.contains("N") || south && open.contains("S") || west && open.contains("W") || east && open.contains("E"));
				if (gone) {
					continue;
				}
				for (int h = 1; h < height; h++) {
					b.set(x, y + h, z, post ? Blocks.DARK_OAK_LOG : h == 1 ? Blocks.SPRUCE_PLANKS : Blocks.CALCITE);
				}
			}
		}
	}

	/** A load-bearing crossbeam for lamps and the open bays beneath a roof. */
	static void beam(final Builder b, final int x0, final int x1, final int y, final int z) {
		for (int x = x0; x <= x1; x++) {
			b.axis(x, y, z, Blocks.DARK_OAK_LOG, Direction.Axis.X);
		}
	}

	/** A lamp post: a wall of stone, a fence, and a lantern on an arm. */
	static void lamp(final Builder b, final int x, final int y, final int z) {
		b.set(x, y, z, Blocks.COBBLED_DEEPSLATE_WALL);
		b.set(x, y + 1, z, Blocks.DARK_OAK_FENCE);
		b.set(x, y + 2, z, Blocks.DARK_OAK_FENCE);
		b.set(x, y + 3, z, Blocks.LANTERN);
	}

	/** A fire that does not spread, smoking high or low. */
	static void fire(final Builder b, final int x, final int y, final int z, final boolean high) {
		if (high) {
			b.set(x, y - 1, z, Blocks.HAY_BLOCK);
		}
		b.set(x, y, z, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true).setValue(CampfireBlock.SIGNAL_FIRE, high));
	}

	/** A brazier on a stone foot. */
	static void brazier(final Builder b, final int x, final int y, final int z) {
		b.set(x, y, z, Blocks.POLISHED_DEEPSLATE_WALL);
		fire(b, x, y + 1, z, false);
	}

	/** A pine: a bare trunk and three flat tiers of needles, as the mountain wind leaves them. */
	static void pine(final Builder b, final int x, final int y, final int z, final int height) {
		for (int h = 0; h <= height; h++) {
			b.set(x, y + h, z, Blocks.SPRUCE_LOG);
		}
		int[][] tiers = {{height - 3, 2}, {height - 1, 2}, {height + 1, 1}};
		for (int[] tier : tiers) {
			for (int dx = -tier[1]; dx <= tier[1]; dx++) {
				for (int dz = -tier[1]; dz <= tier[1]; dz++) {
					int offset = tier[0] == height - 3 ? 1 : 0;
					if (Math.abs(dx) + Math.abs(dz) <= tier[1] + 1 && (dx + offset != 0 || dz != 0 || tier[0] > height)) {
						b.set(x + dx + offset, y + tier[0], z + dz, Blocks.SPRUCE_LEAVES.defaultBlockState()
							.setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.PERSISTENT, true));
					}
				}
			}
		}
	}

	/** A poplar in its autumn leaf: a pale trunk and a round head of orange, red or yellow, as the village's trees all are. */
	static void poplar(final Builder b, final int x, final int y, final int z, final int height, final Block leaves) {
		for (int dx = -3; dx <= 3; dx++) {
			for (int dz = -3; dz <= 3; dz++) {
				for (int dy = -2; dy <= 3; dy++) {
					double r = Math.sqrt(dx * dx + dz * dz + dy * dy * 1.6);
					if (r <= 3.2 && (r < 2.4 || b.random().nextInt(3) != 0)) {
						b.set(x + dx, y + height + dy, z + dz, leaves.defaultBlockState()
							.setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.PERSISTENT, true));
					}
				}
			}
		}
		for (int h = 0; h < height + 1; h++) {
			b.set(x, y + h, z, Blocks.POPLAR_LOG);
		}
	}
}
