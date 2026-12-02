package life.shizune.mistinn.story;

import java.util.Optional;
import life.shizune.mistinn.world.SaltWorks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import static life.shizune.mistinn.story.StoryAnchor.inn;
import static life.shizune.mistinn.story.StorySaltRoad.road;
import static life.shizune.mistinn.story.StorySaltWorks.works;
import static life.shizune.mistinn.story.StoryService.places;

/** Where each story step points the hunter: the place its objective marker stands on. */
public final class StoryTargets {
	private StoryTargets() {
	}

	static Optional<BlockPos> target(final MinecraftServer server, final StoryStep step) {
		StoryPlaces places = places(server);
		if (places == null) {
			return Optional.empty();
		}
		return switch (step) {
			case STATION -> Optional.of(places.station());
			case RADIO, DELIVER, CALL -> Optional.of(places.radio());
			case LIGHTHOUSE, BELL -> Optional.of(places.lighthouse());
			case LAMP_ROOM, SNUFFER -> Optional.of(places.lampRoom());
			default -> roadTarget(server, step);
		};
	}

	private static Optional<BlockPos> roadTarget(final MinecraftServer server, final StoryStep step) {
		StoryRoad road = road(server);
		if (road == null) {
			return Optional.empty();
		}
		int cairn = StoryStep.CAIRNS.indexOf(step);
		if (cairn >= 0) {
			return cairn < road.cairns().size() ? Optional.of(road.cairns().get(cairn)) : Optional.of(road.bellStation());
		}
		return switch (step) {
			case BELL_STATION, BELL_REST -> Optional.of(road.bellStation());
			case BELFRY, SUNKEN_BELL, RING -> Optional.of(road.belfry());
			default -> worksTarget(server, step);
		};
	}

	private static Optional<BlockPos> worksTarget(final MinecraftServer server, final StoryStep step) {
		StoryWorks works = works(server);
		if (works == null) {
			return Optional.empty();
		}
		return switch (step) {
			case POD -> Optional.of(works.pod());
			case SALT_WORKS, YARD, RUST_WHEEL -> Optional.of(works.works());
			case WORKS_BELL -> Optional.of(works.works().offset(SaltWorks.BELL));
			case CHOOSE -> inn(server) == null ? Optional.empty() : Optional.of(inn(server).inn());
			default -> StoryDeep.target(server, step);
		};
	}
}
