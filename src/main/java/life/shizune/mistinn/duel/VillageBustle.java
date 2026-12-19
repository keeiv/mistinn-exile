package life.shizune.mistinn.duel;

import life.shizune.mistinn.world.Builder;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * What makes 神火村 a place people live in and not a few halls: lanterns strung over the street, banners, the
 * evening market on the road below the gate, more houses on the floor, and the houses up the hillsides whose
 * windows are the first thing seen coming in.
 */
final class VillageBustle {
	private VillageBustle() {
	}

	static void build(final Builder b) {
		lanterns(b);
		market(b);
		houses(b);
		hillside(b);
		well(b);
		washing(b);
	}

	/** Lanterns on chains across the street, and banners beside it. */
	private static void lanterns(final Builder b) {
		for (int z : new int[] {13, 17, 27, 38, 44}) {
			for (int side : new int[] {-3, 3}) {
				b.fill(side, 1, z, side, 5, z, Blocks.DARK_OAK_FENCE);
			}
			for (int x = -2; x <= 2; x++) {
				b.axis(x, 5, z, Blocks.IRON_CHAIN, Direction.Axis.X);
			}
			b.hanging(-1, 4, z, Blocks.LANTERN);
			b.hanging(1, 4, z, Blocks.LANTERN);
		}
		Block[] cloth = {Blocks.WOOL.orange(), Blocks.WOOL.blue(), Blocks.WOOL.white()};
		int n = 0;
		for (int z : new int[] {11, 15, 29}) {
			VillageValley.banner(b, -4, 1, z, cloth[n++ % 3]);
			VillageValley.banner(b, 4, 1, z, cloth[n++ % 3]);
		}
		// round the square, a lantern on every other post
		for (int i = 0; i < 12; i++) {
			double turn = Math.PI * 2.0 * i / 12.0 + 0.26;
			int x = (int) Math.round(Math.sin(turn) * 11.5);
			int z = (int) Math.round(Math.cos(turn) * 10.5);
			if (Math.abs(x) <= 3 || z < -7) {
				continue;
			}
			b.fill(x, 1, z, x, 2, z, Blocks.DARK_OAK_FENCE);
			b.set(x, 3, z, Blocks.LANTERN);
		}
	}

	/** One stall: four posts, a striped shade, and a counter with what is sold on it. */
	private static void stall(final Builder b, final int x0, final int z0, final boolean west, final Block stripe, final Block[] goods) {
		int x1 = x0 + 3;
		int z1 = z0 + 2;
		for (int x : new int[] {x0, x1}) {
			for (int z : new int[] {z0, z1}) {
				b.fill(x, 1, z, x, 3, z, Blocks.SPRUCE_FENCE);
			}
		}
		for (int x = x0 - 1; x <= x1 + 1; x++) {
			for (int z = z0; z <= z1; z++) {
				b.set(x, 4, z, Blocks.SPRUCE_PLANKS);
				b.set(x, 5, z, (x & 1) == 0 ? stripe : Blocks.CARPET.white());
			}
		}
		int front = west ? x1 : x0;
		int back = west ? x0 : x1;
		for (int z = z0; z <= z1; z++) {
			b.set(front, 1, z, Blocks.SPRUCE_PLANKS);
			b.set(back, 1, z, goods[(z - z0) % goods.length]);
		}
		b.set(back, 2, z0, goods[goods.length - 1]);
		b.hanging(front, 3, z0 + 1, Blocks.LANTERN);
	}

	/** The evening market: stalls either side of the road between the gate and the cut. */
	private static void market(final Builder b) {
		stall(b, -9, 36, true, Blocks.CARPET.orange(), new Block[] {Blocks.BARREL, Blocks.PUMPKIN, Blocks.MELON, Blocks.COMPOSTER});
		stall(b, 6, 36, false, Blocks.CARPET.blue(), new Block[] {Blocks.DECORATED_POT, Blocks.BARREL, Blocks.DECORATED_POT, Blocks.FLOWER_POT});
		stall(b, -9, 41, true, Blocks.CARPET.blue(), new Block[] {Blocks.SMOKER, Blocks.BARREL, Blocks.HAY_BLOCK, Blocks.BARREL});
		stall(b, 6, 41, false, Blocks.CARPET.orange(), new Block[] {Blocks.LOOM, Blocks.WOOL.blue(), Blocks.WOOL.lightBlue(), Blocks.WOOL.orange()});
		// benches for whoever is eating
		for (int z = 37; z <= 38; z++) {
			b.stairs(-4, 1, z, Blocks.SPRUCE_STAIRS, Direction.WEST, false);
			b.stairs(4, 1, z + 5, Blocks.SPRUCE_STAIRS, Direction.EAST, false);
		}
		VillageKit.fire(b, -11, 1, 39, false);
		b.set(11, 1, 39, Blocks.CAULDRON);
	}

