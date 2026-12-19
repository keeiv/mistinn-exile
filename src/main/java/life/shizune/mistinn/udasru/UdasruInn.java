package life.shizune.mistinn.udasru;

import life.shizune.mistinn.registry.MistinnBlocks;
import life.shizune.mistinn.world.Builder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * 霧宿 as the epic finds it, years on: the inn the hunters who never went home built in the fog, grown with them. A
 * long hall of mist pine and pod copper under a patched roof, two floors, a porch with the lamp that is always lit and
 * the golden bell beside it; inside, the hearth, the long table, the wall of number tags, and up the stair the rooms; out
 * the back 小鈴's herb beds and the well. Origin on the ground at its middle, the door to the south.
 */
public final class UdasruInn {
	private static final int HX = 7;
	private static final int HZ = 5;
	/** Where a hunter stands at its door, from the origin. */
	public static final BlockPos DOOR = new BlockPos(0, 1, HZ + 3);
	/** Where the hearth burns, from the origin. */
	public static final BlockPos HEARTH = new BlockPos(-HX + 1, 1, 0);
	/** Where 3412 wakes: their room upstairs. */
	public static final BlockPos BED = new BlockPos(HX - 2, 6, -HZ + 1);

	private static final Block WALL = Blocks.SPRUCE_PLANKS;
	private static final Block FRAME = Blocks.DARK_OAK_LOG;

	private UdasruInn() {
	}

