package life.shizune.mistinn.duel;

import life.shizune.mistinn.world.Builder;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * The hollow in the mountains that 神火村 lies in. The village's floor is a bowl with hills on every side, wooded
 * in autumn leaf low down and bare rock higher up, so that nothing but hill and sky is seen from anywhere in it. One
 * road comes in, from the south through a cut in the rock; a fall comes down the north-east crag into a pond and
 * runs out as a stream along the east side; rice is grown in the west.
 */
final class VillageValley {
	/** How far the bowl's floor reaches east and west, and north and south, of the square. */
	static final int BASIN_X = 50;
	static final int BASIN_Z = 44;
	/** How far the hills are raised beyond the floor's edge. */
	private static final int SPAN = 70;
	/** Where the road's cut begins and where it ends at the mountain's door, and where a hunter comes in on it. */
	private static final int CUT = 40;
	static final int ROAD_END = 88;
	static final int ARRIVAL = 80;
	/** How high a hunter may climb the hills' feet before they are no longer in the village. */
	private static final int FOOT = 7;

	private VillageValley() {
	}

	/** Where the road runs at this distance south: it bends once in the cut, so the village is not seen from the door. */
	static int roadX(final int z) {
		return z <= 46 || z >= 77 ? 0 : Math.round(6.0F * Mth.sin((z - 46) * 0.1013F));
	}

	/** How far this is beyond the floor's edge, in blocks or near enough; below zero on the floor. */
	private static double beyond(final int x, final int z) {
		double r = Math.sqrt((double) x * x / (BASIN_X * BASIN_X) + (double) z * z / (BASIN_Z * BASIN_Z));
		return (r - 1.0) * 46.0;
	}

	/** Whether the hills are raised here: round the floor, and on behind the mountain's door so that nothing lies open past it. */
	private static boolean raised(final int x, final int z) {
		return beyond(x, z) <= SPAN || z > 0 && z <= ROAD_END + 46 && Math.abs(x) <= 52;
	}

	/** How high the ground stands here, from the square's floor. */
	static int height(final int x, final int z) {
		int base = z <= DuelVillage.TERRACE_Z ? DuelVillage.TERRACE : 0;
		double d = beyond(x, z);
		if (d <= 0.0) {
			return base;
		}
		double swell = Math.min(1.0, d / 12.0);
		double h = base + d * 0.95 + d * d * 0.004
			+ swell * (5.0 * Mth.sin(x * 0.09F + 1.3F) * Mth.cos(z * 0.07F) + 3.0 * Mth.sin((x + z) * 0.21F) + 2.0 * Mth.sin(x * 0.37F - z * 0.29F));
		h = Math.max(h, base + Math.min(d, 2.0));
		if (z > CUT && z <= ROAD_END) {
			int off = Math.abs(x - roadX(z));
			if (off <= 3) {
				return 0;
			}
			h = Math.min(h, (off - 3) * 2.6);
		}
		return (int) Math.round(h);
	}

	/** Whether a hunter standing here is in the village: on its floor, on the feet of its hills, or on the road in. */
	static boolean holds(final double x, final double z) {
		int bx = Mth.floor(x);
		int bz = Mth.floor(z);
		if (bz > CUT) {
			return bz <= ROAD_END && Math.abs(bx - roadX(bz)) <= 5;
		}
		return beyond(bx, bz) <= FOOT;
	}

	/** Raises the hills and lays the floor. */
	static void build(final Builder b, final RandomSource random) {
		Block[] stone = {Blocks.STONE, Blocks.STONE, Blocks.ANDESITE, Blocks.TUFF, Blocks.COBBLESTONE, Blocks.MOSSY_COBBLESTONE};
		Block[] leaves = {Blocks.ORANGE_POPLAR_LEAVES, Blocks.RED_POPLAR_LEAVES, Blocks.YELLOW_POPLAR_LEAVES, Blocks.ORANGE_POPLAR_LEAVES};
		int reach = Math.max(BASIN_X, BASIN_Z) + SPAN + 8;
		for (int x = -reach; x <= reach; x++) {
			for (int z = -reach; z <= reach; z++) {
				double d = beyond(x, z);
				if (!raised(x, z)) {
					continue;
				}
				int top = height(x, z);
				int drop = 0;
				for (Direction side : Direction.Plane.HORIZONTAL) {
					int nx = x + side.getStepX();
					int nz = z + side.getStepZ();
					if (raised(nx, nz)) {
						drop = Math.max(drop, top - height(nx, nz));
					}
				}
				for (int y = top - Math.max(3, drop + 1); y < top; y++) {
					b.set(x, y, z, stone[random.nextInt(stone.length)]);
				}
				boolean road = z > CUT && z <= ROAD_END && Math.abs(x - roadX(z)) <= 3;
				boolean bare = drop >= 3 || top > 30 + random.nextInt(10);
				Block cover = bare ? stone[random.nextInt(stone.length)]
					: random.nextInt(9) == 0 ? Blocks.MOSS_BLOCK : random.nextInt(8) == 0 ? Blocks.COARSE_DIRT : d > 3.0 && random.nextInt(7) == 0 ? Blocks.PODZOL : Blocks.GRASS_BLOCK;
				b.set(x, top, z, cover);
				if (bare || road) {
					continue;
				}
				if (d > 4.0 && drop <= 2 && Math.abs(x - roadX(z)) > 6 && random.nextInt(d < 30.0 ? 24 : 40) == 0) {
					if (random.nextInt(5) < 2) {
						VillageKit.pine(b, x, top + 1, z, 6 + random.nextInt(5));
					} else {
						VillageKit.poplar(b, x, top + 1, z, 5 + random.nextInt(3), leaves[random.nextInt(leaves.length)]);
					}
				} else if (random.nextInt(d > 0.0 ? 5 : 11) == 0) {
					b.set(x, top + 1, z, random.nextInt(3) == 0 ? Blocks.FERN : Blocks.SHORT_GRASS);
				}
			}
		}
		road(b, random);
		water(b);
		paddies(b, random);
	}

