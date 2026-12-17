package life.shizune.mistinn.boss;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;

/**
 * When one hunter dodges: each roll (or jump) kept twice over, as ticks since the tell began and as ticks before
 * the blow fell. The two tell different hunters apart. One who goes on the tell's first movement rolls the same
 * count after every tell however long the blow is then held, and a held blow finds the roll spent; one who waits
 * for the blow itself goes the same count before it, and holding the blow gains nothing. Whichever count wavers
 * less over the fight is the one this hunter goes by.
 */
final class Timings {
	/** How many dodges are kept per family, and over every family. */
	private static final int KEPT = 12;
	/** How much a dodge seen at another family's tell counts beside one seen at this family's. */
	private static final double ELSEWHERE = 0.35;
	/** Before anything is seen: dodges spread over the tell, most of them in time; ticks before the blow. */
	private static final int[] PRIOR_LEADS = {2, 5, 8, 11};
	private static final double PRIOR_WEIGHT = 0.5;

	/** A ring of dodges: for each, ticks since the tell began and ticks before the blow was due. */
	private static final class Ring {
		final int[] since = new int[KEPT];
		final int[] before = new int[KEPT];
		int seen;

		void add(final int sinceTell, final int beforeBlow) {
			this.since[this.seen % KEPT] = sinceTell;
			this.before[this.seen % KEPT] = beforeBlow;
			this.seen++;
		}

		int size() {
			return Math.min(this.seen, KEPT);
		}

		CompoundTag save() {
			CompoundTag tag = new CompoundTag();
			tag.putIntArray("since", this.since);
			tag.putIntArray("before", this.before);
			tag.putInt("seen", this.seen);
			return tag;
		}

		void load(final CompoundTag tag) {
			int[] s = tag.getIntArray("since").orElse(new int[0]);
			int[] b = tag.getIntArray("before").orElse(new int[0]);
			System.arraycopy(s, 0, this.since, 0, Math.min(s.length, KEPT));
			System.arraycopy(b, 0, this.before, 0, Math.min(b.length, KEPT));
			this.seen = Math.max(0, tag.getIntOr("seen", 0));
		}
	}

	private final Ring all = new Ring();
	private final Map<String, Ring> byFamily = new HashMap<>();
	/** {@link #byTheTell}, worked out once per dodge seen; negative while it is not known. */
	private double byTell = -1.0;

	/** The dodges seen, to be kept past the fight. */
	CompoundTag save() {
		CompoundTag tag = new CompoundTag();
		tag.put("all", this.all.save());
		CompoundTag families = new CompoundTag();
		this.byFamily.forEach((family, ring) -> families.put(family, ring.save()));
		tag.put("families", families);
		return tag;
	}

	/** Takes back the dodges kept from earlier fights. */
	void load(final CompoundTag tag) {
		this.all.load(tag.getCompoundOrEmpty("all"));
		CompoundTag families = tag.getCompoundOrEmpty("families");
		for (String family : families.keySet()) {
			this.byFamily.computeIfAbsent(family, f -> new Ring()).load(families.getCompoundOrEmpty(family));
		}
		this.byTell = -1.0;
	}

	void learn(final String family, final int sinceTell, final int beforeBlow) {
		this.all.add(sinceTell, beforeBlow);
		this.byFamily.computeIfAbsent(family, f -> new Ring()).add(sinceTell, beforeBlow);
		this.byTell = -1.0;
	}

	/** How many dodges have been seen at all. */
	int seen() {
		return this.all.seen;
	}

	/**
	 * How far this hunter goes by the tell rather than by the blow, 0 to 1: a half until three dodges are seen,
	 * then by which of the two counts has wavered less.
	 */
	double byTheTell() {
		if (this.byTell < 0.0) {
			this.byTell = this.goesByTheTell();
		}
		return this.byTell;
	}

	private double goesByTheTell() {
		int n = this.all.size();
		if (n < 3) {
			return 0.5;
		}
		double since = spread(this.all.since, n);
		double before = spread(this.all.before, n);
		return since + before < 1.0E-6 ? 0.5 : before / (since + before);
	}

	private static double spread(final int[] values, final int n) {
		double mean = 0.0;
		for (int i = 0; i < n; i++) {
			mean += values[i];
		}
		mean /= n;
		double off = 0.0;
		for (int i = 0; i < n; i++) {
			off += Math.abs(values[i] - mean);
		}
		return off / n;
	}

	/**
	 * The chance a dodge in answer to a tell of {@code family} still covers the blow, when the blow falls
	 * {@code tell} ticks after the tell begins, {@code held} of them past the tell's own end, and the dodge
	 * covers {@code cover} ticks from its start. {@code insight} is how much of what was seen counts.
	 */
	double covers(final String family, final int tell, final int held, final int cover, final double insight) {
		double covered = 0.0;
		double total = 0.0;
		for (int lead : PRIOR_LEADS) {
			total += PRIOR_WEIGHT;
			covered += lead >= -held && lead + held <= cover ? PRIOR_WEIGHT : 0.0;
		}
		double byTell = this.byTheTell();
		Ring own = this.byFamily.get(family);
		if (own != null) {
			covered += count(own, tell, cover, byTell) * insight;
			total += own.size() * insight;
		}
		covered += count(this.all, tell, cover, byTell) * ELSEWHERE * insight;
		total += this.all.size() * ELSEWHERE * insight;
		return covered / total;
	}

	/** How many of a ring's dodges cover a blow falling {@code tell} ticks into its tell, each counted by the tell and by the blow as this hunter goes. */
	private static double count(final Ring ring, final int tell, final int cover, final double byTell) {
		double covered = 0.0;
		for (int i = 0; i < ring.size(); i++) {
			boolean onTell = ring.since[i] <= tell && tell <= ring.since[i] + cover;
			boolean onBlow = ring.before[i] >= 0 && ring.before[i] <= cover;
			covered += byTell * (onTell ? 1.0 : 0.0) + (1.0 - byTell) * (onBlow ? 1.0 : 0.0);
		}
		return covered;
	}
}