	public static void build(final Builder b) {
		b.clear(-HX - 3, 1, -HZ - 8, HX + 3, 16, HZ + 5);
		for (int x = -HX - 2; x <= HX + 2; x++) {
			for (int z = -HZ - 7; z <= HZ + 4; z++) {
				b.footing(x, z, Blocks.COBBLESTONE, 16);
				boolean inside = Math.abs(x) <= HX && Math.abs(z) <= HZ;
				b.set(x, 0, z, inside ? Blocks.SPRUCE_PLANKS : z > HZ ? Blocks.DIRT_PATH : Blocks.GRASS_BLOCK);
			}
		}
		// two floors of mist pine on a course of stone between log posts, a band of pod copper between them
		for (int y = 1; y <= 9; y++) {
			Block course = y == 1 ? Blocks.STONE_BRICKS : y == 5 ? Blocks.CUT_COPPER.waxed().weathered() : WALL;
			for (int x = -HX; x <= HX; x++) {
				b.set(x, y, -HZ, course);
				b.set(x, y, HZ, course);
			}
			for (int z = -HZ; z <= HZ; z++) {
				b.set(-HX, y, z, course);
				b.set(HX, y, z, course);
			}
			if (y > 1) {
				for (int[] c : new int[][] {{-HX, -HZ}, {HX, -HZ}, {-HX, HZ}, {HX, HZ}, {0, -HZ}, {-2, HZ}, {2, HZ}, {-HX, 0}, {HX, 0}}) {
					b.axis(c[0], y, c[1], FRAME, Direction.Axis.Y);
				}
			}
		}
		// windows two high on both floors, a sill outside under each (none on the west, where the chimney stands)
		for (int y0 = 2; y0 <= 7; y0 += 5) {
			for (int x = -5; x <= 5; x += 10) {
				window(b, x, y0, -HZ, x, -HZ - 1, Direction.NORTH);
			}
			for (int x : y0 == 2 ? new int[] {-5, -4, 4, 5} : new int[] {-5, -3, 3, 5}) {
				window(b, x, y0, HZ, x, HZ + 1, Direction.SOUTH);
			}
			for (int z = -2; z <= 2; z += 4) {
				window(b, HX, y0, z, HX + 1, z, Direction.EAST);
			}
		}
		// the door under a lintel, a sidelight each side
		b.axis(0, 3, HZ, FRAME, Direction.Axis.X);
		b.door(0, 1, HZ, Blocks.SPRUCE_DOOR, Direction.SOUTH, false);
		for (int x = -1; x <= 1; x += 2) {
			b.set(x, 1, HZ, Blocks.GLASS_PANE);
			b.set(x, 2, HZ, Blocks.GLASS_PANE);
			b.set(x, 3, HZ, WALL);
		}
		// the upper floor, and the stair up along the east wall: five steps, the last one in the floor, a rail round its well
		b.fill(-HX + 1, 5, -HZ + 1, HX - 1, 5, HZ - 1, Blocks.SPRUCE_PLANKS);
		for (int i = 0; i < 5; i++) {
			b.stairs(HX - 1, 1 + i, HZ - 1 - i, Blocks.SPRUCE_STAIRS, Direction.NORTH, false);
			if (i > 0) {
				b.axis(HX - 1, i, HZ - 1 - i, FRAME, Direction.Axis.Z);
			}
			if (i < 4) {
				b.set(HX - 1, 5, HZ - 1 - i, Blocks.AIR);
			}
		}
		for (int z = 1; z <= HZ - 1; z++) {
			b.set(HX - 2, 6, z, Blocks.SPRUCE_FENCE);
		}
		// the ceiling under the roof, on a beam the lanterns upstairs hang from
		b.fill(-HX + 1, 10, -HZ + 1, HX - 1, 10, HZ - 1, Blocks.SPRUCE_PLANKS);
		for (int x = -HX + 1; x <= HX - 1; x++) {
			b.axis(x, 10, 0, FRAME, Direction.Axis.X);
		}
		// one more course along the long walls: the roof's second row sits a block above their top, and the eaves outside
		for (int x = -HX; x <= HX; x++) {
			b.set(x, 10, -HZ, WALL);
			b.set(x, 10, HZ, WALL);
		}
		// the roof: pitched east to west, patched with copper
		for (int i = 0; i <= HZ + 1; i++) {
			int zn = -HZ - 1 + i;
			int zs = HZ + 1 - i;
			if (zn > zs) {
				break;
			}
			for (int x = -HX - 1; x <= HX + 1; x++) {
				Block stairs = b.chance(0.15F) ? Blocks.SPRUCE_STAIRS : b.chance(0.5F) ? Blocks.CUT_COPPER_STAIRS.waxed().oxidized()
					: Blocks.CUT_COPPER_STAIRS.waxed().weathered();
				if (zn == zs) {
					b.set(x, 10 + i, zn, Blocks.CUT_COPPER.waxed().oxidized());
				} else {
					b.stairs(x, 10 + i, zn, stairs, Direction.SOUTH, false);
					b.stairs(x, 10 + i, zs, stairs, Direction.NORTH, false);
				}
			}
			// the gables, up to and under each step of the roof, a king post up their middle
			if (i > 0) {
				for (int z = zn; z <= zs; z++) {
					for (int x = -HX; x <= HX; x += 2 * HX) {
						if (z == 0) {
							b.axis(x, 9 + i, z, FRAME, Direction.Axis.Y);
						} else {
							b.set(x, 9 + i, z, WALL);
						}
					}
				}
			}
		}
		// the chimney outside the west wall, a shoulder either side of it, drawing through the wall from the hearth
		for (int y = 1; y <= 18; y++) {
			b.set(-HX - 1, y, 0, Blocks.STONE_BRICKS);
		}
		for (int z = -1; z <= 1; z += 2) {
			for (int y = 1; y <= 5; y++) {
				b.set(-HX - 1, y, z, Blocks.STONE_BRICKS);
			}
			b.stairs(-HX - 1, 6, z, MistinnBlocks.UDASRU_STONE_BRICK_STAIRS, z < 0 ? Direction.SOUTH : Direction.NORTH, false);
		}
		b.set(-HX - 1, 19, 0, Blocks.CAMPFIRE);

		// the hearth on the west wall, a candle on a ledge either side
		b.fill(-HX + 1, 1, -1, -HX + 1, 4, 1, Blocks.STONE_BRICKS);
		b.set(HEARTH.getX(), 1, 0, Blocks.CAMPFIRE);
		b.set(HEARTH.getX(), 2, 0, Blocks.AIR);
		for (int z = -2; z <= 2; z += 4) {
			b.slab(-HX + 1, 3, z, MistinnBlocks.UDASRU_STONE_BRICK_SLAB, true);
			UdasruBuild.candle(b, -HX + 1, 4, z);
		}
		// the long table, a bench each side
		for (int x = -3; x <= 3; x++) {
			b.slab(x, 1, 0, Blocks.SPRUCE_SLAB, true);
			b.stairs(x, 1, -1, Blocks.SPRUCE_STAIRS, Direction.NORTH, false);
			b.stairs(x, 1, 1, Blocks.SPRUCE_STAIRS, Direction.SOUTH, false);
		}
		UdasruBuild.candle(b, -1, 2, 0);
		b.set(2, 2, 0, Blocks.FLOWER_POT);
		UdasruBuild.candle(b, -3, 2, 0);
		// the wall of number tags, on the north wall
		for (int x = -3; x <= 3; x++) {
			for (int y = 2; y <= 4; y++) {
				if ((x + y & 1) == 0) {
					b.facing(x, y, -HZ + 1, Blocks.SPRUCE_WALL_SIGN, Direction.SOUTH);
				}
			}
		}
		// the counter by the stair, the stores behind it
		for (int x = 2; x <= 4; x++) {
			b.slab(x, 1, HZ - 2, Blocks.SPRUCE_SLAB, true);
		}
		UdasruBuild.candle(b, 2, 2, HZ - 2);
		b.set(3, 1, HZ - 1, Blocks.BARREL);
		b.set(2, 1, HZ - 1, Blocks.BARREL);
		b.container(4, 1, HZ - 1, Blocks.CHEST, Direction.NORTH, "chests/udasru_house");
		b.hanging(-2, 4, 0, Blocks.LANTERN);
		b.hanging(3, 4, 0, Blocks.LANTERN);

		// a runner marks the turn from the entry to the stairs, clear of where the doors swing
		for (int x = -5; x <= 4; x++) {
			b.set(x, 6, 0, Blocks.CARPET.red());
		}
		b.set(5, 1, 2, Blocks.CARPET.red());
		b.set(5, 1, 3, Blocks.CARPET.red());
		// upstairs: a corridor along the middle, four rooms behind plank partitions, each with its door
		for (int x = -HX + 1; x <= HX - 2; x++) {
			for (int y = 6; y <= 9; y++) {
				b.set(x, y, -1, WALL);
				if (x < HX - 2) {
					b.set(x, y, 1, WALL);
				}
			}
		}
		for (int y = 6; y <= 9; y++) {
			for (int z = 2; z <= HZ - 1; z++) {
				b.set(0, y, -z, WALL);
				b.set(0, y, z, WALL);
			}
		}
		for (int x = -3; x <= 3; x += 6) {
			b.door(x, 6, -1, Blocks.SPRUCE_DOOR, Direction.NORTH, false);
			b.door(x, 6, 1, Blocks.SPRUCE_DOOR, Direction.SOUTH, false);
		}
		// 3412's room (north-east), and the others
		b.bed(BED.getX(), BED.getY(), BED.getZ(), Blocks.BED.lightBlue(), Direction.NORTH);
		b.set(4, 6, -4, Blocks.BARREL);
		UdasruBuild.candle(b, 4, 7, -4);
		b.facing(1, 6, -4, Blocks.CHEST, Direction.SOUTH);
		b.bed(-5, 6, -4, Blocks.BED.cyan(), Direction.NORTH);
		b.set(-4, 6, -4, Blocks.BARREL);
		b.facing(-1, 6, -4, Blocks.CHEST, Direction.SOUTH);
		b.bed(-5, 6, 4, Blocks.BED.white(), Direction.SOUTH);
		b.set(-4, 6, 4, Blocks.BARREL);
		b.facing(-1, 6, 4, Blocks.CHEST, Direction.NORTH);
		b.bed(4, 6, 4, Blocks.BED.brown(), Direction.SOUTH);
		b.set(3, 6, 4, Blocks.BARREL);
		b.facing(1, 6, 4, Blocks.CHEST, Direction.NORTH);
		// a lantern in each room and two in the corridor, hung from the ceiling
		for (int[] at : new int[][] {{3, -3}, {-3, -3}, {-3, 3}, {2, 3}, {-3, 0}, {3, 0}}) {
			b.hanging(at[0], 9, at[1], Blocks.LANTERN);
		}

		// the porch under a plank roof: the lamp always lit, the golden bell beside it on a post
		for (int x = -3; x <= 3; x++) {
			b.set(x, 0, HZ + 1, Blocks.SPRUCE_PLANKS);
			b.set(x, 0, HZ + 2, Blocks.SPRUCE_PLANKS);
		}
		for (int x = -3; x <= 3; x += 6) {
			for (int y = 1; y <= 4; y++) {
				b.set(x, y, HZ + 2, Blocks.SPRUCE_FENCE);
			}
		}
		b.set(-2, 1, HZ + 2, Blocks.SPRUCE_FENCE);
		b.set(2, 1, HZ + 2, Blocks.SPRUCE_FENCE);
		for (int x = -3; x <= 3; x++) {
			b.slab(x, 5, HZ + 1, Blocks.SPRUCE_SLAB, false);
			b.slab(x, 5, HZ + 2, Blocks.SPRUCE_SLAB, false);
		}
		b.hanging(1, 4, HZ + 2, Blocks.LANTERN);
		b.hanging(-1, 4, HZ + 2, Blocks.LANTERN);
		b.set(-2, 2, HZ + 2, b.bell());

		// out the back: 小鈴's herb beds, fenced so no one tramples them, water down the middle so they never dry, a gate
		Block[] crops = {Blocks.POTATOES, Blocks.CARROTS, Blocks.BEETROOTS, Blocks.WHEAT};
		for (int x = -HX - 1; x <= -1; x++) {
			for (int z = -HZ - 7; z <= -HZ - 2; z++) {
				boolean edge = x == -HX - 1 || x == -1 || z == -HZ - 7 || z == -HZ - 2;
				if (edge) {
					b.set(x, 0, z, Blocks.GRASS_BLOCK);
					b.set(x, 1, z, Blocks.SPRUCE_FENCE);
				} else if (x == -4) {
					b.set(x, 0, z, Blocks.WATER);
				} else {
					b.set(x, 0, z, Blocks.FARMLAND);
					b.set(x, 1, z, crops[Math.floorMod(x + z, crops.length)]);
				}
			}
		}
		b.facing(-4, 1, -HZ - 2, Blocks.SPRUCE_FENCE_GATE, Direction.SOUTH);
		b.set(-4, 0, -HZ - 2, Blocks.GRASS_BLOCK);
		// the well, roofed on four posts
		for (int x = 2; x <= 4; x++) {
			for (int z = -HZ - 5; z <= -HZ - 3; z++) {
				boolean rim = x != 3 || z != -HZ - 4;
				b.set(x, 0, z, rim ? Blocks.COBBLESTONE : Blocks.WATER);
				if (rim) {
					b.set(x, 1, z, Blocks.COBBLESTONE_WALL);
				}
			}
		}
		for (int x = 2; x <= 4; x += 2) {
			for (int z = -HZ - 5; z <= -HZ - 3; z += 2) {
				b.set(x, 2, z, Blocks.SPRUCE_FENCE);
				b.set(x, 3, z, Blocks.SPRUCE_FENCE);
			}
		}
		for (int x = 2; x <= 4; x++) {
			for (int z = -HZ - 5; z <= -HZ - 3; z++) {
				b.slab(x, 4, z, Blocks.SPRUCE_SLAB, false);
			}
		}
		b.settle();
	}

	/** A window two high in a wall, from {@code y0}, and its sill outside, a trapdoor shut against the top of the block under it. */
	private static void window(final Builder b, final int x, final int y0, final int z, final int sx, final int sz, final Direction facing) {
		b.set(x, y0, z, Blocks.GLASS_PANE);
		b.set(x, y0 + 1, z, Blocks.GLASS_PANE);
		UdasruBuild.sill(b, sx, y0 - 1, sz, facing);
	}
}