	/** The road in: paved through the cut, lamps and banners along it, and at its far end the door in the mountain it comes out of. */
	private static void road(final Builder b, final RandomSource random) {
		Block[] paving = {Blocks.STONE_BRICKS, Blocks.STONE_BRICKS, Blocks.COBBLESTONE, Blocks.ANDESITE, Blocks.CRACKED_STONE_BRICKS, Blocks.MOSSY_STONE_BRICKS};
		for (int z = DuelVillage.REACH_Z - 4; z <= ROAD_END; z++) {
			int mid = roadX(z);
			for (int x = mid - 2; x <= mid + 2; x++) {
				b.set(x, 0, z, paving[random.nextInt(paving.length)]);
			}
			if (z > CUT && z % 7 == 3) {
				VillageKit.lamp(b, mid - 3, 1, z);
				VillageKit.lamp(b, mid + 3, 1, z);
			}
			if (z > CUT && z % 7 == 6) {
				banner(b, mid + ((z & 1) == 0 ? 3 : -3), 1, z, (z / 7 & 1) == 0 ? Blocks.WOOL.orange() : Blocks.WOOL.blue());
			}
		}
		// the door in the mountain: the road goes on into the dark, and nobody is let follow it
		for (int z = ROAD_END + 1; z <= ROAD_END + 5; z++) {
			for (int x = -3; x <= 3; x++) {
				for (int y = 0; y <= 6; y++) {
					boolean open = Math.abs(x) <= 2 && y >= 1 && y <= 4 && z <= ROAD_END + 3;
					b.set(x, y, z, open ? Blocks.AIR : y == 0 ? Blocks.STONE_BRICKS : z > ROAD_END + 3 ? Blocks.WOOL.black() : Blocks.DEEPSLATE_BRICKS);
				}
			}
		}
		for (int side : new int[] {-3, 3}) {
			b.fill(side, 1, ROAD_END, side, 5, ROAD_END, Blocks.DARK_OAK_LOG);
		}
		for (int x = -4; x <= 4; x++) {
			b.axis(x, 6, ROAD_END, Blocks.STRIPPED_DARK_OAK_LOG, Direction.Axis.X);
			b.slab(x, 7, ROAD_END, Blocks.DEEPSLATE_TILE_SLAB, false);
		}
		b.hanging(-2, 5, ROAD_END, Blocks.LANTERN);
		b.hanging(2, 5, ROAD_END, Blocks.LANTERN);
		// what was set down by the road: a hand cart, and the stones that count the way
		b.set(4, 1, ARRIVAL - 3, Blocks.BARREL);
		b.set(4, 1, ARRIVAL - 4, Blocks.HAY_BLOCK);
		b.set(4, 2, ARRIVAL - 4, Blocks.BARREL);
		b.set(-4, 1, ARRIVAL + 3, Blocks.MOSSY_COBBLESTONE_WALL);
		b.set(-4, 2, ARRIVAL + 3, Blocks.LANTERN);
	}

	/** A tall banner on a pole, as stand along the road and the street. */
	static void banner(final Builder b, final int x, final int y, final int z, final Block cloth) {
		b.fill(x, y, z, x, y + 5, z, Blocks.DARK_OAK_FENCE);
		b.fill(x, y + 2, z + 1, x, y + 5, z + 1, cloth);
	}

