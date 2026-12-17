package life.shizune.mistinn.duel;

import java.util.List;
import life.shizune.mistinn.world.Builder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.phys.Vec3;

/**
 * 神火村: a village of iron workers in a hollow of the mountains, where a hunter waits between fights. Its furnace
 * has never gone out, and the mist does not settle where its light falls; the 歷戰 beasts the fire draws are
 * driven out to grounds of their own beyond the hills, and a hunter who comes by is asked to meet them head on.
 * The road comes in from the south through a cut in the rock, past the evening market and under the gate; the
 * street runs north between the tea shed and the store to the square with the drum and the hunt board; the hall
 * and the smithy stand to its west and east, and the furnace on the terrace behind. {@link VillageValley} raises
 * the hills, {@link VillageBustle} fills the place with what people leave about.
 */
public final class DuelVillage {
	/** The middle of the square's floor: everything is measured from this block. */
	public static final BlockPos ORIGIN = DuelGround.QUAY.offset(0, -1, -VillageValley.ARRIVAL);
	/** How far south of the square the gate stands, with the houses inside it. */
	static final int REACH_Z = 40;
	/** The terrace the furnace stands on: how high, and where it begins. */
	static final int TERRACE = 3;
	static final int TERRACE_Z = -12;
	/** Where a hunter comes back to from a fight: before the drum, facing it. */
	public static final Vec3 SQUARE = Vec3.atBottomCenterOf(ORIGIN.offset(0, 1, 2));
	/** Where the drum stands, for whoever sounds it. */
	public static final BlockPos DRUM = ORIGIN.offset(7, 2, -6);

	private DuelVillage() {
	}

	/** Whether a hunter standing here is still in the village: on its floor or the road in, and not up in the hills. */
	public static boolean holds(final Vec3 at) {
		return VillageValley.holds(at.x - ORIGIN.getX(), at.z - ORIGIN.getZ()) && at.y >= ORIGIN.getY() - 1.5;
	}

	/** Builds the whole village, as it always was. */
	public static void build(final ServerLevel level) {
		RandomSource random = RandomSource.create(0x4B414D49L);
		Builder b = new Builder(level, ORIGIN, random);
		long began = System.nanoTime();
		load(level);
		VillageValley.build(b, random);
		face(b);
		gate(b);
		street(b, random);
		teaShed(b);
		store(b);
		yards(b);
		square(b);
		hall(b);
		smithy(b);
		terrace(b);
		furnace(b);
		homes(b);
		VillageNooks.build(b);
		VillageBustle.build(b);
		life.shizune.mistinn.Mistinn.LOGGER.info("Built the fire's village in {} ms", (System.nanoTime() - began) / 1_000_000L);
	}

	/**
	 * Brings in every chunk the village and its hills stand on, row by row, before a block is set. Left to the building,
	 * each was fetched the moment a block first fell in it, out of order across the whole valley, and the village took
	 * twice as long to go up.
	 */
	private static void load(final ServerLevel level) {
		int west = (ORIGIN.getX() - VillageValley.REACH) >> 4;
		int east = (ORIGIN.getX() + VillageValley.REACH) >> 4;
		int north = (ORIGIN.getZ() - VillageValley.REACH) >> 4;
		int south = (ORIGIN.getZ() + VillageValley.REACH_SOUTH) >> 4;
		for (int cx = west; cx <= east; cx++) {
			for (int cz = north; cz <= south; cz++) {
				level.getChunk(cx, cz);
			}
		}
	}

	/** The terrace's face of cut stone, and the steps up the middle of it. */
	private static void face(final Builder b) {
		// the terrace's face is cut stone, with the steps up in the middle of it
		for (int x = -VillageValley.BASIN_X; x <= VillageValley.BASIN_X; x++) {
			// the stream goes over the edge by itself
			if (Math.abs(x - 40) > 2 && VillageValley.height(x, TERRACE_Z) == TERRACE && VillageValley.height(x, TERRACE_Z + 1) == 0) {
				for (int y = 1; y <= TERRACE; y++) {
					b.set(x, y, TERRACE_Z, y == TERRACE ? Blocks.POLISHED_ANDESITE : (x + y & 1) == 0 ? Blocks.STONE_BRICKS : Blocks.MOSSY_STONE_BRICKS);
				}
				if (Math.abs(x) > 4 && x % 3 == 0) {
					b.set(x, TERRACE + 1, TERRACE_Z, Blocks.COBBLED_DEEPSLATE_WALL);
				} else if (Math.abs(x) > 4) {
					b.set(x, TERRACE + 1, TERRACE_Z, Blocks.DARK_OAK_FENCE);
				}
			}
		}
		for (int x = -4; x <= 4; x++) {
			for (int step = 0; step < TERRACE; step++) {
				int z = TERRACE_Z + TERRACE - step;
				b.fill(x, 1, z, x, step, z, Blocks.STONE_BRICKS);
				b.stairs(x, step + 1, z, Blocks.STONE_BRICK_STAIRS, Direction.NORTH, false);
				b.clear(x, step + 2, z, x, step + 6, z);
			}
			b.clear(x, TERRACE + 1, TERRACE_Z, x, TERRACE + 6, TERRACE_Z);
		}
	}

