package life.shizune.mistinn.world;

import life.shizune.mistinn.registry.MistinnBlocks;
import life.shizune.mistinn.registry.MistinnEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** The lighthouse on the misted shore: a stone tower with a stair round its hollow, a bell landing, a gallery and the keeper's cottage. */
public final class Lighthouse {
	private Lighthouse() {
	}

	/** Height of the lamp room floor above the ground. */
	public static final int LAMP_ROOM = 21;

	/** The spiral stair climbs this many blocks per turn. */
	private static final int TURN = 10;

	/** The tower's hollow: the stair runs between the weight shaft and the wall. */
	private static final double HOLLOW = 3.0;

	private static final double SHAFT = 1.6;

	/**
	 * 霧岸燈塔: a dead lighthouse on the shore. A golden bell waits by the door in a little stone
	 * shrine; the tower, banded in salt-white and streaked with salt below every window, tapers to
	 * a corbelled gallery. Inside, a spiral stair climbs round the shaft that once held the lamp's
	 * clockwork weight: the cable has snapped, the weight lies smashed on the floor, and the chain
	 * hangs short. Halfway up is the keeper's landing with the supplies. At the top, the lamp room
	 * is the first keeper's arena: a ring of bars, four lamp stands, and the great dead lamp in its
	 * cracked glass housing, soot spread round it. The keeper's cottage beside the tower has lost
	 * half its roof. Returns the room's floor centre.
	 */
	public static BlockPos lighthouse(final Builder b) {
		b.clear(-7, 1, -7, 7, LAMP_ROOM + 8, 7);
		lighthouseBase(b);
		lighthouseTower(b);
		lighthouseStair(b);
		lighthouseLanding(b);
		lighthouseShaft(b);
		lighthouseBell(b);
		lighthouseGallery(b);
		lighthouseStores(b);
		keeperCottage(b);
		b.settle();
		b.spawn(MistinnEntities.SNUFFER, 0, LAMP_ROOM + 1, 3, 180.0F);
		lighthouseDead(b);
		// the mist gathers round every lighthouse, wherever it was built
		ShoreMist.remember(b.level(), b.at(0, LAMP_ROOM + 1, 0));
		return b.at(0, LAMP_ROOM + 1, 0);
	}

	/** Where the dead might lie about a lighthouse: on its footing, clear of the door and the shrine. */
	private static final int[][] DEAD = {{-6, -3}, {5, -6}, {-4, 6}, {6, 4}, {-6, 1}};

	/** A few hunters who did not come back lie about the footing, salt-crusted, waiting. */
	private static void lighthouseDead(final Builder b) {
		int laid = 0;
		for (int[] at : DEAD) {
			if (laid >= 3) {
				return;
			}
			if (b.get(at[0], 1, at[1]).isAir() && b.get(at[0], 2, at[1]).isAir() && b.get(at[0], 0, at[1]).isSolid()) {
				b.spawn(MistinnEntities.SALT_CORPSE, at[0], 1, at[1], b.random().nextFloat() * 360.0F, corpse -> corpse.lieDormant(true));
				laid++;
			}
		}
	}

	/** Outer radius of the tower's wall at a height: it tapers as it climbs. */
	private static double towerRadius(final int y) {
		return 4.6 - 0.65 * y / (double) LAMP_ROOM;
	}

	/** A rough stone footing, worn green and salt-white where the sea reaches it. */
	private static void lighthouseBase(final Builder b) {
		for (int x = -7; x <= 7; x++) {
			for (int z = -7; z <= 7; z++) {
				double r = Math.sqrt(x * x + z * z);
				if (r > 6.6 + b.random().nextDouble() * 0.6) {
					continue;
				}
				Block block;
				if (r <= 5.0) {
					block = (x + z) % 3 == 0 ? Blocks.MOSSY_STONE_BRICKS : Blocks.STONE_BRICKS;
				} else {
					float roll = b.random().nextFloat();
					block = roll < 0.3F ? Blocks.MOSSY_COBBLESTONE : roll < 0.5F ? Blocks.COBBLESTONE : roll < 0.62F ? Blocks.DARK_PRISMARINE : roll < 0.75F ? Blocks.CALCITE : Blocks.STONE;
				}
				b.set(x, 0, z, block);
				b.footing(x, z, r <= 5.0 ? Blocks.STONE_BRICKS : Blocks.COBBLESTONE, 12);
			}
		}
		// the path from the door to the bell
		for (int z = 5; z <= 8; z++) {
			b.set(0, 0, z, z == 7 ? Blocks.CHISELED_STONE_BRICKS : Blocks.POLISHED_ANDESITE);
			b.footing(0, z, Blocks.STONE_BRICKS, 12);
		}
	}

