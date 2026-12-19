package life.shizune.mistinn.udasru;

import life.shizune.mistinn.world.Builder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BellAttachType;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import static life.shizune.mistinn.udasru.UdasruBuild.BRONZE;
import static life.shizune.mistinn.udasru.UdasruBuild.STONE;
import static life.shizune.mistinn.udasru.UdasruBuild.STONE_SLAB;
import static life.shizune.mistinn.udasru.UdasruBuild.STONE_STAIRS;
import static life.shizune.mistinn.udasru.UdasruBuild.STONE_WALL;
import static life.shizune.mistinn.udasru.UdasruBuild.TILES;
import static life.shizune.mistinn.udasru.UdasruBuild.TILE_SLAB;
import static life.shizune.mistinn.udasru.UdasruBuild.TILE_STAIRS;
import static life.shizune.mistinn.udasru.UdasruBuild.TIMBER;
import static life.shizune.mistinn.udasru.UdasruBuild.candle;

/** Udasru's bell towers, the road up to them, and the shrines where the great bells hang. */
public final class UdasruTowers {
	private UdasruTowers() {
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
		// rest platforms facing the ladder, the middle strip clear from the threshold to the first rung
		for (int y : new int[] {7, 14, 21}) {
			b.fill(-3, y, -2, 3, y, 2, Blocks.SPRUCE_PLANKS);
			b.axis(0, y, -2, TIMBER, Direction.Axis.X);
			for (int side : new int[] {-1, 1}) {
				b.fill(Math.min(side * 2, side * 3), y, -3, Math.max(side * 2, side * 3), y, -3, STONE);
				b.set(side * 2, y + 1, 2, Blocks.BARREL);
			}
		}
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
	static void roofPyramid(final Builder b, final int y0, final int half) {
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
	static BlockPos bell(final Builder b, final int x, final int y, final int z, final BellAttachType attach) {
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
}
