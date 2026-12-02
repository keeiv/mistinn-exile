package life.shizune.mistinn.expedition;

import life.shizune.mistinn.world.Builder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import static life.shizune.mistinn.expedition.DamGround.BED;
import static life.shizune.mistinn.expedition.DamGround.CREST;
import static life.shizune.mistinn.expedition.DamGround.FACE;
import static life.shizune.mistinn.expedition.DamGround.FLAGS;
import static life.shizune.mistinn.expedition.DamGround.FLARE;
import static life.shizune.mistinn.expedition.DamGround.NORTH;
import static life.shizune.mistinn.expedition.DamGround.OX_CUT;
import static life.shizune.mistinn.expedition.DamGround.OX_GRATE;
import static life.shizune.mistinn.expedition.DamGround.RIM;
import static life.shizune.mistinn.expedition.DamGround.SHORE;
import static life.shizune.mistinn.expedition.DamGround.SOUTH;
import static life.shizune.mistinn.expedition.DamGround.TOE;
import static life.shizune.mistinn.expedition.DamGround.WALL;
import static life.shizune.mistinn.expedition.DamGround.WATER;
import static life.shizune.mistinn.expedition.DamWorks.trickle;

/** The dam's ground in stone: the measures of the canyon, the canyon walls and bed, and the dam's body with its buttresses, spillway and corridors. */
public final class DamStone {
	private DamStone() {
	}

	// ── the measures ─────────────────────────────────────────────

	/** How far either way from the middle the canyon is open, at {@code z} and height {@code y}. */
	public static double half(final int z, final int y) {
		return 34.0 + 4.0 * Math.sin(z / 17.0) + (y - BED) * FLARE;
	}

	/** The last open column either way from the middle. */
	public static int open(final int z, final int y) {
		return (int) Math.floor(half(z, y));
	}

	/**
	 * The last open column on one side ({@code side} 1 east, -1 west), with the wall's own bulges and hollows: none near
	 * the dam, which meets walls as regular as itself.
	 */
	public static int edge(final int z, final int y, final int side) {
		double calm = Math.max(0.0, Math.min(1.0, (Math.abs(z) - 16) / 12.0));
		double bulge = (smooth(z / 9.0, y / 6.0, side > 0 ? 11 : 29) - 0.5) * 5.0 * calm;
		return (int) Math.floor(half(z, y) + bulge);
	}

	/** Noise that changes smoothly, between 0 and 1. */
	private static double smooth(final double a, final double b, final int salt) {
		int a0 = (int) Math.floor(a);
		int b0 = (int) Math.floor(b);
		double fa = a - a0;
		double fb = b - b0;
		fa = fa * fa * (3.0 - 2.0 * fa);
		fb = fb * fb * (3.0 - 2.0 * fb);
		double near = noise(a0, salt, b0) + (noise(a0 + 1, salt, b0) - noise(a0, salt, b0)) * fa;
		double far = noise(a0, salt, b0 + 1) + (noise(a0 + 1, salt, b0 + 1) - noise(a0, salt, b0 + 1)) * fa;
		return near + (far - near) * fb;
	}

	/** The last column of the dam's downstream face at height {@code y}. */
	public static int downstream(final int y) {
		return y <= BED ? TOE : (int) Math.floor(TOE - (y - BED) * 16.0 / 68.0);
	}

	static double noise(final int x, final int y, final int z) {
		long h = x * 73856093L ^ y * 19349663L ^ z * 83492791L;
		h ^= h >>> 13;
		h *= 0x5bd1e995L;
		h ^= h >>> 15;
		return (h & 0xFFFFL) / 65536.0;
	}

	static void put(final ServerLevel level, final int x, final int y, final int z, final BlockState state) {
		level.setBlock(new BlockPos(x, y, z), state, FLAGS);
	}

	static void put(final ServerLevel level, final int x, final int y, final int z, final Block block) {
		put(level, x, y, z, block.defaultBlockState());
	}

	static void air(final ServerLevel level, final int x0, final int y0, final int z0, final int x1, final int y1, final int z1) {
		for (int x = x0; x <= x1; x++) {
			for (int y = y0; y <= y1; y++) {
				for (int z = z0; z <= z1; z++) {
					put(level, x, y, z, Blocks.AIR);
				}
			}
		}
	}

