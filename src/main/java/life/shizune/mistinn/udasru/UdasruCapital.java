package life.shizune.mistinn.udasru;

import life.shizune.mistinn.registry.MistinnBlocks;
import life.shizune.mistinn.station.StaffRole;
import life.shizune.mistinn.world.Builder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * The Bell Capital's wall, gates and market. The wall runs round the city at {@link UdasruSites#WALL}, three blocks
 * thick and nine high with a parapet and a tower at every eighth of the round; each gate is an arch five blocks wide
 * with its guards. Pieces are built with their origin at the capital's middle, on its ground.
 */
public final class UdasruCapital {
	private static final int HEIGHT = 9;
	/** Half the width a gate leaves open. */
	private static final int GATE = 3;

	private UdasruCapital() {
	}

	/** The wall's length between two angles (radians, clockwise from the east), with a tower at its start every second length. */
	public static void wall(final Builder site, final double a0, final double a1) {
		Builder b = centred(site);
		// neighbouring sectors may be built in either order: no masonry in the gatehouses
		// or the four diagonal towers, their hollow shafts and ladders included
		int diagonal = (int) Math.round(UdasruSites.WALL / Math.sqrt(2));
		int steps = (int) Math.ceil((a1 - a0) * (UdasruSites.WALL + 2) * 2);
		for (int i = 0; i <= steps; i++) {
			double a = a0 + (a1 - a0) * i / steps;
			for (int t = -1; t <= 1; t++) {
				int x = (int) Math.round(Math.cos(a) * (UdasruSites.WALL + t));
				int z = (int) Math.round(Math.sin(a) * (UdasruSites.WALL + t));
				int dx = Math.abs(x) - diagonal;
				int dz = Math.abs(z) - diagonal;
				if (Math.min(Math.abs(x), Math.abs(z)) <= GATE + 6 || dx * dx + dz * dz <= 11) {
					continue;
				}
				// the grass taken up first and the wall laid from the top down, so nothing it goes over is knocked loose as seeds
				UdasruLandmarks.unplant(b, x, -2, 2, z);
				for (int y = HEIGHT; y >= 0; y--) {
					b.set(x, y, z, y == HEIGHT - 2 ? Blocks.POLISHED_ANDESITE : MistinnBlocks.UDASRU_STONE_BRICKS);
				}
				b.footing(x, z, MistinnBlocks.UDASRU_STONE_BRICKS, 20);
				if (t == 1 && i % 2 == 0) {
					b.set(x, HEIGHT + 1, z, MistinnBlocks.UDASRU_STONE_BRICK_WALL);
				}
			}
		}
		int k = (int) Math.round(a0 / (Math.PI / 8.0));
		if (k % 2 == 0 && k % 4 != 0) {
			tower(b, (int) Math.round(Math.cos(a0) * UdasruSites.WALL), (int) Math.round(Math.sin(a0) * UdasruSites.WALL));
		}
		b.settle();
	}