	private static void lighthouseTower(final Builder b) {
		for (int y = 1; y < LAMP_ROOM; y++) {
			double outer = towerRadius(y);
			for (int x = -5; x <= 5; x++) {
				for (int z = -5; z <= 5; z++) {
					double r = Math.sqrt(x * x + z * z);
					if (r <= HOLLOW || r > outer) {
						continue;
					}
					Block wall;
					if (y % 6 == 0) {
						wall = b.chance(0.12F) ? Blocks.DIORITE : Blocks.CALCITE; // the salt-white daymark bands
					} else if (y <= 3) {
						float roll = b.random().nextFloat();
						wall = roll < 0.3F ? Blocks.MOSSY_STONE_BRICKS : roll < 0.45F ? Blocks.CRACKED_STONE_BRICKS : roll < 0.52F && z > 0 ? Blocks.DARK_PRISMARINE : Blocks.STONE_BRICKS;
					} else {
						float roll = b.random().nextFloat();
						float cracked = 0.1F + y * 0.008F;
						wall = roll < cracked ? Blocks.CRACKED_STONE_BRICKS : roll < cracked + 0.07F ? Blocks.MOSSY_STONE_BRICKS : roll < cracked + 0.1F ? Blocks.TUFF_BRICKS : Blocks.STONE_BRICKS;
					}
					b.set(x, y, z, wall);
				}
			}
		}
		// the door to the south under a stepped arch
		b.clear(0, 1, 3, 0, 2, 5);
		b.stairs(-1, 3, 4, Blocks.STONE_BRICK_STAIRS, Direction.WEST, true);
		b.stairs(1, 3, 4, Blocks.STONE_BRICK_STAIRS, Direction.EAST, true);
		b.set(0, 3, 4, Blocks.CHISELED_STONE_BRICKS);
		// windows on the stair, each with salt weeping down the wall below it
		int[][] windows = {{4, 0, 1, 0}, {-4, 0, -1, 0}, {0, -4, 0, -1}, {3, 3, 1, 1}, {-3, 3, -1, 1}, {3, -3, 1, -1}, {-3, -3, -1, -1}};
		for (int i = 0; i < windows.length; i++) {
			int[] w = windows[i];
			for (int y = 4 + (i % 3) * 2; y < LAMP_ROOM - 1; y += 6) {
				for (int k = 0; k <= 2; k++) {
					int x = w[0] + w[2] * k - w[2];
					int z = w[1] + w[3] * k - w[3];
					double r = Math.sqrt(x * x + z * z);
					if (r > HOLLOW && r <= towerRadius(y)) {
						b.set(x, y, z, b.chance(0.7F) ? Blocks.GLASS_PANE : Blocks.AIR);
						for (int d = 1; d <= 3; d++) {
							if (b.chance(0.8F - d * 0.2F) && y - d > 0) {
								b.set(x, y - d, z, Blocks.CALCITE);
							}
						}
					}
				}
			}
		}
	}

	/** Height of the stair at a block of the hollow, on the turn that starts at height {@code base}. */
	private static int stairHeight(final int x, final int z, final int base) {
		// the stair starts at the door (south) and climbs clockwise seen from above
		double a = Math.atan2(z, x) - Math.PI / 2.0;
		a = (a % (Math.PI * 2.0) + Math.PI * 2.0) % (Math.PI * 2.0);
		return base + (int) Math.floor(a / (Math.PI * 2.0) * TURN);
	}

	private static boolean onStair(final int x, final int z) {
		double r = Math.sqrt(x * x + z * z);
		return r > SHAFT && r <= HOLLOW;
	}

