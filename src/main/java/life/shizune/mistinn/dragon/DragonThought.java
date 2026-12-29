package life.shizune.mistinn.dragon;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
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
 * moment met by the same dragon is answered the same way, and it is answered differently only by one that has learned more.
 */
final class DragonThought {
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
	/** The great bow is for somebody who stands before it, no further round than this. */
	private static final double BEFORE = 58.0;
	/** An answer less likely than this is not aimed at for itself. */
	private static final double LIKELY = 0.13;

	/** One thing it could do: a move, the place it is meant for in its own frame, how far it is carried, its lane, and the answer that would put them there. */
	static final class Option {
		final DragonMove move;
		final double x;
		final double z;
		final float stride;
		final float lane;
		final @Nullable Response after;
		final double chance;
		DragonPloys.@Nullable Ploy ploy;
		double worth;
		/** What it is worth but for where it leaves them. */
		double bare;

		Option(final DragonMove move, final double x, final double z, final float stride, final float lane, final @Nullable Response after, final double chance) {
			this.move = move;
			this.x = x;
			this.z = z;
			this.stride = stride;
			this.lane = lane;
			this.after = after;
			this.chance = chance;
		}

		@Override
		public String toString() {
			return String.format(java.util.Locale.ROOT, "%s(%.1f, %.1f)x%.2f%s=%.2f", this.move, this.x, this.z, this.stride, this.ploy == null ? "" : " " + this.ploy, this.worth);
		}
	}

	private final WhiteDragon dragon;
	private final DragonSight sight;
	private final DragonIntent intent;
	private final DragonPloys ploys;
	private final DragonRepertoire can;
	private final DragonLikes likes;
	private final int depth;
	private final Predicate<DragonMove> let;
	private final @Nullable double[] lost;
	private final List<Option> options = new ArrayList<>();
	private int weighed;
	private int deeper;
	private boolean sorted;

	DragonThought(final WhiteDragon dragon, final DragonSight sight, final DragonIntent intent, final DragonPloys ploys, final DragonRepertoire can, final DragonLikes likes, final int depth,
		final Predicate<DragonMove> let) {
		this.dragon = dragon;
		this.sight = sight;
		this.intent = intent;
		this.ploys = ploys;
		this.can = can;
		this.likes = likes;
		this.depth = depth;
		this.let = let;
		this.lost = this.lamp();
		for (DragonMove move : DragonMove.values()) {
			if (move != DragonMove.NONE && !move.idle() && !move.suffered() && can.may(move) && let.test(move)) {
				this.ways(move);
			}
		}
	}

	/** The same thought from the beginning: gone through again, it comes to the same. */
	DragonThought anew() {
		return new DragonThought(this.dragon, this.sight, this.intent, this.ploys, this.can, this.likes, this.depth, this.let);
	}

	DragonSight sight() {
		return this.sight;
	}

	/** The lamp on the ground nearest to them, in its own frame. */
	private @Nullable double @Nullable [] lamp() {
		double least = Double.MAX_VALUE;
		double[] best = null;
		for (GhostFire fire : this.dragon.fires().loose()) {
			if (fire.state() != GhostFire.State.LOST) {
				continue;
			}
			double[] at = DragonSight.local(this.sight.feet(), this.sight.yaw(), fire.middle());
			double far = Math.hypot(at[0] - this.sight.stand().x(), at[1] - this.sight.stand().z());
			if (far < least) {
				least = far;
				best = at;
			}
		}
		return best;
	}

	// ── What it could do ───────────────────────────────────────────

