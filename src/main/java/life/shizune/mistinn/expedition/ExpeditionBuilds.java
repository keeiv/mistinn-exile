package life.shizune.mistinn.expedition;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import life.shizune.mistinn.expedition.Expedition.Ground;
import static life.shizune.mistinn.expedition.Expedition.HOLD_AFTER;
import static life.shizune.mistinn.expedition.Expedition.LAYOUTS;
import static life.shizune.mistinn.expedition.Expedition.TICKET;
import static life.shizune.mistinn.expedition.Expedition.ground;
import static life.shizune.mistinn.expedition.Expedition.set;

/** Grounds raised a little each tick so the server never stalls: the queue of builds under way, the grounds held loaded while they rise, and the hooks the tests use to finish or undo one at once. */
public final class ExpeditionBuilds {
	private ExpeditionBuilds() {
	}

	/** A ground being built: its plan, and the next step of it. */
	private static final class Build {
		private final List<Consumer<ServerLevel>> steps;
		private int next;

		Build(final List<Consumer<ServerLevel>> steps) {
			this.steps = steps;
		}
	}

	/** The grounds whose chunks are held loaded, and until when. */
	static final Map<ResourceKey<Level>, Long> HELD = new HashMap<>();

	/** The grounds being built, one build each. */
	static final Map<ResourceKey<Level>, Build> BUILDS = new LinkedHashMap<>();

	/** How long the builds may take of each tick. */
	private static final long BUDGET_NANOS = 20_000_000L;

	/** Begins building a ground not built yet (once: a build already going goes on). */
	static void prepare(final ServerLevel level, final Layout layout) {
		if (!ground(level.getServer(), level.dimension()).built() && !BUILDS.containsKey(level.dimension())) {
			BUILDS.put(level.dimension(), new Build(layout.plan()));
		}
	}

	/** Goes on with the builds for as much of this tick as they may take, keeping their chunks loaded meanwhile. */
	static void build(final MinecraftServer server, final long now) {
		long until = System.nanoTime() + BUDGET_NANOS;
		for (Iterator<Map.Entry<ResourceKey<Level>, Build>> it = BUILDS.entrySet().iterator(); it.hasNext();) {
			Map.Entry<ResourceKey<Level>, Build> entry = it.next();
			ServerLevel level = server.getLevel(entry.getKey());
			Layout layout = LAYOUTS.get(entry.getKey());
			if (level == null || layout == null) {
				it.remove();
				continue;
			}
			hold(level, layout, now + HOLD_AFTER);
			Build build = entry.getValue();
			while (build.next < build.steps.size() && System.nanoTime() < until) {
				build.steps.get(build.next).accept(level);
				build.next++;
			}
			if (build.next >= build.steps.size()) {
				Ground standing = ground(server, entry.getKey());
				set(server, entry.getKey(), new Ground(true, standing.serial(), standing.inside(), standing.graved(), standing.stale()));
				it.remove();
			}
			if (System.nanoTime() >= until) {
				return;
			}
		}
	}

	static void hold(final ServerLevel level, final Layout layout, final long until) {
		Long held = HELD.get(level.dimension());
		if (held == null) {
			BoundingBox box = layout.bounds();
			for (int cx = box.minX() >> 4; cx <= box.maxX() >> 4; cx++) {
				for (int cz = box.minZ() >> 4; cz <= box.maxZ() >> 4; cz++) {
					level.getChunkSource().addTicketWithRadius(TICKET, new ChunkPos(cx, cz), 1);
				}
			}
		}
		HELD.put(level.dimension(), held == null ? until : Math.max(held, until));
	}

	static void release(final ServerLevel level, final Layout layout) {
		BoundingBox box = layout.bounds();
		for (int cx = box.minX() >> 4; cx <= box.maxX() >> 4; cx++) {
			for (int cz = box.minZ() >> 4; cz <= box.maxZ() >> 4; cz++) {
				level.getChunkSource().removeTicketWithRadius(TICKET, new ChunkPos(cx, cz), 1);
			}
		}
	}

	/** For tests: builds {@code level}'s ground now, all of it at once (or only its first {@code steps} steps, built or not). */
	public static void buildNow(final ServerLevel level, final int steps) {
		Layout layout = LAYOUTS.get(level.dimension());
		List<Consumer<ServerLevel>> plan = layout.plan();
		for (int i = 0; i < Math.min(steps, plan.size()); i++) {
			plan.get(i).accept(level);
		}
		if (steps >= plan.size()) {
			BUILDS.remove(level.dimension());
			Ground standing = ground(level.getServer(), level.dimension());
			set(level.getServer(), level.dimension(), new Ground(true, standing.serial(), standing.inside(), standing.graved(), standing.stale()));
		}
	}

	/** For tests: whether a ground is being built. */
	public static boolean building(final ResourceKey<Level> ground) {
		return BUILDS.containsKey(ground);
	}

	/** For tests: forgets that a ground was built, so the next party builds it again. */
	public static void unbuild(final MinecraftServer server, final ResourceKey<Level> ground) {
		Ground standing = ground(server, ground);
		set(server, ground, new Ground(false, standing.serial(), standing.inside(), standing.graved(), standing.stale()));
	}

	/** For tests: the grounds whose chunks are held loaded. */
	public static Set<ResourceKey<Level>> held() {
		return new HashSet<>(HELD.keySet());
	}
}