	static void fill(final ServerLevel level, final int x0, final int y0, final int z0, final int x1, final int y1, final int z1,
		final Block block) {
		for (int x = x0; x <= x1; x++) {
			for (int y = y0; y <= y1; y++) {
				for (int z = z0; z <= z1; z++) {
					put(level, x, y, z, block);
				}
			}
		}
	}

	// ── the canyon ───────────────────────────────────────────────

	/** The canyon's rock: dark at the foot, then layer on layer, gently tilted. */
	private static Block rock(final int x, final int y, final int z) {
		double n = noise(x, y, z);
		double tilt = 2.5 * Math.sin(x / 11.0 + z / 17.0) + 1.5 * Math.sin(z / 7.0);
		if (y < BED + 14 + tilt) {
			return n < 0.25 ? Blocks.COBBLED_DEEPSLATE : Blocks.DEEPSLATE;
		}
		if (n < 0.05) {
			return Blocks.COBBLESTONE;
		}
		return switch (Math.floorMod((int) Math.floor((y + tilt) / 3.0), 9)) {
			case 2, 7 -> Blocks.ANDESITE;
			case 4, 8 -> Blocks.TUFF;
			case 6 -> n < 0.6 ? Blocks.CALCITE : Blocks.STONE;
			default -> n > 0.985 ? Blocks.DYED_TERRACOTTA.cyan() : Blocks.STONE;
		};
	}

	/** The riverbed: stones fallen at the walls' feet, mud by the trickle, and between, patches of earth, gravel and green. */
	private static Block bed(final int x, final int z, final int east, final int west) {
		double n = noise(x, BED, z);
		int talus = 2 + (int) (smooth(z / 5.0, x > 0 ? 1.0 : 7.0, 5) * 4.0);
		if (x > east - talus || x < -west + talus) {
			return n < 0.55 ? Blocks.GRAVEL : n < 0.85 ? Blocks.COBBLESTONE : Blocks.MOSSY_COBBLESTONE;
		}
		if (Math.abs(x - trickle(z) - 0.5) <= 2.5) {
			return n < 0.7 ? Blocks.MUD : Blocks.PACKED_MUD;
		}
		double patch = smooth(x / 7.0, z / 7.0, 3);
		if (patch < 0.28) {
			return Blocks.MUD;
		}
		if (patch < 0.45) {
			return n < 0.1 ? Blocks.GRAVEL : Blocks.COARSE_DIRT;
		}
		if (patch < 0.58) {
			return Blocks.PACKED_MUD;
		}
		if (patch < 0.68) {
			return Blocks.GRAVEL;
		}
		return n < 0.08 ? Blocks.COARSE_DIRT : life.shizune.mistinn.registry.MistinnBlocks.JADE_TURF;
	}

	private static Block lakebed(final int x, final int z) {
		double n = noise(x, SHORE, z);
		return n < 0.4 ? Blocks.CLAY : n < 0.65 ? Blocks.GRAVEL : n < 0.85 ? Blocks.MUD : Blocks.SAND;
	}

	/**
	 * The canyon from {@code z0} to {@code z1}: floor, walls, and beyond either end a wall right across. Where a wall
	 * steps back it leaves a ledge, green with the highland's turf; now and then a crystal grows out of its face.
	 */
	static void canyon(final ServerLevel level, final int z0, final int z1) {
		for (int z = z0; z <= z1; z++) {
			boolean end = z < NORTH || z > SOUTH;
			int bottom = z < FACE ? SHORE : BED;
			for (int y = bottom - 4; y <= RIM; y++) {
				int east = edge(z, y, 1);
				int west = edge(z, y, -1);
				if (end) {
					for (int x = -(west + WALL); x <= east + WALL; x++) {
						put(level, x, y, z, rock(x, y, z));
					}
					continue;
				}
				if (y <= bottom) {
					for (int x = -west; x <= east; x++) {
						put(level, x, y, z, y < bottom ? rock(x, y, z) : z < FACE ? lakebed(x, z) : bed(x, z, east, west));
					}
				}
				wall(level, z, y, bottom, 1, east);
				wall(level, z, y, bottom, -1, west);
			}
		}
	}