	/** Everywhere this move could be meant for. */
	private void ways(final DragonMove move) {
		double x = this.sight.stand().x();
		double z = this.sight.stand().z();
		float[] when = DragonStrikes.when(move);
		if (when == null && move != DragonMove.BREATH_LINE) {
			if (this.likes.takes(move) && !this.strays(move, 1.0F)) {
				this.options.add(new Option(move, x, z, 1.0F, SaltFire.NONE, null, 1.0));
			}
			return;
		}
		float first = when == null ? 1.75F : when[0];
		if (move == DragonMove.BOW || move == DragonMove.BOW_CLAWS) {
			if (Math.abs(this.sight.round()) > BEFORE) {
				return;
			}
			for (boolean left : new boolean[] {true, false}) {
				float lane = SaltFire.lane(new Vec3(0.0, 0.0, SaltFire.BROW), 0.0F, new Vec3(x, 0.0, z), 7.0, left);
				this.options.add(new Option(move, x, z, 1.0F, lane, null, 1.0));
			}
			return;
		}
		List<double[]> places = new ArrayList<>();
		String family = DragonRepertoire.family(move);
		Map<Response, double[]> answers = DragonGuess.places(this.sight.stand(), this.sight.foe().model(), family, this.sight.near(), first);
		double[] stays = answers.get(Response.STAY);
		this.put(move, stays[0], stays[1], null, 1.0, places);
		if (DragonReach.of(move).size() > 1 || move == DragonMove.BREATH_LINE) {
			answers.entrySet().stream().filter(each -> each.getValue()[2] >= LIKELY && each.getKey() != Response.STAY && each.getKey() != Response.TRADE)
				.sorted(Comparator.comparingDouble((Map.Entry<Response, double[]> each) -> -each.getValue()[2]).thenComparing(Map.Entry::getKey)).limit(this.depth)
				.forEach(each -> this.put(move, each.getValue()[0], each.getValue()[1], each.getKey(), each.getValue()[2], places));
			if (this.lost != null) {
				this.put(move, this.lost[0], this.lost[1], null, 1.0, places);
			}
		}
	}

	/** A move meant for one place, as near to it as it can be aimed and carried; left out if that is nowhere near, or it has been thought of. */
	private void put(final DragonMove move, final double x, final double z, final @Nullable Response after, final double chance, final List<double[]> places) {
		for (double[] had : places) {
			if (Math.hypot(had[0] - x, had[1] - z) < 1.6) {
				return;
			}
		}
		float stride = stride(move, z);
		double gone = (stride - 1.0F) * ahead(move);
		if (move == DragonMove.BREATH_LINE && (z < 6.0 || Math.abs(Math.toDegrees(Math.atan2(x, z))) > DragonDeeds.ASIDE + 5.0)) {
			return;
		}
		if (this.strays(move, stride)) {
			return;
		}
		double toX = DragonHeat.aimX(move, x);
		double toZ = DragonHeat.aimZ(move, z - gone);
		boolean aimed = DragonReach.of(move).size() > 1;
		DragonReach.Way way = DragonReach.of(move, toX, toZ);
		if (aimed && Math.hypot(toX - x, toZ + gone - z) > 4.0 || !aimed && way != null && !way.near(x, z - gone, 5.0)) {
			return;
		}
		places.add(new double[] {x, z});
		this.options.add(new Option(move, toX, toZ, stride, SaltFire.NONE, after, chance));
	}

	private static double ahead(final DragonMove move) {
		return move.clip.at(Channel.GO_AHEAD, move.clip.length);
	}

	/** How far this is to be carried, beside what it is by nature, to come to somebody that far ahead. */
	private static float stride(final DragonMove move, final double z) {
		double ahead = ahead(move);
		return (float) switch (move) {
			case BITES, TOSS -> Math.clamp(1.0 + (z - 18.0) / ahead, 0.5, 2.2);
			case CLAW_LEFT, CLAW_RIGHT, STAMP_LEFT, STAMP_RIGHT -> Math.clamp(1.0 + (z - 9.0) / ahead, 0.4, 2.2);
			case CHARGE -> Math.clamp((z - 5.0) / ahead, 0.42, 1.1);
			case REAR_FALL -> Math.clamp(1.0 + (z - 9.0) / ahead, 0.5, 1.7);
			case GATE -> Math.clamp(1.0 + (z - 9.0) / ahead, 0.4, 2.4);
			case DROP -> Math.clamp((z - 8.0) / ahead, 0.2, 5.6);
			case SWOOP -> Math.clamp((z + 1.0) / ahead, 0.42, 1.0);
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
			return this.depth < 3;
		}
		if (this.deeper < Math.min(DEEPER, this.options.size())) {
			this.further(this.options.get(this.deeper++));
			if (this.deeper < Math.min(DEEPER, this.options.size())) {
				return false;
			}
		}
		this.sort();
		return true;
	}

