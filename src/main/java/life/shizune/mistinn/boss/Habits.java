package life.shizune.mistinn.boss;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;

/**
 * What one hunter does when a tell begins, counted three ways at once: over every tell, by where they stood and
 * how hard pressed they were ({@link Place}), and by the tell's family. A fight shows a boss only a few tells of
 * each family, so the narrow counts lean on the wide ones until they have something of their own to say: a family
 * never seen is answered half as the hunter answers everything from that place and half as anyone might, since
 * each kind of blow has its own best answer; seen ten times, it is answered as itself.
 * Every count fades a little each time its table learns, so a hunter who changes their answer is believed
 * within a few tells.
 */
final class Habits {
	/** How far off the hunter stood when the tell began. */
	enum Band {
		CLOSE,
		MID,
		FAR;

		static Band of(final double distance) {
			return distance < 2.5 ? CLOSE : distance < 5.0 ? MID : FAR;
		}
	}

	/** Where a tell found the hunter: how far off, and whether hard pressed (winded, hurt, or just struck). */
	record Place(Band band, boolean pressed) {
		int index() {
			return this.band.ordinal() * 2 + (this.pressed ? 1 : 0);
		}
	}

	/** One answer and how likely it is. */
	record Answer(Response response, double chance) {
	}

	/** How many answers are worth a planner's playing out: the likeliest few, the rest waiting until they are seen more. */
	private static final int PLAYED = 6;
	/** What an older count keeps each time its table learns again. */
	private static final double KEEP = 0.9;
	/** How many tells' worth the wider count is believed for, under a narrower one. */
	private static final double LEAN = 2.0;
	/** How far a family's tell is taken to be answered as other families' are: each kind of blow has its own best answer. */
	private static final double ALIKE = 0.5;
	private static final int ANSWERS = Response.values().length;

	private final double[] all = new double[ANSWERS];
	private final double[][] byPlace = new double[Band.values().length * 2][ANSWERS];
	private final Map<String, double[]> byFamily = new HashMap<>();
	/** What was last worked out, by family and place: asked many times a decision, changed only by a tell. */
	private final Map<String, Map<Response, Double>[]> worked = new HashMap<>();
	private final Map<String, Answer[][]> likeliest = new HashMap<>();
	private double workedFor = -1.0;

	void learn(final String family, final Place place, final Response response) {
		add(this.all, response);
		add(this.byPlace[place.index()], response);
		add(this.byFamily.computeIfAbsent(family, f -> new double[ANSWERS]), response);
		this.worked.clear();
		this.likeliest.clear();
	}

	/** The counts, to be kept past the fight. */
	CompoundTag save() {
		CompoundTag tag = new CompoundTag();
		tag.putLongArray("all", PlayerModel.bits(this.all));
		for (int i = 0; i < this.byPlace.length; i++) {
			tag.putLongArray("place" + i, PlayerModel.bits(this.byPlace[i]));
		}
		CompoundTag families = new CompoundTag();
		this.byFamily.forEach((family, counts) -> families.putLongArray(family, PlayerModel.bits(counts)));
		tag.put("families", families);
		return tag;
	}

	/** Takes back the counts kept from earlier fights. */
	void load(final CompoundTag tag) {
		PlayerModel.unbits(tag, "all", this.all);
		for (int i = 0; i < this.byPlace.length; i++) {
			PlayerModel.unbits(tag, "place" + i, this.byPlace[i]);
		}
		CompoundTag families = tag.getCompoundOrEmpty("families");
		for (String family : families.keySet()) {
			PlayerModel.unbits(families, family, this.byFamily.computeIfAbsent(family, f -> new double[ANSWERS]));
		}
		this.worked.clear();
		this.likeliest.clear();
	}

