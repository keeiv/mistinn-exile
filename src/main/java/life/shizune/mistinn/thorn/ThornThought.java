package life.shizune.mistinn.thorn;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Predicate;
import life.shizune.mistinn.boss.PlayerModel;
import life.shizune.mistinn.boss.Response;
import life.shizune.mistinn.living.Channel;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * One making up of its mind, gone on with over a few ticks. It puts together everything it could do and every place that
 * could be meant for, goes through what each is likely to come to with somebody who answers as this one has been seen to,
 * looks a move further than that, and takes the best there is a way out of. Nothing in it is left to chance: the same
 * moment met by the same beast is answered the same way, and it is answered differently only by one that has learned more.
 */
final class ThornThought {
	/** How many of what it could do it weighs in a tick. */
	private static final int WEIGHS = 14;
	/** What a point of harm is worth, and what it is worth that somebody is left where a point could be had next. */
	private static final double HARM = 0.1;
	private static final double NEXT = 0.036;
	/** Two that are worth this much the same are not told apart by it. */
	private static final double SAME = 0.02;
	/** How many of the best it looks further into, and how many ways on from each. */
	private static final int DEEPER = 3;
	private static final int ONWARD = 4;
	/** What a move has to be likely to do for all it has been waited for to count. */
	private static final double MATTERS = 5.0;
	/** What it is worth that somebody has to do something about a blow, whether or not it lands. */
	private static final double PRESSES = 0.28;
	/** How much less it cares for what it has done lately. */
	private static final double TIRES = 0.24;
	/** An answer less likely than this is not aimed at for itself, and no more than so many are. */
	private static final double LIKELY = 0.13;
	private static final int ANSWERS = 2;

	/** One thing it could do: a move, the place it is meant for in its own frame, how far it is carried, and the answer that would put them there. */
	static final class Option {
		final ThornMove move;
		final double x;
		final double z;
		final float stride;
		final @Nullable Response after;
		final double chance;
		/** Whether it is done for what leaves its tail, and not for the tail. */
		final boolean flung;
		ThornPloys.@Nullable Ploy ploy;
		double worth;
		/** What it is worth but for where it leaves them. */
		double bare;

		Option(final ThornMove move, final double x, final double z, final float stride, final @Nullable Response after, final double chance, final boolean flung) {
			this.move = move;
			this.x = x;
			this.z = z;
			this.stride = stride;
			this.after = after;
			this.chance = chance;
			this.flung = flung;
		}

		@Override
		public String toString() {
			return String.format(Locale.ROOT, "%s(%.1f, %.1f)x%.2f%s%s=%.2f", this.move, this.x, this.z, this.stride, this.flung ? " flung" : "", this.ploy == null ? "" : " " + this.ploy, this.worth);
		}
	}

	private final ThornSight sight;
	private final ThornIntent intent;
	private final ThornPloys ploys;
	private final ThornRepertoire can;
	private final ThornLikes likes;
	private final Predicate<ThornMove> let;
	private final int now;
	private final boolean wary;
	private final List<Option> options = new ArrayList<>();
	private int weighed;
	private int deeper;
	private boolean sorted;

	ThornThought(final int now, final ThornSight sight, final ThornIntent intent, final ThornPloys ploys, final ThornRepertoire can, final ThornLikes likes, final boolean wary,
		final Predicate<ThornMove> let) {
		this.now = now;
		this.sight = sight;
		this.intent = intent;
		this.ploys = ploys;
		this.can = can;
		this.likes = likes;
		this.wary = wary;
		this.let = let;
		for (ThornMove move : ThornMove.values()) {
			if (can.may(move) && let.test(move)) {
				this.ways(move);
			}
		}
	}

	ThornSight sight() {
		return this.sight;
	}

	// ── What it could do ───────────────────────────────────────────