	/** One side's wall at one height: its ledge (if it steps back above), and a crystal now and then on its face. */
	private static void wall(final ServerLevel level, final int z, final int y, final int bottom, final int side, final int edge) {
		boolean wet = z < FACE && y <= WATER + 1;
		int above = edge(z, y + 1, side);
		for (int d = edge + 1; d <= edge + WALL; d++) {
			int x = d * side;
			double n = noise(x, y, z);
			Block block = rock(x, y, z);
			boolean ledge = d <= above && y >= bottom && y < RIM;
			if (ledge) {
				block = n < 0.55 ? life.shizune.mistinn.registry.MistinnBlocks.JADE_TURF : n < 0.7 ? Blocks.MOSS_BLOCK : block;
				if (block == life.shizune.mistinn.registry.MistinnBlocks.JADE_TURF && !wet && noise(x, y + 1, z) < 0.35) {
					put(level, x, y + 1, z, noise(x, y + 2, z) < 0.8 ? life.shizune.mistinn.registry.MistinnBlocks.JADE_GRASS : life.shizune.mistinn.registry.MistinnBlocks.JADE_FERN);
				}
			}
			put(level, x, y, z, block);
			if (d == edge + 1 && !ledge && !wet && y > bottom + 2 && n > 0.992) {
				put(level, x - side, y, z, life.shizune.mistinn.registry.MistinnBlocks.TERRA_CRYSTAL_CLUSTER.defaultBlockState()
					.setValue(net.minecraft.world.level.block.AmethystClusterBlock.FACING, side > 0 ? Direction.WEST : Direction.EAST));
			}
		}
	}

	// ── the dam ──────────────────────────────────────────────────

	private static Block concrete(final int x, final int y, final int z, final int south) {
		double n = noise(x, y, z);
		if (y == CREST) {
			return Math.floorMod(x, 6) == 0 ? Blocks.STONE_BRICKS : Blocks.POLISHED_ANDESITE;
		}
		if (z == FACE) {
			return n < 0.15 ? Blocks.CRACKED_STONE_BRICKS : Blocks.STONE_BRICKS;
		}
		if (z >= south - 1) {
			if (Math.floorMod(x, 12) == 0) {
				return Blocks.POLISHED_ANDESITE;
			}
			if (y < BED + 10 && n < 0.4 - (y - BED) * 0.035) {
				return Blocks.MOSSY_STONE_BRICKS;
			}
			if (Math.floorMod(y, 8) == 0) {
				return Blocks.STONE_BRICKS;
			}
		}
		return Blocks.SMOOTH_STONE;
	}

	/** The dam's mass, from column {@code x0} to {@code x1}: right across the canyon, into its walls a block. */
	static void dam(final ServerLevel level, final int x0, final int x1) {
		for (int x = x0; x <= x1; x++) {
			for (int y = BED - 4; y <= CREST; y++) {
				int south = downstream(y);
				for (int z = FACE; z <= south; z++) {
					if (x <= edge(z, y, 1) + 1 && x >= -edge(z, y, -1) - 1) {
						put(level, x, y, z, concrete(x, y, z, south));
					}
				}
			}
		}
	}

	/** A run of stairs: {@code steps} steps from ({@code x}, {@code y}) going {@code way} along x, three wide, four clear above. */
	static void stairs(final Builder b, final int x, final int y, final int z0, final int steps, final Direction way) {
		int dx = way == Direction.EAST ? 1 : -1;
		for (int i = 0; i < steps; i++) {
			for (int z = z0; z <= z0 + 2; z++) {
				b.stairs(x + i * dx, y + i, z, Blocks.POLISHED_ANDESITE_STAIRS, way, false);
				for (int up = 1; up <= 4; up++) {
					b.set(x + i * dx, y + i + up, z, Blocks.AIR);
				}
			}
		}
	}

	/**
	 * A corridor three wide and four high on a floor at {@code floor}, its floor laid and striped with grates, its walls
	 * skirted dark at the foot and ribbed every six columns (only where they are solid: a way already cut into them stays).
	 */
	static void corridor(final ServerLevel level, final int x0, final int x1, final int z0, final int z1, final int floor) {
		air(level, x0, floor + 1, z0, x1, floor + 4, z1);
		for (int x = x0; x <= x1; x++) {
			for (int z = z0; z <= z1; z++) {
				put(level, x, floor, z, Math.floorMod(x, 8) == 0 ? OX_GRATE : Blocks.POLISHED_ANDESITE);
			}
			for (int z : new int[] {z0 - 1, z1 + 1}) {
				for (int y = floor + 1; y <= floor + 4; y++) {
					boolean rib = Math.floorMod(x, 6) == 3;
					if ((y == floor + 1 || rib) && !level.getBlockState(new BlockPos(x, y, z)).isAir()) {
						put(level, x, y, z, y == floor + 1 ? Blocks.POLISHED_DEEPSLATE : Blocks.POLISHED_ANDESITE);
					}
				}
			}
		}
	}