	/** Best first; what it cannot tell apart goes by what they have seen least of, and then by a fixed order. */
	private void sort() {
		this.options.sort(Comparator.<Option>comparingDouble(each -> -Math.round(each.worth / SAME)).thenComparingInt(each -> this.can.times(each.move)).thenComparing(each -> each.move)
			.thenComparingDouble(each -> each.x).thenComparingDouble(each -> each.z).thenComparingDouble(each -> each.lane));
	}

	private void weigh(final Option option) {
		DragonMove move = option.move;
		PlayerModel model = this.sight.foe().model();
		DragonGuess.Stand stand = this.sight.stand();
		DragonComing blow = DragonComing.of(move, option.x, option.z, option.stride, option.lane, this.dragon.fed());
		int now = this.dragon.tickCount;
		option.ploy = this.ploys.reason(move, this.sight, option.x, option.z, option.after, option.chance, this.lost, now);
		double worth = this.intent.favours(move) + this.ploys.lifts(option.ploy) - 0.15 * this.can.tires(move);
		float over = DragonRepertoire.out(move);
		double[] left = {move.clip.at(Channel.GO_LEFT, over), move.clip.at(Channel.GO_AHEAD, over) * option.stride,
			move.clip.at(Channel.GO_TURN, over)};
		worth -= this.crowded(left);
		double[] next = new double[2];
		DragonGuess.Ends ends = (x, z, chance) -> {
			double[] at = from(left, x, z);
			next[0] += chance * DragonHeat.worth(at[0], at[1], this.can::soon);
			next[1] += chance * DragonSight.off(at[0], at[1])[2];
		};
		if (blow != null) {
			String family = DragonRepertoire.family(move);
			double harm = DragonGuess.expects(blow, stand, model, family, this.sight.near(), over, ends);
			// it is not so eager for anything that it does it to nobody
			worth += harm * HARM * (0.65 + 0.7 * this.likes.lands(move)) + this.likes.eager(move) * Math.min(1.0, harm / MATTERS);
			// even one they get clear of has them get clear of it, and somebody far off is left to do as they like by nothing else
			worth += PRESSES * Math.min(1.0, blow.harm(DragonGuess.way(Response.STAY, stand, blow.first(), true), 0.0) / MATTERS) * (this.sight.near() > 9.0 ? 1.7 : 1.0);
			// what is left open after it costs it what they have been seen to make of that, if they are near enough to
			double open = Math.max(0.0, move.ticks() * 0.05 - blow.last());
			worth -= 0.075 * open * model.punishes(family) * Math.clamp(1.0 - next[1] / 9.0, 0.0, 1.0);
			worth -= 0.03 * blow.first();
		} else {
			ends.at(stand.x() + stand.vx() * 0.5, stand.z() + stand.vz() * 0.5, 1.0);
			worth += this.likes.of(move, this.sight) + this.likes.eager(move);
		}
		option.bare = worth;
		option.worth = worth + next[0] * NEXT;
	}

	/** Whether it would carry it off the ground there is to stand on, or further off than it already is. */
	private boolean strays(final DragonMove move, final float stride) {
		float over = move.ticks() * 0.05F;
		Vec3 middle = this.sight.middle();
		double out = this.sight.world(move.clip.at(Channel.GO_LEFT, over), move.clip.at(Channel.GO_AHEAD, over) * stride).subtract(middle).horizontalDistance();
		double most = this.sight.reach() - (this.dragon.aloft() && move != DragonMove.LAND && move != DragonMove.DROP ? -5.0 : 5.0);
		return out > most && out > this.sight.feet().subtract(middle).horizontalDistance() + 0.5 || this.barred(move, stride);
	}

