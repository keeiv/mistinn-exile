package life.shizune.mistinn.udasru;

import life.shizune.mistinn.registry.MistinnBlocks;
import life.shizune.mistinn.registry.MistinnEntities;
import life.shizune.mistinn.station.StaffRole;
import life.shizune.mistinn.world.Builder;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BellAttachType;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;
import static life.shizune.mistinn.udasru.UdasruTowers.bell;

/**
 * How Udasru builds: pale limestone and indigo tiles, white plaster between dark beams, bronze where a bell hangs. Each
 * method raises one thing with its origin on the ground at its middle (y 0 is the ground block, y 1 the first air), and
 * returns, where it matters, the place of its bell.
 */
public final class UdasruBuild {
	static final Block STONE = MistinnBlocks.UDASRU_STONE_BRICKS;
	static final Block STONE_STAIRS = MistinnBlocks.UDASRU_STONE_BRICK_STAIRS;
	static final Block STONE_SLAB = MistinnBlocks.UDASRU_STONE_BRICK_SLAB;
	static final Block STONE_WALL = MistinnBlocks.UDASRU_STONE_BRICK_WALL;
	static final Block TILES = MistinnBlocks.UDASRU_ROOF_TILES;
	static final Block TILE_STAIRS = MistinnBlocks.UDASRU_ROOF_TILE_STAIRS;
	static final Block TILE_SLAB = MistinnBlocks.UDASRU_ROOF_TILE_SLAB;
	private static final Block PLASTER = MistinnBlocks.UDASRU_PLASTER;
	static final Block TIMBER = MistinnBlocks.UDASRU_TIMBER;
	static final Block BRONZE = MistinnBlocks.BELL_BRONZE;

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
			b.container(hx - 3, 1, -hz + 1, Blocks.CHEST, Direction.SOUTH, "chests/udasru_house");
			b.set(-hx + 1, 1, -hz + 2, Blocks.CRAFTING_TABLE);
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
	static void houseShell(final Builder b, final Style s, final int hx, final int hz, final int floors) {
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
				// a continuous stile behind the ladder and a clear dismount on the upper floor
				for (int y = top - 3; y <= top; y++) {
					b.axis(hx, y, -hz + 1, s.frame(), Direction.Axis.Y);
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
		for (int side : new int[] {-1, 1}) {
			b.axis(side, 1, hz, s.frame(), Direction.Axis.Y);
			b.axis(side, 3, hz, s.frame(), Direction.Axis.Y);
		}
		b.axis(0, 3, hz, s.frame(), Direction.Axis.X);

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
}
