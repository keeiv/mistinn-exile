package life.shizune.mistinn.expedition;

import life.shizune.mistinn.world.Builder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import static life.shizune.mistinn.expedition.DamGround.BED;
import static life.shizune.mistinn.expedition.DamGround.CRATES;
import static life.shizune.mistinn.expedition.DamGround.CREST;
import static life.shizune.mistinn.expedition.DamGround.FACE;
import static life.shizune.mistinn.expedition.DamGround.FLAGS;
import static life.shizune.mistinn.expedition.DamGround.LOCKERS;
import static life.shizune.mistinn.expedition.DamGround.OX_BLOCK;
import static life.shizune.mistinn.expedition.DamGround.OX_CUT;
import static life.shizune.mistinn.expedition.DamGround.OX_GRATE;
import static life.shizune.mistinn.expedition.DamGround.ROD;
import static life.shizune.mistinn.expedition.DamGround.SAFE;
import static life.shizune.mistinn.expedition.DamGround.SHORE;
import static life.shizune.mistinn.expedition.DamGround.SOUTH;
import static life.shizune.mistinn.expedition.DamGround.TOE;
import static life.shizune.mistinn.expedition.DamGround.VENTS;
import static life.shizune.mistinn.expedition.DamGround.WATER;
import static life.shizune.mistinn.expedition.DamGround.WEATHERED;
import static life.shizune.mistinn.expedition.DamStone.air;
import static life.shizune.mistinn.expedition.DamStone.corridor;
import static life.shizune.mistinn.expedition.DamStone.edge;
import static life.shizune.mistinn.expedition.DamStone.fill;
import static life.shizune.mistinn.expedition.DamStone.noise;
import static life.shizune.mistinn.expedition.DamStone.open;
import static life.shizune.mistinn.expedition.DamStone.put;
import static life.shizune.mistinn.expedition.DamStone.stairs;

/** What stands on and below the dam: the vents, the control room, the crest and its bridge, the intake tower, the hut, the riverbed, the lights, and last the water. */
public final class DamWorks {
	private DamWorks() {
	}

	/** Where the trickle runs, at {@code z}. */
	public static int trickle(final int z) {
		return (int) Math.round(5.0 * Math.sin(z / 23.0));
	}

	/** The vents: a copper grate in the corridor's north wall, a pipe up from it into the dam. */
	public static void vents(final ServerLevel level) {
		for (BlockPos vent : VENTS) {
			put(level, vent.getX(), vent.getY(), vent.getZ(), OX_GRATE);
			put(level, vent.getX(), vent.getY() + 1, vent.getZ(), Blocks.CUT_COPPER.waxed().oxidized());
		}
	}

	/** The sluice control room on the third corridor, and the stairs from it up to the crest. */
	static void control(final ServerLevel level) {
		air(level, -9, 88, -10, 9, 95, -2);
		fill(level, -9, 87, -10, 9, 87, -2, Blocks.POLISHED_DEEPSLATE);
		// the window looks down the valley
		for (int x = -6; x <= 6; x++) {
			for (int y = 89; y <= 93; y++) {
				for (int z = -1; z <= 0; z++) {
					if (!level.getBlockState(new BlockPos(x, y, z)).isAir()) {
						put(level, x, y, z, Blocks.GLASS);
					}
				}
			}
		}
		// the consoles along the north wall, the pipes in the corners, the gate's wheel on the east wall
		for (int x = -7; x <= 7; x++) {
			put(level, x, 88, -10, Blocks.POLISHED_BLACKSTONE);
			put(level, x, 89, -10, x % 3 == 0 ? Blocks.REDSTONE_LAMP : OX_GRATE);
		}
		for (int[] corner : new int[][] {{-9, -10}, {9, -10}, {-9, -2}, {9, -2}}) {
			fill(level, corner[0], 88, corner[1], corner[0], 95, corner[1], OX_CUT);
		}
		for (int z = -9; z <= -5; z++) {
			for (int y = 89; y <= 93; y++) {
				boolean ring = z == -9 || z == -5 || y == 89 || y == 93;
				boolean spoke = z == -7 || y == 91;
				if (ring || spoke) {
					put(level, 10, y, z, ring ? OX_BLOCK : OX_CUT);
				}
			}
		}
		Builder b = new Builder(level, BlockPos.ZERO, level.getRandom());
		b.facing(SAFE.getX(), SAFE.getY(), SAFE.getZ(), Blocks.CHEST, Direction.SOUTH);
		// west, up to the crest
		air(level, -10, 88, -6, -10, 90, -4);
		stairs(b, -11, 88, -6, 10, Direction.WEST);
		corridor(level, -23, -21, -10, -4, 97);
		stairs(b, -20, 98, -10, 11, Direction.EAST);
		b.settle();
	}

