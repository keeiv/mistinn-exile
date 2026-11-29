package life.shizune.mistinn.udasru;

import life.shizune.mistinn.registry.MistinnBlocks;
import life.shizune.mistinn.registry.MistinnEntities;
import life.shizune.mistinn.station.StaffRole;
import life.shizune.mistinn.world.Builder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BellAttachType;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;

/**
 * How Udasru builds: pale limestone and indigo tiles, white plaster between dark beams, bronze where a bell hangs. Each
 * method raises one thing with its origin on the ground at its middle (y 0 is the ground block, y 1 the first air), and
 * returns, where it matters, the place of its bell.
 */
public final class UdasruBuild {
	private static final Block STONE = MistinnBlocks.UDASRU_STONE_BRICKS;
	private static final Block STONE_STAIRS = MistinnBlocks.UDASRU_STONE_BRICK_STAIRS;
	private static final Block STONE_SLAB = MistinnBlocks.UDASRU_STONE_BRICK_SLAB;
	private static final Block STONE_WALL = MistinnBlocks.UDASRU_STONE_BRICK_WALL;
	private static final Block TILES = MistinnBlocks.UDASRU_ROOF_TILES;
	private static final Block TILE_STAIRS = MistinnBlocks.UDASRU_ROOF_TILE_STAIRS;
	private static final Block TILE_SLAB = MistinnBlocks.UDASRU_ROOF_TILE_SLAB;
	private static final Block PLASTER = MistinnBlocks.UDASRU_PLASTER;
	private static final Block TIMBER = MistinnBlocks.UDASRU_TIMBER;
	private static final Block BRONZE = MistinnBlocks.BELL_BRONZE;

	/** How a town builds its houses: walls, the frame, the floor and the roof. */
	public record Style(Block wall, Block frame, Block floor, Block roof, Block roofStairs, Block roofSlab, Block door, Block ground) {
		public static final Style CAPITAL = new Style(PLASTER, TIMBER, Blocks.SPRUCE_PLANKS, TILES, TILE_STAIRS, TILE_SLAB, Blocks.DARK_OAK_DOOR, STONE);
		public static final Style SALT = new Style(PLASTER, Blocks.STRIPPED_BIRCH_LOG, Blocks.BIRCH_PLANKS, Blocks.SMOOTH_SANDSTONE,
			Blocks.SMOOTH_SANDSTONE_STAIRS, Blocks.SMOOTH_SANDSTONE_SLAB, Blocks.BIRCH_DOOR, MistinnBlocks.SALT_CRUST);
		public static final Style PORT = new Style(Blocks.SPRUCE_PLANKS, Blocks.STRIPPED_SPRUCE_LOG, Blocks.SPRUCE_PLANKS, TILES, TILE_STAIRS, TILE_SLAB,
			Blocks.SPRUCE_DOOR, Blocks.GRAVEL);
		public static final Style WOODS = new Style(MistinnBlocks.MIST_PINE_PLANKS, MistinnBlocks.MIST_PINE_LOG, MistinnBlocks.MIST_PINE_PLANKS,
			Blocks.MOSSY_COBBLESTONE, Blocks.MOSSY_COBBLESTONE_STAIRS, Blocks.MOSSY_COBBLESTONE_SLAB, MistinnBlocks.MIST_PINE_DOOR, Blocks.COARSE_DIRT);
		public static final Style FROST = new Style(STONE, Blocks.SPRUCE_LOG, Blocks.SPRUCE_PLANKS, Blocks.DEEPSLATE_TILES, Blocks.DEEPSLATE_TILE_STAIRS,
			Blocks.DEEPSLATE_TILE_SLAB, Blocks.SPRUCE_DOOR, Blocks.PACKED_ICE);
		public static final Style FORGE = new Style(Blocks.BRICKS, Blocks.DARK_OAK_LOG, Blocks.DARK_OAK_PLANKS, Blocks.CUT_COPPER.waxed().weathered(),
			Blocks.CUT_COPPER_STAIRS.waxed().weathered(), Blocks.CUT_COPPER_SLAB.waxed().weathered(), Blocks.IRON_DOOR, MistinnBlocks.RUST_SOIL);
	}

	private UdasruBuild() {
	}

	// ── Bell towers ───────────────────────────────────────────────

	/** How tall a bell tower's shaft stands. */
	public static final int SHAFT = 26;