	/** Everywhere this move could be meant for. */
	private void ways(final ThornMove move) {
		double x = this.sight.stand().x();
		double z = this.sight.stand().z();
		if (this.likes.flings(move, this.sight)) {
			this.options.add(new Option(move, x, z, 1.0F, null, 1.0, true));
			return;
		}
		if (this.sight.up() && move != ThornMove.SOAR) {
			return;
		}
		if (ThornStrikes.when(move) == null || move == ThornMove.SOAR) {
			float stride = move == ThornMove.SOAR ? (float) Math.clamp((this.sight.far() - 12.0) / ahead(move), 0.2, 3.6) : 1.0F;
			if (!this.strays(move, stride)) {
				this.options.add(new Option(move, x, z, stride, null, 1.0, false));
			}
			return;
		}
		List<double[]> places = new ArrayList<>();
		Map<Response, double[]> answers = ThornGuess.places(this.sight.stand(), this.sight.foe().model(), ThornRepertoire.family(move), this.sight.near(), ThornStrikes.when(move)[0]);
		double[] stays = answers.get(Response.STAY);
		this.put(move, stays[0], stays[1], null, 1.0, places);
		if (ThornReach.of(move).size() > 1 || carried(move)) {
			answers.entrySet().stream().filter(each -> each.getValue()[2] >= LIKELY && each.getKey() != Response.STAY && each.getKey() != Response.TRADE)
				.sorted(Comparator.comparingDouble((Map.Entry<Response, double[]> each) -> -each.getValue()[2]).thenComparing(Map.Entry::getKey)).limit(ANSWERS)
				.forEach(each -> this.put(move, each.getValue()[0], each.getValue()[1], each.getKey(), each.getValue()[2], places));
		}
	}

	/** A move meant for one place, as near to it as it can be aimed and carried; left out if that is nowhere near, or it has been thought of. */
	private void put(final ThornMove move, final double x, final double z, final @Nullable Response after, final double chance, final List<double[]> places) {
		for (double[] had : places) {
			if (Math.hypot(had[0] - x, had[1] - z) < 1.6) {
				return;
			}
		}
		float stride = stride(move, z);
		double gone = (stride - 1.0F) * ahead(move);
		if (this.strays(move, stride)) {
			return;
		}
		double toX = ThornHeat.aimX(move, x);
		double toZ = ThornHeat.aimZ(move, z - gone);
		boolean aimed = ThornReach.of(move).size() > 1;
		ThornReach.Way way = ThornReach.of(move, toX, toZ);
		if (way == null || aimed && Math.hypot(toX - x, toZ + gone - z) > 4.0 || !aimed && !way.near(x, z - gone, 4.0)) {
			return;
		}
		places.add(new double[] {x, z});
		this.options.add(new Option(move, toX, toZ, stride, after, chance, false));
	}

	private static double ahead(final ThornMove move) {
		return move.clip.at(Channel.GO_AHEAD, move.clip.length);
	}

	/** Whether it can be carried further or less far, and so meant for one place rather than another. */
	private static boolean carried(final ThornMove move) {
		return move == ThornMove.POUNCE || move == ThornMove.CHARGE || move == ThornMove.FUNERAL || move == ThornMove.GORE;
	}

	/** How far this is to be carried, beside what it is by nature, to come to somebody that far ahead. */
	private static float stride(final ThornMove move, final double z) {
		double ahead = ahead(move);
		return (float) switch (move) {
			case SNAP -> Math.clamp(1.0 + (z - 11.0) / ahead, 0.5, 2.6);
			case SLAM_LEFT, SLAM_RIGHT -> Math.clamp(1.0 + (z - 8.5) / ahead, 0.5, 2.4);
			case RAKE_LEFT, RAKE_RIGHT -> Math.clamp(1.0 + (z - 7.5) / ahead, 0.5, 2.6);
			case SLAMS -> Math.clamp(1.0 + (z - 7.0) / ahead, 0.5, 2.0);
			case GORE -> Math.clamp(1.0 + (z - 13.0) / ahead, 0.5, 1.7);
			case CHARGE -> Math.clamp((z - 3.0) / ahead, 0.42, 1.25);
			case POUNCE -> Math.clamp(1.0 + (z - 18.0) / ahead, 0.3, 1.5);
			case FUNERAL -> Math.clamp(1.0 + (z - 14.0) / ahead, 0.2, 1.8);
			case LUNGE -> Math.clamp(1.0 + (z - 11.0) / ahead, 0.5, 2.0);
			default -> 1.0;
		};
	}