	/** On the crest: its railings and lamps, the gatehouse over the stairs, the sluice gates' housings and frames. */
	static void crest(final ServerLevel level) {
		Builder b = new Builder(level, BlockPos.ZERO, level.getRandom());
		for (int x = -open(FACE, CREST + 1); x <= open(FACE, CREST + 1); x++) {
			if (Math.abs(x) > 2) {
				b.set(x, CREST + 1, FACE, Blocks.ANDESITE_WALL);
			}
			b.set(x, CREST + 1, -4, Blocks.ANDESITE_WALL);
			if (Math.floorMod(x, 12) == 6) {
				b.set(x, CREST + 2, -4, Blocks.LANTERN);
			}
		}
		// the gatehouse, open to the east
		for (int x = -16; x <= -8; x++) {
			for (int z = -11; z <= -7; z++) {
				for (int y = CREST + 1; y <= CREST + 4; y++) {
					boolean wall = x == -16 || x == -8 || z == -11 || z == -7;
					boolean door = x == -8 && z >= -10 && z <= -8 && y <= CREST + 3;
					boolean window = wall && y == CREST + 2 && !door && (x == -12 || z == -9);
					b.set(x, y, z, !wall || door ? Blocks.AIR : window ? Blocks.GLASS : Blocks.STONE_BRICKS);
				}
				b.set(x, CREST + 5, z, x == -16 || x == -8 || z == -11 || z == -7 ? OX_CUT : OX_BLOCK);
			}
		}
		b.set(-12, CREST + 6, -9, life.shizune.mistinn.registry.MistinnBlocks.LATTICE_CRYSTAL);
		b.hanging(-12, CREST + 4, -9, Blocks.LANTERN);
		// the sluice gates: their housings on the crest, their frames on the face above the water
		for (int c : new int[] {-24, 24}) {
			for (int x = c - 1; x <= c + 1; x++) {
				for (int z = -9; z <= -7; z++) {
					b.set(x, CREST + 1, z, OX_CUT);
					b.set(x, CREST + 2, z, x == c && z == -8 ? OX_GRATE : OX_CUT);
				}
			}
		}
		for (int c : new int[] {-24, 0, 24}) {
			for (int x = c - 3; x <= c + 3; x++) {
				for (int y = WATER + 1; y <= CREST - 1; y++) {
					boolean frame = Math.abs(x - c) == 3 || y == WATER + 1 || y == CREST - 1;
					b.set(x, y, FACE, frame ? Blocks.POLISHED_BLACKSTONE_BRICKS : x == c ? OX_GRATE : OX_CUT);
				}
			}
		}
		b.settle();
	}

	/** The bridge from the crest out over the reservoir to the intake tower. */
	static void bridge(final ServerLevel level) {
		Builder b = new Builder(level, BlockPos.ZERO, level.getRandom());
		for (int z = -37; z <= FACE - 1; z++) {
			for (int x = -2; x <= 2; x++) {
				b.set(x, CREST, z, Math.abs(x) == 2 ? Blocks.STONE_BRICKS : Blocks.POLISHED_ANDESITE);
			}
			b.set(-2, CREST + 1, z, Blocks.ANDESITE_WALL);
			b.set(2, CREST + 1, z, Blocks.ANDESITE_WALL);
			if (Math.floorMod(z, 8) == 0) {
				b.set(2, CREST + 2, z, Blocks.LANTERN);
			}
		}
		for (int pier : new int[] {-20, -29}) {
			for (int x = -1; x <= 1; x++) {
				for (int z = pier - 1; z <= pier + 1; z++) {
					for (int y = SHORE - 4; y < CREST; y++) {
						b.set(x, y, z, Blocks.STONE_BRICKS);
					}
				}
			}
		}
		b.settle();
	}

	/** Whether a column of the intake tower (its centre {@code (0, -44)}) is inside it, on its wall, or neither. */
	private static int towerPart(final int x, final int z) {
		int dx = Math.abs(x);
		int dz = Math.abs(z + 44);
		if (dx <= 5 && dz <= 5 && dx + dz <= 9) {
			return 1;
		}
		return dx <= 6 && dz <= 6 && dx + dz <= 11 ? 2 : 0;
	}

