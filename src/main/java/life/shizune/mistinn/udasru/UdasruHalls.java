package life.shizune.mistinn.udasru;

import life.shizune.mistinn.udasru.UdasruBuild.Style;
import life.shizune.mistinn.station.StaffRole;
import life.shizune.mistinn.world.Builder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.state.properties.BellAttachType;
import static life.shizune.mistinn.udasru.UdasruBuild.BRONZE;
import static life.shizune.mistinn.udasru.UdasruBuild.STONE;
import static life.shizune.mistinn.udasru.UdasruBuild.STONE_SLAB;
import static life.shizune.mistinn.udasru.UdasruBuild.STONE_STAIRS;
import static life.shizune.mistinn.udasru.UdasruBuild.STONE_WALL;
import static life.shizune.mistinn.udasru.UdasruBuild.TILES;
import static life.shizune.mistinn.udasru.UdasruBuild.TILE_STAIRS;
import static life.shizune.mistinn.udasru.UdasruBuild.TIMBER;
import static life.shizune.mistinn.udasru.UdasruBuild.candle;
import static life.shizune.mistinn.udasru.UdasruBuild.houseShell;
import static life.shizune.mistinn.udasru.UdasruBuild.person;
import static life.shizune.mistinn.udasru.UdasruTowers.bell;
import static life.shizune.mistinn.udasru.UdasruTowers.roofPyramid;

/** The capital's great buildings: the great tower, the halls, the library and the palace, the tea house, the stelae and the market stalls. */
public final class UdasruHalls {
	private UdasruHalls() {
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