	/** The gate where the road comes into the village: two posts, two beams and a strip of roof over them, with the bell that is rung for whoever is coming up it. */
	private static void gate(final Builder b) {
		int z = REACH_Z - 6;
		for (int side : new int[] {-4, 4}) {
			b.fill(side, 1, z, side, 6, z, Blocks.DARK_OAK_LOG);
			b.set(side, 0, z, Blocks.POLISHED_ANDESITE);
		}
		for (int x = -5; x <= 5; x++) {
			b.axis(x, 6, z, Blocks.STRIPPED_DARK_OAK_LOG, Direction.Axis.X);
			b.slab(x, 7, z - 1, Blocks.DEEPSLATE_TILE_SLAB, false);
			b.slab(x, 7, z + 1, Blocks.DEEPSLATE_TILE_SLAB, false);
			b.set(x, 7, z, Blocks.DEEPSLATE_TILES);
			if (Math.abs(x) <= 3) {
				b.axis(x, 5, z, Blocks.DARK_OAK_LOG, Direction.Axis.X);
			}
		}
		b.set(0, 4, z, Blocks.IRON_CHAIN);
		b.set(0, 3, z, Blocks.BELL.defaultBlockState().setValue(net.minecraft.world.level.block.BellBlock.ATTACHMENT,
			net.minecraft.world.level.block.state.properties.BellAttachType.CEILING));
		b.hanging(-2, 4, z, Blocks.LANTERN);
		b.hanging(2, 4, z, Blocks.LANTERN);
		b.sign(-4, 2, z + 1, Blocks.DARK_OAK_WALL_SIGN, Direction.SOUTH, words("gate", DyeColor.ORANGE, true));
	}

	private static void street(final Builder b, final RandomSource random) {
		// the valley lays a new floor over older saves: the old chain across the street and the lamp tops go
		b.clear(-3, 1, 20, 3, 5, 20);
		for (int x : new int[] {-3, 3}) {
			b.clear(x, 1, 24, x, 4, 24);
		}
		Block[] paving = {Blocks.STONE_BRICKS, Blocks.STONE_BRICKS, Blocks.COBBLESTONE, Blocks.ANDESITE, Blocks.CRACKED_STONE_BRICKS};
		for (int z = 9; z <= REACH_Z - 4; z++) {
			for (int x = -2; x <= 2; x++) {
				b.set(x, 0, z, Math.abs(x) == 2 ? Blocks.POLISHED_ANDESITE : paving[random.nextInt(paving.length)]);
			}
			if (z == 10 || z == 31) {
				VillageKit.lamp(b, -3, 1, z);
				VillageKit.lamp(b, 3, 1, z);
			}
		}
		VillageKit.pine(b, -5, 1, REACH_Z - 9, 7);
		VillageKit.pine(b, 16, 1, 22, 8);
		VillageKit.pine(b, -20, 1, 8, 9);
		// the village's own trees, in the leaf they keep all year this near the fire
		VillageKit.poplar(b, -16, 1, 12, 6, Blocks.ORANGE_POPLAR_LEAVES);
		VillageKit.poplar(b, 12, 1, 9, 7, Blocks.RED_POPLAR_LEAVES);
		VillageKit.poplar(b, 13, 1, 42, 5, Blocks.YELLOW_POPLAR_LEAVES);
		VillageKit.poplar(b, -14, 1, 42, 6, Blocks.ORANGE_POPLAR_LEAVES);
		VillageKit.poplar(b, -12, 1, -10, 6, Blocks.RED_POPLAR_LEAVES);
		VillageKit.poplar(b, 29, 1, 2, 6, Blocks.ORANGE_POPLAR_LEAVES);
		VillageKit.poplar(b, -14, DuelVillage.TERRACE + 1, -15, 7, Blocks.YELLOW_POPLAR_LEAVES);
		VillageKit.poplar(b, 14, DuelVillage.TERRACE + 1, -15, 7, Blocks.ORANGE_POPLAR_LEAVES);
	}

