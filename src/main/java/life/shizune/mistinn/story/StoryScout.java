package life.shizune.mistinn.story;

import java.util.List;
import java.util.function.Supplier;
import java.util.stream.Stream;
import life.shizune.mistinn.world.Land;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import org.jspecify.annotations.Nullable;

/**
 * 探路: goes ahead of the story. Its places go up the moment a hunter has got that far (the salt works at the first stroke
 * of the great bell), hundreds of blocks off in country nobody has been to, and looking for the ground then held the whole
 * world still for a second or two. So the ground for the next of them is looked for while the hunters are still busy with
 * what comes before, a little at a time and never waited for ({@link Land#ahead}), and kept until it is wanted.
 */
final class StoryScout {
	/** How often it looks again, and how long after the world has opened it sets out. */
	private static final int EVERY = 4;
	private static final int SETTLES = 400;
	/** How far round each place the ground is wanted there, and how near one must have been lived to be somebody's now. */
	private static final int ROUND = 24;
	private static final int THEIRS = 8;

	/** Where some of the story's places are to stand: those on the way, in order, and the one it goes to. */
	record Way(List<BlockPos> stops, BlockPos end) {
		Way {
			stops = List.copyOf(stops);
		}

		private Stream<BlockPos> all() {
			return Stream.concat(this.stops.stream(), Stream.of(this.end));
		}
	}

	/** What has been found ahead of time, and for which of the story's places. */
	private static @Nullable Way road;
	private static @Nullable Way works;
	private static @Nullable Way inn;

	private StoryScout() {
	}

	static void forget() {
		road = null;
		works = null;
		inn = null;
		StoryGround.forget();
	}

	static void tick(final MinecraftServer server) {
		if (server.getTickCount() % EVERY != 0 || server.getTickCount() < SETTLES) {
			return;
		}
		ServerLevel level = server.overworld();
		StoryPlaces places = StoryService.places(server);
		if (places == null) {
			return;
		}
		StoryRoad road = StorySaltRoad.road(server);
		StoryWorks works = StorySaltWorks.works(server);
		if (road == null) {
			// the lighthouse is a good walk, and there is a keeper to be put out at the top of it
			if (StoryScout.road == null && reached(server, StoryStep.LIGHTHOUSE)) {
				StoryScout.road = ahead(level, () -> StorySaltRoad.way(level, places));
			}
		} else if (works == null) {
			if (StoryScout.works == null) {
				StoryScout.works = ahead(level, () -> StorySaltWorks.way(level, places, road));
			}
		} else if (StoryScout.inn == null && !level.hasAttached(StoryService.INN)) {
			StoryScout.inn = ahead(level, () -> StoryAnchor.way(level, works, road));
		}
	}

	private static boolean reached(final MinecraftServer server, final StoryStep step) {
		return server.getPlayerList().getPlayers().stream().map(StoryService::get).anyMatch(progress -> progress != null && progress.step().ordinal() >= step.ordinal());
	}

	private static @Nullable Way ahead(final ServerLevel level, final Supplier<Way> search) {
		return Land.ahead(() -> {
			Way way = search.get();
			way.all().forEach(place -> Land.round(level, place, ROUND));
			return way;
		});
	}

	static Way road(final ServerLevel level, final StoryPlaces places) {
		return wanted(level, road, () -> StorySaltRoad.way(level, places));
	}

	static Way works(final ServerLevel level, final StoryPlaces places, final StoryRoad road) {
		return wanted(level, works, () -> StorySaltWorks.way(level, places, road));
	}

	static Way inn(final ServerLevel level, final StoryWorks works, final StoryRoad road) {
		return wanted(level, inn, () -> StoryAnchor.way(level, works, road));
	}

	/** What was found ahead, if nobody has settled there since; else looked for now, and waited for. */
	private static Way wanted(final ServerLevel level, final @Nullable Way found, final Supplier<Way> search) {
		if (found == null) {
			return search.get();
		}
		found.all().forEach(place -> Land.round(level, place, ROUND));
		return found.all().allMatch(place -> StoryGround.untouched(level, place, THEIRS)) ? found : search.get();
	}
}
