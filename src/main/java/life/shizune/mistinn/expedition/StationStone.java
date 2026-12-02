package life.shizune.mistinn.expedition;

import life.shizune.mistinn.registry.MistinnBlocks;
import life.shizune.mistinn.world.Builder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import static life.shizune.mistinn.expedition.StationGround.CB_W;
import static life.shizune.mistinn.expedition.StationGround.DECK;
import static life.shizune.mistinn.expedition.StationGround.DEEP;
import static life.shizune.mistinn.expedition.StationGround.FLAGS;
import static life.shizune.mistinn.expedition.StationGround.OX_BLOCK;
import static life.shizune.mistinn.expedition.StationGround.OX_CUT;
import static life.shizune.mistinn.expedition.StationGround.OX_GRATE;
import static life.shizune.mistinn.expedition.StationGround.PAD;
import static life.shizune.mistinn.expedition.StationGround.PADS;
import static life.shizune.mistinn.expedition.StationGround.PLAIN;
import static life.shizune.mistinn.expedition.StationGround.RAIL_E;
import static life.shizune.mistinn.expedition.StationGround.RAIL_NORTH;
import static life.shizune.mistinn.expedition.StationGround.RAIL_SOUTH;
import static life.shizune.mistinn.expedition.StationGround.RAIL_W;
import static life.shizune.mistinn.expedition.StationGround.RX;
import static life.shizune.mistinn.expedition.StationGround.RZ;
import static life.shizune.mistinn.expedition.StationGround.SHALLOW;
import static life.shizune.mistinn.expedition.StationGround.WEATHERED;

/** The transit station's ground: the measures of the mountain top, the mountain itself, the paths, the terminus, the rail and its bridge, and the landing pads. */
public final class StationStone {
	private StationStone() {
	}

	// ── the measures ─────────────────────────────────────────────

	/** How far out from the middle a column is, 0 at the middle and 1 at the top's edge. */
	public static double reach(final int x, final int z) {
		double nx = x / (double) RX;
		double nz = z / (double) RZ;
		return Math.sqrt(nx * nx + nz * nz);
	}

	/** Whether a column is on the mountain's top, the rim wall included. */
	public static boolean onTop(final int x, final int z) {
		return reach(x, z) <= 1.0;
	}