	/**
	 * The buttresses standing out of the downstream face every twelve columns, two wide, a line of the forebears' crystal
	 * light up each; and a copper trim round the spillway's arch.
	 */
	static void buttresses(final ServerLevel level) {
		int reach = open(0, CREST) + 2;
		for (int x = -reach; x <= reach; x++) {
			int column = Math.floorMod(x, 12);
			if (column > 1) {
				continue;
			}
			for (int y = BED + 1; y <= CREST - 3; y++) {
				int z = downstream(y) + 1;
				if (y <= 54 && Math.abs(x) <= 9 || x > edge(z, y, 1) || x < -edge(z, y, -1)) {
					continue;
				}
				boolean light = column == 0 && Math.floorMod(y, 3) != 0 && y > BED + 4;
				put(level, x, y, z, light ? life.shizune.mistinn.registry.MistinnBlocks.LATTICE_CRYSTAL : y < BED + 6 ? Blocks.MOSSY_STONE_BRICKS : Blocks.POLISHED_ANDESITE);
			}
		}
		for (int x = -8; x <= 8; x++) {
			int top = 53 - x * x / 12;
			for (int y = BED + 1; y <= top; y++) {
				boolean rim = Math.abs(x) == 8 || y == top;
				if (rim) {
					put(level, x, y, downstream(y), OX_CUT);
				}
			}
		}
	}

	/** The spillway at the dam's foot, its gate rusted shut, and the side way in to the stairs. */
	static void spillway(final ServerLevel level) {
		for (int x = -7; x <= 7; x++) {
			int top = 52 - x * x / 12;
			for (int y = BED + 1; y <= top; y++) {
				for (int z = 2; z <= downstream(y); z++) {
					put(level, x, y, z, Blocks.AIR);
				}
			}
			for (int y = BED + 1; y <= top; y++) {
				put(level, x, y, 1, Blocks.POLISHED_BLACKSTONE_BRICKS);
			}
			for (int z = 2; z <= TOE; z++) {
				put(level, x, BED, z, Math.abs(x) == 7 ? Blocks.STONE_BRICKS : Blocks.POLISHED_ANDESITE);
			}
		}
		for (int x = -5; x <= 5; x++) {
			for (int y = BED + 1; y <= BED + 8; y++) {
				put(level, x, y, 2, x % 2 == 0 || y == BED + 8 ? OX_CUT : Blocks.IRON_BARS);
			}
		}
		put(level, -3, BED, 6, Blocks.WATER);
		put(level, 4, BED, 9, Blocks.WATER);
		put(level, 0, BED, 4, Blocks.WATER);
		Builder b = new Builder(level, BlockPos.ZERO, level.getRandom());
		// the side way, east, and the stairs up to the first corridor
		air(level, 8, BED + 1, 4, 9, BED + 4, 6);
		stairs(b, 10, BED + 1, 4, 15, Direction.EAST);
		air(level, 25, 56, 4, 27, 59, 6);
		air(level, 25, 56, -1, 27, 59, 3);
		b.settle();
	}

	/** The three corridors inside the dam and the stairs between them. */
	static void corridors(final ServerLevel level) {
		Builder b = new Builder(level, BlockPos.ZERO, level.getRandom());
		corridor(level, -30, 30, -4, -2, 55);
		// west: the first corridor up to the second
		stairs(b, -31, 56, -4, 8, Direction.WEST);
		corridor(level, -42, -39, -8, -2, 63);
		stairs(b, -38, 64, -8, 8, Direction.EAST);
		corridor(level, -30, 30, -8, -6, 71);
		// east: the second up to the third
		stairs(b, 31, 72, -8, 8, Direction.EAST);
		corridor(level, 39, 42, -8, -2, 79);
		stairs(b, 38, 80, -4, 8, Direction.WEST);
		corridor(level, 10, 30, -4, -2, 87);
		b.settle();
	}
}
