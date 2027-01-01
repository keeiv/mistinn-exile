package life.shizune.mistinn.story;

import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.keeper.RustWheel;
import life.shizune.mistinn.world.Builder;
import life.shizune.mistinn.world.SaltWorks;
import life.shizune.mistinn.world.Structures;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import static life.shizune.mistinn.story.StoryAnchor.ensureInn;
import static life.shizune.mistinn.story.StoryGround.dryGround;
import static life.shizune.mistinn.story.StoryGround.findWorksGround;
import static life.shizune.mistinn.story.StorySaltRoad.road;
import static life.shizune.mistinn.story.StoryService.POD_AT;
import static life.shizune.mistinn.story.StoryService.WORKS;
import static life.shizune.mistinn.story.StoryService.WORKS_INLAND;
import static life.shizune.mistinn.story.StoryService.active;
import static life.shizune.mistinn.story.StoryService.advanceTeam;
import static life.shizune.mistinn.story.StoryService.complete;
import static life.shizune.mistinn.story.StoryService.get;
import static life.shizune.mistinn.story.StoryService.places;
import static life.shizune.mistinn.story.StoryService.play;

/** Chapter 4 of the story: the salt works and the Rust Wheel. */
public final class StorySaltWorks {
	private StorySaltWorks() {
	}

	static @Nullable StoryWorks works(final MinecraftServer server) {
		return server.overworld().getAttached(WORKS);
	}

	/** The Rust Wheel stopped: everyone near it who was after it hears the man at the wheel, then the chapter ends. */
	static void wheelDown(final RustWheel wheel) {
		if (!(wheel.level() instanceof ServerLevel level) || !active(level.getServer())) {
			return;
		}
		StoryWorks works = works(level.getServer());
		if (level == level.getServer().overworld() && works != null && wheel.distanceToSqr(Vec3.atCenterOf(works.works())) <= 48.0 * 48.0) {
			complete(level.getServer(), StoryStep.RUST_WHEEL);
		}
		for (ServerPlayer player : level.players()) {
			StoryProgress progress = get(player);
			if (progress == null || player.distanceToSqr(wheel) > 64.0 * 64.0) {
				continue;
			}
			int step = progress.step().ordinal();
			// a hunter who went straight in (or found another salt works) still counts
			if (step >= StoryStep.SALT_WORKS.ordinal() && step <= StoryStep.RUST_WHEEL.ordinal()) {
				ensureInn(level.getServer());
				play(player, advanceTeam(player, StoryStep.CALL), StoryScript.RUST_WHEEL_END, wheel.getId(), StoryScript.STOPPED.id());
			}
		}
	}

	/**
	 * The places of chapter 4, built when the great bell is first rung: the salt works on level ground inland of the
	 * coast the lighthouse and the fog-bell station stand on, and the pod the station sends down in answer, on the way
	 * there from the fog-bell station. Returns null outside a story world or before the road was laid out.
	 */
	public static @Nullable StoryWorks ensureWorks(final MinecraftServer server) {
		ServerLevel level = server.overworld();
		StoryWorks built = level.getAttached(WORKS);
		StoryPlaces places = places(server);
		StoryRoad road = road(server);
		if (built != null || places == null || road == null || !active(server)) {
			return built;
		}
		StoryScout.Way way = StoryScout.works(level, places, road);
		RandomSource random = RandomSource.create(level.getSeed() ^ 0x576F726BL);
		BlockPos middle = SaltWorks.build(new Builder(level, way.end(), random));
		BlockPos pod = way.stops().getFirst();
		Structures.supplyPod(new Builder(level, pod, random));
		StoryWorks works = new StoryWorks(pod, middle);
		level.setAttached(WORKS, works);
		Mistinn.LOGGER.info("Story salt works: pod {}, works {}", pod, middle);
		return works;
	}

	/** Where the salt works are to stand, and the pod on the way to them: looked for, and nothing built yet. */
	static StoryScout.Way way(final ServerLevel level, final StoryPlaces places, final StoryRoad road) {
		BlockPos from = places.station();
		// square to the line of the coast, from the lighthouse to the fog-bell station, on the drop station's side
		double cx = road.bellStation().getX() - places.lighthouse().getX();
		double cz = road.bellStation().getZ() - places.lighthouse().getZ();
		double nx = -cz;
		double nz = cx;
		if (nx * (from.getX() - places.lighthouse().getX()) + nz * (from.getZ() - places.lighthouse().getZ()) < 0.0) {
			nx = -nx;
			nz = -nz;
		}
		double length = Math.sqrt(nx * nx + nz * nz);
		double angle = length < 1.0 ? RandomSource.create(level.getSeed() ^ 0x576F726BL).nextDouble() * Math.PI * 2.0 : Math.atan2(nz, nx);
		BlockPos aim = from.offset((int) Math.round(Math.cos(angle) * WORKS_INLAND), 0, (int) Math.round(Math.sin(angle) * WORKS_INLAND));
		BlockPos site = findWorksGround(level, aim, angle, places, road);
		int px = (int) Math.round(road.bellStation().getX() + (site.getX() - road.bellStation().getX()) * POD_AT);
		int pz = (int) Math.round(road.bellStation().getZ() + (site.getZ() - road.bellStation().getZ()) * POD_AT);
		return new StoryScout.Way(java.util.List.of(dryGround(level, px, pz, site)), site);
	}
}
