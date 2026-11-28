package life.shizune.mistinn.test;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import life.shizune.mistinn.hardship.Hardship;
import life.shizune.mistinn.story.WorldMode;
import life.shizune.mistinn.udasru.Udasru;
import life.shizune.mistinn.udasru.UdasruPlaces;
import life.shizune.mistinn.udasru.UdasruSites;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Every bell the road asks a hunter to ring can be reached on foot: from outside each of the eight towers, the capital's
 * great tower and the four shrines, through the door and up the ladders and stairs, to somewhere the bell is within reach
 * and in plain sight. The other tests stand the hunter in the belfry; this is the proof the way up is there.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnEpicBellReachTest implements FabricClientGameTest {
	private static final double REACH = 4.5;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		WorldMode.choose(WorldMode.EPIC);
		Hardship.choose(Hardship.HUNTER);
		try (TestSingleplayerContext world = context.worldBuilder().setUseConsistentSettings(false).adjustSettings(s -> s.setWorldType(
			new WorldCreationUiState.WorldTypeEntry(s.getSettings().worldgenLoadContext().lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(Udasru.PRESET))))
			.create()) {
			context.waitTicks(100);
			List<String> stuck = new ArrayList<>();
			for (UdasruPlaces.Tower tower : UdasruPlaces.Tower.values()) {
				world.getServer().runOnServer(server -> reach(server, "tower_" + tower.id, tower.x, tower.z, new BlockPos(tower.x, 0, tower.z + 8), stuck));
			}
			world.getServer().runOnServer(server -> reach(server, "capital_tower", 0, 0, new BlockPos(0, 0, 18), stuck));
			for (UdasruPlaces.GreatBell bell : UdasruPlaces.GreatBell.values()) {
				int[] shrine = UdasruSites.shrinePlace(bell);
				world.getServer().runOnServer(server -> reach(server, "shrine_" + bell.id, shrine[0], shrine[1], new BlockPos(shrine[0], 0, shrine[1] + 10), stuck));
			}
			check(stuck.isEmpty(), "every bell of the road can be climbed to and rung; not: " + stuck);
		}
		WorldMode.choose(null);
		Hardship.choose(null);
	}

	/** Builds the place, finds its bell, and walks to it from outside; a place that cannot be climbed is noted. */
	private static void reach(final MinecraftServer server, final String site, final int x, final int z, final BlockPos outside, final List<String> stuck) {
		build(server, site);
		ServerLevel level = server.overworld();
		BlockPos bell = null;
		for (BlockPos at : BlockPos.betweenClosed(x - 9, level.getMinY() + 40, z - 9, x + 9, level.getMaxY() - 40, z + 9)) {
			if (level.getBlockState(at).is(Blocks.BELL)) {
				bell = at.immutable();
				break;
			}
		}
		if (bell == null) {
			stuck.add(site + " (no bell)");
			return;
		}
		// out in front, wherever a hunter could stand on the way in: the path's mouth, the ground beside it, the hill over a
		// path cut through it; the bell counts as reachable if any of them leads to it
		List<BlockPos> starts = new ArrayList<>();
		for (int dz = 0; dz <= 36; dz += 2) {
			for (int dx = -3; dx <= 3; dx += 3) {
				int sx = outside.getX() + dx;
				int sz = outside.getZ() + dz;
				int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, sx, sz);
				for (int y = top; y > top - 40; y--) {
					BlockPos at = new BlockPos(sx, y, sz);
					if (standable(level, at)) {
						starts.add(at);
					}
				}
			}
		}
		if (starts.isEmpty()) {
			stuck.add(site + " (nowhere to stand outside near " + outside + ")");
			return;
		}
		BlockPos start = starts.getFirst();
		BlockPos reached = null;
		int range = site.startsWith("shrine_") ? 64 : Math.max(Math.abs(outside.getX() - x), Math.abs(outside.getZ() - z)) + 40;
		for (BlockPos from : starts) {
			reached = climb(level, from, bell, range);
			if (reached != null) {
				start = from;
				break;
			}
		}
		if (reached == null) {
			stuck.add(site + " (bell at " + bell + " out of reach from " + start + "; the way up stops at " + highest + ")");
		} else {
			check(true, site + ": from " + start + " up to " + reached + ", the bell at " + bell + " in reach");
		}
	}

	/** A walk and climb: a step to a side (up one, down three), up or down a ladder, through doors. Returns where the bell is in reach. */
	private static BlockPos climb(final ServerLevel level, final BlockPos start, final BlockPos bell, final int range) {
		ArrayDeque<BlockPos> open = new ArrayDeque<>();
		Set<BlockPos> seen = new HashSet<>();
		open.add(start);
		seen.add(start);
		Vec3 target = Vec3.atCenterOf(bell);
		highest = start;
		while (!open.isEmpty()) {
			BlockPos at = open.poll();
			if (at.getY() > highest.getY()) {
				highest = at;
			}
			Vec3 eye = Vec3.atBottomCenterOf(at).add(0.0, 1.62, 0.0);
			if (eye.distanceTo(target) <= REACH) {
				BlockHitResult hit = level.clip(new ClipContext(eye, target, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, net.minecraft.world.phys.shapes.CollisionContext.empty()));
				if (hit.getType() == HitResult.Type.MISS || hit.getBlockPos().equals(bell)) {
					return at;
				}
			}
			List<BlockPos> next = new ArrayList<>();
			for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
				for (int dy = 1; dy >= -3; dy--) {
					BlockPos to = at.offset(d[0], dy, d[1]);
					if (dy == 1 && !clear(level, at.above(2))) {
						continue;
					}
					if (standable(level, to) || climbable(level, to) && clear(level, to.above())) {
						next.add(to);
						break;
					}
				}
			}
			// ladders: up while one is here or above, down while one is below
			if ((climbable(level, at) || climbable(level, at.above())) && clear(level, at.above()) && clear(level, at.above(2))) {
				next.add(at.above());
			}
			if (climbable(level, at.below()) || climbable(level, at) && !standable(level, at)) {
				if (clear(level, at.below()) || climbable(level, at.below())) {
					next.add(at.below());
				}
			}
			for (BlockPos to : next) {
				if (Math.abs(to.getX() - bell.getX()) > range || Math.abs(to.getZ() - bell.getZ()) > range || to.getY() > bell.getY() + 4
					|| to.getY() < start.getY() - 6) {
					continue;
				}
				if (seen.add(to)) {
					open.add(to);
				}
			}
		}
		return null;
	}

	/** The highest place the last climb came to, to say where a way up stops. */
	private static BlockPos highest;

	private static boolean climbable(final ServerLevel level, final BlockPos at) {
		return level.getBlockState(at).is(BlockTags.CLIMBABLE);
	}

	/** Ground under the feet (or a ladder held), nothing in the way at the feet and the head. */
	private static boolean standable(final ServerLevel level, final BlockPos feet) {
		BlockPos below = feet.below();
		boolean ground = !level.getBlockState(below).getCollisionShape(level, below).isEmpty() && !(level.getBlockState(below).getBlock() instanceof DoorBlock);
		return (ground || climbable(level, feet)) && clear(level, feet) && clear(level, feet.above());
	}

	/** Air, a ladder (a thin board on the wall, climbed through), an open way or a door (a hunter opens it). */
	private static boolean clear(final ServerLevel level, final BlockPos at) {
		return (level.getBlockState(at).getCollisionShape(level, at).isEmpty() || level.getBlockState(at).getBlock() instanceof DoorBlock || climbable(level, at))
			&& level.getFluidState(at).isEmpty();
	}

	private static void build(final MinecraftServer server, final String id) {
		UdasruSites.Site site = UdasruSites.sites().get(id);
		ServerLevel level = server.overworld();
		for (String before : site.after()) {
			build(server, before);
		}
		for (int cx = (site.minX() >> 4) - 2; cx <= (site.maxX() >> 4) + 2; cx++) {
			for (int cz = (site.minZ() >> 4) - 2; cz <= (site.maxZ() >> 4) + 2; cz++) {
				level.getChunk(cx, cz);
			}
		}
		for (int i = 0; i < 80 && !UdasruSites.built(server).contains(id); i++) {
			UdasruSites.tick(server);
		}
		check(UdasruSites.built(server).contains(id), "built " + id);
	}

	private static void check(final boolean ok, final String what) {
		if (!ok) {
			throw new AssertionError(what);
		}
		life.shizune.mistinn.Mistinn.LOGGER.info("[mistinn epic bells] ok: {}", what);
	}
}
