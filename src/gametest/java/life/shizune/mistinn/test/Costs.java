package life.shizune.mistinn.test;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.LongAdder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;

/** What each kind of creature costs: its thinking on the server, its tick on the client, and its getting ready to be drawn. */
public final class Costs {
	/** Where the time of a creature goes. */
	public enum Part { SERVER, CLIENT, EXTRACT, SUBMIT }

	/** The time of one kind in one part. */
	private static final class Tally {
		private final LongAdder nanos = new LongAdder();
		private final LongAdder times = new LongAdder();
		private volatile long worst;
	}

	private static final Map<EntityType<?>, Tally[]> KINDS = new ConcurrentHashMap<>();
	private static volatile boolean measuring;

	private Costs() {
	}

	public static void start() {
		KINDS.clear();
		measuring = true;
	}

	public static void stop() {
		measuring = false;
	}

	public static void add(final EntityType<?> type, final Part part, final long nanos) {
		if (!measuring) {
			return;
		}
		Tally tally = KINDS.computeIfAbsent(type, each -> new Tally[] {new Tally(), new Tally(), new Tally(), new Tally()})[part.ordinal()];
		tally.nanos.add(nanos);
		tally.times.increment();
		tally.worst = Math.max(tally.worst, nanos);
	}

	/** One line for each kind, in microseconds a creature a time (mean, then the worst), the dearest first. */
	public static List<String> lines() {
		return KINDS.entrySet().stream().sorted(Comparator.comparingDouble((Map.Entry<EntityType<?>, Tally[]> each) -> -sum(each.getValue())))
			.map(each -> String.format("%-34s server %7.1f (%8.1f)  client %7.1f (%8.1f)  extract %7.1f (%8.1f)  submit %7.1f (%8.1f)",
				BuiltInRegistries.ENTITY_TYPE.getKey(each.getKey()), mean(each.getValue()[0]), each.getValue()[0].worst / 1e3, mean(each.getValue()[1]),
				each.getValue()[1].worst / 1e3, mean(each.getValue()[2]), each.getValue()[2].worst / 1e3, mean(each.getValue()[3]), each.getValue()[3].worst / 1e3))
			.toList();
	}

	private static double sum(final Tally[] parts) {
		double all = 0.0;
		for (Tally part : parts) {
			all += mean(part);
		}
		return all;
	}

	private static double mean(final Tally part) {
		return part.times.sum() == 0 ? 0.0 : part.nanos.sum() / 1e3 / part.times.sum();
	}
}
