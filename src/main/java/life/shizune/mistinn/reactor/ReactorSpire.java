package life.shizune.mistinn.reactor;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The tower of netherrack a reactor raises around itself, the old pocket worlds' nether spire grown to hold a great beast:
 * a hall twenty-five blocks across and eleven high with the reactor at its heart, then four narrowing storeys and a point,
 * forty-nine blocks from floor to tip. It rises one layer a tick. The hall is emptied, as the old spire emptied its lowest
 * room, but never of a container, a block entity or anything that cannot be broken, and glowstone in its roof and walls
 * lights the fight; everywhere else netherrack only goes where nothing stands. When the reaction ends the tower crumbles
 * in places, as the old one did.
 */
public final class ReactorSpire {
	/** The hall: walls this far from the core, floor and roof at these heights. */
	public static final int HALL = 13;
	public static final int FLOOR = -2;
	public static final int ROOF = 10;
	/** The tip of the point, above the core. */
	public static final int TOP = 46;
	/** Layers from floor to tip. */
	public static final int LAYERS = TOP - FLOOR + 1;
	/** Where the hall's floor has to be filled in, one block in this many is magma; standing ground is left as it is. */
	public static final int MAGMA = 18;
	/** Glowstone lights the hall: in the roof and along the walls at this height, one every this many blocks. */
	public static final int LIGHTS = 4;
	public static final int WALL_LIGHTS = 3;

	/** Each storey above the hall: walls from {@code low} to {@code high} at {@code half} from the core, roofed above. */
	private static final int[][] STOREYS = {
		{11, 17, 11},
		{19, 25, 9},
		{27, 32, 7},
		{34, 37, 5},
		{39, 41, 3},
		{43, 44, 1},
	};

	private ReactorSpire() {
	}

	/** Raises one layer, {@code layer} counted from the floor. */
	public static void raise(final ServerLevel level, final BlockPos core, final int layer) {
		int dy = FLOOR + layer;
		RandomSource random = level.getRandom();
		for (int dx = -HALL; dx <= HALL; dx++) {
			for (int dz = -HALL; dz <= HALL; dz++) {
				BlockPos at = core.offset(dx, dy, dz);
				if (inHall(dx, dy, dz)) {
					if (!reactor(dx, dy, dz)) {
						clear(level, at);
					}
				} else if (shell(dx, dy, dz)) {
					place(level, at, block(dx, dy, dz, random));
				}
			}
		}
	}

	/** What the tower is made of here: netherrack, with magma here and there in a filled-in floor and glowstone lighting the hall. */
	private static Block block(final int dx, final int dy, final int dz, final RandomSource random) {
		int ring = Math.max(Math.abs(dx), Math.abs(dz));
		if (dy == FLOOR) {
			return ring > 3 && random.nextInt(MAGMA) == 0 ? Blocks.MAGMA_BLOCK : Blocks.NETHERRACK;
		}
		boolean roofLight = dy == ROOF && ring < HALL && dx % LIGHTS == 0 && dz % LIGHTS == 0;
		boolean wallLight = dy == WALL_LIGHTS && ring == HALL && Math.floorMod(dx + dz, LIGHTS) == 0;
		return roofLight || wallLight ? Blocks.GLOWSTONE : Blocks.NETHERRACK;
	}

	/** Knocks holes in the tower: of its netherrack, about this share falls away. */
	public static void crumble(final ServerLevel level, final BlockPos core, final float share) {
		RandomSource random = level.getRandom();
		for (int dy = FLOOR + 1; dy <= TOP; dy++) {
			for (int dx = -HALL; dx <= HALL; dx++) {
				for (int dz = -HALL; dz <= HALL; dz++) {
					if (!shell(dx, dy, dz) || random.nextFloat() >= share) {
						continue;
					}
					BlockPos at = core.offset(dx, dy, dz);
					if (level.getBlockState(at).is(Blocks.NETHERRACK)) {
						level.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
					}
				}
			}
		}
	}

	/** Whether this offset is inside the hall, where the fight is. */
	public static boolean inHall(final int dx, final int dy, final int dz) {
		return Math.abs(dx) < HALL && Math.abs(dz) < HALL && dy > FLOOR && dy < ROOF;
	}

	/** Whether this offset is part of the reactor's own frame. */
	public static boolean reactor(final int dx, final int dy, final int dz) {
		return Math.abs(dx) <= 1 && Math.abs(dz) <= 1 && Math.abs(dy) <= 1;
	}

	/** Whether the tower has netherrack at this offset. */
	public static boolean shell(final int dx, final int dy, final int dz) {
		int ring = Math.max(Math.abs(dx), Math.abs(dz));
		if (dy == FLOOR) {
			return ring <= HALL;
		}
		if (dy < ROOF) {
			return ring == HALL;
		}
		if (dy == ROOF) {
			return ring <= HALL;
		}
		for (int[] storey : STOREYS) {
			if (dy >= storey[0] && dy <= storey[1]) {
				return storey[2] <= 1 ? ring <= 1 : ring == storey[2];
			}
			if (dy == storey[1] + 1) {
				return ring <= storey[2];
			}
		}
		return dy == TOP && ring == 0;
	}

	private static void clear(final ServerLevel level, final BlockPos at) {
		BlockState state = level.getBlockState(at);
		if (state.isAir() || level.getBlockEntity(at) != null || state.getDestroySpeed(level, at) < 0.0F) {
			return;
		}
		level.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
	}

	private static void place(final ServerLevel level, final BlockPos at, final Block block) {
		if (level.getBlockState(at).canBeReplaced() && level.getBlockEntity(at) == null) {
			level.setBlock(at, block.defaultBlockState(), Block.UPDATE_CLIENTS);
		}
	}
}