	/** The answer given most, over every tell; null before any has been seen. */
	@org.jspecify.annotations.Nullable Response most() {
		int best = -1;
		for (int i = 0; i < ANSWERS; i++) {
			if (this.all[i] > 0.0 && (best < 0 || this.all[i] > this.all[best])) {
				best = i;
			}
		}
		return best < 0 ? null : Response.values()[best];
	}

	private static void add(final double[] counts, final Response response) {
		for (int i = 0; i < counts.length; i++) {
			counts[i] *= KEEP;
		}
		counts[response.ordinal()] += 1.0;
	}

	/**
	 * How likely each answer is to a tell of {@code family} met at {@code place}; they add up to one.
	 * {@code insight} (0 to 1) is how much of what was counted the boss can make use of: at 0 it knows no more
	 * than at the fight's first tell.
	 */
	Map<Response, Double> likely(final String family, final Place place, final double insight) {
		if (insight != this.workedFor) {
			this.worked.clear();
			this.likeliest.clear();
			this.workedFor = insight;
		}
		@SuppressWarnings("unchecked")
		Map<Response, Double>[] places = this.worked.computeIfAbsent(family, key -> new Map[Band.values().length * 2]);
		Map<Response, Double> known = places[place.index()];
		if (known == null) {
			known = this.work(family, place, insight);
			places[place.index()] = known;
		}
		return known;
	}

	/** The {@link #PLAYED} likeliest answers to such a tell, their chances made to add up to one among themselves. */
	Answer[] likeliest(final String family, final Place place, final double insight) {
		Map<Response, Double> all0 = this.likely(family, place, insight);
		Answer[][] places = this.likeliest.computeIfAbsent(family, key -> new Answer[Band.values().length * 2][]);
		Answer[] known = places[place.index()];
		if (known == null) {
			java.util.List<Map.Entry<Response, Double>> sorted = new java.util.ArrayList<>(all0.entrySet());
			sorted.sort((a, b) -> Double.compare(b.getValue(), a.getValue()));
			double kept = 0.0;
			for (int i = 0; i < PLAYED; i++) {
				kept += sorted.get(i).getValue();
			}
			known = new Answer[PLAYED];
			for (int i = 0; i < PLAYED; i++) {
				known[i] = new Answer(sorted.get(i).getKey(), sorted.get(i).getValue() / kept);
			}
			places[place.index()] = known;
		}
		return known;
	}

	private Map<Response, Double> work(final String family, final Place place, final double insight) {
		double[] wide = new double[ANSWERS];
		double priors = 0.0;
		for (Response response : Response.values()) {
			priors += response.prior;
		}
		double seen = sum(this.all) * insight;
		for (Response response : Response.values()) {
			wide[response.ordinal()] = (this.all[response.ordinal()] * insight + response.prior) / (seen + priors);
		}
		double[] fresh = new double[ANSWERS];
		for (Response response : Response.values()) {
			fresh[response.ordinal()] = response.prior / priors;
		}
		double[] there = narrow(this.byPlace[place.index()], wide, insight);
		for (int i = 0; i < ANSWERS; i++) {
			there[i] = ALIKE * there[i] + (1.0 - ALIKE) * fresh[i];
		}
		double[] family0 = this.byFamily.get(family);
		double[] out = family0 == null ? there : narrow(family0, there, insight);
		EnumMap<Response, Double> map = new EnumMap<>(Response.class);
		for (Response response : Response.values()) {
			map.put(response, out[response.ordinal()]);
		}
		return map;
	}

	/** A narrow count's own say, leaning on the wider one for {@link #LEAN} tells' worth. */
	private static double[] narrow(final double[] counts, final double[] wider, final double insight) {
		double total = sum(counts) * insight + LEAN;
		double[] out = new double[ANSWERS];
		for (int i = 0; i < ANSWERS; i++) {
			out[i] = (counts[i] * insight + LEAN * wider[i]) / total;
		}
		return out;
	}

	private static double sum(final double[] counts) {
		double total = 0.0;
		for (double n : counts) {
			total += n;
		}
		return total;
	}
}