	/** The fall, the pond it drops into on the terrace, and the stream that runs from it down the east side and under the hill. */
	private static void water(final Builder b) {
		int up = DuelVillage.TERRACE;
		// the crag the fall comes down
		for (int x = 46; x <= 58; x++) {
			for (int z = -27; z <= -13; z++) {
				int edge = Math.max(0, Math.max(Math.abs(z + 20) - 3, 47 - x));
				int rough = (x * 13 + z * 7 & 3) - 1;
				int top = Math.max(height(x, z), up + 17 - edge * 2 - (edge > 0 ? rough : 0));
				for (int y = height(x, z) - 2; y <= top; y++) {
					b.set(x, y, z, (x * 7 + y * 3 + z & 3) == 0 ? Blocks.ANDESITE : (x + y + z & 7) == 0 ? Blocks.MOSSY_COBBLESTONE : Blocks.STONE);
				}
				// what has taken root on its ledges
				if (edge > 0 && top > height(x, z)) {
					b.set(x, top, z, (x + z & 3) == 0 ? Blocks.MOSS_BLOCK : Blocks.GRASS_BLOCK);
					if ((x * 5 + z * 3 & 7) == 0) {
						b.set(x, top + 1, z, Blocks.FERN);
					}
				}
			}
		}
		for (int z = -21; z <= -19; z++) {
			for (int x = 48; x <= 56; x++) {
				b.set(x, up + 17, z, Blocks.WATER);
			}
			for (int y = up + 1; y <= up + 17; y++) {
				b.set(46, y, z, Blocks.WATER);
				b.set(47, y, z, y == up + 17 ? Blocks.WATER : Blocks.STONE);
			}
		}
		// the pond
		for (int x = 34; x <= 46; x++) {
			for (int z = -26; z <= -14; z++) {
				double r = Math.sqrt((x - 40) * (x - 40) + (z + 20) * (z + 20));
				if (r <= 5.6) {
					b.set(x, up - 1, z, Blocks.GRAVEL);
					b.set(x, up, z, Blocks.WATER);
					b.clear(x, up + 1, z, x, up + 3, z);
				} else if (r <= 6.6 && beyond(x, z) <= 0.0) {
					b.set(x, up, z, (x + z & 1) == 0 ? Blocks.MOSSY_COBBLESTONE : Blocks.STONE);
				}
			}
		}
		b.set(37, up + 1, -17, Blocks.LILY_PAD);
		b.set(42, up + 1, -23, Blocks.LILY_PAD);
		b.set(39, up + 1, -22, Blocks.LILY_PAD);
		// out of the pond, over the terrace's edge and down the east side
		for (int z = -14; z <= 24; z++) {
			int mid = 40 + Math.round(2.0F * Mth.sin(z * 0.15F));
			int floor = z <= DuelVillage.TERRACE_Z ? up : 0;
			for (int x = mid - 1; x <= mid + 1; x++) {
				b.set(x, floor - 1, z, Blocks.GRAVEL);
				b.set(x, floor, z, Blocks.WATER);
				b.clear(x, floor + 1, z, x, floor + 2, z);
				if (z == DuelVillage.TERRACE_Z + 1) {
					b.fill(x, 1, z, x, up, z, Blocks.WATER);
				}
			}
			if (z % 9 == 4 && floor == 0) {
				b.set(mid - 2, 1, z, Blocks.MOSSY_COBBLESTONE_WALL);
			}
		}
		// where it goes under the hill
		for (int x = 37; x <= 43; x++) {
			for (int y = 1; y <= 3; y++) {
				boolean arch = Math.abs(x - 40) <= 1 && y <= 1;
				if (!arch) {
					b.set(x, y, 25, Blocks.MOSSY_STONE_BRICKS);
				}
			}
		}
		// a plank across it, for whoever lives on the far bank
		for (int x = 37; x <= 43; x++) {
			b.slab(x, 0, 6, Blocks.SPRUCE_SLAB, true);
		}
	}

	/** The rice in the west: beds of standing grain with water let between them, and the path the tillers walk. */
	private static void paddies(final Builder b, final RandomSource random) {
		for (int x = -46; x <= -35; x++) {
			for (int z = -6; z <= 11; z++) {
				if (beyond(x, z) > -2.0) {
					continue;
				}
				boolean ditch = (x + 46) % 4 == 0;
				if (z == 2) {
					b.set(x, 0, z, Blocks.COARSE_DIRT);
					b.clear(x, 1, z, x, 2, z);
				} else if (ditch) {
					b.set(x, 0, z, Blocks.WATER);
					b.clear(x, 1, z, x, 2, z);
				} else {
					b.set(x, 0, z, Blocks.FARMLAND.defaultBlockState().setValue(BlockStateProperties.MOISTURE, 7));
					b.set(x, 1, z, Blocks.WHEAT.defaultBlockState().setValue(BlockStateProperties.AGE_7, 4 + random.nextInt(4)));
				}
			}
		}
		for (int z = -6; z <= 11; z += 17) {
			b.fill(-34, 1, z, -34, 2, z, Blocks.SPRUCE_FENCE);
			b.set(-34, 3, z, Blocks.LANTERN);
		}
		b.set(-34, 1, 4, Blocks.COMPOSTER);
		b.set(-34, 1, 5, Blocks.HAY_BLOCK);
	}
}