	/** One small house on the floor, its door on the side given. */
	private static void house(final Builder b, final int x0, final int z0, final int x1, final int z1, final int y, final Direction door) {
		VillageKit.frame(b, x0, z0, x1, z1, y, 4, Blocks.SPRUCE_PLANKS, "");
		VillageKit.roof(b, x0, z0, x1, z1, y + 4, x1 - x0 >= z1 - z0);
		int mx = (x0 + x1) / 2;
		int mz = (z0 + z1) / 2;
		switch (door) {
			case EAST -> b.door(x1, y + 1, mz, Blocks.SPRUCE_DOOR, Direction.EAST, false);
			case WEST -> b.door(x0, y + 1, mz, Blocks.SPRUCE_DOOR, Direction.WEST, false);
			case SOUTH -> b.door(mx, y + 1, z1, Blocks.SPRUCE_DOOR, Direction.SOUTH, false);
			default -> b.door(mx, y + 1, z0, Blocks.SPRUCE_DOOR, Direction.NORTH, false);
		}
		boolean alongX = door.getAxis() == Direction.Axis.X;
		if (alongX) {
			b.set(mx, y + 2, z0, Blocks.GLASS_PANE);
			b.set(mx, y + 2, z1, Blocks.GLASS_PANE);
		} else {
			b.set(x0, y + 2, mz, Blocks.GLASS_PANE);
			b.set(x1, y + 2, mz, Blocks.GLASS_PANE);
		}
		VillageKit.beam(b, x0 + 1, x1 - 1, y + 4, mz);
		b.hanging(mx, y + 3, mz, Blocks.LANTERN);
		// a straight aisle in from the sill; the bed along the wall opposite the supplies
		b.set(x0 + 1, y + 1, z0 + 1, Blocks.BARREL);
		b.set(x0 + 1, y + 2, z0 + 1, Blocks.FLOWER_POT);
		b.bed(x1 - 1, y + 1, z1 - 1, Blocks.BED.blue(), z1 - z0 >= 6 ? Direction.SOUTH : Direction.EAST);
		b.set(x0 + 1, y + 1, z1 - 1, Blocks.BOOKSHELF);
		b.set(mx, y + 1, mz, Blocks.CARPET.orange());
		int dx = alongX ? (door == Direction.EAST ? x1 : x0) : mx;
		int dz = alongX ? mz : (door == Direction.SOUTH ? z1 : z0);
		int stepX = dx + door.getStepX();
		int stepZ = dz + door.getStepZ();
		b.clear(stepX, y + 1, stepZ, stepX, y + 3, stepZ);
		b.set(stepX, y, stepZ, Blocks.POLISHED_ANDESITE);
		b.footing(stepX, y, stepZ, Blocks.COBBLESTONE, 8);
		// a lantern by the door, lit for whoever is still out
		int lx = alongX ? (door == Direction.EAST ? x1 + 1 : x0 - 1) : mx + 2;
		int lz = alongX ? mz + 2 : (door == Direction.SOUTH ? z1 + 1 : z0 - 1);
		b.fill(lx, y + 1, lz, lx, y + 2, lz, Blocks.DARK_OAK_FENCE);
		b.set(lx, y + 3, lz, Blocks.LANTERN);
	}

	/** More houses on the floor: the west bank past the rice, the east bank over the plank, and by the lower street. */
	private static void houses(final Builder b) {
		house(b, -42, 15, -35, 21, 0, Direction.EAST);
		house(b, -33, 24, -27, 30, 0, Direction.EAST);
		house(b, 28, 15, 35, 21, 0, Direction.WEST);
		house(b, 27, 25, 33, 31, 0, Direction.WEST);
		house(b, 28, -9, 34, -3, 0, Direction.WEST);
		house(b, 15, 31, 22, 37, 0, Direction.WEST);
		house(b, -24, 32, -17, 38, 0, Direction.EAST);
	}

