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

	/** How far south the hills go on behind the door, past what a map held at the arrival shows. */
	private static final int BEHIND = ROAD_END + 70;
	/** How far from the square the hills are built out to, every way, and southward behind the door. */
	static final int REACH = Math.max(BASIN_X, BASIN_Z) + SPAN + 8;
	static final int REACH_SOUTH = Math.max(REACH, BEHIND);

	/** Whether the hills are raised here: round the floor, and on behind the mountain's door so that nothing lies open past it. */
	private static boolean raised(final int x, final int z) {
		return beyond(x, z) <= SPAN || z > 0 && z <= BEHIND && Math.abs(x) <= 76;
	}

	/** How high the ground stands here, from the square's floor. */
	static int height(final int x, final int z) {
		int base = z <= DuelVillage.TERRACE_Z ? DuelVillage.TERRACE : 0;
		double d = Math.min(beyond(x, z), SPAN);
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
		for (int x = -REACH; x <= REACH; x++) {
			for (int z = -REACH; z <= REACH_SOUTH; z++) {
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
		for (int z = ROAD_END + 1; z <= ROAD_END + 12; z++) {
			for (int x = -3; x <= 3; x++) {
				for (int y = 0; y <= 6; y++) {
					boolean open = Math.abs(x) <= 2 && y >= 1 && y <= 4 && z <= ROAD_END + 10;
					b.set(x, y, z, open ? Blocks.AIR : y == 0 ? Blocks.COBBLED_DEEPSLATE : Blocks.DEEPSLATE_BRICKS);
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

	/** How high the fall's rock stands over one column: full at the notch, falling away to the hill on three sides. */
	private static int crag(final int x, final int z) {
		double across = Mth.clamp(1.0 - (Math.abs(z + 20.5) - 7.0 - Math.sin(x * 0.7) * 1.5) / 7.0, 0.0, 1.0);
		double front = Mth.clamp((x - 44.5) / 2.5, 0.0, 1.0);
		double back = x > 58 ? Mth.clamp(1.0 - (x - 58) / 16.0, 0.0, 1.0) : 1.0;
		double shape = across * across * (3.0 - 2.0 * across) * front * back;
		double rough = Math.sin(x * 0.9 + z * 0.5) * 1.6 + Math.sin(z * 0.8 - x * 0.4) * 2.2 - (z > -19 ? 3.0 : 0.0);
		return Math.max(height(x, z), DuelVillage.TERRACE + (int) Math.round(18.0 * shape + rough * across));
	}

	/** The fall, the pond it drops into on the terrace, and the stream that runs from it down the east side and under the hill. */
	private static void water(final Builder b) {
		int up = DuelVillage.TERRACE;
		// the crag the fall comes down: a shoulder of the hill, not a tower
		for (int x = 45; x <= 74; x++) {
			for (int z = -38; z <= -3; z++) {
				int top = crag(x, z);
				int ground = height(x, z);
				if (top <= ground) {
					continue;
				}
				for (int y = ground - 2; y <= top; y++) {
					boolean worn = (x + y * 5 + z & 7) == 0;
					boolean loose = (x * 3 + y + z * 5 & 15) == 0;
					b.set(x, y, z, (x * 7 + y * 3 + z & 3) == 0 ? Blocks.ANDESITE : worn ? Blocks.MOSSY_COBBLESTONE : loose ? Blocks.COBBLESTONE : Blocks.STONE);
				}
				// what has taken root on it
				if (crag(x - 1, z) < top - 2 && x > 47) {
					continue;
				}
				b.set(x, top, z, (x + z & 3) == 0 ? Blocks.MOSS_BLOCK : Blocks.GRASS_BLOCK);
				if ((x * 5 + z * 3 & 7) == 0) {
					b.set(x, top + 1, z, Blocks.FERN);
				}
			}
		}
		int lip = up + 17;
		int shelf = up + 11;
		// the spring's run along the top, open to the sky
		b.clear(48, lip + 1, -21, 57, lip + 8, -20);
		b.fill(48, shelf, -22, 57, lip - 1, -19, Blocks.STONE);
		b.fill(49, lip, -21, 57, lip, -20, Blocks.WATER);
		// the first drop, into a basin halfway down
		b.clear(46, shelf + 1, -22, 47, lip + 8, -19);
		b.fill(46, up, -23, 48, shelf - 1, -18, Blocks.STONE);
		b.fill(46, shelf, -23, 48, shelf, -18, Blocks.MOSSY_COBBLESTONE);
		b.fill(46, shelf, -21, 48, shelf, -20, Blocks.WATER);
		b.fill(48, shelf + 1, -21, 48, lip, -20, Blocks.WATER);
		b.set(47, shelf + 1, -22, Blocks.MOSSY_COBBLESTONE);
		b.set(46, shelf + 1, -19, Blocks.STONE);
		b.set(47, shelf + 1, -19, Blocks.FERN);
		// the second, which spreads on the rock before it reaches the pond
		b.clear(45, up + 1, -23, 45, lip + 8, -18);
		b.fill(45, up + 1, -21, 45, shelf, -20, Blocks.WATER);
		b.fill(45, up + 1, -22, 45, up + 5, -19, Blocks.WATER);
		b.set(45, up + 6, -22, Blocks.MOSSY_COBBLESTONE);
		b.set(45, up + 6, -19, Blocks.STONE);
		b.set(45, up + 7, -19, Blocks.MOSSY_COBBLESTONE_WALL);
		// the fall catches what light there is: the dusk would leave it a black wall otherwise
		for (int y = up + 3; y <= lip; y += 4) {
			b.set(y > shelf ? 47 : 44, y + 1, y > shelf ? -22 : -23, Blocks.LIGHT);
			b.set(y > shelf ? 47 : 44, y + 1, y > shelf ? -19 : -18, Blocks.LIGHT);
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
		// what the fall has brought down, and the lamps somebody keeps lit for it
		b.set(44, up + 1, -23, Blocks.MOSSY_COBBLESTONE);
		b.set(44, up + 1, -18, Blocks.STONE);
		b.set(43, up + 1, -24, Blocks.MOSSY_COBBLESTONE);
		b.set(44, up + 2, -18, Blocks.MOSS_CARPET);
		for (int[] at : new int[][] {{36, -14}, {34, -24}, {44, -26}}) {
			b.set(at[0], up + 1, at[1], Blocks.MOSSY_COBBLESTONE_WALL);
			b.set(at[0], up + 2, at[1], Blocks.LANTERN);
		}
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
