package life.shizune.mistinn.expedition;

import java.util.List;
import life.shizune.mistinn.registry.MistinnBlocks;
import life.shizune.mistinn.world.Builder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import static life.shizune.mistinn.expedition.StationGround.CABLES;
import static life.shizune.mistinn.expedition.StationGround.CB_E;
import static life.shizune.mistinn.expedition.StationGround.CB_N;
import static life.shizune.mistinn.expedition.StationGround.CB_S;
import static life.shizune.mistinn.expedition.StationGround.CB_W;
import static life.shizune.mistinn.expedition.StationGround.CRATES;
import static life.shizune.mistinn.expedition.StationGround.DECK;
import static life.shizune.mistinn.expedition.StationGround.FLOORS;
import static life.shizune.mistinn.expedition.StationGround.LOCKERS;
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
import static life.shizune.mistinn.expedition.StationGround.ROD;
import static life.shizune.mistinn.expedition.StationGround.ROOF;
import static life.shizune.mistinn.expedition.StationGround.ROOF_EXIT;
import static life.shizune.mistinn.expedition.StationGround.SAFE;
import static life.shizune.mistinn.expedition.StationGround.SH_E;
import static life.shizune.mistinn.expedition.StationGround.SH_N;
import static life.shizune.mistinn.expedition.StationGround.SH_S;
import static life.shizune.mistinn.expedition.StationGround.SH_W;
import static life.shizune.mistinn.expedition.StationGround.SPIRE;
import static life.shizune.mistinn.expedition.StationGround.STEP;
import static life.shizune.mistinn.expedition.StationGround.UPPER;
import static life.shizune.mistinn.expedition.StationGround.WAGONS;
import static life.shizune.mistinn.expedition.StationGround.WEATHERED;
import static life.shizune.mistinn.expedition.StationStone.air;
import static life.shizune.mistinn.expedition.StationStone.fill;
import static life.shizune.mistinn.expedition.StationStone.noise;
import static life.shizune.mistinn.expedition.StationStone.put;

/** What stands on the transit station's mountain: the station building and its control room, the shaft with its stairs, the spire, the wrecks and containers, and the lights. */
public final class StationWorks {
	private StationWorks() {
	}

	/** The control building: two floors, open doorways, windows of copper grate, stairs up inside, a flat roof. */
	static void building(final ServerLevel level) {
		Builder b = new Builder(level, BlockPos.ZERO, level.getRandom());
		int roof = UPPER + 6;
		for (int x = CB_W; x <= CB_E; x++) {
			for (int z = CB_N; z <= CB_S; z++) {
				boolean wall = x == CB_W || x == CB_E || z == CB_N || z == CB_S;
				put(level, x, PLAIN, z, Blocks.POLISHED_DEEPSLATE);
				for (int y = PLAIN + 1; y < roof; y++) {
					if (y == UPPER - 1) {
						put(level, x, y, z, MistinnBlocks.FACILITY_DECK);
					} else if (wall) {
						boolean window = (y == PLAIN + 3 || y == UPPER + 2) && (x + z) % 3 != 0;
						put(level, x, y, z, window ? OX_GRATE : (x == CB_W || x == CB_E) && (z == CB_N || z == CB_S) ? OX_BLOCK : Blocks.POLISHED_ANDESITE);
					} else {
						put(level, x, y, z, Blocks.AIR);
					}
				}
				put(level, x, roof, z, x == CB_W || x == CB_E || z == CB_N || z == CB_S ? OX_CUT : Blocks.SMOOTH_STONE);
			}
		}
		// doorways: south downstairs (the spine), west upstairs (the rail's bridge), north downstairs (to the shaft and spire)
		air(level, -1, PLAIN + 1, CB_S, 1, PLAIN + 3, CB_S);
		air(level, CB_W, UPPER, RAIL_NORTH - 1, CB_W, UPPER + 2, RAIL_NORTH + 1);
		air(level, -1, PLAIN + 1, CB_N, 1, PLAIN + 3, CB_N);
		// copper portals at both ends of the main aisle, the stripe flush with the floor
		for (int end : new int[] {CB_N, CB_S}) {
			for (int x = -2; x <= 2; x++) {
				if (Math.abs(x) == 2) {
					b.fill(x, PLAIN + 1, end, x, PLAIN + 3, end, OX_BLOCK);
				} else {
					b.set(x, PLAIN, end, MistinnBlocks.HAZARD_STRIPE);
				}
				b.set(x, PLAIN + 4, end, x == 0 ? MistinnBlocks.FACILITY_LAMP : OX_CUT);
			}
		}
		for (int x : new int[] {CB_W, CB_E}) {
			for (int z = CB_N + 4; z < CB_S; z += 6) {
				if (x != CB_W || Math.abs(z - RAIL_NORTH) > 1) {
					b.fill(x, PLAIN + 1, z, x, roof, z, OX_CUT);
				}
			}
		}
		// the stairs up, along the east wall, rising north
		for (int i = 0; i < UPPER - PLAIN - 1; i++) {
			int z = CB_S - 2 - i;
			for (int x = CB_E - 3; x <= CB_E - 1; x++) {
				b.stairs(x, PLAIN + 1 + i, z, Blocks.POLISHED_DEEPSLATE_STAIRS, Direction.NORTH, false);
				if (i > 0) {
					b.set(x, PLAIN + i, z, OX_CUT);
				}
				if (i < UPPER - PLAIN - 2) {
					air(level, x, UPPER - 1, z, x, UPPER - 1, z);
				}
			}
		}
		b.settle();
	}