	/** Leave a five-block serving window, with solid jambs for the signs and a clear walk up to the sill. */
	private static void shopFront(final Builder b, final int side, final Block counter) {
		for (int z = 18; z <= 24; z++) {
			if (z == 18 || z == 24) {
				b.fill(side * 6, 1, z, side * 6, 3, z, Blocks.STRIPPED_SPRUCE_LOG);
			} else {
				b.set(side * 6, 1, z, counter);
			}
			for (int x = 3; x <= 5; x++) {
				b.clear(side * x, 1, z, side * x, 3, z);
				b.set(side * x, 0, z, x == 5 ? Blocks.SPRUCE_PLANKS : Blocks.ANDESITE);
			}
		}
	}

	/** The tea shed, west of the street and open to it: a counter, a pot on the fire, benches under a paper shade. */
	private static void teaShed(final Builder b) {
		VillageKit.frame(b, -13, 17, -6, 25, 0, 4, Blocks.SPRUCE_PLANKS, "E");
		VillageKit.roof(b, -13, 17, -6, 25, 4, false);
		shopFront(b, -1, Blocks.SPRUCE_PLANKS);
		for (int z : new int[] {19, 21, 23}) {
			VillageKit.beam(b, -12, -7, 4, z);
		}
		VillageKit.fire(b, -11, 1, 21, false);
		b.set(-11, 2, 21, Blocks.IRON_CHAIN);
		b.set(-11, 3, 21, Blocks.IRON_CHAIN);
		b.set(-12, 1, 19, Blocks.BARREL);
		b.set(-12, 2, 19, Blocks.BARREL);
		b.set(-12, 1, 23, Blocks.SMOKER);
		b.set(-10, 1, 24, Blocks.COMPOSTER);
		b.hanging(-8, 3, 19, Blocks.LANTERN);
		b.hanging(-8, 3, 23, Blocks.LANTERN);
		// the benches out in front, and the shade over them
		for (int z : new int[] {18, 23}) {
			b.stairs(-4, 1, z, Blocks.SPRUCE_STAIRS, Direction.WEST, false);
			b.stairs(-4, 1, z + 1, Blocks.SPRUCE_STAIRS, Direction.WEST, false);
		}
		b.fill(-4, 1, 25, -4, 3, 25, Blocks.DARK_OAK_FENCE);
		for (int x = -5; x <= -3; x++) {
			for (int z = 24; z <= 26; z++) {
				b.set(x, 4, z, Blocks.SPRUCE_PLANKS);
				b.set(x, 5, z, Blocks.CARPET.orange());
			}
		}
		b.sign(-5, 3, 18, Blocks.SPRUCE_WALL_SIGN, Direction.EAST, words("tea", DyeColor.BLACK, false));
	}

	/** The store, east of the street: a counter at the front, and behind it everything a hunter far away might be sent. */
	private static void store(final Builder b) {
		VillageKit.frame(b, 6, 17, 14, 25, 0, 4, Blocks.SPRUCE_PLANKS, "W");
		VillageKit.roof(b, 6, 17, 14, 25, 4, false);
		shopFront(b, 1, Blocks.DARK_OAK_PLANKS);
		VillageKit.beam(b, 7, 13, 4, 21);
		for (int z = 18; z <= 24; z++) {
			b.set(13, 1, z, (z & 1) == 0 ? Blocks.BARREL : Blocks.CHEST);
			b.set(13, 2, z, Blocks.BOOKSHELF);
			b.set(13, 3, z, (z & 1) == 0 ? Blocks.DECORATED_POT : Blocks.BARREL);
		}
		b.set(8, 1, 18, Blocks.LOOM);
		b.set(9, 1, 18, Blocks.CARTOGRAPHY_TABLE);
		b.set(10, 1, 24, Blocks.BARREL);
		b.set(11, 1, 24, Blocks.BARREL);
		b.set(10, 2, 24, Blocks.BARREL);
		b.hanging(9, 3, 21, Blocks.LANTERN);
		// what the porter carries next, stacked outside
		b.set(5, 1, 27, Blocks.BARREL);
		b.set(5, 2, 27, Blocks.BARREL);
		b.set(6, 1, 27, Blocks.HAY_BLOCK);
		b.sign(5, 3, 18, Blocks.SPRUCE_WALL_SIGN, Direction.WEST, words("store", DyeColor.BLACK, false));
		// the village does not deal in salt, and says so
		b.sign(5, 2, 24, Blocks.SPRUCE_WALL_SIGN, Direction.WEST, words("no_salt", DyeColor.RED, false));
	}