	/** A round wall tower, seven across, standing above the wall with slit windows and a stepped, tiled cap. */
	private static void tower(final Builder b, final int cx, final int cz) {
		for (int x = -4; x <= 4; x++) {
			for (int z = -4; z <= 4; z++) {
				int r = x * x + z * z;
				if (r > 18) {
					continue;
				}
				UdasruLandmarks.unplant(b, cx + x, -2, 2, cz + z);
				// facing the middle, so each tile stair rises toward the peak
				Direction in = Math.abs(x) >= Math.abs(z) ? (x > 0 ? Direction.WEST : Direction.EAST) : z > 0 ? Direction.NORTH : Direction.SOUTH;
				if (r == 0) {
					b.set(cx, HEIGHT + 8, cz, MistinnBlocks.UDASRU_ROOF_TILES);
				} else if (r <= 2) {
					b.stairs(cx + x, HEIGHT + 8, cz + z, MistinnBlocks.UDASRU_ROOF_TILE_STAIRS, in, false);
				}
				if (r <= 4) {
					b.set(cx + x, HEIGHT + 7, cz + z, MistinnBlocks.UDASRU_ROOF_TILES);
				} else if (r <= 11) {
					b.stairs(cx + x, HEIGHT + 7, cz + z, MistinnBlocks.UDASRU_ROOF_TILE_STAIRS, in, false);
				}
				if (r > 11) {
					// the eaves, a block out past the wall, over a corbel of turned stairs
					b.stairs(cx + x, HEIGHT + 6, cz + z, MistinnBlocks.UDASRU_ROOF_TILE_STAIRS, in, false);
					continue;
				}
				b.set(cx + x, HEIGHT + 6, cz + z, MistinnBlocks.UDASRU_ROOF_TILES);
				boolean rim = r >= 5;
				boolean slit = rim && (x == 0 || z == 0);
				for (int y = HEIGHT + 5; y >= 0; y--) {
					Block block = !rim && y != 0 && y != HEIGHT + 1 ? Blocks.AIR
						: slit && (y == HEIGHT + 3 || y == HEIGHT + 4) ? Blocks.IRON_BARS
						: rim && y == HEIGHT - 2 ? Blocks.POLISHED_ANDESITE : MistinnBlocks.UDASRU_STONE_BRICKS;
					b.set(cx + x, y, cz + z, block);
				}
				b.footing(cx + x, cz + z, MistinnBlocks.UDASRU_STONE_BRICKS, 20);
			}
		}
		// a way cut in from the city; the diagonal wall crosses the middle, so the ladder
		// goes up the opposite side, where its top rung meets the lookout floor
		int inward = cx > 0 ? -1 : 1;
		for (int d = 1; d <= 4; d++) {
			b.clear(cx + inward * d, 1, cz, cx + inward * d, 3, cz);
			b.set(cx + inward * d, 0, cz, Blocks.POLISHED_ANDESITE);
		}
		for (int y = 1; y <= HEIGHT + 1; y++) {
			b.facing(cx - inward * 2, y, cz, Blocks.LADDER, inward == 1 ? Direction.EAST : Direction.WEST);
		}
		b.set(cx, 1, cz + 2, Blocks.BARREL);
		b.set(cx, 2, cz + 2, Blocks.LANTERN);
		b.set(cx, HEIGHT + 9, cz, MistinnBlocks.BELL_BRONZE);
		// hung right under the cap (a block lower it hung from the air of the tower's top room)
		b.hanging(cx, HEIGHT + 5, cz, Blocks.LANTERN);
	}

