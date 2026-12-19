package life.shizune.mistinn.expedition;

import java.util.List;
import life.shizune.mistinn.registry.MistinnBlocks;
import life.shizune.mistinn.world.Builder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import static life.shizune.mistinn.expedition.RiftEdgeGround.CRATES;
import static life.shizune.mistinn.expedition.RiftEdgeGround.DECK;
import static life.shizune.mistinn.expedition.RiftEdgeGround.EAST_HIGH;
import static life.shizune.mistinn.expedition.RiftEdgeGround.EAST_LOW;
import static life.shizune.mistinn.expedition.RiftEdgeGround.FOUNDATION;
import static life.shizune.mistinn.expedition.RiftEdgeGround.GAP_Z;
import static life.shizune.mistinn.expedition.RiftEdgeGround.HUB;
import static life.shizune.mistinn.expedition.RiftEdgeGround.ISLANDS;
import static life.shizune.mistinn.expedition.RiftEdgeGround.Island;
import static life.shizune.mistinn.expedition.RiftEdgeGround.LENS;
import static life.shizune.mistinn.expedition.RiftEdgeGround.LOCKERS;
import static life.shizune.mistinn.expedition.RiftEdgeGround.OBSERVATORY;
import static life.shizune.mistinn.expedition.RiftEdgeGround.OX_BLOCK;
import static life.shizune.mistinn.expedition.RiftEdgeGround.OX_CUT;
import static life.shizune.mistinn.expedition.RiftEdgeGround.OX_GRATE;
import static life.shizune.mistinn.expedition.RiftEdgeGround.PARAPET;
import static life.shizune.mistinn.expedition.RiftEdgeGround.PARAPET_TOP;
import static life.shizune.mistinn.expedition.RiftEdgeGround.RING_EXIT;
import static life.shizune.mistinn.expedition.RiftEdgeGround.SAFE;
import static life.shizune.mistinn.expedition.RiftEdgeGround.TEAR;
import static life.shizune.mistinn.expedition.RiftEdgeGround.TEAR_RX;
import static life.shizune.mistinn.expedition.RiftEdgeGround.TEAR_RZ;
import static life.shizune.mistinn.expedition.RiftEdgeGround.WEATHERED;
import static life.shizune.mistinn.expedition.RiftEdgeGround.WEST_HIGH;
import static life.shizune.mistinn.expedition.RiftEdgeGround.WEST_LOW;
import static life.shizune.mistinn.expedition.RiftEdgeGround.air;
import static life.shizune.mistinn.expedition.RiftEdgeGround.noise;
import static life.shizune.mistinn.expedition.RiftEdgeGround.on;
import static life.shizune.mistinn.expedition.RiftEdgeGround.put;
import static life.shizune.mistinn.expedition.RiftEdgeGround.reach;
import static life.shizune.mistinn.expedition.RiftEdgeGround.rim;

/** How the rift edge is built: the floating islands, the ring walk and bridges, the ruins, the observatory and its lens, the tear, and what lies about. */
public final class RiftEdgeBuild {
	private RiftEdgeBuild() {
	}