	/** Whether a column carries the rim wall: the outermost band of the top. */
	public static boolean rim(final int x, final int z) {
		if (!onTop(x, z)) {
			return false;
		}
		for (Direction way : Direction.Plane.HORIZONTAL) {
			if (!onTop(x + way.getStepX(), z + way.getStepZ())) {
				return true;
			}
		}
		return false;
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

	static void fill(final ServerLevel level, final int x0, final int y0, final int z0, final int x1, final int y1, final int z1, final Block block) {
		for (int x = x0; x <= x1; x++) {
			for (int y = y0; y <= y1; y++) {
				for (int z = z0; z <= z1; z++) {
					put(level, x, y, z, block);
				}
			}
		}
	}

	static void air(final ServerLevel level, final int x0, final int y0, final int z0, final int x1, final int y1, final int z1) {
		fill(level, x0, y0, z0, x1, y1, z1, Blocks.AIR);
	}

	// ── the mountain ─────────────────────────────────────────────

	/**
	 * The mountain's top for a few rows: its rock, thinner towards the edge, worn tarmac on top, and the rim wall round the
	 * edge (two blocks high, never broken: what falls off this mountain falls through the clouds).
	 */
	static void mountain(final ServerLevel level, final int z0, final int z1) {
		for (int z = z0; z <= z1; z++) {
			for (int x = -RX - 1; x <= RX + 1; x++) {
				if (!onTop(x, z)) {
					continue;
				}
				double r = reach(x, z);
				int depth = (int) Math.round(SHALLOW + (DEEP - SHALLOW) * (1.0 - r * r));
				for (int y = PLAIN - depth; y < PLAIN; y++) {
					double n = noise(x, y, z);
					put(level, x, y, z, y < PLAIN - depth + 3 ? Blocks.TUFF : n < 0.25 ? Blocks.DEEPSLATE : Blocks.STONE);
				}
				double n = noise(x, 7, z);
				put(level, x, PLAIN, z, n < 0.7 ? Blocks.SMOOTH_STONE : n < 0.85 ? Blocks.POLISHED_ANDESITE : n < 0.95 ? Blocks.GRAVEL : Blocks.COARSE_DIRT);
				air(level, x, PLAIN + 1, z, x, PLAIN + 6, z);
				if (rim(x, z)) {
					put(level, x, PLAIN + 1, z, Blocks.POLISHED_DEEPSLATE);
					put(level, x, PLAIN + 2, z, noise(x, 9, z) < 0.3 ? Blocks.POLISHED_DEEPSLATE_WALL : Blocks.POLISHED_DEEPSLATE);
				}
			}
		}
	}

	/** The paved ways between the places, polished andesite with copper edging. */
	static void paths(final ServerLevel level) {
		// the spine, south to north through the middle
		for (int z = -96; z <= 100; z++) {
			for (int x = -2; x <= 2; x++) {
				put(level, x, PLAIN, z, Math.abs(x) == 2 ? OX_CUT : Blocks.POLISHED_ANDESITE);
			}
		}
		// across to the pads
		for (BlockPos pad : PADS) {
			for (int x = 3; x < pad.getX() - PAD; x++) {
				for (int dz = -1; dz <= 1; dz++) {
					put(level, x, PLAIN, pad.getZ() + dz, Blocks.POLISHED_ANDESITE);
				}
			}
		}
	}

	/** The terminus: the rail's buffers, the overturned wagon lying in the dust, and a signal post. */
	static void terminus(final ServerLevel level) {
		Builder b = new Builder(level, BlockPos.ZERO, level.getRandom());
		// the buffer stop
		fill(level, RAIL_W, PLAIN + 1, RAIL_SOUTH + 1, RAIL_E, PLAIN + 2, RAIL_SOUTH + 1, OX_BLOCK);
		// the wagon on its side: a long copper box, open at one end where its load spilled
		fill(level, 6, PLAIN + 1, 98, 14, PLAIN + 3, 102, WEATHERED);
		air(level, 7, PLAIN + 2, 99, 13, PLAIN + 3, 101);
		air(level, 9, PLAIN + 2, 102, 11, PLAIN + 3, 102);
		for (int x = 6; x <= 14; x += 4) {
			put(level, x, PLAIN + 4, 98, OX_GRATE);
		}
		// the signal post, its lamp long dark
		fill(level, -18, PLAIN + 1, 104, -18, PLAIN + 6, 104, Blocks.POLISHED_BLACKSTONE_WALL);
		put(level, -18, PLAIN + 7, 104, Blocks.REDSTONE_LAMP);
		// the stairs up onto the deck, facing south
		for (int i = 0; i < DECK - PLAIN - 1; i++) {
			for (int x = RAIL_W; x <= RAIL_E; x++) {
				b.stairs(x, PLAIN + 1 + i, RAIL_SOUTH - 1 - i, Blocks.POLISHED_ANDESITE_STAIRS, Direction.NORTH, false);
				fill(level, x, PLAIN + 1, RAIL_SOUTH - 1 - i, x, PLAIN + i, RAIL_SOUTH - 1 - i, Blocks.POLISHED_ANDESITE);
			}
		}
		b.settle();
	}

	/** The rail's deck between two rows: copper pillars every eighth row, the deck, its rails and its low railings. */
	static void rail(final ServerLevel level, final int z0, final int z1) {
		Builder b = new Builder(level, BlockPos.ZERO, level.getRandom());
		int top = RAIL_SOUTH - (DECK - PLAIN - 1);
		for (int z = z0; z <= Math.min(z1, top); z++) {
			if (Math.floorMod(z, 8) == 0) {
				fill(level, RAIL_W, PLAIN + 1, z, RAIL_W, DECK - 2, z, OX_BLOCK);
				fill(level, RAIL_E, PLAIN + 1, z, RAIL_E, DECK - 2, z, OX_BLOCK);
			}
			for (int x = RAIL_W; x <= RAIL_E; x++) {
				put(level, x, DECK - 1, z, x == RAIL_W + 1 ? Blocks.POLISHED_ANDESITE : MistinnBlocks.FACILITY_DECK);
			}
			b.set(RAIL_W + 1, DECK, z, Blocks.RAIL);
			put(level, RAIL_W - 1, DECK - 1, z, OX_CUT);
			put(level, RAIL_E + 1, DECK - 1, z, OX_CUT);
			put(level, RAIL_W - 1, DECK, z, Blocks.IRON_BARS);
			put(level, RAIL_E + 1, DECK, z, Blocks.IRON_BARS);
		}
		b.settle();
	}

	/** Where the rail turns east: a bridge from the deck's end to the control building's west door upstairs. */
	static void railBridge(final ServerLevel level) {
		for (int x = RAIL_W - 1; x <= CB_W; x++) {
			for (int z = RAIL_NORTH - 1; z <= RAIL_NORTH + 1; z++) {
				put(level, x, DECK - 1, z, MistinnBlocks.FACILITY_DECK);
				air(level, x, DECK, z, x, DECK + 3, z);
			}
			if (x > RAIL_E + 1) {
				put(level, x, DECK, RAIL_NORTH - 2, Blocks.IRON_BARS);
				put(level, x, DECK, RAIL_NORTH + 2, Blocks.IRON_BARS);
				put(level, x, DECK - 1, RAIL_NORTH - 2, OX_CUT);
				put(level, x, DECK - 1, RAIL_NORTH + 2, OX_CUT);
			}
		}
		// the deck's north end
		for (int x = RAIL_W - 1; x <= RAIL_E + 1; x++) {
			put(level, x, DECK, RAIL_NORTH - 2, Blocks.IRON_BARS);
		}
	}

	/** A landing pad: raised a block, hazard stripes round it, scorched rings, a light at its heart. */
	static void pad(final ServerLevel level, final BlockPos pad) {
		int cx = pad.getX();
		int cz = pad.getZ();
		for (int x = cx - PAD - 1; x <= cx + PAD + 1; x++) {
			for (int z = cz - PAD - 1; z <= cz + PAD + 1; z++) {
				double d = Math.hypot(x - cx, z - cz);
				if (d > PAD + 0.5) {
					continue;
				}
				Block top = d > PAD - 0.8 ? MistinnBlocks.HAZARD_STRIPE : Math.abs(d - 4.5) < 0.6 ? Blocks.POLISHED_BLACKSTONE : MistinnBlocks.FACILITY_DECK;
				put(level, x, PLAIN + 1, z, top);
				air(level, x, PLAIN + 2, z, x, PLAIN + 7, z);
			}
		}
		put(level, cx, PLAIN + 1, cz, MistinnBlocks.FACILITY_LAMP);
	}
}