	/** The control room upstairs: consoles along the north wall under a long window towards the spire, the safe. */
	static void control(final ServerLevel level) {
		Builder b = new Builder(level, BlockPos.ZERO, level.getRandom());
		for (int x = -8; x <= 8; x++) {
			put(level, x, UPPER, CB_N + 1, Blocks.POLISHED_BLACKSTONE);
			put(level, x, UPPER + 1, CB_N + 1, x % 3 == 0 ? MistinnBlocks.FACILITY_LAMP : OX_GRATE);
			for (int y = UPPER + 2; y <= UPPER + 4; y++) {
				put(level, x, y, CB_N, Blocks.GLASS);
			}
		}
		b.facing(SAFE.getX(), SAFE.getY(), SAFE.getZ(), Blocks.CHEST, Direction.SOUTH);
		// a map table and the long bench
		fill(level, -3, UPPER, -16, 3, UPPER, -14, Blocks.POLISHED_DEEPSLATE_SLAB);
		put(level, 0, UPPER + 1, -15, MistinnBlocks.FACILITY_LAMP);
		b.settle();
	}

	/** The lift shaft's floor {@code f} (0 the ground, the last the roof's) and its walls up to the next. */
	static void shaftFloor(final ServerLevel level, final int f) {
		int feet = PLAIN + 1 + f * STEP;
		int floor = feet - 1;
		int wallTop = f == FLOORS ? feet + 1 : feet + STEP - 1;
		for (int x = SH_W; x <= SH_E; x++) {
			for (int z = SH_N; z <= SH_S; z++) {
				boolean wall = x == SH_W || x == SH_E || z == SH_N || z == SH_S;
				put(level, x, floor, z, wall ? OX_BLOCK : f == 0 ? Blocks.POLISHED_DEEPSLATE : MistinnBlocks.FACILITY_DECK);
				for (int y = feet; y <= wallTop; y++) {
					if (wall) {
						boolean slit = y == feet + 2 && (x + z) % 4 == 0;
						put(level, x, y, z, slit ? OX_GRATE : (x == SH_W || x == SH_E) && (z == SH_N || z == SH_S) ? OX_BLOCK : OX_CUT);
					} else {
						put(level, x, y, z, Blocks.AIR);
					}
				}
			}
		}
		if (f == 0) {
			air(level, -42, feet, SH_S, -40, feet + 2, SH_S);
		}
	}

	/** The flight of stairs from the shaft's floor {@code f} up to the next, through an opening in that floor. */
	static void shaftFlight(final ServerLevel level, final int f) {
		Builder b = new Builder(level, BlockPos.ZERO, level.getRandom());
		int feet = PLAIN + 1 + f * STEP;
		int floor = feet - 1;
		// the flight up: along the north row going east on even floors, the south row going west on odd ones
		boolean east = f % 2 == 0;
		int row = east ? SH_N + 2 : SH_S - 2;
		for (int i = 0; i < STEP; i++) {
			int x = east ? SH_W + 2 + i : SH_E - 2 - i;
			for (int z = row - 1; z <= row; z++) {
				int rz = east ? z : z + 1;
				b.stairs(x, feet + i, rz, Blocks.POLISHED_ANDESITE_STAIRS, east ? Direction.EAST : Direction.WEST, false);
				if (i > 0) {
					b.set(x, feet + i - 1, rz, OX_CUT);
				}
				// the floor above opens over the flight, and nothing hangs low over it
				if (i < STEP - 1) {
					air(level, x, floor + STEP, rz, x, floor + STEP, rz);
				}
			}
		}
		b.settle();
	}