	/**
	 * The intake tower, standing in the reservoir: eight-sided, a room at the bridge's height with stairs up its east
	 * side and out through the roof, a crown about the roof, and a mast with the forebears' light on it.
	 */
	static void tower(final ServerLevel level) {
		Builder b = new Builder(level, BlockPos.ZERO, level.getRandom());
		for (int x = -6; x <= 6; x++) {
			for (int z = -50; z <= -38; z++) {
				int part = towerPart(x, z);
				if (part == 0) {
					continue;
				}
				boolean ring = part == 2;
				boolean seam = Math.abs(x) + Math.abs(z + 44) == 11 || Math.abs(x) == 6 && Math.abs(z + 44) == 5 || Math.abs(z + 44) == 6 && Math.abs(x) == 5;
				for (int y = SHORE - 4; y <= CREST; y++) {
					b.set(x, y, z, ring ? y % 4 == 0 ? Blocks.POLISHED_ANDESITE : Blocks.STONE_BRICKS : Blocks.SMOOTH_STONE);
				}
				for (int y = CREST + 1; y <= CREST + 9; y++) {
					boolean window = ring && !seam && y >= CREST + 3 && y <= CREST + 5 && (x == 0 || z == -44);
					Block wall = y == CREST + 7 ? OX_CUT : seam ? Blocks.POLISHED_ANDESITE : Blocks.STONE_BRICKS;
					b.set(x, y, z, !ring ? Blocks.AIR : window ? Blocks.GLASS : wall);
				}
				b.set(x, CREST + 10, z, ring ? OX_CUT : Blocks.POLISHED_ANDESITE);
				if (ring) {
					b.set(x, CREST + 11, z, seam ? Blocks.POLISHED_ANDESITE : Blocks.STONE_BRICKS);
					b.set(x, CREST + 12, z, seam ? Blocks.LANTERN : Blocks.ANDESITE_WALL);
				}
			}
		}
		air(level, -1, CREST + 1, -38, 1, CREST + 3, -38);
		// the stairs up the east side, and out through the roof
		for (int k = 0; k <= 8; k++) {
			for (int x = 3; x <= 4; x++) {
				b.stairs(x, CREST + 1 + k, -40 - k, Blocks.STONE_BRICK_STAIRS, Direction.NORTH, false);
				if (k > 0) {
					b.set(x, CREST + k, -40 - k, OX_CUT);
				}
			}
		}
		air(level, 3, CREST + 10, -48, 4, CREST + 10, -45);
		b.stairs(3, CREST + 10, -49, Blocks.STONE_BRICK_STAIRS, Direction.NORTH, false);
		b.stairs(4, CREST + 10, -49, Blocks.STONE_BRICK_STAIRS, Direction.NORTH, false);
		b.hanging(0, CREST + 9, -44, Blocks.LANTERN);
		b.hanging(-3, CREST + 9, -41, Blocks.LANTERN);
		// the old intake, and the mast
		b.set(-3, CREST + 11, -47, OX_CUT);
		b.set(-3, CREST + 12, -47, OX_GRATE);
		for (int y = CREST + 11; y <= CREST + 16; y++) {
			b.set(-4, y, -41, y == CREST + 11 ? OX_CUT : Blocks.IRON_BARS);
		}
		b.set(-4, CREST + 17, -41, life.shizune.mistinn.registry.MistinnBlocks.LATTICE_CRYSTAL);
		b.set(-4, CREST + 18, -41, ROD);
		b.settle();
	}

