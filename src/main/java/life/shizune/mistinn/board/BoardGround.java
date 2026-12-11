package life.shizune.mistinn.board;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import life.shizune.mistinn.registry.MistinnBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;

/**
 * How the board is laid: a floor of pale and dark squares between two ends, the lamp's to the south and the bell's
 * to the north, and five roads between them. One runs straight down the middle, two bow out to either side of it
 * and two keep to the rim; a crossing joins all five at the middle of the board, and two shorter ones join the
 * roads on each side nearer the ends. Between the roads salt has crusted up into outcrops nobody walks through.
 * Either half is the other turned half round, so neither side has the better of the ground.
 */
public final class BoardGround {
	/** The floor: what stands on the board stands one above this. */
	public static final int FLOOR = 64;
	/** How far the board runs east and west, and south and north, of its middle. */
	public static final int HALF_X = 100;
	public static final int HALF_Z = 124;
	/** Where the lamp stands (the bell stands at the same place turned half round), and where its pieces are pressed. */
	public static final int HEART_Z = 100;
	public static final int PRESS_Z = 112;
	/** Where a side's roads part, in front of its heart. */
	public static final int GATE_Z = 80;
	/** Half the width of a road, and of the paved edge either side of it. */
	public static final double ROAD = 3.5;
	public static final double KERB = 4.6;
	/** How far round a heart the ground is paved. */
	public static final double COURT = 24.0;
	/** Where the two salt wells are, east and west on the middle crossing. */
	public static final int WELL_X = 62;

	/** Everything of the board, with room above it. */
	public static final BoundingBox BOUNDS = new BoundingBox(-HALF_X, FLOOR - 2, -HALF_Z, HALF_X, FLOOR + 40, HALF_Z);

	/** One road, as the lamp's side walks it: from its own gate to the bell's. */
	public record Road(String id, List<Vec3> points) {
		/** The same road as {@code side} walks it, from its own gate to the other's. */
		public List<Vec3> from(final Board.Side side) {
			if (side == Board.Side.LAMP) {
				return this.points;
			}
			List<Vec3> turned = new ArrayList<>();
			for (int i = this.points.size() - 1; i >= 0; i--) {
				turned.add(this.points.get(i));
			}
			return turned;
		}
	}

	/** The five roads, west to east. */
	public static final List<Road> ROADS = List.of(
		road("rim_west", -1, new int[][] {{0, GATE_Z}, {30, 82}, {62, 74}, {84, 44}, {86, 0}, {84, -44}, {62, -74}, {30, -82}, {0, -GATE_Z}}),
		road("bow_west", -1, new int[][] {{0, GATE_Z}, {22, 66}, {38, 40}, {42, 0}, {38, -40}, {22, -66}, {0, -GATE_Z}}),
		road("middle", 1, new int[][] {{0, GATE_Z}, {0, 40}, {0, 0}, {0, -40}, {0, -GATE_Z}}),
		road("bow_east", 1, new int[][] {{0, GATE_Z}, {22, 66}, {38, 40}, {42, 0}, {38, -40}, {22, -66}, {0, -GATE_Z}}),
		road("rim_east", 1, new int[][] {{0, GATE_Z}, {30, 82}, {62, 74}, {84, 44}, {86, 0}, {84, -44}, {62, -74}, {30, -82}, {0, -GATE_Z}}));

	/** The crossings: each a straight way between two places. */
	private static final int[][] CROSSINGS = {
		{-86, 0, 86, 0},
		{-84, 44, -38, 40}, {38, 40, 84, 44},
		{-84, -44, -38, -40}, {38, -40, 84, -44}};

	private BoardGround() {
	}

	private static Road road(final String id, final int sign, final int[][] points) {
		List<Vec3> list = new ArrayList<>();
		for (int[] point : points) {
			list.add(new Vec3(sign * point[0] + 0.5, FLOOR + 1.0, point[1] + 0.5));
		}
		return new Road(id, List.copyOf(list));
	}

	/** A road by its name, or null. */
	public static Road road(final String id) {
		for (Road road : ROADS) {
			if (road.id().equals(id)) {
				return road;
			}
		}
		return null;
	}

	/** Where a side's lamp or bell stands. */
	public static BlockPos heart(final Board.Side side) {
		return side.turn(0, FLOOR + 1, HEART_Z);
	}