	/** The roof: a parapet all round, the broken housing of the lift's winding gear, the way out. */
	static void shaftTop(final ServerLevel level) {
		int feet = ROOF;
		for (int x = SH_W; x <= SH_E; x++) {
			for (int z = SH_N; z <= SH_S; z++) {
				if (x == SH_W || x == SH_E || z == SH_N || z == SH_S) {
					put(level, x, feet, z, Blocks.POLISHED_DEEPSLATE_WALL);
				}
			}
		}
		// the winding gear's housing, broken open on one side
		fill(level, SH_W + 1, feet, SH_N + 1, SH_W + 3, feet + 3, SH_N + 3, WEATHERED);
		air(level, SH_W + 2, feet + 1, SH_N + 2, SH_W + 3, feet + 3, SH_N + 3);
		put(level, SH_W + 2, feet + 4, SH_N + 2, ROD);
		put(level, ROOF_EXIT.centre().getX(), feet - 1, ROOF_EXIT.centre().getZ(), MistinnBlocks.FACILITY_LAMP);
	}

	/** The lattice spire: a copper foot, a tapering lattice above it, lightning rods and a crystal lamp at its head. */
	static void spire(final ServerLevel level) {
		int x0 = SPIRE.getX();
		int z0 = SPIRE.getZ();
		fill(level, x0 - 3, PLAIN + 1, z0 - 3, x0 + 3, PLAIN + 9, z0 + 3, OX_BLOCK);
		int top = 150;
		for (int y = PLAIN + 10; y <= top; y++) {
			int half = Math.max(0, 3 - (y - PLAIN - 10) / 18);
			for (int x = x0 - half; x <= x0 + half; x++) {
				for (int z = z0 - half; z <= z0 + half; z++) {
					boolean edge = Math.abs(x - x0) == half || Math.abs(z - z0) == half;
					if (edge && ((x + z + y) % 2 == 0 || half == 0)) {
						put(level, x, y, z, OX_GRATE);
					}
				}
			}
			if (y % 12 == 0) {
				put(level, x0, y, z0, MistinnBlocks.FACILITY_LAMP);
			}
		}
		put(level, x0, top + 1, z0, ROD);
	}

	/** Where the wreckage of the last days lies about the top: low piles, never enough to wall a way. */
	private static final List<BlockPos> DEBRIS = List.of(new BlockPos(20, PLAIN + 1, -60), new BlockPos(25, PLAIN + 1, -72),
		new BlockPos(52, PLAIN + 1, 26), new BlockPos(58, PLAIN + 1, -24), new BlockPos(-20, PLAIN + 1, 30), new BlockPos(-52, PLAIN + 1, -22),
		new BlockPos(30, PLAIN + 1, 80), new BlockPos(-46, PLAIN + 1, 60), new BlockPos(15, PLAIN + 1, 62), new BlockPos(60, PLAIN + 1, 18));

	/**
	 * What went wrong here, left lying: on the third pad a craft that never rose, fallen on its side among the scorch of its
	 * engines; the power lines run flush in the ground from the control building out to every pad, past their junction
	 * boxes; and low piles of copper plating and chain scattered over the top.
	 */
	static void wrecks(final ServerLevel level) {
		Builder b = new Builder(level, BlockPos.ZERO, level.getRandom());
		BlockPos third = PADS.get(2);
		int cx = third.getX();
		int cz = third.getZ();
		int deck = PLAIN + 1;
		// the scorch, ringed out from where the engines burned
		for (int x = cx - PAD + 1; x <= cx + PAD - 1; x++) {
			for (int z = cz - PAD + 1; z <= cz + PAD - 1; z++) {
				double d = Math.hypot(x - (cx - 6), z - (cz + 2));
				double n = noise(x, 11, z);
				if (d < 5.5 && n < 0.75 && Math.hypot(x - cx, z - cz) < PAD - 0.8) {
					put(level, x, deck, z, d < 2.5 ? Blocks.BASALT : n < 0.4 ? Blocks.POLISHED_BLACKSTONE : Blocks.BLACKSTONE);
				}
			}
		}
		// the hull, on its side along the pad: three high, three wide, hollow where it split open
		for (int x = cx - 6; x <= cx + 2; x++) {
			for (int y = deck + 1; y <= deck + 3; y++) {
				for (int z = cz + 1; z <= cz + 3; z++) {
					boolean skin = y != deck + 2 || z != cz + 2;
					boolean split = x >= cx - 2 && x <= cx - 1 && y == deck + 3;
					if (skin && !split) {
						put(level, x, y, z, (x + y + z) % 5 == 0 ? OX_BLOCK : WEATHERED);
					} else {
						put(level, x, y, z, Blocks.AIR);
					}
				}
			}
			// the windows along its flank, the crystal canopy cracked
			if (x >= cx - 4 && x <= cx && x % 2 == 0) {
				put(level, x, deck + 2, cz + 1, Blocks.STAINED_GLASS_PANE.lightBlue());
			}
		}
		// the nose, tapering east, and the tail's fins west, bent
		b.stairs(cx + 3, deck + 1, cz + 2, Blocks.CUT_COPPER_STAIRS.waxed().weathered(), Direction.WEST, false);
		b.stairs(cx + 3, deck + 3, cz + 2, Blocks.CUT_COPPER_STAIRS.waxed().weathered(), Direction.WEST, true);
		put(level, cx + 3, deck + 2, cz + 2, Blocks.STAINED_GLASS.lightBlue());
		for (int y = deck + 1; y <= deck + 5; y++) {
			put(level, cx - 7, y, cz + 2, y == deck + 5 ? ROD : OX_GRATE);
		}
		put(level, cx - 7, deck + 1, cz + 4, OX_GRATE);
		put(level, cx - 8, deck + 1, cz + 4, OX_GRATE);
		// what fell out of the split
		put(level, cx - 1, deck + 1, cz + 4, Blocks.IRON_CHAIN);
		put(level, cx - 2, deck + 1, cz + 5, OX_GRATE);
		// the power lines: from the building's east wall out to each pad's rim, flush in the ground, a junction box halfway
		for (List<BlockPos> line : CABLES) {
			for (int i = 0; i < line.size(); i++) {
				BlockPos at = line.get(i);
				put(level, at.getX(), PLAIN, at.getZ(), Blocks.POLISHED_BLACKSTONE);
				if (i == (line.size() - 1) / 2) {
					put(level, at.getX(), PLAIN + 1, at.getZ() + 2, OX_BLOCK);
					put(level, at.getX(), PLAIN + 2, at.getZ() + 2, ROD);
				}
			}
		}
		// the scattered plating and chain
		for (BlockPos at : DEBRIS) {
			int x = at.getX();
			int z = at.getZ();
			b.slab(x, at.getY(), z, Blocks.CUT_COPPER_SLAB.waxed().oxidized(), false);
			b.slab(x + 1, at.getY(), z, Blocks.CUT_COPPER_SLAB.waxed().weathered(), false);
			put(level, x, at.getY(), z + 1, noise(x, 13, z) < 0.5 ? Blocks.IRON_CHAIN : OX_GRATE);
			if (noise(x, 17, z) < 0.5) {
				b.slab(x - 1, at.getY(), z - 1, Blocks.CUT_COPPER_SLAB.waxed().oxidized(), false);
			}
		}
		b.settle();
	}