	/** The fish racks and the dye yard, either side of the gate. */
	private static void yards(final Builder b) {
		for (int x = -14; x <= -8; x += 2) {
			b.fill(x, 1, 30, x, 2, 30, Blocks.SPRUCE_FENCE);
			b.fill(x, 1, 33, x, 2, 33, Blocks.SPRUCE_FENCE);
		}
		for (int x = -14; x <= -8; x++) {
			b.set(x, 3, 30, Blocks.SPRUCE_FENCE);
			b.set(x, 3, 33, Blocks.SPRUCE_FENCE);
		}
		b.set(-15, 1, 31, Blocks.BARREL);
		b.set(-15, 1, 32, Blocks.COMPOSTER);
		for (int i = 0; i < 3; i++) {
			b.set(9 + i * 2, 1, 31, Blocks.CAULDRON);
			b.fill(9 + i * 2, 1, 33, 9 + i * 2, 3, 33, Blocks.SPRUCE_FENCE);
		}
		Block[] cloth = {Blocks.WOOL.blue(), Blocks.WOOL.lightBlue(), Blocks.WOOL.blue(), Blocks.WOOL.cyan(), Blocks.WOOL.blue()};
		for (int x = 9; x <= 13; x++) {
			b.set(x, 4, 33, Blocks.SPRUCE_FENCE);
			b.set(x, 3, 34, cloth[x - 9].defaultBlockState());
			b.set(x, 2, 34, cloth[(x - 8) % cloth.length].defaultBlockState());
		}
		VillageKit.beam(b, 9, 13, 4, 34);
	}

