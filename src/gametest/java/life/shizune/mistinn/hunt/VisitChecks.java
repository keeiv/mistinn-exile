package life.shizune.mistinn.hunt;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;

/** Who walks in on a hunt, and how often, without waiting for it. */
public final class VisitChecks {
	private VisitChecks() {
	}

	/** How many of so many hunts after this beast each of them would walk in on. */
	public static Map<String, Integer> rolls(final ServerLevel level, final ServerPlayer hunter, final GreatBeast quarry, final int hunts) {
		Map<String, Integer> come = new TreeMap<>();
		RandomSource random = RandomSource.create(7L);
		for (int i = 0; i < hunts; i++) {
			Visit visit = new Visit();
			visit.roll(level, List.of(hunter), quarry, random);
			if (visit.coming() != null) {
				come.merge(net.minecraft.world.entity.EntityType.getKey(visit.coming()).getPath(), 1, Integer::sum);
			}
		}
		return come;
	}

	/** Brings one of them to this hunt at once, as it would come by itself; null if there was nowhere for it. */
	public static GreatBeast comes(final ServerLevel level, final List<ServerPlayer> hunters, final GreatBeast quarry, final String kind) {
		for (long seed = 0L; seed < 400L; seed++) {
			Visit visit = new Visit();
			visit.roll(level, hunters, quarry, RandomSource.create(seed));
			if (visit.coming() != null && net.minecraft.world.entity.EntityType.getKey(visit.coming()).getPath().equals(kind) && visit.arrive(level, quarry, hunters, false)) {
				return visit.guest().beast();
			}
		}
		return null;
	}

	/** What a beast is brought down by its letter for. */
	public static void commissions(final GreatBeast beast, final List<ServerPlayer> party) {
		((Firstborn) beast).commission(party);
		((Firstborn) beast).awaits();
	}
}