	/** Where a side's pieces are pressed: the {@code index}th of them, spread along the back of its court. */
	public static BlockPos press(final Board.Side side, final int index) {
		int slot = Math.floorMod(index, Board.PIECES);
		return side.turn(-10 + slot * 4, FLOOR + 1, PRESS_Z);
	}

	// ── What lies where ──────────────────────────────────────────

	private static double toSegment(final double x, final double z, final double x0, final double z0, final double x1, final double z1) {
		double dx = x1 - x0;
		double dz = z1 - z0;
		double length = dx * dx + dz * dz;
		double along = length == 0.0 ? 0.0 : Math.clamp(((x - x0) * dx + (z - z0) * dz) / length, 0.0, 1.0);
		double px = x0 + along * dx - x;
		double pz = z0 + along * dz - z;
		return Math.sqrt(px * px + pz * pz);
	}

	/** How far a place is from the nearest road or crossing. */
	public static double toRoad(final int x, final int z) {
		double best = Double.MAX_VALUE;
		for (Road road : ROADS) {
			List<Vec3> points = road.points();
			for (int i = 0; i + 1 < points.size(); i++) {
				Vec3 a = points.get(i);
				Vec3 b = points.get(i + 1);
				best = Math.min(best, toSegment(x + 0.5, z + 0.5, a.x, a.z, b.x, b.z));
			}
		}
		for (int[] crossing : CROSSINGS) {
			best = Math.min(best, toSegment(x + 0.5, z + 0.5, crossing[0] + 0.5, crossing[1] + 0.5, crossing[2] + 0.5, crossing[3] + 0.5));
		}
		return best;
	}

	/** How far a place is from the nearer heart. */
	public static double toHeart(final int x, final int z) {
		double dz = Math.abs(z) - HEART_Z;
		return Math.sqrt(x * x + dz * dz);
	}

	/** Whether a place is open ground a piece may walk: a road, a crossing, a court, a well. */
	public static boolean open(final int x, final int z) {
		return toRoad(x, z) <= KERB || toHeart(x, z) <= COURT || toWell(x, z) <= 7.0;
	}

	private static double toWell(final int x, final int z) {
		double dx = Math.abs(x) - WELL_X;
		return Math.sqrt(dx * dx + z * z);
	}

	/** The same number for a place and for the three it mirrors to, so both halves crust up alike. */
	private static int grain(final int x, final int z, final int salt) {
		int h = Math.abs(x) * 73856093 ^ Math.abs(z) * 19349663 ^ salt * 83492791;
		h ^= h >>> 13;
		h *= 0x5bd1e995;
		h ^= h >>> 15;
		return h & 0x7fffffff;
	}

	/** How high the salt has crusted up at a place between the roads; nothing on open ground or near it. */
	public static int outcrop(final int x, final int z) {
		if (toRoad(x, z) < KERB + 2.5 || toHeart(x, z) < COURT + 2.0 || toWell(x, z) < 9.0) {
			return 0;
		}
		// outcrops gather round the middle of every sixth square, a few squares across
		int cx = Math.floorDiv(Math.abs(x), 6);
		int cz = Math.floorDiv(Math.abs(z), 6);
		int seed = grain(cx * 6, cz * 6, 1);
		if (seed % 100 >= 46) {
			return 0;
		}
		double mx = cx * 6 + 1.5 + seed / 100 % 3;
		double mz = cz * 6 + 1.5 + seed / 300 % 3;
		double reach = 1.4 + seed / 900 % 3 * 0.7;
		double away = Math.sqrt((Math.abs(x) - mx) * (Math.abs(x) - mx) + (Math.abs(z) - mz) * (Math.abs(z) - mz));
		if (away > reach) {
			return 0;
		}
		int height = 3 + seed / 2700 % 4;
		return Math.max(2, (int) Math.round(height * (1.0 - away / (reach + 1.0))));
	}

	// ── Laying it ────────────────────────────────────────────────

	/** The building of the board, in small steps a few of which are done each tick. */
	public static List<Consumer<ServerLevel>> plan() {
		List<Consumer<ServerLevel>> plan = new ArrayList<>();
		for (int z = -HALF_Z; z <= HALF_Z; z += 4) {
			int from = z;
			plan.add(level -> floor(level, from, Math.min(from + 3, HALF_Z)));
		}
		plan.add(level -> court(level, Board.Side.LAMP));
		plan.add(level -> court(level, Board.Side.BELL));
		plan.add(BoardGround::wells);
		return plan;
	}