	/** A gate: an arch through the wall, flanked by towers, a lantern each side and two guards. */
	public static void gate(final Builder site, final UdasruSites.Direction4 way) {
		Builder b = centred(site);
		int cx = way.dx * UdasruSites.WALL;
		int cz = way.dz * UdasruSites.WALL;
		// along: the wall's direction at the gate; across: through it
		int ax = way.dz != 0 ? 1 : 0;
		int az = way.dx != 0 ? 1 : 0;
		Direction out = dir(way.dx, way.dz);
		Direction along = dir(ax, az);
		// the ground under the whole gatehouse taken up first, so its grass goes without seeds
		for (int s = -GATE - 7; s <= GATE + 7; s++) {
			for (int t = -3; t <= 3; t++) {
				UdasruLandmarks.unplant(b, cx + ax * s + way.dx * t, -2, 2, cz + az * s + way.dz * t);
			}
		}
		// the gatehouse between the towers: solid stone to its walk, an arch through it, laid from the top down
		for (int s = -GATE - 1; s <= GATE + 1; s++) {
			for (int t = -2; t <= 2; t++) {
				int x = cx + ax * s + way.dx * t;
				int z = cz + az * s + way.dz * t;
				boolean open = Math.abs(s) <= GATE - 1;
				for (int y = HEIGHT + 1; y >= 0; y--) {
					boolean arch = open && y >= 1 && y <= HEIGHT - 3 + (Math.abs(s) <= 1 ? 1 : 0);
					b.set(x, y, z, arch ? Blocks.AIR : y == HEIGHT - 4 && !open ? Blocks.POLISHED_ANDESITE : MistinnBlocks.UDASRU_STONE_BRICKS);
				}
				b.footing(x, z, MistinnBlocks.UDASRU_STONE_BRICKS, 20);
			}
			// the arch's shoulders, turned stairs under the crown so it reads round
			if (Math.abs(s) == GATE - 1) {
				for (int t = -2; t <= 2; t++) {
					b.stairs(cx + ax * s + way.dx * t, HEIGHT - 2, cz + az * s + way.dz * t, MistinnBlocks.UDASRU_STONE_BRICK_STAIRS,
						s < 0 ? along.getOpposite() : along, true);
				}
			}
		}
		// the gate pavilion on the walk: plaster walls between timber posts, under a tiled roof running along the wall
		for (int s = -GATE; s <= GATE; s++) {
			for (int t = -3; t <= 3; t++) {
				int x = cx + ax * s + way.dx * t;
				int z = cz + az * s + way.dz * t;
				int at = Math.abs(t);
				for (int y = HEIGHT + 2; y <= HEIGHT + 6; y++) {
					b.set(x, y, z, Blocks.AIR);
				}
				if (at == 2) {
					boolean post = Math.abs(s) == GATE || s == 0;
					for (int y = HEIGHT + 2; y <= HEIGHT + 4; y++) {
						if (post) {
							b.axis(x, y, z, MistinnBlocks.UDASRU_TIMBER, Direction.Axis.Y);
						} else {
							b.set(x, y, z, y == HEIGHT + 2 && Math.abs(s) == 1 ? Blocks.GLASS_PANE : MistinnBlocks.UDASRU_PLASTER);
						}
					}
				} else if (at < 2 && Math.abs(s) == GATE) {
					// the gable ends, plaster up under the roof
					for (int y = HEIGHT + 2; y <= HEIGHT + 6 - at; y++) {
						b.set(x, y, z, MistinnBlocks.UDASRU_PLASTER);
					}
				}
				int ry = HEIGHT + 7 - at;
				if (at == 0) {
					b.set(x, ry, z, MistinnBlocks.UDASRU_ROOF_TILES);
				} else {
					b.stairs(x, ry, z, MistinnBlocks.UDASRU_ROOF_TILE_STAIRS, t > 0 ? out.getOpposite() : out, false);
				}
			}
		}
		for (int sign : new int[] {-1, 1}) {
			for (int t = -2; t <= 2; t += 4) {
				b.set(cx + ax * sign * (GATE + 1) + way.dx * t, HEIGHT + 2, cz + az * sign * (GATE + 1) + way.dz * t, MistinnBlocks.UDASRU_STONE_BRICK_WALL);
			}
		}
		// a lantern hung from the ridge inside the pavilion, and one under the arch's crown
		b.hanging(cx, HEIGHT + 6, cz, Blocks.LANTERN);
		b.hanging(cx, HEIGHT - 2, cz, Blocks.LANTERN);
		// the two towers flanking it, five across, with an andesite course, a corbelled cornice and a tiled cap
		for (int sign : new int[] {-1, 1}) {
			int tx = cx + ax * sign * (GATE + 4);
			int tz = cz + az * sign * (GATE + 4);
			for (int u = -2; u <= 2; u++) {
				for (int t = -2; t <= 2; t++) {
					int x = tx + ax * u + way.dx * t;
					int z = tz + az * u + way.dz * t;
					for (int y = HEIGHT + 5; y >= 0; y--) {
						b.set(x, y, z, y == HEIGHT - 4 || y == HEIGHT + 1 ? Blocks.POLISHED_ANDESITE : MistinnBlocks.UDASRU_STONE_BRICKS);
					}
					b.footing(x, z, MistinnBlocks.UDASRU_STONE_BRICKS, 20);
				}
			}
			for (int u = -3; u <= 3; u++) {
				for (int t = -3; t <= 3; t++) {
					int ring = Math.max(Math.abs(u), Math.abs(t));
					int x = tx + ax * u + way.dx * t;
					int z = tz + az * u + way.dz * t;
					if (ring == 3) {
						Direction face = Math.abs(t) == 3 ? (t > 0 ? out : out.getOpposite()) : u > 0 ? along : along.getOpposite();
						// the cornice under the eaves, then the eaves themselves
						b.stairs(x, HEIGHT + 5, z, MistinnBlocks.UDASRU_STONE_BRICK_STAIRS, face.getOpposite(), true);
						b.stairs(x, HEIGHT + 6, z, MistinnBlocks.UDASRU_ROOF_TILE_STAIRS, face.getOpposite(), false);
					} else if (ring == 2) {
						Direction face = Math.abs(t) == 2 ? (t > 0 ? out : out.getOpposite()) : u > 0 ? along : along.getOpposite();
						b.set(x, HEIGHT + 6, z, MistinnBlocks.UDASRU_ROOF_TILES);
						b.stairs(x, HEIGHT + 7, z, MistinnBlocks.UDASRU_ROOF_TILE_STAIRS, face.getOpposite(), false);
					} else {
						b.set(x, HEIGHT + 6, z, MistinnBlocks.UDASRU_ROOF_TILES);
						b.set(x, HEIGHT + 7, z, MistinnBlocks.UDASRU_ROOF_TILES);
						if (ring == 0) {
							b.slab(x, HEIGHT + 8, z, MistinnBlocks.UDASRU_ROOF_TILE_SLAB, false);
						}
					}
				}
			}
			// a watch room on either side, reached from inside the gate even with the gates shut
			b.clear(tx - 1, 1, tz - 1, tx + 1, HEIGHT, tz + 1);
			b.clear(tx - 1, HEIGHT + 2, tz - 1, tx + 1, HEIGHT + 4, tz + 1);
			for (int d = 2; d <= 3; d++) {
				b.clear(tx - way.dx * d, 1, tz - way.dz * d, tx - way.dx * d, 3, tz - way.dz * d);
			}
			for (int y = 1; y <= HEIGHT + 1; y++) {
				b.facing(tx + way.dx, y, tz + way.dz, Blocks.LADDER, out.getOpposite());
			}
			for (int d = GATE; d <= GATE + 3; d++) {
				int x = cx + ax * sign * d;
				int z = cz + az * sign * d;
				b.set(x, HEIGHT + 1, z, MistinnBlocks.UDASRU_STONE_BRICKS);
				b.clear(x, HEIGHT + 2, z, x, HEIGHT + 4, z);
			}
			b.fill(tx + way.dx * 2, HEIGHT + 3, tz + way.dz * 2, tx + way.dx * 2, HEIGHT + 4, tz + way.dz * 2, Blocks.IRON_BARS);
			b.set(tx + ax, 1, tz + az, Blocks.BARREL);
			b.set(tx + ax, 2, tz + az, Blocks.LANTERN);
			b.hanging(tx, HEIGHT + 5, tz, Blocks.LANTERN);
			// a banner on each tower's outer face, the side a traveller comes from
			b.facing(tx + way.dx * 3, HEIGHT - 1, tz + way.dz * 3, Blocks.WALL_BANNER.blue(), out);
		}
		for (int sign : new int[] {-1, 1}) {
			int x = cx + ax * sign * (GATE + 1) + way.dx * 3;
			int z = cz + az * sign * (GATE + 1) + way.dz * 3;
			b.set(x, 1, z, MistinnBlocks.UDASRU_STONE_BRICK_WALL);
			b.set(x, 2, z, Blocks.LANTERN);
			UdasruBuild.person(b, StaffRole.CAPITAL_GUARD, cx + ax * sign * 2 - way.dx * 4, 1, cz + az * sign * 2 - way.dz * 4,
				Direction.fromYRot(Math.toDegrees(Math.atan2(way.dx, -way.dz))).toYRot(), 2);
		}
		// the banner over the arch on the city side, on the stone above its crown (lower, it hung on the arch's empty air)
		b.facing(cx - way.dx * 3, HEIGHT - 1, cz - way.dz * 3, Blocks.WALL_BANNER.blue(),
			way == UdasruSites.Direction4.NORTH ? Direction.SOUTH : way == UdasruSites.Direction4.SOUTH ? Direction.NORTH
				: way == UdasruSites.Direction4.EAST ? Direction.WEST : Direction.EAST);
		b.settle();
	}