	/** Whether something stands in the way of it. It runs without looking for that, until it has once run into something. */
	private boolean barred(final DragonMove move, final float stride) {
		if (move == DragonMove.CHARGE && !this.dragon.will().mind.wary()) {
			return false;
		}
		float over = move.ticks() * 0.05F;
		double ahead = move.clip.at(Channel.GO_AHEAD, over) * stride;
		double aside = move.clip.at(Channel.GO_LEFT, over);
		return Math.hypot(ahead, aside) > 1.5 && this.dragon.will().field().bars(this.sight.feet(), this.sight.world(aside, ahead), 4.6);
	}

	/** What it is worth less for leaving it too near the edge of the ground, or off it. */
	private double crowded(final double[] left) {
		double out = this.sight.world(left[0], left[1]).subtract(this.sight.middle()).horizontalDistance();
		double here = this.sight.feet().subtract(this.sight.middle()).horizontalDistance();
		double keeps = this.sight.room() + here;
		// on the wing it may go out over the edge, and turns back from there
		keeps += this.dragon.aloft() ? 9.0 : 0.0;
		// where it is already is no fault of what it does next: what brings it back in is worth the more for it
		return (Math.max(0.0, out - keeps) - Math.max(0.0, here - keeps)) * 0.16;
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
		float over = DragonRepertoire.out(option.move);
		double[] left = {option.move.clip.at(Channel.GO_LEFT, over),
			option.move.clip.at(Channel.GO_AHEAD, over) * option.stride, option.move.clip.at(Channel.GO_TURN, over)};
		double sum = 0.0;
		double whole = 0.0;
		List<Map.Entry<Response, Double>> likely = model.responses(DragonRepertoire.family(option.move), this.sight.near()).entrySet().stream()
			.sorted(Comparator.comparingDouble((Map.Entry<Response, Double> each) -> -each.getValue()).thenComparing(Map.Entry::getKey)).limit(2).toList();
		for (Map.Entry<Response, Double> each : likely) {
			double[] at = new double[3];
			float[] when = DragonStrikes.when(option.move);
			DragonGuess.way(each.getKey(), this.sight.stand(), when == null ? over : when[0], true).at(over, at);
			double[] there = from(left, at[0], at[2]);
			double[] off = DragonSight.off(there[0], there[1]);
			DragonGuess.Stand stand = new DragonGuess.Stand(there[0], there[1], 0.0, 0.0, off[0], off[1], false);
			double best = 0.0;
			for (DragonMove next : this.hottest(there)) {
				DragonComing blow = DragonComing.of(next, DragonHeat.aimX(next, there[0]), DragonHeat.aimZ(next, there[1]), 1.0F, SaltFire.NONE, false);
				if (blow != null) {
					best = Math.max(best, DragonGuess.expects(blow, stand, model, DragonRepertoire.family(next), off[2], 0.0F, (x, z, chance) -> {
					}));
				}
			}
			sum += each.getValue() * best;
			whole += each.getValue();
		}
		option.worth = option.bare + (whole <= 0.0 ? 0.0 : sum / whole) * HARM * 0.55;
	}

	private List<DragonMove> hottest(final double[] at) {
		List<DragonMove> all = new ArrayList<>();
		for (DragonMove move : DragonMove.values()) {
			if (move.clip != null && this.can.soon(move) && !DragonPeril.great(move) && DragonHeat.of(move, at[0], at[1]) > 0.0F) {
				all.add(move);
			}
		}
		all.sort(Comparator.<DragonMove>comparingDouble(move -> -DragonHeat.of(move, at[0], at[1])).thenComparing(Comparator.naturalOrder()));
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
			DragonComing blow = DragonComing.of(option.move, option.x, option.z, option.stride, option.lane, this.dragon.fed());
			if (blow == null) {
				return option;
			}
			asked++;
			if (DragonGuess.leaves(blow, this.sight.stand(), this.sight::inside)) {
				return option;
			}
		}
		return null;
	}

	/** Whether the two best are of different kinds and as good as each other: it is torn between them. */
	boolean torn() {
		return this.options.size() > 1 && this.options.get(0).worth - this.options.get(1).worth < SAME * 1.5 && this.options.get(0).move != this.options.get(1).move
			&& this.options.get(0).move != this.options.get(1).move.other() && this.options.get(0).worth > 0.4;
	}

	List<Option> options() {
		return this.options;
	}
}