	private static void put(final ServerLevel level, final int x, final int y, final int z, final Block block) {
		put(level, new BlockPos(x, y, z), block.defaultBlockState());
	}

	private static void put(final ServerLevel level, final BlockPos pos, final BlockState state) {
		level.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS);
	}

	private static void floor(final ServerLevel level, final int z0, final int z1) {
		for (int z = z0; z <= z1; z++) {
			for (int x = -HALF_X; x <= HALF_X; x++) {
				put(level, x, FLOOR - 1, z, Blocks.TUFF);
				boolean rim = Math.abs(x) == HALF_X || Math.abs(z) == HALF_Z;
				if (rim) {
					for (int y = FLOOR; y <= FLOOR + 5; y++) {
						put(level, x, y, z, MistinnBlocks.SALT_CINDER_BRICKS);
					}
					for (int y = FLOOR + 6; y <= FLOOR + 30; y++) {
						put(level, x, y, z, Blocks.BARRIER);
					}
					continue;
				}
				put(level, x, FLOOR, z, top(x, z));
				int crust = outcrop(x, z);
				for (int y = 1; y <= crust; y++) {
					put(level, x, FLOOR + y, z, y == crust && grain(x, z, 2) % 3 == 0 ? Blocks.CALCITE : MistinnBlocks.SALT_CRUST);
				}
			}
		}
	}

	/** What the floor is made of at a place. */
	private static Block top(final int x, final int z) {
		double road = toRoad(x, z);
		if (road <= ROAD) {
			return MistinnBlocks.SALT_CINDER_BRICKS;
		}
		if (road <= KERB) {
			return Blocks.POLISHED_DEEPSLATE;
		}
		if (toHeart(x, z) <= COURT) {
			return (Math.floorMod(x, 4) == 0 || Math.floorMod(z, 4) == 0) ? Blocks.POLISHED_DEEPSLATE : Blocks.SMOOTH_STONE;
		}
		// the squares of the board, eight paces a side
		boolean pale = (Math.floorDiv(x + HALF_X, 8) + Math.floorDiv(z + HALF_Z, 8)) % 2 == 0;
		return pale ? Blocks.CALCITE : MistinnBlocks.SALT_CINDER;
	}

	/** A side's court: a ring in its own metal round the heart, a dais for the heart, and the row its pieces are pressed on. */
	private static void court(final ServerLevel level, final Board.Side side) {
		Block metal = side == Board.Side.LAMP ? Blocks.CUT_COPPER.waxed().unaffected() : Blocks.CUT_COPPER.waxed().oxidized();
		for (int x = -(int) COURT; x <= COURT; x++) {
			for (int z = HEART_Z - (int) COURT; z <= Math.min(HEART_Z + (int) COURT, HALF_Z - 1); z++) {
				double away = Math.sqrt(x * x + (z - HEART_Z) * (double) (z - HEART_Z));
				if (away > COURT - 1.0 && away <= COURT || away > 5.0 && away <= 6.0) {
					put(level, side.turn(x, FLOOR, z), metal.defaultBlockState());
				} else if (away <= 5.0) {
					put(level, side.turn(x, FLOOR, z), Blocks.POLISHED_DEEPSLATE.defaultBlockState());
				}
			}
		}
		for (int i = 0; i < Board.PIECES; i++) {
			put(level, press(side, i).below(), metal.defaultBlockState());
		}
	}

	/** The two salt wells: a low ring of pale stone with salt in the middle of it. */
	private static void wells(final ServerLevel level) {
		for (int sign = -1; sign <= 1; sign += 2) {
			for (int x = -6; x <= 6; x++) {
				for (int z = -6; z <= 6; z++) {
					double away = Math.sqrt(x * x + z * (double) z);
					if (away <= 2.2) {
						put(level, sign * WELL_X + x, FLOOR, z, MistinnBlocks.SALT_CRUST);
					} else if (away > 5.2 && away <= 6.2) {
						put(level, sign * WELL_X + x, FLOOR, z, Blocks.CALCITE);
					}
				}
			}
		}
	}
}