	// ── What it comes to ───────────────────────────────────────────

	/** Goes on with it for a tick; whether it is done. */
	boolean on() {
		for (int i = 0; i < WEIGHS && this.weighed < this.options.size(); i++) {
			this.weigh(this.options.get(this.weighed++));
		}
		if (this.weighed < this.options.size()) {
			return false;
		}
		if (!this.sorted) {
			this.sorted = true;
			this.sort();
			return this.options.isEmpty();
		}
		int most = Math.min(DEEPER, this.options.size());
		if (this.deeper < most) {
			this.further(this.options.get(this.deeper++));
			if (this.deeper < most) {
				return false;
			}
		}
		this.sort();
		return true;
	}

	/** Best first; what it cannot tell apart goes by what they have seen least of, and then by a fixed order. */
	private void sort() {
		this.options.sort(Comparator.<Option>comparingDouble(each -> -Math.round(each.worth / SAME)).thenComparingInt(each -> this.can.times(each.move)).thenComparing(each -> each.move)
			.thenComparingDouble(each -> each.x).thenComparingDouble(each -> each.z));
	}

	private void weigh(final Option option) {
		ThornMove move = option.move;
		PlayerModel model = this.sight.foe().model();
		ThornGuess.Stand stand = this.sight.stand();
		ThornComing blow = option.flung || move == ThornMove.SOAR ? null : ThornComing.of(move, option.x, option.z, option.stride);
		option.ploy = this.ploys.reason(move, this.sight, option.after, option.chance, this.now);
		double worth = this.intent.favours(move) + this.ploys.lifts(option.ploy) - TIRES * this.can.tires(move);
		float over = ThornRepertoire.out(move);
		double[] left = ThornComing.left(move, option.stride, over);
		double[] next = new double[2];
		ThornGuess.Ends ends = (x, z, chance) -> {
			double[] at = from(left, x, z);
			next[0] += chance * ThornHeat.worth(at[0], at[1], this.can::soon);
			next[1] += chance * ThornSight.off(at[0], at[1])[2];
		};
		if (blow != null) {
			String family = ThornRepertoire.family(move);
			double harm = ThornGuess.expects(blow, stand, model, family, this.sight.near(), over, ends);
			// it is not so eager for anything that it does it to nobody
			worth += harm * HARM * (0.4 + 1.2 * this.likes.lands(move)) + this.likes.eager(move) * Math.min(1.0, harm / MATTERS);
			// even one they get clear of has them get clear of it, and somebody far off is left to do as they like by nothing else
			worth += PRESSES * Math.min(1.0, blow.harm(ThornGuess.way(Response.STAY, stand, blow.first(), true), 0.0) / MATTERS) * (this.sight.near() > 9.0 ? 1.7 : 1.0);
			// what is left open after it costs it what they have been seen to make of that, if they are near enough to
			double open = Math.max(0.0, move.ticks() * 0.05 - blow.last());
			worth -= 0.075 * open * model.punishes(family) * Math.clamp(1.0 - next[1] / 9.0, 0.0, 1.0);
			worth -= 0.03 * blow.first();
		} else {
			ends.at(stand.x() + stand.vx() * 0.5, stand.z() + stand.vz() * 0.5, 1.0);
			worth += this.likes.of(move, this.sight) + this.likes.eager(move) * 0.6;
		}
		option.bare = worth;
		option.worth = worth + next[0] * NEXT;
	}

	/** Whether there is no going where this would take it. */
	private boolean strays(final ThornMove move, final float stride) {
		double[] left = ThornComing.left(move, stride, move.ticks() * 0.05F);
		Vec3 feet = this.sight.feet();
		ThornLie lie = this.sight.lie();
		if (move == ThornMove.FUNERAL || move == ThornMove.SOAR) {
			if (!lie.open(feet, move == ThornMove.SOAR ? 20.0 : 12.0)) {
				return true;
			}
		}
		if (Math.hypot(left[0], left[1]) < 1.5) {
			return false;
		}
		Vec3 to = this.sight.world(left[0], left[1]);
		if (move == ThornMove.POUNCE || move == ThornMove.FUNERAL || move == ThornMove.BACKSTEP) {
			float top = lie.top(to.x, to.z, feet.y);
			return Float.isNaN(top) || Math.abs(top - feet.y) > 2.5 || !lie.lands(to);
		}
		if (move == ThornMove.SOAR) {
			return !lie.lands(to);
		}
		// it runs without looking, until it has once run into something
		return !(move == ThornMove.CHARGE && !this.wary) && !move.swum() && !lie.bears(feet, to);
	}