	/** The market: rows of stalls under striped awnings, and the people who keep them. */
	public static void market(final Builder b) {
		net.minecraft.world.level.block.Block[] cloths = {Blocks.WOOL.blue(), Blocks.WOOL.orange(), Blocks.WOOL.lightBlue(), Blocks.WOOL.yellow()};
		int n = 0;
		for (int x = -12; x <= 12; x += 8) {
			for (int z = -9; z <= 9; z += 9) {
				// the stall's ground cleared of its grass first, from the top down, so none of it falls as seeds
				UdasruLandmarks.clearDown(b, x - 2, 1, z - 2, x + 2, 6, z + 2);
				UdasruHalls.stall(new Builder(b.level(), b.at(x, 0, z), b.random()), cloths[n % cloths.length]);
				if (n % 2 == 0) {
					UdasruBuild.person(b, n % 4 == 0 ? StaffRole.TOWNSMAN : StaffRole.TOWNSWOMAN, x, 1, z + 2, 180.0F, 3);
				}
				n++;
			}
		}
	}

	/** The horizontal direction a unit step (dx, dz) points along. */
	private static Direction dir(final int dx, final int dz) {
		return dx > 0 ? Direction.EAST : dx < 0 ? Direction.WEST : dz > 0 ? Direction.SOUTH : Direction.NORTH;
	}

	/** A builder with its origin at the capital's middle, on its ground (the site's own origin may lie elsewhere). */
	private static Builder centred(final Builder site) {
		return new Builder(site.level(), new BlockPos(UdasruPlaces.CAPITAL.getX(), UdasruSites.CAPITAL_Y, UdasruPlaces.CAPITAL.getZ()), site.random());
	}
}