	/**
	 * A few rows of one island: its top of scorched stone and rift turf, its underside narrowing to a ragged point, rift
	 * crystal hanging from it here and there, the air above cleared, and a parapet round its edge.
	 */
	static void rock(final ServerLevel level, final Island island, final int z0, final int z1) {
		int depth = (int) Math.round(island.radius() * 1.4) + 4;
		for (int z = z0; z <= z1; z++) {
			for (int x = island.x() - island.radius() - 2; x <= island.x() + island.radius() + 2; x++) {
				double r = reach(island, x, z);
				if (r > 1.0) {
					continue;
				}
				// deeper towards the middle, ragged at the bottom
				int down = (int) Math.round(depth * Math.pow(1.0 - r, 0.7) * (0.75 + 0.25 * noise(x, 0, z))) + 1;
				for (int y = island.top() - down; y < island.top(); y++) {
					double n = noise(x, y, z);
					Block rock = n < 0.12 ? Blocks.BLACKSTONE : n < 0.2 ? Blocks.TUFF : MistinnBlocks.SCORCHED_STONE;
					put(level, x, y, z, rock);
				}
				if (noise(x, 7, z) < 0.025 && down > 3) {
					put(level, x, island.top() - down - 1, z, MistinnBlocks.RIFT_CRYSTAL_BLOCK);
				}
				double n = noise(x, island.top(), z);
				Block top = r > 0.85 ? MistinnBlocks.SCORCHED_STONE : n < 0.45 ? MistinnBlocks.RIFT_TURF : n < 0.6 ? MistinnBlocks.CRIMSON_MOSS
					: MistinnBlocks.SCORCHED_STONE;
				put(level, x, island.top(), z, top);
				air(level, x, island.top() + 1, z, island.top() + 12);
				if (rim(island, x, z)) {
					put(level, x, island.top() + 1, z, PARAPET);
					put(level, x, island.top() + 2, z, PARAPET_TOP);
				} else if (top == MistinnBlocks.RIFT_TURF && noise(x, 3, z) < 0.08) {
					put(level, x, island.top() + 1, z, MistinnBlocks.CRIMSON_MOSS_CARPET);
				}
			}
		}
	}

	/**
	 * The ring walk: what is left of the walkway that ran round the foundation, a broad deck along its east edge with the
	 * near way out on it, its rails long gone and a parapet in their place.
	 */
	static void ringWalk(final ServerLevel level) {
		int y = FOUNDATION.top();
		BlockPos c = RING_EXIT.centre();
		for (int x = c.getX() - 4; x <= c.getX() + 4; x++) {
			for (int z = c.getZ() - 6; z <= c.getZ() + 6; z++) {
				if (on(FOUNDATION, x, z) && !rim(FOUNDATION, x, z)) {
					put(level, x, y, z, Math.abs(z - c.getZ()) == 6 || Math.abs(x - c.getX()) == 4 ? OX_CUT : DECK);
				}
			}
		}
		put(level, c.getX(), y, c.getZ(), MistinnBlocks.RIFT_CRYSTAL_BLOCK);
		// stubs of the old rails along it
		for (int z = c.getZ() - 6; z <= c.getZ() + 6; z += 4) {
			put(level, c.getX() - 4, y + 1, z, OX_BLOCK);
			put(level, c.getX() - 4, y + 2, z, Blocks.LIGHTNING_ROD.waxed().oxidized());
		}
	}

