package life.shizune.mistinn.world;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BellAttachType;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** A watchpost: a stone tower with a deck, and the shed beside it. */
public final class Watchpost {
	private Watchpost() {
	}

	/** Height of the watchpost's lookout deck above the ground. */
	private static final int DECK = 10;

	/**
	 * 霧中崗哨: a stone watchtower on a battered plinth, with a sleeping floor and a timber lookout
	 * under a hipped roof. The watcher barricaded the door and poured a line of salt inside it;
	 * the barricade is splintered across the grass, the salt line is broken, claw marks rake the
	 * east wall and the roof is torn open on that side. The alarm bell still hangs under the roof
	 * beam, the bed is made, and salt footprints lead from the door into the mist and stop.
	 */
	public static void watchpost(final Builder start) {
		Builder b = start.anyTurn();
		b.clear(-3, 1, -3, 3, DECK + 7, 3);

		// the plinth, flared at the foot
		for (int x = -3; x <= 3; x++) {
			for (int z = -3; z <= 3; z++) {
				b.set(x, 0, z, b.pick(Blocks.COBBLESTONE, Blocks.STONE_BRICKS, Blocks.MOSSY_COBBLESTONE, Blocks.STONE_BRICKS));
				b.footing(x, z, Blocks.COBBLESTONE, 10);
				int ring = Math.max(Math.abs(x), Math.abs(z));
				if (ring == 3 && !(x == 0 && z == -3)) {
					if (Math.abs(x) == 3 && Math.abs(z) == 3) {
						b.set(x, 1, z, Blocks.MOSSY_COBBLESTONE);
					} else {
						Direction in = Math.abs(x) == 3 ? (x > 0 ? Direction.WEST : Direction.EAST) : (z > 0 ? Direction.NORTH : Direction.SOUTH);
						b.stairs(x, 1, z, b.chance(0.3F) ? Blocks.MOSSY_STONE_BRICK_STAIRS : Blocks.STONE_BRICK_STAIRS, in, false);
					}
				}
			}
		}

		// the tower: polished corners, worn walls, a moulding at the sleeping floor
		for (int y = 1; y < DECK; y++) {
			for (int x = -2; x <= 2; x++) {
				for (int z = -2; z <= 2; z++) {
					if (Math.abs(x) != 2 && Math.abs(z) != 2) {
						continue;
					}
					boolean corner = Math.abs(x) == 2 && Math.abs(z) == 2;
					Block block;
					if (corner) {
						block = y <= 2 && b.chance(0.4F) ? Blocks.MOSSY_STONE_BRICKS : Blocks.POLISHED_ANDESITE;
					} else if (y == 5) {
						block = Blocks.CHISELED_STONE_BRICKS;
					} else {
						block = towerStone(b, y);
					}
					b.set(x, y, z, block);
				}
			}
		}
		// claw marks: two long gouges raked down the east wall, one torn right through
		for (int i = 0; i < 2; i++) {
			int z = i == 0 ? -1 : 1;
			int topY = 8 - i;
			for (int y = topY; y > topY - 4; y--) {
				b.set(2, y, z, y == topY - 1 && i == 0 ? Blocks.AIR : Blocks.CRACKED_DEEPSLATE_TILES);
			}
		}
		// the doorway, a lintel over it, slits and windows
		b.clear(0, 1, -5, 0, 2, -2);
		for (int z = -5; z <= -2; z++) {
			b.footing(0, z, Blocks.COBBLESTONE, 10);
			b.set(0, 0, z, Blocks.POLISHED_ANDESITE);
		}
		for (int side : new int[] {-1, 1}) {
			b.fill(side, 1, -3, side, 3, -3, Blocks.STRIPPED_SPRUCE_LOG);
			b.stairs(side, 4, -3, Blocks.DEEPSLATE_TILE_STAIRS, Direction.SOUTH, false);
		}
		b.stairs(0, 3, -3, Blocks.STONE_BRICK_STAIRS, Direction.SOUTH, true);
		b.set(2, 3, 0, Blocks.AIR);
		b.set(-2, 3, 0, Blocks.AIR);
		for (Direction side : new Direction[] {Direction.EAST, Direction.WEST, Direction.NORTH}) {
			b.set(side.getStepX() * 2, 7, side.getStepZ() * 2, b.chance(0.6F) ? Blocks.GLASS_PANE : Blocks.AIR);
		}

		// ground floor: flagstones, the broken salt line across the threshold, firewood
		for (int x = -1; x <= 1; x++) {
			for (int z = -1; z <= 1; z++) {
				b.set(x, 0, z, b.chance(0.3F) ? Blocks.CRACKED_STONE_BRICKS : Blocks.STONE_BRICKS);
			}
		}
		b.set(-1, 0, -1, Blocks.CALCITE);
		b.set(1, 0, -1, Blocks.CALCITE);
		b.set(0, 0, -1, Blocks.GRAVEL); // where something crossed it
		b.axis(-1, 1, 1, Blocks.STRIPPED_SPRUCE_LOG, Direction.Axis.Z);
		b.axis(-1, 2, 1, Blocks.STRIPPED_SPRUCE_LOG, Direction.Axis.Z);
		b.set(1, 1, 1, Blocks.CAULDRON);
		b.slab(-1, 1, -1, Blocks.SPRUCE_SLAB, false); // what is left of the barricade inside

		// the ladder, up the south wall through both floors
		for (int y = 1; y <= DECK; y++) {
			b.facing(0, y, 1, Blocks.LADDER, Direction.NORTH);
		}

		// sleeping floor: a made bed, the watch log's lectern, burnt-down candles
		for (int x = -1; x <= 1; x++) {
			for (int z = -1; z <= 1; z++) {
				if (!(x == 0 && z == 1)) {
					b.set(x, 5, z, Blocks.SPRUCE_PLANKS);
				}
			}
		}
		b.bed(-1, 6, 0, Blocks.BED.white(), Direction.SOUTH);
		b.facing(1, 6, 0, Blocks.LECTERN, Direction.WEST);
		b.candles(1, 6, -1, Blocks.CANDLE, 3, false);
		b.set(0, 8, 0, Blocks.COBWEB);

		// the lookout: a plank deck overhanging on corbels, a fence parapet, a hipped roof
		for (int x = -3; x <= 3; x++) {
			for (int z = -3; z <= 3; z++) {
				int ring = Math.max(Math.abs(x), Math.abs(z));
				if (x == 0 && z == 1) {
					continue;
				}
				if (ring < 3) {
					b.set(x, DECK, z, Blocks.SPRUCE_PLANKS);
				} else {
					b.slab(x, DECK, z, Blocks.SPRUCE_SLAB, true);
					Direction in = Math.abs(x) == 3 ? (x > 0 ? Direction.WEST : Direction.EAST) : (z > 0 ? Direction.NORTH : Direction.SOUTH);
					if (Math.abs(x) == 3 && Math.abs(z) == 3) {
						b.set(x, DECK - 1, z, Blocks.POLISHED_ANDESITE);
					} else {
						b.stairs(x, DECK - 1, z, Blocks.STONE_BRICK_STAIRS, in, true);
					}
				}
			}
		}
		for (int x = -3; x <= 3; x++) {
			for (int z = -3; z <= 3; z++) {
				if (Math.max(Math.abs(x), Math.abs(z)) != 3) {
					continue;
				}
				boolean corner = Math.abs(x) == 3 && Math.abs(z) == 3;
				if (corner) {
					int tall = x == 3 && z == 3 ? 1 : 3; // the east side was torn open
					for (int y = DECK + 1; y <= DECK + tall; y++) {
						b.set(x, y, z, Blocks.STRIPPED_SPRUCE_LOG);
					}
				} else if (!(x == 3 && b.chance(0.6F))) {
					b.set(x, DECK + 1, z, Blocks.SPRUCE_FENCE);
				}
			}
		}
		for (int level = 0; level <= 3; level++) {
			int r = 3 - level;
			int y = DECK + 4 + level;
			for (int x = -r; x <= r; x++) {
				for (int z = -r; z <= r; z++) {
					if (Math.max(Math.abs(x), Math.abs(z)) != r) {
						continue;
					}
					if (x >= 1 && z >= -1 && level <= 2) {
						continue; // torn away
					}
					if (r == 0) {
						b.slab(0, y, 0, Blocks.SPRUCE_SLAB, false);
						continue;
					}
					Direction in = Math.abs(x) >= Math.abs(z) ? (x > 0 ? Direction.WEST : Direction.EAST) : (z > 0 ? Direction.NORTH : Direction.SOUTH);
					b.stairs(x, y, z, Blocks.SPRUCE_STAIRS, in, false);
				}
			}
		}
		b.set(0, DECK + 8, 0, Blocks.LIGHTNING_ROD.waxed().weathered());
		// the tie beam: the lantern and the alarm bell hang from it
		for (int x = -2; x <= 0; x++) {
			b.axis(x, DECK + 4, 0, Blocks.STRIPPED_SPRUCE_LOG, Direction.Axis.X);
		}
		b.hanging(-1, DECK + 3, 0, Blocks.SOUL_LANTERN);
		b.set(0, DECK + 3, 0, Blocks.BELL.defaultBlockState()
			.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH)
			.setValue(BlockStateProperties.BELL_ATTACHMENT, BellAttachType.CEILING));
		b.container(-1, DECK + 1, -1, Blocks.CHEST, Direction.SOUTH, "chests/watchpost");
		b.candles(-2, DECK + 1, 2, Blocks.CANDLE, 2, false);