	private static void lighthouseStair(final Builder b) {
		for (int x = -3; x <= 3; x++) {
			for (int z = -3; z <= 3; z++) {
				if (!onStair(x, z)) {
					continue;
				}
				// the way up: the direction the stair turns at this block
				double tx = -z;
				double tz = x;
				Direction up = Math.abs(tx) >= Math.abs(tz) ? (tx > 0 ? Direction.EAST : Direction.WEST) : (tz > 0 ? Direction.SOUTH : Direction.NORTH);
				for (int turn = 0; turn < 3; turn++) {
					int h = stairHeight(x, z, 1 + turn * TURN);
					if (h > LAMP_ROOM) {
						continue;
					}
					b.stairs(x, h, z, b.chance(0.15F) ? Blocks.MOSSY_STONE_BRICK_STAIRS : Blocks.STONE_BRICK_STAIRS, up, false);
					if (h - 1 >= 1 && h != LAMP_ROOM) {
						b.slab(x, h - 1, z, Blocks.STONE_BRICK_SLAB, true);
					}
				}
			}
		}
	}

	/** Where, under the high end of the first turn of the stair, the barrel at its foot may stand, first choice first. */
	private static final int[][] FOOT_BARREL = {{2, 0}, {2, 1}, {2, -1}, {3, 0}, {1, -2}, {0, -2}};

	/**
	 * The stores the higher a hunter climbs, the better (the landing's are set with the landing): a barrel of
	 * odds and ends at the foot of the stair, where the stair has climbed high enough to stand under, and in
	 * the lamp room, against the rail behind the keeper, a chest of the best of it.
	 */
	private static void lighthouseStores(final Builder b) {
		for (int[] at : FOOT_BARREL) {
			if (stairHeight(at[0], at[1], 1) >= 5 && b.get(at[0], 1, at[1]).isAir() && b.get(at[0], 2, at[1]).isAir()) {
				b.container(at[0], 1, at[1], Blocks.BARREL, Direction.UP, "chests/lighthouse_base");
				break;
			}
		}
		b.container(0, LAMP_ROOM + 1, -6, Blocks.CHEST, Direction.SOUTH, "chests/lighthouse_lamp");
	}

	/** The keeper's landing halfway up, where the supplies were kept. */
	private static void lighthouseLanding(final Builder b) {
		int floor = 11;
		for (int x = -3; x <= 3; x++) {
			for (int z = -3; z <= 3; z++) {
				if (!onStair(x, z)) {
					continue;
				}
				int below = stairHeight(x, z, 1);
				int above = stairHeight(x, z, 1 + TURN);
				if (below >= floor - 2 || above == floor) {
					continue; // headroom for the stair beneath, and the stair itself
				}
				b.set(x, floor, z, b.chance(0.15F) ? Blocks.STRIPPED_SPRUCE_WOOD : Blocks.SPRUCE_PLANKS);
			}
		}
		// on the side of the landing the stair has already climbed past
		b.container(0, floor + 1, -2, Blocks.CHEST, Direction.SOUTH, "chests/lighthouse");
		b.container(-1, floor + 1, -2, Blocks.BARREL, Direction.UP, "chests/lighthouse");
		b.bed(2, floor + 1, -1, Blocks.BED.lightGray(), Direction.SOUTH);
		b.facing(1, floor + 1, -2, Blocks.LECTERN, Direction.SOUTH);
		b.candles(0, floor + 1, -3, Blocks.CANDLE, 2, false);
		b.set(3, floor + 1, 0, Blocks.LANTERN);
		// halfway up, a golden bell whose lamp has gone out: lamp oil lights it again
		for (int[] at : LANDING_BELL) {
			if (!b.get(at[0], floor, at[1]).isAir() && b.get(at[0], floor + 1, at[1]).isAir() && b.get(at[0], floor + 2, at[1]).isAir()) {
				b.set(at[0], floor + 1, at[1], b.bell().defaultBlockState().setValue(life.shizune.mistinn.block.GoldenBellBlock.OILED, false));
				return;
			}
		}
	}

	/** Where on the landing the unlit bell may stand, first choice first. */
	private static final int[][] LANDING_BELL = {{-2, 1}, {-3, 0}, {-2, -1}, {-1, 2}, {1, 2}, {2, 1}, {-3, 1}, {-1, -3}};