	/** A place of the frame it began in, in the one it is left in. */
	private static double[] from(final double[] left, final double x, final double z) {
		double turned = Math.toRadians(left[2]);
		double dx = x - left[0];
		double dz = z - left[1];
		// turned to its left, whatever was ahead of it is to its right
		return new double[] {dx * Math.cos(turned) - dz * Math.sin(turned), dx * Math.sin(turned) + dz * Math.cos(turned)};
	}

	/** Looks further into one of the best: what it would do next to somebody who had answered in either of their likeliest ways, gone through as this was. */
	private void further(final Option option) {
		PlayerModel model = this.sight.foe().model();
		float over = ThornRepertoire.out(option.move);
		double[] left = ThornComing.left(option.move, option.stride, over);
		double sum = 0.0;
		double whole = 0.0;
		List<Map.Entry<Response, Double>> likely = model.responses(ThornRepertoire.family(option.move), this.sight.near()).entrySet().stream()
			.sorted(Comparator.comparingDouble((Map.Entry<Response, Double> each) -> -each.getValue()).thenComparing(Map.Entry::getKey)).limit(2).toList();
		for (Map.Entry<Response, Double> each : likely) {
			double[] at = new double[3];
			float[] when = ThornStrikes.when(option.move);
			ThornGuess.way(each.getKey(), this.sight.stand(), when == null ? over : when[0], true).at(over, at);
			double[] there = from(left, at[0], at[2]);
			double[] off = ThornSight.off(there[0], there[1]);
			ThornGuess.Stand stand = new ThornGuess.Stand(there[0], this.sight.stand().y(), there[1], 0.0, 0.0, off[0], off[1], false);
			double best = 0.0;
			for (ThornMove next : this.hottest(there)) {
				ThornComing blow = ThornComing.of(next, ThornHeat.aimX(next, there[0]), ThornHeat.aimZ(next, there[1]), 1.0F);
				if (blow != null) {
					best = Math.max(best, ThornGuess.expects(blow, stand, model, ThornRepertoire.family(next), off[2], 0.0F, (x, z, chance) -> {
					}));
				}
			}
			sum += each.getValue() * best;
			whole += each.getValue();
		}
		option.worth = option.bare + (whole <= 0.0 ? 0.0 : sum / whole) * HARM * 0.55;
	}

	private List<ThornMove> hottest(final double[] at) {
		List<ThornMove> all = new ArrayList<>();
		for (ThornMove move : ThornMove.values()) {
			if (move.clip != null && this.can.soon(move) && !ThornRepertoire.great(move) && ThornHeat.of(move, at[0], at[1]) > 0.0F) {
				all.add(move);
			}
		}
		all.sort(Comparator.<ThornMove>comparingDouble(move -> -ThornHeat.of(move, at[0], at[1])).thenComparing(Comparator.naturalOrder()));
		return all.size() > ONWARD ? all.subList(0, ONWARD) : all;
	}

	// ── What it settles on ─────────────────────────────────────────

	/** The best of it that is worth at least this much and that they have a way out of; null if there is none. */
	@Nullable Option best(final double least) {
		int asked = 0;
		for (Option option : this.options) {
			if (option.worth < least || asked >= 4) {
				return null;
			}
			if (!this.can.may(option.move) || !this.let.test(option.move)) {
				// things have moved on while it thought
				continue;
			}
			ThornComing blow = option.flung || option.move == ThornMove.SOAR ? null : ThornComing.of(option.move, option.x, option.z, option.stride);
			if (blow == null) {
				return option;
			}
			asked++;
			if (ThornGuess.leaves(blow, this.sight.stand(), this.sight::inside)) {
				return option;
			}
		}
		return null;
	}

	List<Option> options() {
		return this.options;
	}
}
