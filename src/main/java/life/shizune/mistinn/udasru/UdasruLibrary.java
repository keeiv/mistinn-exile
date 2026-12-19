package life.shizune.mistinn.udasru;

import static life.shizune.mistinn.udasru.UdasruLandmarks.PLASTER;
import static life.shizune.mistinn.udasru.UdasruLandmarks.STAIRS;
import static life.shizune.mistinn.udasru.UdasruLandmarks.STONE;
import static life.shizune.mistinn.udasru.UdasruLandmarks.TILES;
import static life.shizune.mistinn.udasru.UdasruLandmarks.TILE_STAIRS;
import static life.shizune.mistinn.udasru.UdasruLandmarks.archWindow;
import static life.shizune.mistinn.udasru.UdasruLandmarks.clearDown;
import static life.shizune.mistinn.udasru.UdasruLandmarks.column;
import static life.shizune.mistinn.udasru.UdasruLandmarks.steepRoof;

import life.shizune.mistinn.registry.MistinnBlocks;
import life.shizune.mistinn.station.StaffRole;
import life.shizune.mistinn.world.Builder;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;

/** The Great Library of Udasru, kept apart from the other landmarks only for length. */
public final class UdasruLibrary {
	private UdasruLibrary() {
	}

	/** The Great Library: a buttressed hall with a portico and pediment, a lantern on its ridge, shelves within. */
	public static void build(final Builder b) {
		int hx = 12;
		int hz = 8;
		clearDown(b, -hx - 3, 1, -hz - 2, hx + 3, 30, hz + 7);
		for (int x = -hx - 2; x <= hx + 2; x++) {
			for (int z = -hz - 1; z <= hz + 6; z++) {
				b.footing(x, z, STONE, 30);
				b.set(x, 0, z, STONE);
			}
		}
		for (int y = 1; y <= 11; y++) {
			for (int x = -hx; x <= hx; x++) {
				b.set(x, y, -hz, STONE);
				b.set(x, y, hz, STONE);
			}
			for (int z = -hz; z <= hz; z++) {
				b.set(-hx, y, z, STONE);
				b.set(hx, y, z, STONE);
			}
		}
		// buttresses down the long sides, tall windows between
		for (int x = -hx; x <= hx; x += 4) {
			for (int y = 1; y <= 10; y++) {
				int out = y <= 4 ? 2 : y <= 8 ? 1 : 0;
				for (int d = 1; d <= out; d++) {
					b.set(x, y, -hz - d, STONE);
					b.set(x, y, hz + d, STONE);
				}
			}
			b.stairs(x, 5, -hz - 2, STAIRS, Direction.SOUTH, false);
			b.stairs(x, 9, -hz - 1, STAIRS, Direction.SOUTH, false);
		}
		for (int x = -hx + 2; x <= hx - 2; x += 4) {
			archWindow(b, x, 3, -hz, Direction.NORTH, 6);
		}
		// the portico: four columns under a pediment
		for (int x = -5; x <= 5; x += 3) {
			column(b, x, hz + 4, 1, 8);
		}
		b.fill(-6, 10, hz + 1, 6, 10, hz + 5, STONE);
		for (int i = 0; i <= 6; i++) {
			for (int x = -6 + i; x <= 6 - i; x++) {
				b.set(x, 11 + i, hz + 5, i == 6 - Math.abs(x) && x != 0 ? STONE : x == 6 - i || x == -6 + i ? STONE : PLASTER);
			}
		}
		for (int x = -2; x <= 2; x++) {
			b.stairs(x, 0, hz + 6, STAIRS, Direction.NORTH, false);
		}
		b.clear(-1, 1, hz, 1, 4, hz);
		b.door(-1, 1, hz, Blocks.DARK_OAK_DOOR, Direction.SOUTH, false);
		b.door(1, 1, hz, Blocks.DARK_OAK_DOOR, Direction.SOUTH, false);
		b.door(0, 1, hz, Blocks.DARK_OAK_DOOR, Direction.SOUTH, false);
		// the roof and its lantern; the long walls rise a course more, up under the roof's second row
		for (int x = -hx; x <= hx; x++) {
			b.set(x, 12, -hz, PLASTER);
			b.set(x, 12, hz, PLASTER);
		}
		for (int i = 0; i <= hz + 1; i++) {
			int zn = -hz - 1 + i;
			int zs = hz + 1 - i;
			if (zn > zs) {
				break;
			}
			for (int x = -hx - 1; x <= hx + 1; x++) {
				if (zn == zs) {
					b.set(x, 12 + i, zn, TILES);
				} else {
					b.stairs(x, 12 + i, zn, TILE_STAIRS, Direction.SOUTH, false);
					b.stairs(x, 12 + i, zs, TILE_STAIRS, Direction.NORTH, false);
				}
			}
			if (i > 0) {
				for (int z = zn; z <= zs; z++) {
					b.set(-hx, 11 + i, z, PLASTER);
					b.set(hx, 11 + i, z, PLASTER);
				}
			}
		}
		Builder lantern = new Builder(b.level(), b.at(0, 12 + hz + 1, 0), b.random());
		for (int x = -2; x <= 2; x++) {
			for (int z = -2; z <= 2; z++) {
				for (int y = 1; y <= 4; y++) {
					boolean corner = Math.abs(x) == 2 && Math.abs(z) == 2;
					lantern.set(x, y, z, corner ? STONE : Math.abs(x) == 2 || Math.abs(z) == 2 ? Blocks.GLASS_PANE : Blocks.AIR);
				}
			}
		}
		// the ridge lantern stands on a post (it stood on the air inside the cupola)
		lantern.set(0, 1, 0, MistinnBlocks.UDASRU_STONE_BRICK_WALL);
		lantern.set(0, 2, 0, Blocks.LANTERN);
		steepRoof(lantern, 5, 3, 2);
		// the lantern room's panes join into whole windows (this builder's own pieces are joined by itself)
		lantern.settle();
		// inside: shelves, reading tables, the Chronicler's desk
		for (int x = -hx + 2; x <= hx - 2; x++) {
			if (Math.abs(x) <= 1) {
				continue;
			}
			b.fill(x, 1, -hz + 1, x, 5, -hz + 1, Blocks.BOOKSHELF);
		}
		for (int x = -8; x <= 8; x += 4) {
			if (x == 0) {
				// a clear sight line from the doors to the chronicler, a cross aisle between the stacks
				b.fill(-1, 1, -5, 1, 1, 5, Blocks.CARPET.blue());
			} else {
				b.fill(x, 1, -3, x, 4, -1, Blocks.BOOKSHELF);
				b.fill(x, 1, 1, x, 4, 3, Blocks.BOOKSHELF);
				b.axis(x, 4, 0, UdasruBuild.TIMBER, Direction.Axis.Z);
			}
		}
		b.facing(-2, 1, -5, Blocks.LECTERN, Direction.SOUTH);
		b.facing(2, 1, -5, Blocks.LECTERN, Direction.SOUTH);
		b.fill(-1, 1, -6, 1, 1, -6, Blocks.DARK_OAK_PLANKS);
		b.candles(-1, 2, -6, Blocks.DYED_CANDLE.white(), 3, true);
		b.set(1, 2, -6, Blocks.FLOWER_POT);
		// reading tables down the aisles between the shelves, a bench each side
		for (int x = -6; x <= 6; x += 12) {
			for (int z : new int[] {-5, 5}) {
				if (x == 6 && z == 5) {
					// where the townswoman reads, standing
					continue;
				}
				b.slab(x, 1, z, Blocks.SPRUCE_SLAB, true);
				b.facing(x - 1, 1, z, Blocks.SPRUCE_STAIRS, Direction.EAST);
				b.facing(x + 1, 1, z, Blocks.SPRUCE_STAIRS, Direction.WEST);
			}
		}
		// lanterns on chains from the ridge, over the aisles (hung at the walls' height they had nothing above them)
		for (int x = -9; x <= 9; x += 6) {
			for (int y = 11; y <= 12 + hz; y++) {
				b.axis(x, y, 0, Blocks.IRON_CHAIN, Direction.Axis.Y);
			}
			b.hanging(x, 10, 0, Blocks.LANTERN);
		}
		b.settle();
		UdasruBuild.person(b, StaffRole.CHRONICLER, 0, 1, -4, 180.0F, 3);
		UdasruBuild.person(b, StaffRole.TOWNSWOMAN, 6, 1, 5, 0.0F, 4);
	}
}