	/** The weight shaft: a cage of bars, a short-snapped chain, the weight smashed below. */
	private static void lighthouseShaft(final Builder b) {
		for (int y = 1; y < LAMP_ROOM; y++) {
			for (int x = -1; x <= 1; x++) {
				for (int z = -1; z <= 1; z++) {
					if (x == 0 && z == 0) {
						continue;
					}
					if (y % 5 == 0 && (x == 0 || z == 0)) {
						b.set(x, y, z, Blocks.STONE_BRICKS);
					} else if (x != 0 && z != 0) {
						b.set(x, y, z, Blocks.STONE_BRICK_WALL);
					} else {
						b.set(x, y, z, Blocks.COPPER_BARS.waxed().weathered());
					}
				}
			}
		}
		for (int y = LAMP_ROOM - 1; y >= 9; y--) {
			b.axis(0, y, 0, Blocks.IRON_CHAIN, Direction.Axis.Y);
		}
		b.set(0, 0, 0, Blocks.CRACKED_STONE_BRICKS);
		b.set(0, 1, 0, Blocks.DAMAGED_ANVIL);
	}

	/** The golden bell by the door, in a little roofed shrine of stone. */
	private static void lighthouseBell(final Builder b) {
		b.set(0, 1, 7, b.bell());
		b.footing(0, 7, Blocks.STONE_BRICKS, 12);
		for (int x = -1; x <= 1; x += 2) {
			b.set(x, 0, 7, Blocks.STONE_BRICKS);
			b.footing(x, 7, Blocks.STONE_BRICKS, 12);
		}
		for (int x = -1; x <= 1; x += 2) {
			for (int y = 1; y <= 2; y++) {
				b.set(x, y, 8, Blocks.STONE_BRICK_WALL);
			}
			b.footing(x, 8, Blocks.STONE_BRICKS, 12);
			b.set(x, 0, 8, Blocks.STONE_BRICKS);
		}
		b.set(0, 1, 8, Blocks.STONE_BRICKS);
		b.set(0, 2, 8, Blocks.CHISELED_STONE_BRICKS);
		b.slab(-1, 3, 8, Blocks.STONE_BRICK_SLAB, false);
		b.slab(1, 3, 8, Blocks.STONE_BRICK_SLAB, false);
		b.stairs(0, 3, 8, Blocks.STONE_BRICK_STAIRS, Direction.SOUTH, false);
		b.candles(-1, 1, 7, Blocks.CANDLE, 3, false);
		b.candles(1, 1, 7, Blocks.DYED_CANDLE.white(), 2, false);
	}