	/**
	 * A bridge from one island to another, three wide with a parapet each side: straight from {@code (x0, z0)} on the first
	 * island along x to the corner, then along z to {@code (x1, z1)} on the second, climbing by stairs on its longer straight
	 * where the two stand at different heights; the corner is a square landing. Where it meets each island the parapet
	 * there is opened. A broken one has one cell gone, across its whole width, on its last straight: a jump.
	 */
	static void bridge(final ServerLevel level, final Island from, final int x0, final int z0, final Island to, final int x1, final int z1,
		final boolean broken) {
		int stepX = Integer.signum(x1 - x0);
		int stepZ = Integer.signum(z1 - z0);
		int legX = Math.abs(x1 - x0);
		int legZ = Math.abs(z1 - z0);
		int n = legX + legZ + 1;
		int rise = to.top() - from.top();
		int climb = Math.abs(rise);
		// the climb goes in the middle of the longer straight, clear of the corner
		boolean climbOnX = legX >= legZ;
		int legStart = climbOnX ? 0 : legX + 1;
		int legLength = climbOnX ? legX : legZ;
		int startClimb = legStart + Math.max(1, (legLength - climb) / 2);
		for (int i = 0; i < n; i++) {
			boolean alongX = i < legX || legZ == 0;
			int cx = i <= legX ? x0 + stepX * i : x1;
			int cz = i <= legX ? z0 : z0 + stepZ * (i - legX);
			int done = Math.max(0, Math.min(climb, i - startClimb + 1));
			int floor = from.top() + Integer.signum(rise) * done;
			boolean climbing = rise != 0 && i >= startClimb && i < startClimb + climb;
			Direction up = alongX ? (stepX * Integer.signum(rise) > 0 ? Direction.EAST : Direction.WEST)
				: (stepZ * Integer.signum(rise) > 0 ? Direction.SOUTH : Direction.NORTH);
			boolean corner = i == legX && legX > 0 && legZ > 0;
			boolean gap = broken && !alongX && cz == GAP_Z;
			for (int u = -2; u <= 2; u++) {
				for (int v = corner ? -2 : 0; v <= (corner ? 2 : 0); v++) {
					int bx = corner ? cx + u : alongX ? cx : cx + u;
					int bz = corner ? cz + v : alongX ? cz + u : cz;
					if (on(from, bx, bz) && !rim(from, bx, bz) || on(to, bx, bz) && !rim(to, bx, bz)) {
						continue;
					}
					if (gap) {
						for (int y = floor - 1; y <= floor + 3; y++) {
							put(level, bx, y, bz, Blocks.AIR);
						}
						continue;
					}
					boolean edge;
					if (corner) {
						// the landing's outer sides keep their parapet; the sides the two straights come in by are open
						boolean backX = u == -2 * stepX && Math.abs(v) < 2;
						boolean onZ = v == 2 * stepZ && Math.abs(u) < 2;
						edge = (Math.abs(u) == 2 || Math.abs(v) == 2) && !backX && !onZ;
					} else {
						edge = Math.abs(u) == 2;
					}
					air(level, bx, floor + 1, bz, floor + 4);
					// the sides keep their parapet right on to the islands, where it meets theirs
					if (edge) {
						put(level, bx, floor, bz, DECK);
						put(level, bx, floor + 1, bz, PARAPET);
						put(level, bx, floor + 2, bz, PARAPET_TOP);
					} else {
						BlockState step = climbing ? Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, up)
							: (noise(bx, floor, bz) < 0.15 ? Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS : DECK).defaultBlockState();
						put(level, bx, floor, bz, step);
						put(level, bx, floor - 1, bz, Blocks.BLACKSTONE);
					}
				}
			}
			// copper ribs under it every few blocks, hanging down into the void
			if (i % 5 == 2 && !corner && !gap) {
				for (int u = -2; u <= 2; u += 4) {
					int bx = alongX ? cx : cx + u;
					int bz = alongX ? cz + u : cz;
					if (!on(from, bx, bz) && !on(to, bx, bz)) {
						put(level, bx, floor - 2, bz, OX_GRATE);
						put(level, bx, floor - 3, bz, Blocks.LIGHTNING_ROD.waxed().oxidized().defaultBlockState()
							.setValue(net.minecraft.world.level.block.LightningRodBlock.FACING, Direction.DOWN));
					}
				}
			}
		}
	}

	/** On the islands: broken copper arches, toppled instrument housings, the stumps of the old frame. */
	static void ruins(final ServerLevel level) {
		for (Island island : List.of(WEST_LOW, WEST_HIGH, EAST_LOW, EAST_HIGH, HUB)) {
			int y = island.top() + 1;
			// a broken arch across the middle
			int x = island.x() - 3;
			int z = island.z() + (island.radius() > 8 ? 3 : 1);
			for (int h = 0; h < 5; h++) {
				put(level, x, y + h, z, h == 4 ? OX_CUT : OX_BLOCK);
			}
			put(level, x + 1, y + 4, z, OX_CUT);
			put(level, x + 2, y + 4, z, OX_GRATE);
			put(level, x + 6, y, z, OX_BLOCK);
			put(level, x + 6, y + 1, z, OX_GRATE);
			// a fallen housing
			put(level, island.x() + 2, y, island.z() - 3, WEATHERED);
			put(level, island.x() + 3, y, island.z() - 3, OX_GRATE);
			put(level, island.x() + 2, y, island.z() - 2, Blocks.TINTED_GLASS);
		}
		// the foundation: the old floor of the observatory's base, cracked, with the stumps of its frame
		int y = FOUNDATION.top();
		for (int x = -9; x <= 9; x++) {
			for (int z = 36; z <= 52; z++) {
				if (noise(x, y, z) < 0.7) {
					put(level, x, y, z, noise(x, 1, z) < 0.2 ? Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS : DECK);
				}
			}
		}
		for (int[] stump : new int[][] {{-9, 36}, {9, 36}, {-9, 52}, {9, 52}}) {
			int height = 3 + (int) (noise(stump[0], 0, stump[1]) * 5);
			for (int h = 1; h <= height; h++) {
				put(level, stump[0], y + h, stump[1], h == height ? OX_GRATE : OX_BLOCK);
			}
		}
	}

	/** The observatory's deck: an inlaid ring round the lens, and its dome's ribs, broken, curving up over it. */
	static void observatory(final ServerLevel level) {
		Island o = OBSERVATORY;
		int y = o.top();
		for (int x = o.x() - o.radius(); x <= o.x() + o.radius(); x++) {
			for (int z = o.z() - o.radius(); z <= o.z() + o.radius(); z++) {
				if (!on(o, x, z) || rim(o, x, z)) {
					continue;
				}
				double d = Math.hypot(x - o.x(), z - o.z());
				put(level, x, y, z, Math.abs(d - 6.0) < 0.6 ? OX_CUT : Math.abs(d - 9.5) < 0.6 ? Blocks.POLISHED_BLACKSTONE : DECK);
			}
		}
		// eight ribs of the dome, each standing up from the deck's edge and bending in over it; four broken off short
		int ribs = 8;
		for (int i = 0; i < ribs; i++) {
			double angle = i * Math.PI * 2.0 / ribs + Math.PI / ribs;
			int length = i % 2 == 0 ? 14 : 6;
			int lastX = 0;
			int lastZ = 0;
			int lastH = 0;
			for (int s = 0; s < length; s++) {
				double t = s / 14.0;
				double r = 10.0 * Math.cos(t * Math.PI / 2.0);
				int h = (int) Math.round(14.0 * Math.sin(t * Math.PI / 2.0));
				int rx = o.x() + (int) Math.round(Math.cos(angle) * r);
				int rz = o.z() + (int) Math.round(Math.sin(angle) * r);
				// each rounded sample joined to the last by faces, the nearly vertical base too
				if (s > 0) {
					while (lastH < h) {
						lastH++;
						put(level, lastX, y + 1 + lastH, lastZ, OX_GRATE);
					}
					while (lastX != rx) {
						lastX += Integer.signum(rx - lastX);
						put(level, lastX, y + 1 + h, lastZ, OX_GRATE);
					}
					while (lastZ != rz) {
						lastZ += Integer.signum(rz - lastZ);
						put(level, rx, y + 1 + h, lastZ, OX_GRATE);
					}
				}
				lastX = rx;
				lastZ = rz;
				put(level, rx, y + 1 + h, rz, s % 3 == 0 ? OX_BLOCK : OX_GRATE);
			}
		}
	}

	/** Shida's sky lens: a great copper ring on a pillar, tilted up at the tear, its glass dark. */
	static void lens(final ServerLevel level) {
		int x0 = LENS.getX();
		int y0 = LENS.getY();
		int z0 = LENS.getZ();
		for (int h = 0; h < 5; h++) {
			put(level, x0, y0 + h, z0, h == 0 ? OX_BLOCK : Blocks.POLISHED_BLACKSTONE_WALL);
		}
		// the ring, in the x-y plane leaning back to the north: four blocks out
		for (int a = 0; a < 32; a++) {
			double angle = a * Math.PI * 2.0 / 32;
			int dx = (int) Math.round(Math.cos(angle) * 4.0);
			int dy = (int) Math.round(Math.sin(angle) * 4.0);
			put(level, x0 + dx, y0 + 9 + dy, z0 - Math.max(0, dy) / 2, OX_CUT);
		}
		for (int dx = -3; dx <= 3; dx++) {
			for (int dy = -3; dy <= 3; dy++) {
				if (dx * dx + dy * dy <= 9) {
					put(level, x0 + dx, y0 + 9 + dy, z0 - Math.max(0, dy) / 2, Blocks.TINTED_GLASS);
				}
			}
		}
	}

	/**
	 * The tear: a broad ragged band of rift crystal and weeping obsidian hung in the sky over the observatory, three deep,
	 * open in the middle, with crystal hanging from its underside.
	 */
	static void tear(final ServerLevel level, final int x0, final int x1) {
		for (int x = x0; x <= x1; x++) {
			for (int z = TEAR.getZ() - TEAR_RZ - 3; z <= TEAR.getZ() + TEAR_RZ + 3; z++) {
				double nx = (x - TEAR.getX()) / (double) TEAR_RX;
				double nz = (z - TEAR.getZ()) / (double) TEAR_RZ;
				double r = Math.sqrt(nx * nx + nz * nz) + 0.18 * (noise(x, 0, z) - 0.5);
				if (r < 0.62 || r > 1.08) {
					continue;
				}
				// thickest in the middle of the band, ragged at both its edges
				int thick = r > 0.72 && r < 0.98 ? 3 : 1;
				for (int dy = 0; dy < thick; dy++) {
					double n = noise(x, dy, z);
					put(level, x, TEAR.getY() + dy, z, r < 0.72 ? Blocks.CRYING_OBSIDIAN : n < 0.25 ? Blocks.CRYING_OBSIDIAN
						: MistinnBlocks.RIFT_CRYSTAL_BLOCK);
				}
				if (noise(x, 1, z) < 0.35) {
					put(level, x, TEAR.getY() - 1, z, MistinnBlocks.RIFT_CRYSTAL_CLUSTER.defaultBlockState()
						.setValue(net.minecraft.world.level.block.AmethystClusterBlock.FACING, Direction.DOWN));
				}
			}
		}
	}

	/** Loose pieces of rock and copper drifting about the islands, out of reach. */
	static void debris(final ServerLevel level) {
		int[][] pieces = {{-52, 74, 40}, {50, 82, 48}, {-56, 88, -50}, {54, 90, -60}, {-20, 104, -40}, {24, 100, 0}, {-46, 58, -8}, {46, 60, -2},
			{0, 70, 8}, {-24, 112, -96}, {26, 108, -100}};
		for (int[] p : pieces) {
			int size = 1 + (int) (noise(p[0], p[1], p[2]) * 3);
			for (int dx = -size; dx <= size; dx++) {
				for (int dy = -size; dy <= 0; dy++) {
					for (int dz = -size; dz <= size; dz++) {
						if (dx * dx + dy * dy * 2 + dz * dz <= size * size + 1) {
							put(level, p[0] + dx, p[1] + dy, p[2] + dz, noise(dx, dy, dz) < 0.2 ? OX_BLOCK : MistinnBlocks.SCORCHED_STONE);
						}
					}
				}
			}
		}
	}

	/** Soul lanterns on posts along the bridges' landings and about the islands; the tear gives the rest. */
	static void lights(final ServerLevel level) {
		for (Island island : ISLANDS) {
			for (int i = 0; i < 4; i++) {
				double angle = i * Math.PI / 2.0 + Math.PI / 4.0;
				int x = island.x() + (int) Math.round(Math.cos(angle) * island.radius() * 0.6);
				int z = island.z() + (int) Math.round(Math.sin(angle) * island.radius() * 0.6);
				put(level, x, island.top() + 1, z, Blocks.POLISHED_BLACKSTONE_WALL);
				put(level, x, island.top() + 2, z, Blocks.POLISHED_BLACKSTONE_WALL);
				put(level, x, island.top() + 3, z, Blocks.SOUL_LANTERN);
			}
		}
	}

	/** The crates about the islands, the lockers on the deck, and the safe by the lens. */
	static void containers(final ServerLevel level) {
		Builder b = new Builder(level, BlockPos.ZERO, level.getRandom());
		Direction[] sides = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
		for (int i = 0; i < CRATES.size(); i++) {
			BlockPos at = CRATES.get(i);
			b.facing(at.getX(), at.getY(), at.getZ(), Blocks.BARREL, sides[i % sides.length]);
		}
		for (BlockPos at : LOCKERS) {
			b.facing(at.getX(), at.getY(), at.getZ(), Blocks.BARREL, Direction.SOUTH);
		}
		b.facing(SAFE.getX(), SAFE.getY(), SAFE.getZ(), Blocks.CHEST, Direction.SOUTH);
		b.settle();
	}
}