	/** The forebears' observation hut on the riverbed, where a party comes in. */
	static void hut(final ServerLevel level) {
		Builder b = new Builder(level, BlockPos.ZERO, level.getRandom());
		for (int x = 18; x <= 26; x++) {
			for (int z = 122; z <= 130; z++) {
				boolean wall = x == 18 || x == 26 || z == 122 || z == 130;
				boolean corner = (x == 18 || x == 26) && (z == 122 || z == 130);
				b.set(x, BED, z, Blocks.POLISHED_ANDESITE);
				for (int y = BED + 1; y <= BED + 4; y++) {
					boolean door = x == 18 && (z == 125 || z == 126) && y <= BED + 2;
					boolean window = wall && !corner && y >= BED + 2 && y <= BED + 3 && (z == 128 || x == 22);
					b.set(x, y, z, !wall || door ? Blocks.AIR : window ? Blocks.GLASS : corner ? Blocks.STONE_BRICKS : Blocks.CONCRETE.lightGray());
				}
				b.set(x, BED + 5, z, Blocks.SMOOTH_STONE);
			}
		}
		// framed observation windows, a deep rain hood and a continuous lintel over the entry
		for (int z = 122; z <= 130; z++) {
			b.set(18, BED + 4, z, OX_CUT);
			b.set(26, BED + 4, z, OX_CUT);
			if (z >= 124 && z <= 127) {
				b.stairs(17, BED + 4, z, Blocks.STONE_BRICK_STAIRS, Direction.EAST, false);
			}
		}
		for (int x = 18; x <= 26; x++) {
			b.set(x, BED + 4, 122, OX_CUT);
			b.set(x, BED + 4, 130, OX_CUT);
		}
		for (int z : new int[] {124, 127}) {
			b.fill(18, BED + 1, z, 18, BED + 3, z, Blocks.POLISHED_ANDESITE);
			b.hanging(17, BED + 3, z, Blocks.LANTERN);
		}
		b.clear(17, BED + 1, 125, 18, BED + 3, 126);
		b.fill(18, BED, 125, 18, BED, 126, OX_CUT);
		b.fill(19, BED + 1, 129, 21, BED + 1, 129, Blocks.SMOOTH_STONE);
		b.set(20, BED + 2, 129, Blocks.FLOWER_POT);
		b.hanging(22, BED + 4, 126, Blocks.LANTERN);
		b.set(25, BED + 1, 123, Blocks.CARTOGRAPHY_TABLE);
		b.set(25, BED + 1, 124, Blocks.LECTERN);
		b.facing(25, BED + 1, 129, Blocks.BARREL, Direction.WEST);
		for (int y = BED + 6; y <= BED + 9; y++) {
			b.set(24, y, 128, Blocks.IRON_BARS);
		}
		b.set(24, BED + 10, 128, ROD);
		b.settle();
	}

	/** The riverbed's lie: stones fallen from the walls, pieces of the dam, rusted pipes, and the crates. */
	static void riverbed(final ServerLevel level) {
		RandomSource random = RandomSource.create(1937L);
		Builder b = new Builder(level, BlockPos.ZERO, random);
		for (int i = 0; i < 18; i++) {
			int z = 20 + random.nextInt(120);
			int reach = open(z, BED + 1) - 6;
			int x = -reach + random.nextInt(reach * 2 + 1);
			if (nearHut(x, z) || Math.abs(x - trickle(z)) < 3 || z < 22 && Math.abs(x) < 10) {
				continue;
			}
			Block stone = random.nextFloat() < 0.4 ? Blocks.MOSSY_COBBLESTONE : random.nextBoolean() ? Blocks.COBBLESTONE : Blocks.STONE;
			for (int dx = -1; dx <= 1; dx++) {
				for (int dz = -1; dz <= 1; dz++) {
					int height = (dx == 0 && dz == 0 ? 2 : 1) + (random.nextFloat() < 0.3 ? 1 : 0);
					for (int y = BED + 1; y <= BED + height; y++) {
						b.set(x + dx, y, z + dz, stone);
					}
				}
			}
		}
		// pieces of the dam, near its foot
		for (int[] piece : new int[][] {{-18, 20}, {16, 24}, {-6, 32}, {24, 38}, {-26, 30}}) {
			for (int dx = 0; dx <= 2; dx++) {
				for (int dz = 0; dz <= 1; dz++) {
					b.set(piece[0] + dx, BED + 1, piece[1] + dz, dx == 1 ? Blocks.STONE_BRICKS : Blocks.SMOOTH_STONE);
				}
			}
			b.set(piece[0] + 1, BED + 2, piece[1], Blocks.CRACKED_STONE_BRICKS);
		}
		// rusted pipes, lying across the bed: walk through, or round
		for (int[] pipe : new int[][] {{-16, 76}, {12, 96}, {-14, 50}}) {
			for (int x = pipe[0]; x <= pipe[0] + 8; x++) {
				for (int dy = -2; dy <= 2; dy++) {
					for (int dz = -2; dz <= 2; dz++) {
						double r = Math.sqrt(dy * dy + dz * dz);
						int y = BED + 2 + dy;
						if (r > 1.5 && r <= 2.5 && y >= BED) {
							b.set(x, y, pipe[1] + dz, (x + dy) % 3 == 0 ? OX_BLOCK : WEATHERED);
						} else if (r <= 1.5 && y > BED) {
							b.set(x, y, pipe[1] + dz, Blocks.AIR);
						}
					}
				}
			}
		}
		Direction[] sides = {Direction.EAST, Direction.WEST, Direction.NORTH, Direction.SOUTH};
		for (int i = 0; i < CRATES.size(); i++) {
			BlockPos crate = CRATES.get(i);
			b.facing(crate.getX(), crate.getY(), crate.getZ(), Blocks.BARREL, sides[i % sides.length]);
			b.set(crate.getX() + 1, crate.getY(), crate.getZ(), i % 2 == 0 ? Blocks.SPRUCE_PLANKS : Blocks.AIR);
		}
		for (int z = TOE + 2; z < SOUTH; z++) {
			for (int x = -edge(z, BED, -1); x <= edge(z, BED, 1); x++) {
				if (nearHut(x, z) || Math.abs(x - trickle(z) - 0.5) <= 1.5 || !level.getBlockState(new BlockPos(x, BED + 1, z)).isAir()) {
					continue;
				}
				BlockState ground = level.getBlockState(new BlockPos(x, BED, z));
				double n = noise(x, BED + 1, z);
				if (ground.is(life.shizune.mistinn.registry.MistinnBlocks.JADE_TURF) && n < 0.45) {
					b.set(x, BED + 1, z, n < 0.37 ? life.shizune.mistinn.registry.MistinnBlocks.JADE_GRASS : life.shizune.mistinn.registry.MistinnBlocks.JADE_FERN);
				} else if ((ground.is(Blocks.COARSE_DIRT) || ground.is(Blocks.PACKED_MUD)) && n < 0.05) {
					b.set(x, BED + 1, z, n < 0.02 ? Blocks.DEAD_BUSH : Blocks.SHORT_DRY_GRASS);
				}
			}
		}
		b.settle();
	}