	/** The square: rings of stone, the drum on its stand to the east and the hunt board to the west, a fire at each corner. */
	private static void square(final Builder b) {
		for (int x = -10; x <= 10; x++) {
			for (int z = -9; z <= 9; z++) {
				double r = Math.sqrt(x * x + z * z);
				if (r <= 10.2) {
					b.set(x, 0, z, r > 9.2 ? Blocks.POLISHED_DEEPSLATE : Math.abs(r - 6.0) < 0.6 ? Blocks.POLISHED_DEEPSLATE : r < 1.6 ? Blocks.CUT_COPPER.waxed().unaffected()
						: (x + z & 1) == 0 ? Blocks.POLISHED_ANDESITE : Blocks.SMOOTH_STONE);
					b.clear(x, 1, z, x, 12, z);
				}
			}
		}
		for (int[] corner : new int[][] {{-7, 7}, {7, 7}, {-9, -1}, {9, -1}}) {
			VillageKit.brazier(b, corner[0], 1, corner[1]);
		}
		// the drum: a hide stretched over a hoop of dark wood, on a stand a man can swing at
		b.fill(5, 1, -7, 9, 1, -5, Blocks.DARK_OAK_PLANKS);
		b.stairs(7, 1, -4, Blocks.DARK_OAK_STAIRS, Direction.NORTH, false);
		for (int x = 6; x <= 8; x++) {
			for (int y = 2; y <= 4; y++) {
				boolean hide = x == 7 && y == 3;
				b.set(x, y, -7, hide ? Blocks.MUSHROOM_STEM.defaultBlockState() : Blocks.STRIPPED_DARK_OAK_WOOD.defaultBlockState());
			}
		}
		b.set(7, 3, -6, Blocks.BIRCH_TRAPDOOR.defaultBlockState()
			.setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH)
			.setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.OPEN, true));
		b.fill(5, 2, -7, 5, 5, -7, Blocks.DARK_OAK_FENCE);
		b.fill(9, 2, -7, 9, 5, -7, Blocks.DARK_OAK_FENCE);
		for (int x = 5; x <= 9; x++) {
			b.slab(x, 6, -7, Blocks.DEEPSLATE_TILE_SLAB, false);
			b.slab(x, 6, -6, Blocks.DEEPSLATE_TILE_SLAB, false);
		}
		b.hanging(5, 5, -6, Blocks.LANTERN);
		b.hanging(9, 5, -6, Blocks.LANTERN);
		// the hunt board: every beast the fire has drawn, written up for whoever will meet it
		for (int x = -9; x <= -5; x++) {
			for (int y = 2; y <= 4; y++) {
				b.set(x, y, -7, Blocks.SPRUCE_PLANKS);
			}
			b.slab(x, 5, -7, Blocks.DEEPSLATE_TILE_SLAB, false);
			b.slab(x, 5, -6, Blocks.DEEPSLATE_TILE_SLAB, false);
		}
		b.fill(-9, 1, -7, -9, 1, -7, Blocks.DARK_OAK_LOG);
		b.fill(-5, 1, -7, -5, 1, -7, Blocks.DARK_OAK_LOG);
		b.sign(-8, 3, -6, Blocks.SPRUCE_WALL_SIGN, Direction.SOUTH, words("board_a", DyeColor.BLACK, false));
		b.sign(-7, 3, -6, Blocks.SPRUCE_WALL_SIGN, Direction.SOUTH, words("board_b", DyeColor.BLACK, false));
		b.sign(-6, 3, -6, Blocks.SPRUCE_WALL_SIGN, Direction.SOUTH, words("board_c", DyeColor.RED, false));
		b.set(-7, 4, -6, Blocks.LANTERN.defaultBlockState().setValue(net.minecraft.world.level.block.LanternBlock.HANGING, true));
		b.set(-4, 1, -6, Blocks.LECTERN);
	}

	/** The hall, west of the square and open to it: the long table, the hearth, and the counter where the fire's trials are asked for. */
	private static void hall(final Builder b) {
		VillageKit.frame(b, -27, -8, -13, 6, 0, 5, Blocks.DARK_OAK_PLANKS, "E");
		VillageKit.roof(b, -27, -8, -13, 6, 5, false);
		for (int z : new int[] {-5, 3}) {
			b.fill(-13, 1, z, -13, 4, z, Blocks.DARK_OAK_LOG);
		}
		for (int z : new int[] {-2, 3}) {
			VillageKit.beam(b, -26, -14, 5, z);
		}
		for (int z = -2; z <= 2; z++) {
			b.set(-20, 1, z, Blocks.DARK_OAK_FENCE);
			b.set(-20, 2, z, Blocks.DARK_OAK_PRESSURE_PLATE);
			if ((z & 1) == 0) {
				b.stairs(-21, 1, z, Blocks.SPRUCE_STAIRS, Direction.EAST, false);
				b.stairs(-19, 1, z, Blocks.SPRUCE_STAIRS, Direction.WEST, false);
			}
		}
		// the counter along the north wall, and the ledgers behind it
		for (int x = -25; x <= -16; x++) {
			b.set(x, 1, -5, Blocks.DARK_OAK_PLANKS);
			b.set(x, 1, -7, Blocks.BOOKSHELF);
			b.set(x, 2, -7, (x & 1) == 0 ? Blocks.BOOKSHELF : Blocks.CHISELED_BOOKSHELF);
			b.set(x, 3, -7, Blocks.BOOKSHELF);
		}
		b.set(-17, 2, -5, Blocks.LECTERN);
		// the hearth in the south-west corner
		b.fill(-26, 1, 3, -24, 1, 5, Blocks.STONE_BRICKS);
		VillageKit.fire(b, -25, 2, 4, false);
		b.set(-26, 2, 5, Blocks.STONE_BRICK_WALL);
		b.set(-24, 2, 5, Blocks.STONE_BRICK_WALL);
		for (int[] lamp : new int[][] {{-23, -2}, {-17, -2}, {-23, 3}, {-17, 3}}) {
			b.hanging(lamp[0], 4, lamp[1], Blocks.LANTERN);
		}
		// banners of the village's indigo along the open side
		for (int z = -6; z <= 4; z += 5) {
			b.set(-13, 4, z, Blocks.WOOL.blue());
			b.set(-13, 3, z, Blocks.WOOL.orange());
		}
		b.sign(-12, 3, -8, Blocks.DARK_OAK_WALL_SIGN, Direction.EAST, words("hall", DyeColor.ORANGE, true));
	}

	/** The smithy, east of the square: an open shed with the anvils at the front and the forge fire at the back. */
	private static void smithy(final Builder b) {
		VillageKit.frame(b, 13, -8, 25, 4, 0, 5, Blocks.POLISHED_ANDESITE, "WS");
		VillageKit.roof(b, 13, -8, 25, 4, 5, false);
		b.fill(13, 1, -5, 13, 4, -5, Blocks.DARK_OAK_LOG);
		b.fill(21, 1, 4, 21, 4, 4, Blocks.DARK_OAK_LOG);
		VillageKit.beam(b, 14, 24, 5, -2);
		VillageKit.beam(b, 14, 24, 5, 1);
		b.fill(21, 1, -7, 23, 1, -5, Blocks.BRICKS);
		VillageKit.fire(b, 22, 2, -6, true);
		b.set(22, 1, -6, Blocks.BRICKS);
		b.set(21, 2, -7, Blocks.BRICK_WALL);
		b.set(23, 2, -7, Blocks.BRICK_WALL);
		b.set(16, 1, -3, Blocks.ANVIL);
		b.set(19, 1, 0, Blocks.ANVIL);
		b.set(24, 1, -2, Blocks.BLAST_FURNACE);
		b.set(24, 1, -1, Blocks.BLAST_FURNACE);
		b.set(24, 1, 1, Blocks.SMITHING_TABLE);
		b.set(24, 1, 2, Blocks.GRINDSTONE);
		b.set(18, 1, -7, Blocks.WATER_CAULDRON.defaultBlockState().setValue(net.minecraft.world.level.block.LayeredCauldronBlock.LEVEL, 3));
		b.set(15, 1, -7, Blocks.IRON_BLOCK);
		b.set(16, 1, -7, Blocks.RAW_IRON_BLOCK);
		b.set(16, 2, -7, Blocks.IRON_BARS);
		b.set(24, 1, -4, Blocks.COAL_BLOCK);
		b.set(24, 2, -4, Blocks.COAL_BLOCK);
		b.hanging(17, 4, -2, Blocks.LANTERN);
		b.hanging(21, 4, 1, Blocks.LANTERN);
		b.sign(12, 3, -8, Blocks.DARK_OAK_WALL_SIGN, Direction.WEST, words("smithy", DyeColor.ORANGE, true));
	}

	/** What stands on the terrace beside the furnace: the watch tower, the charcoal, and the pines. */
	private static void terrace(final Builder b) {
		int y = TERRACE;
		for (int x = -4; x <= 4; x++) {
			for (int z = -15; z <= -13; z++) {
				b.set(x, y, z, (x + z & 1) == 0 ? Blocks.POLISHED_ANDESITE : Blocks.STONE_BRICKS);
			}
		}
		VillageKit.brazier(b, -5, y + 1, -13);
		VillageKit.brazier(b, 5, y + 1, -13);
		// the watch tower on the north-east corner
		for (int h = 1; h <= 9; h++) {
			for (int[] leg : new int[][] {{22, -27}, {25, -27}, {22, -24}, {25, -24}}) {
				b.set(leg[0], y + h, leg[1], Blocks.SPRUCE_LOG);
			}
			b.set(23, y + h, -25, Blocks.SPRUCE_LOG);
			b.facing(23, y + h, -24, Blocks.LADDER, Direction.SOUTH);
		}
		b.fill(21, y + 9, -28, 26, y + 9, -23, Blocks.SPRUCE_PLANKS);
		b.set(23, y + 9, -24, Blocks.AIR);
		for (int x = 21; x <= 26; x++) {
			b.set(x, y + 10, -28, Blocks.SPRUCE_FENCE);
			b.set(x, y + 10, -23, x == 23 ? Blocks.AIR : Blocks.SPRUCE_FENCE);
		}
		for (int z = -27; z <= -24; z++) {
			b.set(21, y + 10, z, Blocks.SPRUCE_FENCE);
			b.set(26, y + 10, z, Blocks.SPRUCE_FENCE);
		}
		VillageKit.roof(b, 21, -28, 26, -23, y + 13, true);
		for (int[] leg : new int[][] {{21, -28}, {26, -28}, {21, -23}, {26, -23}}) {
			b.fill(leg[0], y + 11, leg[1], leg[0], y + 12, leg[1], Blocks.SPRUCE_FENCE);
		}
		VillageKit.beam(b, 22, 25, y + 13, -26);
		b.hanging(23, y + 12, -26, Blocks.LANTERN);
		// charcoal under a lean-to on the west side
		for (int x = -22; x <= -17; x++) {
			for (int z = -22; z <= -19; z++) {
				b.set(x, y + 1, z, Blocks.COAL_BLOCK);
				if (x > -22 && x < -17 && z > -22) {
					b.set(x, y + 2, z, Blocks.COAL_BLOCK);
				}
			}
			b.slab(x, y + 4, -23, Blocks.SPRUCE_SLAB, false);
			b.slab(x, y + 4, -22, Blocks.SPRUCE_SLAB, false);
			b.slab(x, y + 3, -20, Blocks.SPRUCE_SLAB, true);
			b.slab(x, y + 3, -21, Blocks.SPRUCE_SLAB, true);
		}
		b.fill(-23, y + 1, -23, -23, y + 3, -23, Blocks.SPRUCE_FENCE);
		b.fill(-16, y + 1, -23, -16, y + 3, -23, Blocks.SPRUCE_FENCE);
		VillageKit.pine(b, -27, y + 1, -16, 10);
		VillageKit.pine(b, 16, y + 1, -30, 9);
		VillageKit.pine(b, 28, y + 1, -15, 7);
	}

	/**
	 * The furnace hall: tall stone below and timber above, open to the south so that the whole village sees the fire.
	 * In its middle the furnace itself, a box of clay with the glow showing at its mouth and smoke going up through
	 * the roof; the bellows are trodden either side of it.
	 */
	private static void furnace(final Builder b) {
		int y = TERRACE;
		int x0 = -10;
		int x1 = 10;
		int z0 = -33;
		int z1 = -18;
		b.fill(x0, y, z0, x1, y, z1, Blocks.POLISHED_DEEPSLATE);
		b.clear(x0, y + 1, z0, x1, y + 18, z1);
		for (int x = x0; x <= x1; x++) {
			for (int z = z0; z <= z1; z++) {
				boolean wall = x == x0 || x == x1 || z == z0 || z == z1;
				if (!wall) {
					continue;
				}
				boolean mouth = z == z1 && Math.abs(x) <= 4;
				boolean post = (x == x0 || x == x1) && (z - z0) % 5 == 0 || (z == z0 || z == z1) && (x - x0) % 5 == 0;
				for (int h = 1; h <= 9; h++) {
					if (mouth && h <= 6) {
						continue;
					}
					Block block = h <= 3 ? ((x + z + h & 3) == 0 ? Blocks.CRACKED_DEEPSLATE_BRICKS : Blocks.DEEPSLATE_BRICKS)
						: post || h == 9 ? Blocks.DARK_OAK_LOG : h == 6 && !mouth && (x + z & 1) == 0 ? Blocks.SPRUCE_TRAPDOOR : Blocks.CALCITE;
					if (block == Blocks.SPRUCE_TRAPDOOR) {
						// slits under the eaves let the heat out
						b.set(x, y + h, z, Blocks.IRON_BARS);
					} else if (h == 9) {
						b.axis(x, y + h, z, Blocks.DARK_OAK_LOG, x == x0 || x == x1 ? Direction.Axis.Z : Direction.Axis.X);
					} else {
						b.set(x, y + h, z, block);
					}
				}
			}
		}
		// the mouth's frame, in the village's orange
		b.fill(-5, y + 1, z1, -5, y + 7, z1, Blocks.STRIPPED_DARK_OAK_LOG);
		b.fill(5, y + 1, z1, 5, y + 7, z1, Blocks.STRIPPED_DARK_OAK_LOG);
		for (int x = -5; x <= 5; x++) {
			b.axis(x, y + 7, z1, Blocks.STRIPPED_DARK_OAK_LOG, Direction.Axis.X);
			b.set(x, y + 6, z1 + 1, (x & 1) == 0 ? Blocks.WOOL.orange() : Blocks.WOOL.blue());
		}
		VillageKit.roof(b, x0, z0, x1, z1, y + 10, true);
		// the roof stands open along the ridge, under a small roof of its own, and the smoke goes up through it
		for (int x = -3; x <= 3; x++) {
			for (int h = 10; h <= 22; h++) {
				b.set(x, y + h, -26, Blocks.AIR);
				b.set(x, y + h, -25, Blocks.AIR);
			}
		}
		for (int[] leg : new int[][] {{-4, -28}, {4, -28}, {-4, -23}, {4, -23}}) {
			b.fill(leg[0], y + 17, leg[1], leg[0], y + 20, leg[1], Blocks.DARK_OAK_FENCE);
		}
		VillageKit.roof(b, -4, -28, 4, -23, y + 21, true);
		// the furnace: clay, the glow at its mouth, three fires on top
		for (int x = -3; x <= 3; x++) {
			for (int z = -27; z <= -24; z++) {
				for (int h = 1; h <= 3; h++) {
					boolean face = z == -24 && Math.abs(x) <= 2 && h <= 2;
					b.set(x, y + h, z, face ? Blocks.STAINED_GLASS.orange() : (x + z + h) % 3 == 0 ? Blocks.PACKED_MUD : Blocks.MUD_BRICKS);
				}
			}
			if (Math.abs(x) <= 2) {
				b.set(x, y + 1, -25, Blocks.SHROOMLIGHT);
				b.set(x, y + 2, -25, Blocks.SHROOMLIGHT);
			}
		}
		for (int x = -2; x <= 2; x += 2) {
			b.set(x, y + 3, -26, Blocks.HAY_BLOCK);
			VillageKit.fire(b, x, y + 4, -26, false);
			b.set(x, y + 4, -26, Blocks.CAMPFIRE.defaultBlockState().setValue(net.minecraft.world.level.block.CampfireBlock.SIGNAL_FIRE, true));
		}
		b.fill(-2, y + 1, -23, 2, y + 1, -23, Blocks.IRON_BARS);
		VillageKit.beam(b, x0 + 1, x1 - 1, y + 9, -22);
		// the bellows: a treading board either side, and the pipe into the clay
		for (int side : new int[] {-1, 1}) {
			int x = side * 6;
			b.fill(x - 1, y + 1, -27, x + 1, y + 1, -24, Blocks.SPRUCE_PLANKS);
			b.slab(x, y + 2, -26, Blocks.SPRUCE_SLAB, false);
			b.slab(x, y + 2, -25, Blocks.DARK_OAK_SLAB, false);
			b.axis(side * 4, y + 1, -26, Blocks.STRIPPED_SPRUCE_LOG, Direction.Axis.X);
			b.fill(x, y + 3, -28, x, y + 5, -28, Blocks.DARK_OAK_FENCE);
			b.set(side * 8, y + 8, -22, Blocks.IRON_CHAIN);
			b.hanging(side * 8, y + 7, -22, Blocks.LANTERN);
		}
		// iron cooling in sand by the door, and what was not good enough
		b.fill(7, y + 1, -21, 8, y + 1, -20, Blocks.SAND);
		b.set(7, y + 2, -21, Blocks.IRON_BLOCK);
		b.set(-8, y + 1, -20, Blocks.RAW_IRON_BLOCK);
		b.set(-7, y + 1, -20, Blocks.RAW_IRON_BLOCK);
		b.set(-8, y + 2, -20, Blocks.RAW_IRON_BLOCK);
		b.sign(-6, y + 3, z1 + 1, Blocks.DARK_OAK_WALL_SIGN, Direction.SOUTH, words("furnace", DyeColor.ORANGE, true));
	}

	/** Where people live: three small houses along the west shore and one behind the store. */
	private static void homes(final Builder b) {
		int[][] plots = {{-30, 12, -23, 18}, {-28, 22, -21, 28}, {19, 22, 26, 28}, {-31, -20, -25, -14}};
		for (int[] plot : plots) {
			int y = plot[1] <= TERRACE_Z ? TERRACE : 0;
			VillageKit.frame(b, plot[0], plot[1], plot[2], plot[3], y, 4, Blocks.SPRUCE_PLANKS, "");
			VillageKit.roof(b, plot[0], plot[1], plot[2], plot[3], y + 4, true);
			int mid = (plot[0] + plot[2]) / 2;
			boolean west = plot[0] < 0;
			int door = west ? plot[2] : plot[0];
			int dz = (plot[1] + plot[3]) / 2;
			b.door(door, y + 1, dz, Blocks.SPRUCE_DOOR, west ? Direction.EAST : Direction.WEST, false);
			b.set(mid, y + 2, plot[1], Blocks.GLASS_PANE);
			b.set(mid, y + 2, plot[3], Blocks.GLASS_PANE);
			VillageKit.beam(b, plot[0] + 1, plot[2] - 1, y + 4, dz);
			b.hanging(mid, y + 3, dz, Blocks.LANTERN);
			b.bed(mid, y + 1, plot[1] + 1, Blocks.BED.blue(), Direction.NORTH);
			b.set(west ? plot[0] + 1 : plot[2] - 1, y + 1, plot[3] - 1, Blocks.BARREL);
			b.set(door + (west ? 1 : -1), y + 2, dz - 1, Blocks.LANTERN.defaultBlockState());
			b.set(door + (west ? 1 : -1), y + 1, dz - 1, Blocks.COBBLED_DEEPSLATE_WALL);
		}
	}

	/** What a sign says: its four lines are told in the reader's own language. */
	static SignText words(final String id, final DyeColor colour, final boolean glowing) {
		List<Component> lines = List.of(Component.translatable("village.mistinn.sign." + id + ".0"), Component.translatable("village.mistinn.sign." + id + ".1"),
			Component.translatable("village.mistinn.sign." + id + ".2"), Component.translatable("village.mistinn.sign." + id + ".3"));
		return new SignText(lines, lines, colour, glowing);
	}
}