	private static void lighthouseGallery(final Builder b) {
		// corbels flaring out under the gallery
		for (int x = -7; x <= 7; x++) {
			for (int z = -7; z <= 7; z++) {
				double r = Math.sqrt(x * x + z * z);
				Direction in = Math.abs(x) >= Math.abs(z) ? (x > 0 ? Direction.WEST : Direction.EAST) : (z > 0 ? Direction.NORTH : Direction.SOUTH);
				if (r > towerRadius(LAMP_ROOM - 2) && r <= towerRadius(LAMP_ROOM - 2) + 1.0) {
					b.stairs(x, LAMP_ROOM - 2, z, Blocks.STONE_BRICK_STAIRS, in, true);
				}
				if (r > towerRadius(LAMP_ROOM - 1) && r <= 5.6) {
					b.set(x, LAMP_ROOM - 1, z, Blocks.STONE_BRICKS);
				} else if (r > 5.6 && r <= 6.6) {
					b.stairs(x, LAMP_ROOM - 1, z, Blocks.STONE_BRICK_STAIRS, in, true);
				}
			}
		}
		// the floor: soot round the dead lamp, salt crust at the rail, the hatch over the stair
		for (int x = -7; x <= 7; x++) {
			for (int z = -7; z <= 7; z++) {
				double r = Math.sqrt(x * x + z * z);
				if (r > 7.4) {
					continue;
				}
				if (onStair(x, z)) {
					int h = stairHeight(x, z, 1 + TURN);
					if (h >= LAMP_ROOM - 2) {
						continue; // the hatch
					}
					if (stairHeight(x, z, 1 + 2 * TURN) == LAMP_ROOM) {
						continue; // the stair's last step, already set
					}
				}
				Block floor;
				float roll = b.random().nextFloat();
				if (r <= 2.4) {
					floor = roll < 0.4F ? Blocks.DEEPSLATE_TILES : roll < 0.6F ? Blocks.CRACKED_DEEPSLATE_TILES : Blocks.POLISHED_DEEPSLATE;
				} else if (r <= 4.2 && roll < 0.3F) {
					floor = roll < 0.12F ? Blocks.SMOOTH_BASALT : Blocks.TUFF_BRICKS;
				} else if (r > 6.0 && roll < 0.25F) {
					floor = Blocks.CALCITE;
				} else {
					floor = roll < 0.15F ? Blocks.CRACKED_STONE_BRICKS : Blocks.STONE_BRICKS;
				}
				b.set(x, LAMP_ROOM, z, floor);
				if (r > 6.4) {
					b.set(x, LAMP_ROOM + 1, z, Blocks.IRON_BARS);
				}
			}
		}
		// rail posts at the eight points, with candle stubs
		for (int i = 0; i < 8; i++) {
			double a = i * Math.PI / 4.0;
			int x = (int) Math.round(Math.cos(a) * 6.9);
			int z = (int) Math.round(Math.sin(a) * 6.9);
			b.set(x, LAMP_ROOM + 1, z, Blocks.STONE_BRICK_WALL);
			if (i % 2 == 0) {
				b.candles(x, LAMP_ROOM + 2, z, Blocks.CANDLE, 1 + i % 3, false);
			}
		}
		for (int[] corner : new int[][] {{4, 4}, {-4, 4}, {4, -4}, {-4, -4}}) {
			b.set(corner[0], LAMP_ROOM + 1, corner[1], MistinnBlocks.LAMP_STAND);
		}
		// the great dead lamp in its housing, glass cracked out of it
		b.set(0, LAMP_ROOM + 1, 0, Blocks.COPPER_BLOCK.waxed().oxidized());
		b.set(0, LAMP_ROOM + 2, 0, Blocks.COPPER_GRATE.waxed().oxidized());
		b.set(0, LAMP_ROOM + 3, 0, Blocks.COPPER_BULB.waxed().oxidized());
		for (int x = -1; x <= 1; x++) {
			for (int z = -1; z <= 1; z++) {
				if (x == 0 && z == 0) {
					continue;
				}
				boolean corner = x != 0 && z != 0;
				for (int y = LAMP_ROOM + 1; y <= LAMP_ROOM + 3; y++) {
					if (corner) {
						b.set(x, y, z, y == LAMP_ROOM + 2 ? Blocks.COPPER_BARS.waxed().weathered().defaultBlockState() : Blocks.CUT_COPPER.waxed().weathered().defaultBlockState());
					} else if (y == LAMP_ROOM + 1) {
						b.set(x, y, z, Blocks.COPPER_GRATE.waxed().weathered());
					} else if (b.chance(0.8F)) {
						b.set(x, y, z, Blocks.GLASS_PANE);
					}
				}
				Direction in = Math.abs(x) >= Math.abs(z) && x != 0 ? (x > 0 ? Direction.WEST : Direction.EAST) : (z > 0 ? Direction.NORTH : Direction.SOUTH);
				if (corner) {
					b.slab(x, LAMP_ROOM + 4, z, Blocks.CUT_COPPER_SLAB.waxed().oxidized(), false);
				} else {
					b.stairs(x, LAMP_ROOM + 4, z, Blocks.CUT_COPPER_STAIRS.waxed().oxidized(), in, false);
				}
			}
		}
		b.set(0, LAMP_ROOM + 4, 0, Blocks.COPPER_BLOCK.waxed().oxidized());
		b.set(0, LAMP_ROOM + 5, 0, Blocks.LIGHTNING_ROD.waxed().oxidized());
		// spare oil jars and a coil of chain at the rail, out of the keeper's way
		b.set(5, LAMP_ROOM + 1, -2, Blocks.DECORATED_POT);
		b.set(5, LAMP_ROOM + 1, -3, Blocks.DECORATED_POT);
		b.axis(-6, LAMP_ROOM + 1, 1, Blocks.IRON_CHAIN, Direction.Axis.Z);
	}