	/** Whether a column is by the hut, where the party comes in: nothing lies there. */
	private static boolean nearHut(final int x, final int z) {
		return x > 6 && x < 30 && z > 116 && z < 136;
	}

	/** Lamps along the corridors and stairs, and the lockers. */
	static void lights(final ServerLevel level) {
		Builder b = new Builder(level, BlockPos.ZERO, level.getRandom());
		for (int[] run : new int[][] {{-30, 30, -3, 55}, {-30, 30, -7, 71}, {10, 30, -3, 87}}) {
			for (int x = run[0]; x <= run[1]; x += 6) {
				b.hanging(x, run[3] + 4, run[2], Blocks.LANTERN);
				if (Math.floorMod(x, 12) == 0) {
					b.set(x, run[3] + 5, run[2] - 1, Blocks.SEA_LANTERN);
				}
			}
		}
		for (int[] lamp : new int[][] {{-40, 67, -5}, {40, 83, -5}, {-22, 101, -7}, {26, 59, 5}, {17, 52, 5}, {-3, 95, -6}, {3, 95, -6},
			{-6, 95, -3}, {6, 95, -3}, {-6, 95, -9}, {6, 95, -9}}) {
			b.hanging(lamp[0], lamp[1], lamp[2], Blocks.LANTERN);
		}
		for (BlockPos locker : LOCKERS) {
			b.facing(locker.getX(), locker.getY(), locker.getZ(), Blocks.BARREL, Direction.SOUTH);
		}
		b.settle();
	}

	// ── the water, last: everything that holds it stands already ──

	static void reservoir(final ServerLevel level, final int z0, final int z1) {
		for (int z = z0; z <= z1; z++) {
			for (int y = SHORE + 1; y <= WATER; y++) {
				for (int x = -edge(z, y, -1); x <= edge(z, y, 1); x++) {
					BlockPos at = new BlockPos(x, y, z);
					if (level.getBlockState(at).isAir()) {
						level.setBlock(at, Blocks.WATER.defaultBlockState(), FLAGS);
					}
				}
			}
		}
	}

	/** The trickle down the riverbed, two wide, sunk into it; and a few still pools. */
	static void trickle(final ServerLevel level) {
		for (int z = TOE + 1; z <= SOUTH; z++) {
			int x = trickle(z);
			put(level, x, BED, z, Blocks.WATER);
			put(level, x + 1, BED, z, Blocks.WATER);
			if (level.getBlockState(new BlockPos(x, BED + 1, z)).is(Blocks.DEAD_BUSH)) {
				put(level, x, BED + 1, z, Blocks.AIR);
			}
		}
		for (int[] pool : new int[][] {{-12, 40}, {20, 70}, {-22, 110}, {8, 136}, {-6, 88}}) {
			for (int dx = 0; dx <= 1; dx++) {
				for (int dz = 0; dz <= 1; dz++) {
					put(level, pool[0] + dx, BED, pool[1] + dz, Blocks.WATER);
				}
			}
		}
	}
}