		// outside: the barricade's splinters, the torn roof, a cold fire, a broken palisade
		b.onGround(-1, -4, Blocks.SPRUCE_TRAPDOOR.defaultBlockState(), 3);
		b.onGround(1, -5, Blocks.SPRUCE_TRAPDOOR.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST), 3);
		b.onGround(2, -4, Blocks.SPRUCE_SLAB.defaultBlockState(), 3);
		b.onGround(5, 1, Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH), 3);
		b.onGround(6, -1, Blocks.SPRUCE_SLAB.defaultBlockState(), 3);
		b.onGround(4, 3, Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST), 3);
		b.onGround(-4, -5, Blocks.CAMPFIRE.defaultBlockState().setValue(BlockStateProperties.LIT, false), 3);
		b.onGround(-5, -6, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X), 3);
		watchpostShed(b);
		b.approach(0, -4, Direction.NORTH, 5, Blocks.STONE_BRICKS, Blocks.STONE_BRICK_STAIRS);
		for (int i = 0; i < 14; i++) {
			double a = Math.PI * (0.15 + i * 0.075);
			int x = (int) Math.round(Math.cos(a) * 6.0);
			int z = (int) Math.round(Math.sin(a) * 6.0);
			if (b.chance(0.7F)) {
				b.onGround(x, z, Blocks.SPRUCE_FENCE.defaultBlockState(), 3);
			}
		}
		// salt footprints out of the door, into the mist, and then nothing
		for (int z = -4; z >= -12; z--) {
			b.cover((z & 1) == 0 ? 0 : -1, z, Blocks.CALCITE, 3);
		}
		b.bury(4, 5, 10, "archaeology/watchpost");
		b.settle();
	}

	/** A lean-to against the west wall: firewood stacked for a watch that never ended. */
	private static void watchpostShed(final Builder b) {
		b.clear(-5, 1, -1, -4, 3, 2);
		for (int x = -5; x <= -4; x++) {
			for (int z = -1; z <= 2; z++) {
				b.set(x, 0, z, b.pick(Blocks.COARSE_DIRT, Blocks.PACKED_MUD, Blocks.COBBLESTONE));
				b.footing(x, z, Blocks.COBBLESTONE, 6);
			}
		}
		for (int z = -1; z <= 2; z += 3) {
			b.set(-5, 1, z, Blocks.SPRUCE_FENCE);
			b.set(-5, 2, z, Blocks.SPRUCE_FENCE);
		}
		for (int z = -1; z <= 2; z++) {
			b.stairs(-5, 3, z, Blocks.SPRUCE_STAIRS, Direction.EAST, false);
			b.stairs(-4, 3, z, Blocks.SPRUCE_STAIRS, Direction.EAST, true);
			b.stairs(-3, 3, z, Blocks.SPRUCE_STAIRS, Direction.EAST, false);
		}
		for (int z = 0; z <= 1; z++) {
			b.axis(-4, 1, z, Blocks.STRIPPED_SPRUCE_LOG, Direction.Axis.Z);
			b.axis(-4, 2, z, b.chance(0.5F) ? Blocks.SPRUCE_LOG : Blocks.STRIPPED_SPRUCE_LOG, Direction.Axis.Z);
		}
		b.axis(-5, 1, 1, Blocks.SPRUCE_LOG, Direction.Axis.Y); // the chopping block
		b.set(-4, 1, -1, Blocks.DECORATED_POT);
	}

	/** Stone for a wall, worn harder near the ground. */
	private static Block towerStone(final Builder b, final int y) {
		float roll = b.random().nextFloat();
		if (y <= 2) {
			return roll < 0.3F ? Blocks.MOSSY_STONE_BRICKS : roll < 0.45F ? Blocks.CRACKED_STONE_BRICKS : roll < 0.55F ? Blocks.MOSSY_COBBLESTONE : Blocks.STONE_BRICKS;
		}
		if (y <= 6) {
			return roll < 0.1F ? Blocks.MOSSY_STONE_BRICKS : roll < 0.22F ? Blocks.CRACKED_STONE_BRICKS : Blocks.STONE_BRICKS;
		}
		return roll < 0.2F ? Blocks.CRACKED_STONE_BRICKS : roll < 0.25F ? Blocks.ANDESITE : Blocks.STONE_BRICKS;
	}
}