	/** The keeper's cottage west of the tower: hearth, bed, table; half the roof fallen in. */
	private static void keeperCottage(final Builder b) {
		int x0 = -12;
		int x1 = -7;
		int z0 = -3;
		int z1 = 2;
		b.clear(x0 - 1, 1, z0 - 2, x1 + 1, 8, z1 + 2);
		for (int x = x0; x <= x1; x++) {
			for (int z = z0; z <= z1; z++) {
				boolean wall = x == x0 || x == x1 || z == z0 || z == z1;
				b.set(x, 0, z, wall ? Blocks.COBBLESTONE : b.chance(0.3F) ? Blocks.COARSE_DIRT : Blocks.SPRUCE_PLANKS);
				b.footing(x, z, Blocks.COBBLESTONE, 12);
				if (!wall) {
					continue;
				}
				boolean corner = (x == x0 || x == x1) && (z == z0 || z == z1);
				for (int y = 1; y <= 3; y++) {
					if (corner) {
						b.set(x, y, z, Blocks.STRIPPED_SPRUCE_LOG);
					} else if (y == 1) {
						b.set(x, y, z, b.chance(0.3F) ? Blocks.MOSSY_COBBLESTONE : Blocks.COBBLESTONE);
					} else {
						b.set(x, y, z, Blocks.SPRUCE_PLANKS);
					}
				}
			}
		}
		// the door toward the tower, windows with the glass gone from one
		b.clear(x1, 1, 0, x1, 2, 0);
		b.set(-9, 2, z0, Blocks.GLASS_PANE);
		b.set(-10, 2, z1, Blocks.AIR);
		b.set(x0, 2, 1, Blocks.GLASS_PANE);
		// the roof: a gable along the cottage; the north half has fallen in
		for (int step = 0; step < 4; step++) {
			int y = 4 + step;
			for (int x = x0 - 1; x <= x1 + 1; x++) {
				boolean fallen = x >= -11 && x <= -8;
				int north = z0 - 1 + step;
				int south = z1 + 1 - step;
				if (!fallen || step == 3) {
					b.stairs(x, y, north, Blocks.SPRUCE_STAIRS, Direction.SOUTH, false);
				}
				b.stairs(x, y, south, Blocks.SPRUCE_STAIRS, Direction.NORTH, false);
			}
			// gable ends
			for (int z = z0 + step; z <= z1 - step; z++) {
				if (y <= 6) {
					b.set(x0, y, z, Blocks.SPRUCE_PLANKS);
					b.set(x1, y, z, Blocks.SPRUCE_PLANKS);
				}
			}
		}
		for (int x = -11; x <= -8; x += 3) {
			b.axis(x, 5, -2, Blocks.STRIPPED_SPRUCE_LOG, Direction.Axis.Z); // bare rafters
		}
		// the hearth and its chimney on the west wall
		for (int y = 1; y <= 8; y++) {
			b.set(x0 - 1, y, -1, y <= 2 ? Blocks.COBBLESTONE : Blocks.MOSSY_COBBLESTONE);
		}
		b.footing(x0 - 1, -1, Blocks.COBBLESTONE, 12);
		b.set(x0 - 1, 0, -1, Blocks.COBBLESTONE);
		b.set(x0, 1, -1, Blocks.CAMPFIRE.defaultBlockState().setValue(BlockStateProperties.LIT, false));
		b.set(x0, 2, -1, Blocks.COBBLESTONE);
		// a made bed, the table with a dead candle, a shelf; the fallen roof on the floor
		b.bed(-11, 1, 1, Blocks.BED.blue(), Direction.WEST);
		b.set(-9, 1, -1, Blocks.SPRUCE_FENCE);
		b.candles(-9, 2, -1, Blocks.CANDLE, 1, false);
		b.stairs(-9, 1, -2, Blocks.SPRUCE_STAIRS, Direction.NORTH, false);
		b.set(-8, 1, 1, Blocks.BOOKSHELF);
		b.slab(-10, 1, -2, Blocks.SPRUCE_SLAB, false);
		b.stairs(-8, 1, -2, Blocks.SPRUCE_STAIRS, Direction.EAST, false);
		b.set(-10, 3, 0, Blocks.COBWEB);
		b.set(-8, 3, 1, Blocks.COBWEB);
	}
}