	/** The crates, the wagons' loads and the lockers: barrels, and every one searched rather than opened. */
	static void containers(final ServerLevel level) {
		Builder b = new Builder(level, BlockPos.ZERO, level.getRandom());
		Direction[] sides = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
		for (int i = 0; i < CRATES.size(); i++) {
			BlockPos at = CRATES.get(i);
			b.facing(at.getX(), at.getY(), at.getZ(), Blocks.BARREL, sides[i % sides.length]);
		}
		for (BlockPos at : WAGONS) {
			b.facing(at.getX(), at.getY(), at.getZ(), Blocks.BARREL, Direction.UP);
			// the wagon round its load
			for (int dz = -2; dz <= 2; dz++) {
				put(level, RAIL_W, DECK, at.getZ() + dz, WEATHERED);
				if (dz != 0) {
					put(level, RAIL_E, DECK, at.getZ() + dz, WEATHERED);
				}
			}
		}
		for (BlockPos at : LOCKERS) {
			b.facing(at.getX(), at.getY(), at.getZ(), Blocks.BARREL, Direction.SOUTH);
		}
		b.settle();
	}

	/** Lamps along the spine and the rail, and in the shaft: the station still has some power. */
	static void lights(final ServerLevel level) {
		Builder b = new Builder(level, BlockPos.ZERO, level.getRandom());
		for (int z = -90; z <= 96; z += 12) {
			for (int x : new int[] {-4, 4}) {
				fill(level, x, PLAIN + 1, z, x, PLAIN + 3, z, Blocks.POLISHED_BLACKSTONE_WALL);
				b.set(x, PLAIN + 4, z, Blocks.LANTERN);
			}
		}
		for (int z = RAIL_SOUTH - 8; z >= RAIL_NORTH; z -= 10) {
			b.set(RAIL_W - 1, DECK + 1, z, Blocks.LANTERN);
		}
		for (int f = 0; f < FLOORS; f++) {
			int feet = PLAIN + 1 + f * STEP;
			b.hanging(SH_E - 2, feet + STEP - 2, (SH_N + SH_S) / 2, Blocks.LANTERN);
			b.hanging(SH_W + 2, feet + STEP - 2, (SH_N + SH_S) / 2, Blocks.LANTERN);
		}
		for (int x = CB_W + 3; x <= CB_E - 3; x += 6) {
			b.hanging(x, UPPER - 2, -19, Blocks.LANTERN);
			b.hanging(x, UPPER + 4, -22, Blocks.LANTERN);
		}
		b.settle();
	}
}
