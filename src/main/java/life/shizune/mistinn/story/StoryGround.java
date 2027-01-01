package life.shizune.mistinn.story;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import life.shizune.mistinn.world.Land;
import life.shizune.mistinn.world.SaltWorks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import static life.shizune.mistinn.story.StoryService.APART;
import static life.shizune.mistinn.story.StoryService.STATION_MAX;
import static life.shizune.mistinn.story.StoryService.STATION_MIN;

/** Where the story's places can stand: dry, level, open ground for each, a reef off the coast for the fog-bell station, found by looking round the world. */
public final class StoryGround {
	private static final Map<BlockPos, Optional<BlockPos>> BEACHES = new HashMap<>();

	private StoryGround() {
	}

	/**
	 * A reef off the coast nearest {@code aim}, as the fog-bell stations stand: the sea floor one
	 * to seven blocks down, the tower built from the sea's surface. Failing that, the shore itself.
	 */
	static BlockPos findReef(final ServerLevel level, final BlockPos aim) {
		BlockPos centre = beach(level, aim).orElse(aim);
		int sea = level.getSeaLevel();
		// a reef someone has built on or lived beside is taken only when there is no other
		BlockPos lived = null;
		for (int r = 4; r <= 96; r += 4) {
			for (int dx = -r; dx <= r; dx += 4) {
				for (int dz = -r; dz <= r; dz += 4) {
					if (Math.max(Math.abs(dx), Math.abs(dz)) != r) {
						continue;
					}
					int x = centre.getX() + dx;
					int z = centre.getZ() + dz;
					Land.chunk(level, x >> 4, z >> 4);
					int floor = level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z) - 1;
					if (floor <= sea - 1 && floor >= sea - 7) {
						if (untouched(level, new BlockPos(x, sea, z), 12)) {
							return new BlockPos(x, sea, z);
						}
						if (lived == null) {
							lived = new BlockPos(x, sea, z);
						}
					}
				}
			}
		}
		if (lived != null) {
			return lived;
		}
		BlockPos shore = ground(level, centre.getX(), centre.getZ());
		return new BlockPos(shore.getX(), Math.max(sea, shore.getY()), shore.getZ());
	}

	/**
	 * Whether nobody has built or lived within {@code reach} of a place: no chest, bed or other block that keeps something,
	 * and no chunk hunters have spent long in. What the story puts up takes the ground it stands on with it.
	 */
	static boolean untouched(final ServerLevel level, final BlockPos floor, final int reach) {
		for (int cx = floor.getX() - reach >> 4; cx <= floor.getX() + reach >> 4; cx++) {
			for (int cz = floor.getZ() - reach >> 4; cz <= floor.getZ() + reach >> 4; cz++) {
				net.minecraft.world.level.chunk.LevelChunk chunk = Land.chunk(level, cx, cz);
				if (chunk.getInhabitedTime() > life.shizune.mistinn.terra.TerraLake.LIVED_IN) {
					return false;
				}
				for (BlockPos kept : chunk.getBlockEntities().keySet()) {
					if (Math.abs(kept.getX() - floor.getX()) <= reach && Math.abs(kept.getZ() - floor.getZ()) <= reach && Math.abs(kept.getY() - floor.getY()) <= 24) {
						return false;
					}
				}
			}
		}
		return true;
	}

	/** Dry ground nobody has built on at (x, z), or the nearest back toward {@code home}; failing that, dry ground at least. */
	static BlockPos dryGround(final ServerLevel level, final int x, final int z, final BlockPos home) {
		BlockPos floor = ground(level, x, z);
		double dx = home.getX() - x;
		double dz = home.getZ() - z;
		double length = Math.max(1.0, Math.sqrt(dx * dx + dz * dz));
		BlockPos dry = null;
		for (int step = 4; step <= 96; step += 4) {
			if (level.getBlockState(floor).getFluidState().isEmpty()) {
				if (untouched(level, floor, 6)) {
					return floor;
				}
				dry = dry == null ? floor : dry;
			}
			floor = ground(level, x + (int) Math.round(dx / length * step), z + (int) Math.round(dz / length * step));
		}
		return dry == null ? floor : dry;
	}

	/**
	 * Level, dry, open ground near {@code aim} wide enough for the salt works, well away from the lighthouse and the
	 * fog-bell station; failing open ground, level ground; failing that, the first place tried.
	 */
	static BlockPos findWorksGround(final ServerLevel level, final BlockPos aim, final double angle, final StoryPlaces places, final StoryRoad road) {
		BlockPos fallback = null;
		boolean fallbackTheirs = false;
		BlockPos levelOnly = null;
		for (int ring = 0; ring < 6; ring++) {
			int radius = ring * 48;
			int around = ring == 0 ? 1 : 8;
			for (int i = 0; i < around; i++) {
				double a = angle + i * Math.PI * 2.0 / around;
				BlockPos floor = ground(level, aim.getX() + (int) Math.round(Math.cos(a) * radius), aim.getZ() + (int) Math.round(Math.sin(a) * radius));
				boolean theirs = !untouched(level, floor, SaltWorks.YARD + 8);
				if (fallback == null || fallbackTheirs && !theirs) {
					fallback = floor;
					fallbackTheirs = theirs;
				}
				if (theirs || floor.distSqr(places.lighthouse()) <= (double) APART * APART || floor.distSqr(road.bellStation()) <= (double) APART * APART
					|| !dryLand(level, floor) || !wideAndLevel(level, floor)) {
					continue;
				}
				if (open(level, floor)) {
					return floor;
				}
				if (levelOnly == null) {
					levelOnly = floor;
				}
			}
		}
		return levelOnly != null ? levelOnly : fallback;
	}

	/** Whether the ground round {@code floor} is within three blocks of it across the salt works' whole yard. */
	private static boolean wideAndLevel(final ServerLevel level, final BlockPos floor) {
		int reach = SaltWorks.YARD;
		Land.wide(level, floor, reach + 8);
		// the boiling house and the pans reach further out past the gate, to the south
		int[] across = {-reach, 0, reach, reach + 8};
		for (int dx = -reach; dx <= reach; dx += reach) {
			for (int dz : across) {
				int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, floor.getX() + dx, floor.getZ() + dz) - 1;
				if (Math.abs(y - floor.getY()) > 3) {
					return false;
				}
			}
		}
		return true;
	}

	/** Whether no trees stand over the middle and the corners of the yard. */
	static boolean open(final ServerLevel level, final BlockPos floor) {
		int reach = SaltWorks.YARD;
		Land.wide(level, floor, reach);
		for (int dx = -reach; dx <= reach; dx += reach) {
			for (int dz = -reach; dz <= reach; dz += reach) {
				int x = floor.getX() + dx;
				int z = floor.getZ() + dz;
				if (level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) != level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z)) {
					return false;
				}
			}
		}
		return true;
	}

	/** Level, dry ground for the inn near (x, z): the first found out to forty blocks, else what is there. */
	static BlockPos findInnGround(final ServerLevel level, final int x, final int z, final BlockPos home) {
		for (int ring = 0; ring < 6; ring++) {
			int radius = ring * 20;
			int around = ring == 0 ? 1 : 8;
			for (int i = 0; i < around; i++) {
				double a = i * Math.PI * 2.0 / around;
				BlockPos floor = ground(level, x + (int) Math.round(Math.cos(a) * radius), z + (int) Math.round(Math.sin(a) * radius));
				if (untouched(level, floor, 12) && dryLand(level, floor) && even(level, floor, 7, 2)) {
					return floor;
				}
			}
		}
		return dryGround(level, x, z, home);
	}

	/** Whether the ground out to {@code reach} round {@code floor} is within {@code slope} blocks of it. */
	private static boolean even(final ServerLevel level, final BlockPos floor, final int reach, final int slope) {
		Land.wide(level, floor, reach);
		for (int dx = -reach; dx <= reach; dx += reach) {
			for (int dz = -reach; dz <= reach; dz += reach) {
				int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, floor.getX() + dx, floor.getZ() + dz) - 1;
				if (Math.abs(y - floor.getY()) > slope) {
					return false;
				}
			}
		}
		return true;
	}

	/** Level, dry land a walk from spawn; failing that, the first place tried. */
	static BlockPos findStationGround(final ServerLevel level, final BlockPos spawn, final RandomSource random) {
		float start = random.nextFloat() * (float) (Math.PI * 2.0);
		BlockPos fallback = null;
		for (int ring = 0; ring < 3; ring++) {
			int radius = STATION_MIN + (STATION_MAX - STATION_MIN) * ring / 2;
			for (int i = 0; i < 12; i++) {
				double angle = start + i * Math.PI * 2.0 / 12.0;
				int x = spawn.getX() + (int) Math.round(Math.cos(angle) * radius);
				int z = spawn.getZ() + (int) Math.round(Math.sin(angle) * radius);
				BlockPos floor = ground(level, x, z);
				if (fallback == null) {
					fallback = floor;
				}
				if (dryLand(level, floor) && level(level, floor, 2)) {
					return floor;
				}
			}
		}
		return fallback;
	}

	/** The nearest beach from {@code from}, on dry ground; or open ground further out if none. */
	static BlockPos findCoast(final ServerLevel level, final BlockPos from) {
		BlockPos centre = beach(level, from).orElse(from.offset(320, 0, 0));
		for (int r = 0; r <= 24; r += 4) {
			for (int dx = -r; dx <= r; dx += 4) {
				for (int dz = -r; dz <= r; dz += 4) {
					if (Math.max(Math.abs(dx), Math.abs(dz)) != r) {
						continue;
					}
					BlockPos floor = ground(level, centre.getX() + dx, centre.getZ() + dz);
					if (level.getBlockState(floor).getFluidState().isEmpty()) {
						return floor;
					}
				}
			}
		}
		return ground(level, centre.getX(), centre.getZ());
	}

	/** The beach nearest a place, looked for once for each: it is the same as long as the world is open, and a long look. */
	private static Optional<BlockPos> beach(final ServerLevel level, final BlockPos from) {
		return BEACHES.computeIfAbsent(from.immutable(), at -> Optional.ofNullable(level.findClosestBiome3d(biome -> biome.is(BiomeTags.IS_BEACH), at, 3200, 32, 64))
			.map(com.mojang.datafixers.util.Pair::getFirst));
	}

	/** Another world has other beaches. */
	static void forget() {
		BEACHES.clear();
	}

	/** The top solid block at (x, z), generating the chunk if needed. */
	static BlockPos ground(final ServerLevel level, final int x, final int z) {
		Land.chunk(level, x >> 4, z >> 4);
		int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;
		// the top block of the sea lies one under its level
		return new BlockPos(x, Math.max(y, level.getSeaLevel() - 1), z);
	}

	private static boolean dryLand(final ServerLevel level, final BlockPos floor) {
		// where one kind of country ends and the next begins is told from a few blocks round
		Land.wide(level, floor, 4);
		Holder<Biome> biome = level.getBiome(floor);
		return level.getBlockState(floor).getFluidState().isEmpty()
			&& !biome.is(BiomeTags.IS_OCEAN) && !biome.is(BiomeTags.IS_RIVER) && !biome.is(BiomeTags.IS_BEACH);
	}

	static boolean level(final ServerLevel level, final BlockPos floor, final int slope) {
		Land.wide(level, floor, 4);
		int[][] corners = {{-4, -4}, {4, -4}, {-4, 4}, {4, 4}};
		for (int[] c : corners) {
			int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, floor.getX() + c[0], floor.getZ() + c[1]) - 1;
			if (Math.abs(y - floor.getY()) > slope) {
				return false;
			}
		}
		return true;
	}
}