	/**
	 * Houses up the hillsides. Nobody walks to them: each stands on a shelf walled up from the slope, with a lit
	 * window and a lantern out, so that the hills round the village are lived in as far up as can be seen.
	 */
	private static void hillside(final Builder b) {
		int[][] shelves = {{-58, -4}, {-60, 16}, {-52, 34}, {57, 6}, {59, 26}, {52, -34}, {-34, -52}, {30, -54}, {-12, -60}, {-70, 2}, {70, 14}, {-44, 48}, {44, 50},
			{-78, -22}, {76, -8}, {10, -72}};
		for (int[] shelf : shelves) {
			int cx = shelf[0];
			int cz = shelf[1];
			int y = VillageValley.height(cx, cz) + 1;
			for (int x = cx - 4; x <= cx + 4; x++) {
				for (int z = cz - 4; z <= cz + 4; z++) {
					for (int f = VillageValley.height(x, z); f <= y; f++) {
						b.set(x, f, z, f == y ? Blocks.COARSE_DIRT : (x + f + z & 1) == 0 ? Blocks.COBBLESTONE : Blocks.MOSSY_COBBLESTONE);
					}
					b.clear(x, y + 1, z, x, y + 9, z);
				}
			}
			// the door looks down into the village
			Direction door = Math.abs(cx) > Math.abs(cz) ? cx > 0 ? Direction.WEST : Direction.EAST : cz > 0 ? Direction.NORTH : Direction.SOUTH;
			house(b, cx - 3, cz - 2, cx + 3, cz + 2, y, door);
			VillageValley.banner(b, cx + 4, y + 1, cz - 4, (cx + cz & 1) == 0 ? Blocks.WOOL.orange() : Blocks.WOOL.white());
		}
	}

	/** The well, where the lower street's people draw their water and stand about. */
	private static void well(final Builder b) {
		int x = -17;
		int z = 24;
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				b.set(x + dx, 1, z + dz, dx == 0 && dz == 0 ? Blocks.WATER : Blocks.MOSSY_STONE_BRICKS);
				b.set(x + dx, 0, z + dz, Blocks.STONE_BRICKS);
			}
		}
		for (int dx : new int[] {-1, 1}) {
			b.fill(x + dx, 2, z, x + dx, 4, z, Blocks.SPRUCE_FENCE);
		}
		for (int dx = -1; dx <= 1; dx++) {
			b.slab(x + dx, 5, z, Blocks.DEEPSLATE_TILE_SLAB, false);
		}
		b.set(x, 4, z, Blocks.IRON_CHAIN);
		b.set(x + 2, 1, z + 1, Blocks.BARREL);
		b.set(x - 2, 1, z - 1, Blocks.CAULDRON);
	}

	/** Washing on lines between the houses, and wood stacked for the winter. */
	private static void washing(final Builder b) {
		int[][] lines = {{-34, 22}, {30, 23}};
		Block[] cloth = {Blocks.CARPET.white(), Blocks.CARPET.lightBlue(), Blocks.CARPET.blue(), Blocks.CARPET.white(), Blocks.CARPET.orange()};
		for (int[] line : lines) {
			b.fill(line[0], 1, line[1], line[0], 2, line[1], Blocks.SPRUCE_FENCE);
			b.fill(line[0] + 5, 1, line[1], line[0] + 5, 2, line[1], Blocks.SPRUCE_FENCE);
			for (int i = 0; i <= 5; i++) {
				b.set(line[0] + i, 3, line[1], Blocks.SPRUCE_FENCE);
				if (i > 0 && i < 5) {
					b.set(line[0] + i, 4, line[1], cloth[(i + line[1]) % cloth.length]);
				}
			}
		}
		for (int[] pile : new int[][] {{-26, 20}, {20, 20}, {-36, 31}, {36, 12}}) {
			for (int i = 0; i < 3; i++) {
				b.axis(pile[0] + i, 1, pile[1], Blocks.SPRUCE_LOG, Direction.Axis.Z);
				if (i < 2) {
					b.axis(pile[0] + i, 2, pile[1], Blocks.DARK_OAK_LOG, Direction.Axis.Z);
				}
			}
		}
	}
}