	/**
	 * A way in from the land: a path three wide running south from {@code from} at the building's own level, then a stair a
	 * block a step up or down to wherever the ground lies (cut through a rise if need be), so a door on a slope or a shrine
	 * on a crag can be walked to. Stops where it meets the ground, at most forty blocks out.
	 */
	public static void approach(final Builder b, final int from) {
		int floor = b.at(0, 0, 0).getY();
		int level = 0;
		int last = 0;
		for (int k = from; k <= from + 40; k++) {
			BlockPos column = b.at(0, 0, k);
			int ground = b.level().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column.getX(), column.getZ()) - 1 - floor;
			if (k >= from + 3) {
				if (ground == level) {
					break;
				}
				level += Integer.signum(ground - level);
			}
			for (int x = -1; x <= 1; x++) {
				b.footing(x, level, k, STONE, 40);
				if (level != last) {
					b.stairs(x, level, k, STONE_STAIRS, level > last ? Direction.SOUTH : Direction.NORTH, false);
				} else {
					b.set(x, level, k, STONE);
				}
				b.clear(x, level + 1, k, x, level + 3, k);
			}
			last = level;
		}
	}

	/**
	 * A bell tower: a square shaft of limestone banded with bronze every seven courses, its corners picked out in andesite,
	 * on a stepped skirt; tall glazed windows with stone sills, a ladder up its north wall with a lantern on a ledge at each
	 * band, an open belfry of timber arches under a tiled pyramid with the bell hanging from its beam, and its keeper at the
	 * door. Returns the bell.
	 */
	public static BlockPos tower(final Builder b) {
		b.clear(-5, 1, -5, 5, SHAFT + 16, 6);
		for (int x = -4; x <= 4; x++) {
			for (int z = -4; z <= 4; z++) {
				b.footing(x, z, STONE, 24);
				b.set(x, 0, z, STONE);
			}
		}
		// a stepped skirt round the foot, open at the door
		for (int i = -5; i <= 5; i++) {
			skirt(b, i, -5, Direction.SOUTH);
			skirt(b, i, 5, Direction.NORTH);
			skirt(b, -5, i, Direction.EAST);
			skirt(b, 5, i, Direction.WEST);
		}
		for (int y = 1; y <= SHAFT; y++) {
			for (int i = -4; i <= 4; i++) {
				shaft(b, i, y, -4);
				shaft(b, i, y, 4);
				shaft(b, -4, y, i);
				shaft(b, 4, y, i);
			}
			b.facing(0, y, -3, Blocks.LADDER, Direction.SOUTH);
		}
		// tall windows between the bronze bands, glazed, each on a stone sill (the door's hood stands in for the lowest)
		for (int y0 = 3; y0 <= 24; y0 += 7) {
			for (int y = y0; y <= y0 + 1; y++) {
				b.set(0, y, 4, Blocks.GLASS_PANE);
				b.set(4, y, 0, Blocks.GLASS_PANE);
				b.set(-4, y, 0, Blocks.GLASS_PANE);
				b.set(-2, y, -4, Blocks.GLASS_PANE);
				b.set(2, y, -4, Blocks.GLASS_PANE);
			}
			if (y0 > 3) {
				b.stairs(0, y0 - 1, 5, STONE_STAIRS, Direction.NORTH, true);
			}
			b.stairs(5, y0 - 1, 0, STONE_STAIRS, Direction.WEST, true);
			b.stairs(-5, y0 - 1, 0, STONE_STAIRS, Direction.EAST, true);
			b.stairs(-2, y0 - 1, -5, STONE_STAIRS, Direction.SOUTH, true);
			b.stairs(2, y0 - 1, -5, STONE_STAIRS, Direction.SOUTH, true);
		}
		// the door under a tiled hood, a lantern on a post either side
		b.set(0, 3, 4, STONE);
		b.door(0, 1, 4, Blocks.DARK_OAK_DOOR, Direction.NORTH, false);
		for (int x = -1; x <= 1; x++) {
			b.slab(x, 4, 5, TILE_SLAB, false);
		}
		b.stairs(0, 0, 5, STONE_STAIRS, Direction.NORTH, false);
		for (int x = -2; x <= 2; x += 4) {
			b.footing(x, 1, 6, STONE, 24);
			b.set(x, 1, 6, STONE_WALL);
			b.set(x, 2, 6, Blocks.LANTERN);
		}
		approach(b, 6);
		// inside: a lantern on a ledge at each band
		for (int y = 6; y <= 20; y += 7) {
			b.slab(3, y, 3, STONE_SLAB, true);
			b.set(3, y + 1, 3, Blocks.LANTERN);
			b.slab(-3, y, 3, STONE_SLAB, true);
			b.set(-3, y + 1, 3, Blocks.LANTERN);
		}

		// the belfry floor, open round the ladder's hole
		int deck = SHAFT + 1;
		b.fill(-4, deck, -4, 4, deck, 4, STONE);
		b.set(0, deck, -3, Blocks.AIR);
		b.facing(0, deck, -3, Blocks.LADDER, Direction.SOUTH);
		for (int[] c : new int[][] {{-4, -4}, {4, -4}, {-4, 4}, {4, 4}}) {
			for (int y = deck + 1; y <= deck + 6; y++) {
				b.axis(c[0], y, c[1], TIMBER, Direction.Axis.Y);
			}
		}
		for (int i = -3; i <= 3; i++) {
			b.set(i, deck + 1, -4, STONE_WALL);
			b.set(i, deck + 1, 4, STONE_WALL);
			b.set(-4, deck + 1, i, STONE_WALL);
			b.set(4, deck + 1, i, STONE_WALL);
		}
		// arches: stairs hung under the lintel beside each post, slabs between
		for (int i = -3; i <= 3; i++) {
			arch(b, i, deck, -4, Direction.Axis.X, i);
			arch(b, i, deck, 4, Direction.Axis.X, i);
			arch(b, -4, deck, i, Direction.Axis.Z, i);
			arch(b, 4, deck, i, Direction.Axis.Z, i);
		}
		for (int x = -3; x <= 3; x++) {
			b.axis(x, deck + 6, 0, TIMBER, Direction.Axis.X);
		}
		BlockPos bell = bell(b, 0, deck + 5, 0, BellAttachType.CEILING);
		// the belfry's lanterns hang from the bell beam, so they always have something to hang from
		b.hanging(3, deck + 5, 0, Blocks.LANTERN);
		b.hanging(-3, deck + 5, 0, Blocks.LANTERN);

		// the roof: a pyramid of tiles, and a bronze spire
		roofPyramid(b, deck + 7, 5);
		b.set(0, deck + 12, 0, BRONZE);
		b.set(0, deck + 13, 0, BRONZE);
		b.set(0, deck + 14, 0, Blocks.LIGHTNING_ROD.waxed().unaffected());
		b.settle();
		return bell;
	}

	/** One block of the tower's skirt: a stair stepping down from the shaft, a block at the corners, none before the door. */
	private static void skirt(final Builder b, final int x, final int z, final Direction facing) {
		if (z == 5 && Math.abs(x) <= 1) {
			return;
		}
		b.footing(x, z, STONE, 24);
		b.set(x, 0, z, STONE);
		if (Math.abs(x) == 5 && Math.abs(z) == 5) {
			b.set(x, 1, z, STONE);
		} else {
			b.stairs(x, 1, z, STONE_STAIRS, facing, false);
		}
	}

	/** One block of the tower's shaft: bronze every seventh course, andesite on the corners every other, limestone else. */
	private static void shaft(final Builder b, final int x, final int y, final int z) {
		boolean corner = Math.abs(x) == 4 && Math.abs(z) == 4;
		b.set(x, y, z, y % 7 == 0 ? BRONZE : corner && y % 2 == 0 ? Blocks.POLISHED_ANDESITE : STONE);
	}

	/** One bay of a belfry side: under its beam, a hung stair beside a post or a hung slab between. */
	private static void arch(final Builder b, final int x, final int deck, final int z, final Direction.Axis along, final int i) {
		if (Math.abs(i) == 3) {
			Direction f = along == Direction.Axis.X ? (i < 0 ? Direction.WEST : Direction.EAST) : (i < 0 ? Direction.NORTH : Direction.SOUTH);
			b.stairs(x, deck + 5, z, STONE_STAIRS, f, true);
		} else {
			b.slab(x, deck + 5, z, STONE_SLAB, true);
		}
		b.axis(x, deck + 6, z, TIMBER, along);
	}

	/** A pyramid of tile stairs from a square of half-width {@code half}, rising a course at a time. */
	private static void roofPyramid(final Builder b, final int y0, final int half) {
		for (int i = 0; i <= half; i++) {
			int h = half - i;
			int y = y0 + i;
			if (h == 0) {
				b.set(0, y, 0, TILES);
				break;
			}
			for (int a = -h; a <= h; a++) {
				b.stairs(a, y, -h, TILE_STAIRS, Direction.SOUTH, false);
				b.stairs(a, y, h, TILE_STAIRS, Direction.NORTH, false);
				b.stairs(-h, y, a, TILE_STAIRS, Direction.EAST, false);
				b.stairs(h, y, a, TILE_STAIRS, Direction.WEST, false);
			}
			b.fill(-h + 1, y, -h + 1, h - 1, y, h - 1, TILES);
		}
	}

	/** A bell at a relative place, hung as asked, facing south; returns where it is. */
	private static BlockPos bell(final Builder b, final int x, final int y, final int z, final BellAttachType attach) {
		BlockState state = Blocks.BELL.defaultBlockState().setValue(BellBlock.ATTACHMENT, attach)
			.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH);
		b.set(x, y, z, state);
		return b.at(x, y, z);
	}

	// ── The great bells' shrines ──────────────────────────────────

	/**
	 * A great bell's shrine: a limestone platform edged in andesite, with an andesite walk to the bell, under a timber gate
	 * of two posts on stone bases, two beams and a tiled cap, from which a great bronze bell hangs, five blocks across at its
	 * lip; before it the small bell that rings it on an offering ledge with candles, and a stone lantern at each corner.
	 * Returns the small bell.
	 */
	public static BlockPos shrine(final Builder b) {
		b.clear(-6, 1, -6, 6, 12, 6);
		for (int x = -5; x <= 5; x++) {
			for (int z = -5; z <= 5; z++) {
				b.footing(x, z, STONE, 30);
				boolean walk = Math.abs(x) == 5 || Math.abs(z) == 5 || Math.abs(x) <= 1 && z >= 1 && z <= 4;
				b.set(x, 0, z, walk ? Blocks.POLISHED_ANDESITE : STONE);
			}
		}
		// posts on stone bases, the tie beam and a tiled cap, like a gate
		for (int x = -4; x <= 4; x += 8) {
			b.set(x, 1, 0, STONE);
			for (int y = 2; y <= 8; y++) {
				b.axis(x, y, 0, TIMBER, Direction.Axis.Y);
			}
		}
		for (int x = -5; x <= 5; x++) {
			b.axis(x, 9, 0, TIMBER, Direction.Axis.X);
		}
		for (int x = -6; x <= 6; x++) {
			if (Math.abs(x) == 6) {
				b.stairs(x, 10, 0, TILE_STAIRS, x > 0 ? Direction.EAST : Direction.WEST, true);
			} else {
				b.slab(x, 10, 0, TILE_SLAB, false);
			}
		}
		b.set(0, 10, 0, TILES);
		// the great bell
		b.set(0, 8, 0, BRONZE);
		b.fill(-1, 6, -1, 1, 7, 1, BRONZE);
		for (int y = 4; y <= 5; y++) {
			for (int x = -2; x <= 2; x++) {
				for (int z = -2; z <= 2; z++) {
					if (Math.abs(x) == 2 || Math.abs(z) == 2) {
						b.set(x, y, z, BRONZE);
					}
				}
			}
		}
		b.set(0, 3, 0, Blocks.IRON_CHAIN);
		b.set(0, 2, 0, BRONZE);
		// the small bell on its post, an offering ledge either side with a candle
		// a whole block under it: a bell stands only on a full top, and one on a wall post falls at the first knock
		b.set(0, 1, 4, Blocks.POLISHED_ANDESITE);
		BlockPos ring = bell(b, 0, 2, 4, BellAttachType.FLOOR);
		for (int x = -1; x <= 1; x += 2) {
			b.slab(x, 1, 4, STONE_SLAB, true);
			candle(b, x, 2, 4);
		}
		// stone lanterns at the corners
		for (int x = -5; x <= 5; x += 10) {
			for (int z = -5; z <= 5; z += 10) {
				b.set(x, 1, z, STONE_WALL);
				b.set(x, 2, z, Blocks.LANTERN);
			}
		}
		for (int x = -2; x <= 2; x++) {
			b.footing(x, 0, 6, STONE, 30);
			b.stairs(x, 0, 6, STONE_STAIRS, Direction.NORTH, false);
		}
		for (int x = -3; x <= 3; x += 6) {
			b.footing(x, 0, 6, STONE, 30);
			b.set(x, 0, 6, STONE);
			b.set(x, 1, 6, STONE_WALL);
		}
		approach(b, 7);
		b.settle();
		return ring;
	}

	// ── Houses and towns ──────────────────────────────────────────

	/**
	 * A house: a timber frame filled with the style's walls on a stone plinth and a plank floor, a door to the south up a
	 * stone step, windows two high on sills, a pitched roof along its length with a chimney through its north slope, and
	 * inside a bed, a table and chairs, a chest, a shelf and a light (upstairs the bedroom, up a ladder, in a house of two
	 * floors). {@code hx} and {@code hz} are its half-sizes to the outside of its walls; {@code floors} is one or two.
	 */
	public static void house(final Builder b, final Style s, final int hx, final int hz, final int floors) {
		houseShell(b, s, hx, hz, floors);
		// downstairs: a table and two chairs in the south-east corner, a shelf with a pot in the south-west, a runner from
		// the door
		b.set(hx - 1, 1, hz - 1, Blocks.SPRUCE_FENCE);
		b.set(hx - 1, 2, hz - 1, Blocks.SPRUCE_PRESSURE_PLATE);
		b.stairs(hx - 2, 1, hz - 1, Blocks.SPRUCE_STAIRS, Direction.WEST, false);
		b.stairs(hx - 1, 1, hz - 2, Blocks.SPRUCE_STAIRS, Direction.NORTH, false);
		b.set(-hx + 1, 1, hz - 1, Blocks.BOOKSHELF);
		b.set(-hx + 1, 2, hz - 1, Blocks.POTTED_BLUE_ORCHID);
		for (int z = -hz + 2; z <= hz - 1; z++) {
			b.set(0, 1, z, Blocks.CARPET.blue());
		}
		if (floors == 1) {
			// the bed along the north wall (its head against it), a barrel with a candle beside it, the chest in the
			// north-east corner (clear of where a ladder would be), a crafting table
			b.bed(-hx + 1, 1, -hz + 1, Blocks.BED.lightBlue(), Direction.NORTH);
			b.set(-hx + 2, 1, -hz + 1, Blocks.BARREL);
			candle(b, -hx + 2, 2, -hz + 1);
			b.container(hx - 1, 1, -hz + 1, Blocks.CHEST, Direction.WEST, "chests/udasru_house");
			b.set(hx - 2, 1, -hz + 1, Blocks.CRAFTING_TABLE);
		} else {
			// downstairs the kitchen along the north wall, leaving the ladder's corner free; upstairs the bedroom
			b.facing(-hx + 1, 1, -hz + 1, Blocks.SMOKER, Direction.SOUTH);
			b.set(-hx + 2, 1, -hz + 1, Blocks.BARREL);
			b.container(hx - 2, 1, -hz + 1, Blocks.CHEST, Direction.SOUTH, "chests/udasru_house");
			b.set(hx - 3, 1, -hz + 1, Blocks.CRAFTING_TABLE);
			b.hanging(0, 3, 0, Blocks.LANTERN);
			int u = 5;
			b.bed(-hx + 1, u, -hz + 1, Blocks.BED.lightBlue(), Direction.NORTH);
			b.set(-hx + 2, u, -hz + 1, Blocks.BARREL);
			candle(b, -hx + 2, u + 1, -hz + 1);
			b.facing(hx - 1, u, hz - 1, Blocks.CHEST, Direction.WEST);
			b.set(-hx + 1, u, hz - 1, Blocks.BOOKSHELF);
			b.set(-hx + 1, u + 1, hz - 1, Blocks.POTTED_BLUE_ORCHID);
			for (int x = -1; x <= 1; x++) {
				b.set(x, u, 0, Blocks.CARPET.blue());
			}
		}
		b.settle();
	}

	/**
	 * A house's walls, floors, roof and chimney, its door and its lights, without the things inside: {@link #house} and
	 * {@link #teaHouse} furnish it each their own way.
	 */
	private static void houseShell(final Builder b, final Style s, final int hx, final int hz, final int floors) {
		int wallTop = floors * 4;
		Block foot = s.ground() == Blocks.PACKED_ICE ? STONE : Blocks.COBBLESTONE;
		b.clear(-hx - 1, 1, -hz - 1, hx + 1, wallTop + hz + 4, hz + 2);
		for (int x = -hx; x <= hx; x++) {
			for (int z = -hz; z <= hz; z++) {
				b.footing(x, z, foot, 24);
				b.set(x, 0, z, s.floor());
			}
		}
		// a stone step up to the door
		for (int x = -1; x <= 1; x++) {
			b.footing(x, hz + 1, foot, 24);
			b.stairs(x, 0, hz + 1, STONE_STAIRS, Direction.NORTH, false);
		}
		// the walls on a course of stone, the frame's posts at the corners, either side of the door and mid north wall
		for (int y = 1; y <= wallTop; y++) {
			Block wall = y == 1 ? STONE : s.wall();
			for (int x = -hx; x <= hx; x++) {
				b.set(x, y, -hz, wall);
				b.set(x, y, hz, wall);
			}
			for (int z = -hz; z <= hz; z++) {
				b.set(-hx, y, z, wall);
				b.set(hx, y, z, wall);
			}
			if (y > 1) {
				for (int[] c : new int[][] {{-hx, -hz}, {hx, -hz}, {-hx, hz}, {hx, hz}, {-1, hz}, {1, hz}, {0, -hz}}) {
					b.axis(c[0], y, c[1], s.frame(), Direction.Axis.Y);
				}
			}
		}
		for (int f = 1; f <= floors; f++) {
			int top = f * 4;
			for (int x = -hx; x <= hx; x++) {
				b.axis(x, top, -hz, s.frame(), Direction.Axis.X);
				b.axis(x, top, hz, s.frame(), Direction.Axis.X);
			}
			for (int z = -hz + 1; z <= hz - 1; z++) {
				b.axis(-hx, top, z, s.frame(), Direction.Axis.Z);
				b.axis(hx, top, z, s.frame(), Direction.Axis.Z);
			}
			for (int[] c : new int[][] {{-hx, -hz}, {hx, -hz}, {-hx, hz}, {hx, hz}}) {
				b.axis(c[0], top, c[1], s.frame(), Direction.Axis.Y);
			}
			// windows two high, a sill outside under each
			int base = top - 4;
			for (int wy = base + 2; wy <= base + 3; wy++) {
				for (int x = -2; x <= 2; x += 4) {
					b.set(x, wy, -hz, Blocks.GLASS_PANE);
					b.set(x, wy, hz, Blocks.GLASS_PANE);
				}
				b.set(-hx, wy, 0, Blocks.GLASS_PANE);
				b.set(hx, wy, 0, Blocks.GLASS_PANE);
			}
			for (int x = -2; x <= 2; x += 4) {
				sill(b, x, base + 1, -hz - 1, Direction.NORTH);
				sill(b, x, base + 1, hz + 1, Direction.SOUTH);
			}
			sill(b, -hx - 1, base + 1, 0, Direction.WEST);
			sill(b, hx + 1, base + 1, 0, Direction.EAST);
			if (f < floors) {
				b.fill(-hx + 1, top, -hz + 1, hx - 1, top, hz - 1, s.floor());
				b.set(hx - 1, top, -hz + 1, Blocks.AIR);
				for (int y = top - 3; y <= top + 1; y++) {
					b.facing(hx - 1, y, -hz + 1, Blocks.LADDER, Direction.WEST);
				}
			}
		}
		// the ceiling under the roof, with a beam along it for the light to hang from
		for (int x = -hx + 1; x <= hx - 1; x++) {
			for (int z = -hz + 1; z <= hz - 1; z++) {
				if (z == 0) {
					b.axis(x, wallTop, z, s.frame(), Direction.Axis.X);
				} else {
					b.set(x, wallTop, z, s.floor());
				}
			}
		}
		b.door(0, 1, hz, s.door(), Direction.SOUTH, false);

		// the roof: a ridge along x, stairs climbing from the long walls, gables filled with the wall under a beam and a
		// king post; the long walls rise one course more, up under the roof's second row (the first is the eaves)
		int y = wallTop + 1;
		for (int x = -hx; x <= hx; x++) {
			b.set(x, y, -hz, s.wall());
			b.set(x, y, hz, s.wall());
		}
		for (int i = 0; i <= hz + 1; i++) {
			int zn = -hz - 1 + i;
			int zs = hz + 1 - i;
			if (zn > zs) {
				break;
			}
			for (int x = -hx - 1; x <= hx + 1; x++) {
				if (zn == zs) {
					b.slab(x, y + i, zn, s.roofSlab(), false);
				} else {
					b.stairs(x, y + i, zn, s.roofStairs(), Direction.SOUTH, false);
					b.stairs(x, y + i, zs, s.roofStairs(), Direction.NORTH, false);
				}
			}
			if (i > 0) {
				for (int z = zn; z <= zs; z++) {
					for (int x = -hx; x <= hx; x += 2 * hx) {
						if (i == 1) {
							b.axis(x, y + i - 1, z, s.frame(), Direction.Axis.Z);
						} else if (z == 0) {
							b.axis(x, y + i - 1, z, s.frame(), Direction.Axis.Y);
						} else {
							b.set(x, y + i - 1, z, s.wall());
						}
					}
				}
			}
		}
		// the chimney, up through the north slope and capped
		int roof = y + 2;
		for (int c = wallTop + 1; c <= roof + 1; c++) {
			b.set(-2, c, -hz + 1, STONE);
		}
		b.slab(-2, roof + 2, -hz + 1, STONE_SLAB, false);
		// lanterns by the door, hung from the eaves (one floor) or a little hood (two floors)
		if (floors == 1) {
			b.hanging(-1, wallTop, hz + 1, Blocks.LANTERN);
			b.hanging(1, wallTop, hz + 1, Blocks.LANTERN);
		} else {
			for (int x = -1; x <= 1; x++) {
				b.slab(x, 4, hz + 1, s.roofSlab(), false);
			}
			b.hanging(-1, 3, hz + 1, Blocks.LANTERN);
			b.hanging(1, 3, hz + 1, Blocks.LANTERN);
		}
		// the light inside, hung from the ceiling's beam
		b.hanging(0, wallTop - 1, 0, Blocks.LANTERN);
	}

	/** A window's sill: a trapdoor shut against the top of the block under the window, outside the wall. */
	static void sill(final Builder b, final int x, final int y, final int z, final Direction facing) {
		b.set(x, y, z, Blocks.SPRUCE_TRAPDOOR.defaultBlockState()
			.setValue(BlockStateProperties.HORIZONTAL_FACING, facing)
			.setValue(BlockStateProperties.HALF, Half.TOP));
	}

	/** A single white candle, lit. */
	static void candle(final Builder b, final int x, final int y, final int z) {
		b.candles(x, y, z, Blocks.DYED_CANDLE.white(), 1, true);
	}

	/**
	 * A town's square: paving with an andesite ring and cross round a well under a little gabled roof, its bucket on a
	 * chain; benches facing the well, a flower bed in each corner between low stone posts, a lamp post in three corners and
	 * the small bell to greet by in the fourth. Laid out for a {@code half} of seven or more (a smaller one is taken as
	 * seven, as the benches and the lamps would meet the well).
	 */
	public static void square(final Builder b, final Style s, final int half) {
		int h = Math.max(7, half);
		Block paving = s.ground() == MistinnBlocks.SALT_CRUST ? Blocks.SMOOTH_SANDSTONE : STONE;
		b.clear(-h, 1, -h, h, 8, h);
		for (int x = -h; x <= h; x++) {
			for (int z = -h; z <= h; z++) {
				b.footing(x, z, Blocks.COBBLESTONE, 16);
				int r = Math.max(Math.abs(x), Math.abs(z));
				b.set(x, 0, z, r == 3 || r > 3 && (x == 0 || z == 0) ? Blocks.POLISHED_ANDESITE : paving);
			}
		}
		// flower beds in the four corners, each between two low posts
		Block[] flowers = {Blocks.POPPY, Blocks.CORNFLOWER, Blocks.WHITE_TULIP, Blocks.LILY_OF_THE_VALLEY};
		for (int sx = -1; sx <= 1; sx += 2) {
			for (int sz = -1; sz <= 1; sz += 2) {
				for (int dx = 0; dx <= 1; dx++) {
					for (int dz = 0; dz <= 1; dz++) {
						int x = sx * (h - 1 - dx);
						int z = sz * (h - 1 - dz);
						b.set(x, 0, z, Blocks.GRASS_BLOCK);
						b.set(x, 1, z, flowers[dx * 2 + dz]);
					}
				}
				b.set(sx * (h - 1), 1, sz * (h - 3), STONE_WALL);
				b.set(sx * (h - 3), 1, sz * (h - 1), STONE_WALL);
			}
		}
		// a lamp post in three corners, the small bell on its post in the fourth
		for (int[] c : new int[][] {{-h + 3, -h + 3}, {h - 3, -h + 3}, {-h + 3, h - 3}}) {
			for (int y = 1; y <= 3; y++) {
				b.set(c[0], y, c[1], Blocks.SPRUCE_FENCE);
			}
			b.set(c[0], 4, c[1], Blocks.LANTERN);
		}
		b.axis(h - 3, 1, h - 3, s.frame(), Direction.Axis.Y);
		b.axis(h - 3, 2, h - 3, s.frame(), Direction.Axis.Y);
		bell(b, h - 3, 3, h - 3, BellAttachType.FLOOR);
		// benches facing the well, a gap in each row where the cross runs
		for (int k = -1; k <= 1; k += 2) {
			b.stairs(k, 1, -5, Blocks.SPRUCE_STAIRS, Direction.NORTH, false);
			b.stairs(k, 1, 5, Blocks.SPRUCE_STAIRS, Direction.SOUTH, false);
			b.stairs(-5, 1, k, Blocks.SPRUCE_STAIRS, Direction.WEST, false);
			b.stairs(5, 1, k, Blocks.SPRUCE_STAIRS, Direction.EAST, false);
		}
		// the well under a gabled roof
		for (int x = -2; x <= 2; x++) {
			for (int z = -2; z <= 2; z++) {
				boolean rim = Math.abs(x) == 2 || Math.abs(z) == 2;
				b.set(x, 0, z, rim ? STONE : Blocks.WATER);
				if (rim) {
					b.set(x, 1, z, STONE_WALL);
				}
			}
		}
		b.fill(-1, -3, -1, 1, -1, 1, Blocks.WATER);
		for (int[] c : new int[][] {{-2, -2}, {2, -2}, {-2, 2}, {2, 2}}) {
			for (int y = 1; y <= 3; y++) {
				b.axis(c[0], y, c[1], s.frame(), Direction.Axis.Y);
			}
		}
		for (int x = -3; x <= 3; x++) {
			for (int i = 0; i <= 2; i++) {
				b.stairs(x, 4 + i, -3 + i, s.roofStairs(), Direction.SOUTH, false);
				b.stairs(x, 4 + i, 3 - i, s.roofStairs(), Direction.NORTH, false);
			}
			b.slab(x, 7, 0, s.roofSlab(), false);
		}
		for (int z = -2; z <= 2; z++) {
			b.axis(-2, 4, z, s.frame(), Direction.Axis.Z);
			b.axis(2, 4, z, s.frame(), Direction.Axis.Z);
		}
		for (int x = -1; x <= 1; x++) {
			b.axis(x, 4, 0, s.frame(), Direction.Axis.X);
		}
		// the bucket: a barrel on a chain from the ridge beam
		b.set(0, 3, 0, Blocks.IRON_CHAIN);
		b.set(0, 2, 0, Blocks.BARREL);
		b.settle();
	}

	/** A barrel with one of 3412's unsent letters in it, as Udasru keeps the letters the fog brings. */
	public static void letter(final Builder b, final int x, final int y, final int z, final int number) {
		b.set(x, y, z, Blocks.BARREL.defaultBlockState().setValue(net.minecraft.world.level.block.BarrelBlock.FACING, Direction.UP));
		if (b.level().getBlockEntity(b.at(x, y, z)) instanceof net.minecraft.world.level.block.entity.BarrelBlockEntity barrel) {
			barrel.setItem(13, life.shizune.mistinn.epic.UnsentLetterItem.letter(number));
		}
	}

	/** One of Udasru's people, at home here, keeping within a few blocks of it. */
	public static void person(final Builder b, final StaffRole role, final int x, final int y, final int z, final float yaw, final int roam) {
		b.spawn(MistinnEntities.STATION_HAND, x, y, z, yaw, hand -> {
			hand.setRole(role);
			hand.setHomeTo(b.at(x, y, z), roam);
		});
	}

	// ── The capital's great buildings ─────────────────────────────

	/** How tall the capital's great bell tower stands to its belfry. */
	public static final int GREAT_TOWER = 46;

	/**
	 * The capital's great bell tower: a limestone shaft thirteen blocks across with a stair round its inside, banded in
	 * bronze, a belfry where the land's greatest bell hangs (five blocks at its lip) with a small bell to ring it by, and a
	 * tiled roof with a bronze spire. Returns the small bell.
	 */
	public static BlockPos greatTower(final Builder b) {
		int half = 6;
		b.clear(-half - 1, 1, -half - 1, half + 1, GREAT_TOWER + 22, half + 2);
		for (int x = -half; x <= half; x++) {
			for (int z = -half; z <= half; z++) {
				b.footing(x, z, STONE, 30);
				b.set(x, 0, z, STONE);
			}
		}
		for (int y = 1; y <= GREAT_TOWER; y++) {
			Block course = y % 8 == 0 ? BRONZE : STONE;
			for (int i = -half; i <= half; i++) {
				b.set(i, y, -half, course);
				b.set(i, y, half, course);
				b.set(-half, y, i, course);
				b.set(half, y, i, course);
			}
			if (y % 8 == 4) {
				for (int i = -1; i <= 1; i++) {
					b.set(i, y, -half, Blocks.GLASS_PANE);
					b.set(i, y, half, Blocks.GLASS_PANE);
					b.set(-half, y, i, Blocks.GLASS_PANE);
					b.set(half, y, i, Blocks.GLASS_PANE);
				}
			}
		}
		// a square stair round the inside, a step up each block, landing on the belfry
		int[][] ring = stairRing(half - 1);
		for (int y = 1; y <= GREAT_TOWER; y++) {
			int[] at = ring[(y - 1) % ring.length];
			int[] next = ring[y % ring.length];
			Direction up = Direction.getApproximateNearest(next[0] - at[0], 0, next[1] - at[1]);
			b.stairs(at[0], y, at[1], STONE_STAIRS, up, false);
			b.set(at[0], y - 1, at[1], STONE);
			b.clear(at[0], y + 1, at[1], at[0], y + 3, at[1]);
		}
		b.clear(-1, 1, half, 1, 3, half);
		b.door(0, 1, half, Blocks.DARK_OAK_DOOR, Direction.NORTH, false);
		b.facing(2, 3, half + 1, Blocks.WALL_TORCH, Direction.SOUTH);
		b.facing(-2, 3, half + 1, Blocks.WALL_TORCH, Direction.SOUTH);

		int deck = GREAT_TOWER + 1;
		b.fill(-half, deck, -half, half, deck, half, STONE);
		int[] last = ring[(GREAT_TOWER - 1) % ring.length];
		b.set(last[0], deck, last[1], Blocks.AIR);
		for (int[] c : new int[][] {{-half, -half}, {half, -half}, {-half, half}, {half, half}, {0, -half}, {0, half}, {-half, 0}, {half, 0}}) {
			for (int y = deck + 1; y <= deck + 10; y++) {
				b.axis(c[0], y, c[1], TIMBER, Direction.Axis.Y);
			}
		}
		for (int x = -half; x <= half; x++) {
			b.axis(x, deck + 11, 0, TIMBER, Direction.Axis.X);
		}
		// the great bell
		b.set(0, deck + 10, 0, BRONZE);
		b.fill(-1, deck + 8, -1, 1, deck + 9, 1, BRONZE);
		for (int y = deck + 5; y <= deck + 7; y++) {
			for (int x = -2; x <= 2; x++) {
				for (int z = -2; z <= 2; z++) {
					if (Math.abs(x) == 2 || Math.abs(z) == 2 || y == deck + 7) {
						b.set(x, y, z, BRONZE);
					}
				}
			}
		}
		b.set(0, deck + 4, 0, Blocks.IRON_CHAIN);
		b.set(0, deck + 3, 0, BRONZE);
		BlockPos ring1 = bell(b, 0, deck + 1, 4, BellAttachType.FLOOR);
		for (int i = -half; i <= half; i++) {
			b.set(i, deck + 1, -half, i == 0 ? Blocks.AIR : STONE_WALL);
			b.set(-half, deck + 1, i, STONE_WALL);
			b.set(half, deck + 1, i, STONE_WALL);
		}
		roofPyramid(b, deck + 12, half + 1);
		b.set(0, deck + 20, 0, BRONZE);
		b.set(0, deck + 21, 0, BRONZE);
		b.set(0, deck + 22, 0, Blocks.LIGHTNING_ROD.waxed().unaffected());
		b.settle();
		return ring1;
	}

	/** The places of a stair going round the inside of a square of half-width {@code h}, clockwise from the south-west. */
	private static int[][] stairRing(final int h) {
		java.util.List<int[]> ring = new java.util.ArrayList<>();
		for (int x = -h; x < h; x++) {
			ring.add(new int[] {x, h});
		}
		for (int z = h; z > -h; z--) {
			ring.add(new int[] {h, z});
		}
		for (int x = h; x > -h; x--) {
			ring.add(new int[] {x, -h});
		}
		for (int z = -h; z < h; z++) {
			ring.add(new int[] {-h, z});
		}
		return ring.toArray(new int[0][]);
	}

	/** A hall: a long limestone building with a tiled roof, high windows and its door to the south. */
	public static void hall(final Builder b, final int hx, final int hz, final int height) {
		b.clear(-hx - 1, 1, -hz - 1, hx + 1, height + hz + 4, hz + 2);
		for (int x = -hx; x <= hx; x++) {
			for (int z = -hz; z <= hz; z++) {
				b.footing(x, z, STONE, 24);
				b.set(x, 0, z, (x + z & 1) == 0 ? Blocks.POLISHED_ANDESITE : STONE);
			}
		}
		for (int y = 1; y <= height; y++) {
			for (int x = -hx; x <= hx; x++) {
				b.set(x, y, -hz, STONE);
				b.set(x, y, hz, STONE);
			}
			for (int z = -hz; z <= hz; z++) {
				b.set(-hx, y, z, STONE);
				b.set(hx, y, z, STONE);
			}
		}
		for (int x = -hx + 2; x <= hx - 2; x += 3) {
			b.fill(x, 3, -hz, x, height - 2, -hz, Blocks.GLASS_PANE);
			b.fill(x, 3, hz, x, height - 2, hz, Blocks.GLASS_PANE);
		}
		for (int z = -hz + 2; z <= hz - 2; z += 3) {
			b.fill(-hx, 3, z, -hx, height - 2, z, Blocks.GLASS_PANE);
			b.fill(hx, 3, z, hx, height - 2, z, Blocks.GLASS_PANE);
		}
		for (int x = -hx; x <= hx; x++) {
			b.set(x, height, -hz, BRONZE);
			b.set(x, height, hz, BRONZE);
		}
		b.clear(-1, 1, hz, 1, 3, hz);
		b.door(0, 1, hz, Blocks.DARK_OAK_DOOR, Direction.SOUTH, false);
		b.door(1, 1, hz, Blocks.DARK_OAK_DOOR, Direction.SOUTH, false);
		b.door(-1, 1, hz, Blocks.DARK_OAK_DOOR, Direction.SOUTH, false);
		int y = height + 1;
		// the long walls rise a course more, up under the roof's second row
		for (int x = -hx; x <= hx; x++) {
			b.set(x, y, -hz, STONE);
			b.set(x, y, hz, STONE);
		}
		for (int i = 0; i <= hz + 1; i++) {
			int zn = -hz - 1 + i;
			int zs = hz + 1 - i;
			if (zn > zs) {
				break;
			}
			for (int x = -hx - 1; x <= hx + 1; x++) {
				if (zn == zs) {
					b.set(x, y + i, zn, TILES);
				} else {
					b.stairs(x, y + i, zn, TILE_STAIRS, Direction.SOUTH, false);
					b.stairs(x, y + i, zs, TILE_STAIRS, Direction.NORTH, false);
				}
			}
			if (i > 0) {
				for (int z = zn; z <= zs; z++) {
					b.set(-hx, y + i - 1, z, STONE);
					b.set(hx, y + i - 1, z, STONE);
				}
			}
		}
		for (int x = -hx + 3; x <= hx - 3; x += 4) {
			b.hanging(x, height - 1, 0, Blocks.LANTERN);
		}
		b.settle();
	}

	/** The Great Library: a hall lined with shelves and lecterns, the Chronicler's desk at its north end. */
	public static void library(final Builder b) {
		hall(b, 12, 9, 9);
		for (int x = -10; x <= 10; x++) {
			if (Math.abs(x) <= 1) {
				continue;
			}
			b.fill(x, 1, -7, x, 4, -7, Blocks.BOOKSHELF);
			b.fill(x, 1, 7, x, 4, 7, Blocks.BOOKSHELF);
		}
		for (int x = -8; x <= 8; x += 4) {
			b.fill(x, 1, -2, x, 3, 2, Blocks.BOOKSHELF);
		}
		b.facing(-2, 1, -5, Blocks.LECTERN, Direction.SOUTH);
		b.facing(2, 1, -5, Blocks.LECTERN, Direction.SOUTH);
		b.fill(-1, 1, -6, 1, 1, -6, Blocks.DARK_OAK_PLANKS);
		b.candles(-1, 2, -6, Blocks.DYED_CANDLE.white(), 3, true);
		b.set(1, 2, -6, Blocks.FLOWER_POT);
		person(b, StaffRole.CHRONICLER, 0, 1, -4, 180.0F, 3);
		person(b, StaffRole.TOWNSWOMAN, 6, 1, 4, 0.0F, 4);
	}

	/** The palace: a great hall with a dais for the Regent, banners and a guard at the door. */
	public static void palace(final Builder b) {
		hall(b, 14, 10, 11);
		b.fill(-4, 1, -8, 4, 1, -6, STONE);
		b.fill(-3, 2, -8, 3, 2, -7, Blocks.CARPET.blue());
		b.facing(0, 2, -8, Blocks.SPRUCE_STAIRS, Direction.NORTH);
		for (int x = -12; x <= 12; x += 6) {
			b.facing(x, 6, -9, Blocks.WALL_BANNER.blue(), Direction.SOUTH);
			b.facing(x, 6, 9, Blocks.WALL_BANNER.blue(), Direction.NORTH);
		}
		for (int z = -6; z <= 8; z++) {
			b.set(0, 1, z, Blocks.CARPET.blue());
		}
		person(b, StaffRole.REGENT, 0, 2, -7, 0.0F, 2);
		person(b, StaffRole.CAPITAL_GUARD, 3, 1, 8, 0.0F, 2);
		person(b, StaffRole.CAPITAL_GUARD, -3, 1, 8, 0.0F, 2);
	}

	/**
	 * 森茶館: a small tea house on a house's shell, with a counter and its kettle along the north wall, shelves of tea, two
	 * low tables, a plank deck with railings before the door where two more sit, its name on a sign, and a little mark by
	 * the door for those who look.
	 */
	public static void teaHouse(final Builder b) {
		houseShell(b, Style.CAPITAL, 4, 3, 1);
		// the counter along the north wall, the kettle in its middle, a pot and a candle on it
		b.slab(-1, 1, -2, Blocks.SPRUCE_SLAB, true);
		b.slab(1, 1, -2, Blocks.SPRUCE_SLAB, true);
		b.set(0, 1, -2, Blocks.CAULDRON);
		b.set(-1, 2, -2, Blocks.FLOWER_POT);
		candle(b, 1, 2, -2);
		// the tea: barrels to the west, a shelf and a barrel to the east, a fern on the shelf
		b.set(-3, 1, -2, Blocks.BARREL);
		b.set(-3, 2, -2, Blocks.BARREL);
		b.set(-2, 1, -2, Blocks.BARREL);
		b.set(3, 1, -2, Blocks.BOOKSHELF);
		b.set(2, 1, -2, Blocks.BARREL);
		b.set(3, 2, -2, Blocks.POTTED_FERN);
		// two low tables, a seat either side of each, and a runner from the door to the counter
		for (int tx = -2; tx <= 2; tx += 4) {
			b.set(tx, 1, 1, Blocks.SPRUCE_FENCE);
			b.set(tx, 2, 1, Blocks.SPRUCE_PRESSURE_PLATE);
			b.stairs(tx - 1, 1, 1, Blocks.SPRUCE_STAIRS, Direction.WEST, false);
			b.stairs(tx + 1, 1, 1, Blocks.SPRUCE_STAIRS, Direction.EAST, false);
		}
		for (int z = -1; z <= 2; z++) {
			b.set(0, 1, z, Blocks.CARPET.cyan());
		}
		// outside: a plank deck before the door with railings, and the steps down from it
		for (int x = -4; x <= 4; x++) {
			for (int z = 4; z <= 5; z++) {
				if (z == 4 && Math.abs(x) <= 1) {
					continue;
				}
				b.footing(x, z, Blocks.COBBLESTONE, 24);
				b.set(x, 0, z, Blocks.SPRUCE_PLANKS);
			}
		}
		for (int x = -4; x <= 4; x++) {
			if (Math.abs(x) > 1) {
				b.set(x, 1, 5, Blocks.SPRUCE_FENCE);
			}
		}
		for (int z = 4; z <= 5; z++) {
			b.set(-4, 1, z, Blocks.SPRUCE_FENCE);
			b.set(4, 1, z, Blocks.SPRUCE_FENCE);
		}
		for (int x = -1; x <= 1; x++) {
			b.footing(x, 6, Blocks.COBBLESTONE, 24);
			b.stairs(x, 0, 6, STONE_STAIRS, Direction.NORTH, false);
		}
		for (int x = -1; x <= 1; x++) {
			b.set(x, 0, 4, Blocks.SPRUCE_PLANKS);
		}
		// a seat and a little table either side of the door
		b.stairs(-3, 1, 4, Blocks.SPRUCE_STAIRS, Direction.WEST, false);
		b.set(-2, 1, 4, Blocks.SPRUCE_FENCE);
		b.set(-2, 2, 4, Blocks.SPRUCE_PRESSURE_PLATE);
		b.stairs(3, 1, 4, Blocks.SPRUCE_STAIRS, Direction.EAST, false);
		b.set(2, 1, 4, Blocks.SPRUCE_FENCE);
		b.set(2, 2, 4, Blocks.POTTED_BLUE_ORCHID);
		b.sign(-3, 3, 4, Blocks.SPRUCE_WALL_SIGN, Direction.SOUTH, text("sign.mistinn.udasru.tea.0", "sign.mistinn.udasru.tea.1", "sign.mistinn.udasru.tea.2", ""));
		b.sign(3, 3, 4, Blocks.SPRUCE_WALL_SIGN, Direction.SOUTH, text("", "sign.mistinn.udasru.tea_mark", "", ""));
		b.settle();
		person(b, StaffRole.TOWNSWOMAN, 0, 1, 0, 180.0F, 2);
	}

	/**
	 * 未歸者之碑: a walled garden of stelae, each with numbers of hunters who never went home and the names they took here, a
	 * flower either side of each, round a stone lantern on a ring of gravel; gravel paths cross it, and it opens to the
	 * south.
	 */
	public static void stelae(final Builder b) {
		b.clear(-8, 1, -8, 8, 6, 8);
		for (int x = -8; x <= 8; x++) {
			for (int z = -8; z <= 8; z++) {
				b.footing(x, z, Blocks.DIRT, 12);
				b.set(x, 0, z, stelaeGravel(x, z) ? Blocks.GRAVEL : Blocks.GRASS_BLOCK);
			}
		}
		// a low stone wall round it, open to the south between two lanterns
		for (int i = -8; i <= 8; i++) {
			for (int[] at : new int[][] {{i, -8}, {i, 8}, {-8, i}, {8, i}}) {
				if (at[1] == 8 && Math.abs(at[0]) <= 1) {
					continue;
				}
				b.set(at[0], 0, at[1], STONE);
				b.set(at[0], 1, at[1], STONE_WALL);
			}
		}
		b.set(-2, 2, 8, Blocks.LANTERN);
		b.set(2, 2, 8, Blocks.LANTERN);
		Block[] flowers = {Blocks.WHITE_TULIP, Blocks.LILY_OF_THE_VALLEY, Blocks.POPPY, Blocks.CORNFLOWER};
		int n = 0;
		for (int[] at : new int[][] {{-5, -5}, {0, -6}, {5, -5}, {-6, 0}, {6, 0}, {-5, 5}, {5, 5}}) {
			int x = at[0];
			int z = at[1];
			// each faces the middle: along the nearer axis, the corner ones north or south
			Direction face = Math.abs(x) == Math.abs(z) ? (z < 0 ? Direction.SOUTH : Direction.NORTH)
				: Math.abs(x) > Math.abs(z) ? (x < 0 ? Direction.EAST : Direction.WEST) : (z < 0 ? Direction.SOUTH : Direction.NORTH);
			b.set(x, 0, z, STONE);
			b.set(x, 1, z, STONE);
			b.set(x, 2, z, STONE);
			b.slab(x, 3, z, STONE_SLAB, false);
			b.sign(x + face.getStepX(), 2, z + face.getStepZ(), Blocks.SPRUCE_WALL_SIGN, face,
				text("sign.mistinn.udasru.stele." + n + ".0", "sign.mistinn.udasru.stele." + n + ".1", "sign.mistinn.udasru.stele." + n + ".2", ""));
			// a flower either side of the stone, where there is grass for it
			for (int side = -1; side <= 1; side += 2) {
				int fx = face.getAxis() == Direction.Axis.Z ? x + side : x;
				int fz = face.getAxis() == Direction.Axis.Z ? z : z + side;
				if (!stelaeGravel(fx, fz)) {
					b.set(fx, 1, fz, flowers[Math.floorMod(n + side, flowers.length)]);
				}
			}
			n++;
		}
		// the middle: a stone lantern; a flowering azalea in each corner
		b.set(0, 1, 0, STONE_WALL);
		b.set(0, 2, 0, Blocks.LANTERN);
		for (int x = -7; x <= 7; x += 14) {
			for (int z = -7; z <= 7; z += 14) {
				b.set(x, 1, z, Blocks.FLOWERING_AZALEA);
			}
		}
		b.settle();
	}

	/** Whether the stelae's garden is gravel here: the paths crossing it and the ring round its middle. */
	private static boolean stelaeGravel(final int x, final int z) {
		int r = Math.max(Math.abs(x), Math.abs(z));
		return r == 3 || (Math.abs(x) <= 1 || Math.abs(z) <= 1) && r <= 7;
	}

	/**
	 * A market stall: posts under an awning of striped cloth sloping to the front, a counter with a fern and a candle at the
	 * front, barrels and a chest at the back, and a lantern hung over the counter.
	 */
	public static void stall(final Builder b, final Block cloth) {
		b.clear(-2, 1, -2, 2, 5, 2);
		for (int x = -2; x <= 2; x++) {
			for (int z = -2; z <= 2; z++) {
				b.footing(x, z, STONE, 8);
				b.set(x, 0, z, STONE);
			}
		}
		// posts, taller at the back for the awning's slope
		for (int[] c : new int[][] {{-2, -2}, {2, -2}, {-2, 2}, {2, 2}}) {
			int top = c[1] < 0 ? 4 : 3;
			for (int y = 1; y <= top; y++) {
				b.set(c[0], y, c[1], Blocks.SPRUCE_FENCE);
			}
		}
		for (int x = -2; x <= 2; x++) {
			Block stripe = (x & 1) == 0 ? cloth : Blocks.WOOL.white();
			b.set(x, 5, -2, stripe);
			b.set(x, 5, -1, stripe);
			b.set(x, 4, 0, stripe);
			b.set(x, 4, 1, stripe);
			b.slab(x, 4, 2, Blocks.SPRUCE_SLAB, false);
		}
		// the counter at the front
		for (int x = -1; x <= 1; x++) {
			b.slab(x, 1, 1, Blocks.SPRUCE_SLAB, true);
		}
		b.set(-1, 2, 1, Blocks.POTTED_FERN);
		candle(b, 1, 2, 1);
		// the stock at the back
		b.set(-1, 1, -2, Blocks.BARREL);
		b.set(0, 1, -2, Blocks.BARREL);
		b.facing(1, 1, -2, Blocks.CHEST, Direction.SOUTH);
		b.set(-1, 2, -2, Blocks.BARREL);
		b.set(1, 2, -2, Blocks.FLOWER_POT);
		b.hanging(0, 3, 1, Blocks.LANTERN);
		b.settle();
	}

	/** A sign's four lines from translation keys (an empty key leaves the line blank). */
	public static SignText text(final String a, final String b, final String c, final String d) {
		return new SignText(java.util.List.of(line(a), line(b), line(c), line(d)), java.util.List.of(line(a), line(b), line(c), line(d)),
			net.minecraft.world.item.DyeColor.BLACK, false);
	}

	private static Component line(final String key) {
		return key.isEmpty() ? Component.empty() : Component.translatable(key);
	}
}
