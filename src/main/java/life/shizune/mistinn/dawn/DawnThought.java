package life.shizune.mistinn.dawn;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Predicate;
import life.shizune.mistinn.boss.PlayerModel;
import life.shizune.mistinn.boss.Response;
import life.shizune.mistinn.wits.Coming;
import life.shizune.mistinn.wits.Guess;
import life.shizune.mistinn.wits.Lie;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * One making up of its mind, gone on with over a few ticks, and it goes three moves deep: what it could do, what they are then
 * likely to do about it, what it would do about that, and where that would leave them once more. A print it leaves on the way
 * is a place it can come from two moves later, and it knows that as it leaves it. It takes the best there is a way out of, and
 * keeps the rest of the line in mind. Nothing in it is left to chance: the same moment met by the same beast is answered the
 * same way, and it is answered differently only by one that has learned more.
 */
final class DawnThought {
	/** How many of what it could do it weighs in a tick, and how many of those it then looks into, and into how many of them in a tick. */
	private static final int WEIGHS = 30;
	private static final int DEEPER = 4;
	private static final int AT_ONCE = 2;
	/** How many of their answers it follows up, and with how many moves of its own. */
	private static final int ANSWERS = 2;
	private static final int ONWARD = 4;
	/** What a point of harm is worth; what it is worth two moves from now; and what the place they are left at is, beyond that. */
	private static final double HARM = 0.1;
	private static final double THEN = 0.6;
	private static final double AFTER = 0.03;
	private static final double NEXT = 0.03;
	/** Two that are worth this much the same are not told apart by it. */
	private static final double SAME = 0.02;
	/** What a move has to be likely to do for all it has been waited for to count. */
	private static final double MATTERS = 5.0;
	/** What it is worth that somebody has to do something about a blow, whether or not it lands. */
	private static final double PRESSES = 0.28;
	/** How much less it cares for what it has done lately. */
	private static final double TIRES = 0.3;
	/** What it is worth to have come right round somebody who was not come round at all. */
	private static final double RINGS = 0.85;
	/** What it is worth that this is what it had meant to go on with, if they did what they have now done. */
	private static final double MEANT = 0.14;
	/** What it is worth to go back to a print that is right behind them. */
	private static final double BEHIND_THEM = 0.7;
	/** An answer less likely than this is not aimed at for itself. */
	private static final double LIKELY = 0.13;
	/** How far off a print may be for it to go back to, and how near is not worth it. */
	private static final double FARTHEST = 32.0;
	private static final double NEAREST = 7.0;

	/** One thing it could do: a move, the place it is meant for in its own frame, how far it is carried and how far round it is turned first, and the answer that would put them there. */
	static final class Option {
		final DawnMove move;
		final double x;
		final double z;
		final float stride;
		final double turn;
		final @Nullable DawnPrint print;
		final @Nullable Response after;
		final double chance;
		DawnPloys.@Nullable Ploy ploy;
		double worth;
		/** What it is worth but for what would come of it further on. */
		double bare;
		/** What it would go on with, by what they had done about this. */
		final Map<Response, Option> line = new EnumMap<>(Response.class);

		Option(final DawnMove move, final double x, final double z, final float stride, final double turn, final @Nullable DawnPrint print, final @Nullable Response after, final double chance) {
			this.move = move;
			this.x = x;
			this.z = z;
			this.stride = stride;
			this.turn = turn;
			this.print = print;
			this.after = after;
			this.chance = chance;
		}

		@Nullable Coming blow() {
			return this.move.when() == null || this.move == DawnMove.TREAD ? null : Coming.of(DawnKnows.BLOWS, this.move, this.x, this.z, this.stride, this.turn);
		}

		@Override
		public String toString() {
			return String.format(Locale.ROOT, "%s(%.1f, %.1f)x%.2f%s%s=%.2f", this.move, this.x, this.z, this.stride, this.turn == 0.0 ? ""
				: String.format(Locale.ROOT, "@%.0f", Math.toDegrees(this.turn)),
				this.ploy == null ? "" : " " + this.ploy, this.worth);
		}
	}

	/** How things would stand a move from now, in the frame it would then have: where they are, and its prints. */
	private record Later(double x, double z, List<double[]> marks) {
	}

	private final DawnSight sight;
	private final DawnIntent intent;
	private final DawnPloys ploys;
	private final DawnRepertoire can;
	private final Predicate<DawnMove> let;
	private final @Nullable DawnMove meant;
	private final int now;
	private final boolean wary;
	private final double closed;
	private final List<Option> options = new ArrayList<>();
	private int weighed;
	private int deeper;
	private boolean sorted;

	DawnThought(final int now, final DawnSight sight, final DawnIntent intent, final DawnPloys ploys, final DawnRepertoire can, final boolean wary, final @Nullable DawnMove meant,
		final Predicate<DawnMove> let) {
		this.now = now;
		this.sight = sight;
		this.intent = intent;
		this.ploys = ploys;
		this.can = can;
		this.wary = wary;
		this.let = let;
		this.meant = meant;
		this.closed = sight.closed();
		for (DawnMove move : DawnMove.values()) {
			if (can.may(move) && let.test(move)) {
				this.ways(move);
			}
		}
	}

	DawnSight sight() {
		return this.sight;
	}

	// ── What it could do ───────────────────────────────────────────

	/** Everywhere this move could be meant for. */
	private void ways(final DawnMove move) {
		double x = this.sight.stand().x();
		double z = this.sight.stand().z();
		if (this.sight.up() && move != DawnMove.TREAD) {
			return;
		}
		if (move == DawnMove.RETURN) {
			this.returns(x, z);
			return;
		}
		if (move.when() == null || move == DawnMove.TREAD) {
			float stride = move == DawnMove.TREAD ? (float) Math.clamp((this.sight.far() - 13.0) / ahead(move), 0.1, 3.0) : 1.0F;
			if (!this.strays(move, stride)) {
				this.options.add(new Option(move, x, z, stride, 0.0, null, null, 1.0));
			}
			return;
		}
		List<double[]> places = new ArrayList<>();
		Map<Response, double[]> answers = Guess.places(this.sight.stand(), this.sight.foe().model(), move.family(), this.sight.near(), move.when()[0]);
		double[] stays = answers.get(Response.STAY);
		this.put(move, stays[0], stays[1], null, 1.0, places);
		if (move.aimed() || carried(move)) {
			answers.entrySet().stream().filter(each -> each.getValue()[2] >= LIKELY && each.getKey() != Response.STAY && each.getKey() != Response.TRADE)
				.sorted(Comparator.comparingDouble((Map.Entry<Response, double[]> each) -> -each.getValue()[2]).thenComparing(Map.Entry::getKey)).limit(ANSWERS)
				.forEach(each -> this.put(move, each.getValue()[0], each.getValue()[1], each.getKey(), each.getValue()[2], places));
		}
	}

	/** Back to any of its prints that there is a straight way to. */
	private void returns(final double x, final double z) {
		for (DawnSight.Mark mark : this.sight.marks()) {
			double far = mark.far();
			if (far < NEAREST || far > FARTHEST || mark.left() < 40 || mark.print().isRemoved()) {
				continue;
			}
			Vec3 there = mark.print().position();
			if (Math.abs(there.y - this.sight.feet().y) > 3.0 || !this.sight.lie().bears(this.sight.feet(), there)) {
				continue;
			}
			this.options.add(new Option(DawnMove.RETURN, x, z, (float) (far / DawnLight.FAR), mark.round(), mark.print(), null, 1.0));
		}
	}

	/** A move meant for one place, as near to it as it can be aimed and carried; left out if that is nowhere near, or it has been thought of. */
	private void put(final DawnMove move, final double x, final double z, final @Nullable Response after, final double chance, final List<double[]> places) {
		for (double[] had : places) {
			if (Math.hypot(had[0] - x, had[1] - z) < 1.6) {
				return;
			}
		}
		float stride = stride(move, z);
		if (this.strays(move, stride)) {
			return;
		}
		double[] aim = aim(move, x, z, stride);
		if (aim == null) {
			return;
		}
		places.add(new double[] {x, z});
		this.options.add(new Option(move, aim[0], aim[1], stride, 0.0, null, after, chance));
	}

	/** What this has to be aimed at to come to somebody here, carried so far; null if it does not come near them. */
	private static double @Nullable [] aim(final DawnMove move, final double x, final double z, final float stride) {
		double gone = (stride - 1.0F) * ahead(move);
		double toX = DawnKnows.BLOWS.aimX(move, x);
		double toZ = DawnKnows.BLOWS.aimZ(move, z - gone);
		var way = DawnKnows.BLOWS.of(move, toX, toZ);
		if (way == null || move.aimed() && Math.hypot(toX - x, toZ + gone - z) > 4.0 || !move.aimed() && !way.near(x, z - gone, 4.0)) {
			return null;
		}
		return new double[] {toX, toZ};
	}

	private static double ahead(final DawnMove move) {
		return Coming.left(move, 1.0F, 0.0, move.when() == null ? move.ticks() * 0.05F : move.when()[1])[1];
	}

	/** Whether it can be carried further or less far, and so meant for one place rather than another. */
	private static boolean carried(final DawnMove move) {
		return move == DawnMove.POUNCE || move == DawnMove.RUSH || move == DawnMove.HOOK || move.side(true) == DawnMove.PASS_LEFT;
	}

	/** How far this is to be carried, beside what it is by nature, to come to somebody that far ahead. */
	static float stride(final DawnMove move, final double z) {
		double ahead = Math.max(0.5, ahead(move));
		return (float) switch (move.side(true)) {
			case BITE -> Math.clamp(1.0 + (z - 12.5) / ahead, 0.4, 2.8);
			case TEAR_LEFT -> Math.clamp(1.0 + (z - 12.5) / ahead, 0.4, 2.4);
			case CLAW_LEFT -> Math.clamp(1.0 + (z - 8.5) / ahead, 0.4, 3.0);
			case CLAWS_LEFT -> Math.clamp(1.0 + (z - 11.0) / ahead, 0.4, 1.7);
			case SMASH -> Math.clamp(1.0 + (z - 7.5) / ahead, 0.4, 2.4);
			case HOOK -> Math.clamp(1.0 + (z - 12.0) / ahead, 0.4, 2.0);
			case PASS_LEFT -> Math.clamp(1.0 + (z - 13.0) / ahead, 0.55, 1.6);
			case POUNCE -> Math.clamp(1.0 + (z - 19.0) / ahead, 0.3, 1.5);
			case RUSH -> Math.clamp(z / 30.0, 0.5, 1.25);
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
		for (int i = 0; i < AT_ONCE && this.deeper < most; i++) {
			this.further(this.options.get(this.deeper++));
		}
		if (this.deeper < most) {
			return false;
		}
		this.sort();
		return true;
	}

	/** Best first; what it cannot tell apart goes by what they have seen least of, and then by a fixed order. */
	private void sort() {
		this.options.sort(Comparator.<Option>comparingDouble(each -> -Math.round(each.worth / SAME)).thenComparingInt(each -> this.can.times(each.move)).thenComparing(each -> each.move)
			.thenComparingDouble(each -> each.x).thenComparingDouble(each -> each.z).thenComparingDouble(each -> each.turn));
	}

	private void weigh(final Option option) {
		DawnMove move = option.move;
		PlayerModel model = this.sight.foe().model();
		Guess.Stand stand = this.sight.stand();
		Coming blow = option.blow();
		option.ploy = this.ploys.reason(move, this.sight, option.after, option.chance, this.now);
		double worth = this.intent.favours(move) + this.ploys.lifts(option.ploy) - TIRES * this.can.tires(move) + (move == this.meant ? MEANT : 0.0);
		float over = DawnRepertoire.out(move);
		double[] left = Coming.left(move, option.stride, option.turn, over);
		double[] next = new double[2];
		double[] ends = new double[3];
		Guess.Ends told = (x, z, chance) -> {
			double[] at = from(left, x, z);
			next[0] += chance * DawnKnows.BLOWS.worth(at[0], at[1], act -> this.can.soon((DawnMove) act));
			next[1] += chance * DawnSight.off(at[0], at[1])[2];
			ends[0] += chance * x;
			ends[1] += chance * z;
			ends[2] += chance;
		};
		if (blow != null) {
			double harm = Guess.expects(blow, stand, model, move.family(), this.sight.near(), over, told);
			// it is not so eager for anything that it does it to nobody
			worth += harm * HARM * (0.4 + 1.2 * this.can.lands(move)) + this.can.eager(move) * Math.min(1.0, harm / MATTERS);
			// even one they get clear of has them get clear of it, and somebody far off is left to do as they like by nothing else
			worth += PRESSES * Math.min(1.0, blow.harm(Guess.way(Response.STAY, stand, blow.first(), true), 0.0) / MATTERS) * (this.sight.near() > 9.0 ? 1.7 : 1.0);
			// what is left open after it costs it what they have been seen to make of that, if they are near enough to
			double open = Math.max(0.0, move.ticks() * 0.05 - blow.last());
			worth -= 0.075 * open * model.punishes(move.family()) * Math.clamp(1.0 - next[1] / 9.0, 0.0, 1.0);
			worth -= 0.03 * blow.first();
		} else {
			told.at(stand.x() + stand.vx() * 0.5, stand.z() + stand.vz() * 0.5, 1.0);
			worth += this.can.of(move, this.sight) + this.can.eager(move) * 0.6;
		}
		if (move == DawnMove.RETURN) {
			// what it is worth to come from where somebody is not looking, and to be behind them after it
			worth += BEHIND_THEM * this.unseen(option);
		}
		worth += this.intent.rings() * RINGS * (this.rung(option, left, ends[2] <= 0.0 ? stand.x() : ends[0] / ends[2], ends[2] <= 0.0 ? stand.z() : ends[1] / ends[2]) - this.closed);
		option.bare = worth;
		option.worth = worth + next[0] * NEXT;
	}

	/** How far round behind somebody this print of its is: 0 right before their eyes, 1 at their back. */
	private double unseen(final Option option) {
		if (option.print == null) {
			return 0.0;
		}
		Vec3 looks = this.sight.foe().who.getLookAngle().multiply(1.0, 0.0, 1.0).normalize();
		Vec3 lies = option.print.position().subtract(this.sight.them()).multiply(1.0, 0.0, 1.0).normalize();
		return 0.5 - 0.5 * looks.dot(lies);
	}

	/** How far round somebody left here its prints would have come once this was done, with itself as one more of them. */
	private double rung(final Option option, final double[] left, final double x, final double z) {
		List<Vec3> at = new ArrayList<>();
		Vec3 about = new Vec3(x, 0.0, z);
		for (DawnSight.Mark mark : this.sight.marks()) {
			if (mark.print() != option.print) {
				this.stands(at, mark.x(), mark.z(), about);
			}
		}
		if (this.sight.light() >= 0.5F) {
			for (double[] each : DawnTracks.left(option.move, option.stride, option.turn, 9.0F, this.sight.paws())) {
				this.stands(at, each[0], each[1], about);
			}
		}
		at.add(new Vec3(left[0], 0.0, left[1]));
		return DawnPrints.closed(about, at);
	}

	private void stands(final List<Vec3> into, final double x, final double z, final Vec3 about) {
		Vec3 at = new Vec3(x, 0.0, z);
		if (DawnPrints.stands(at, about)) {
			into.add(at);
		}
	}

	/** Whether there is no going where this would take it. */
	private boolean strays(final DawnMove move, final float stride) {
		double[] left = Coming.left(move, stride, 0.0, move.ticks() * 0.05F);
		Vec3 feet = this.sight.feet();
		Lie lie = this.sight.lie();
		if ((move == DawnMove.TREAD || move == DawnMove.DAYBREAK_RISE) && !lie.open(feet, 22.0)) {
			return true;
		}
		if (Math.hypot(left[0], left[1]) < 1.5) {
			return false;
		}
		Vec3 to = this.sight.world(left[0], left[1]);
		if (move == DawnMove.POUNCE || move == DawnMove.SPRING_BACK || move.side(true) == DawnMove.PASS_LEFT || move.side(true) == DawnMove.SLIP_LEFT) {
			float top = lie.top(to.x, to.z, feet.y);
			return Float.isNaN(top) || Math.abs(top - feet.y) > 2.5 || !lie.lands(to);
		}
		if (move == DawnMove.TREAD) {
			return !lie.lands(to);
		}
		// it runs without looking, until it has once run into something
		return !(move == DawnMove.RUSH && !this.wary) && !lie.bears(feet, to);
	}

	/** A place of the frame it began in, in the one it is left in. */
	private static double[] from(final double[] left, final double x, final double z) {
		double turned = Math.toRadians(left[2]);
		double dx = x - left[0];
		double dz = z - left[1];
		// turned to its left, whatever was ahead of it is to its right
		return new double[] {dx * Math.cos(turned) - dz * Math.sin(turned), dx * Math.sin(turned) + dz * Math.cos(turned)};
	}

	// ── And after that ─────────────────────────────────────────────

	/** Goes on from one of the best: for each of their likeliest answers, the best it could then do about it, and where that would leave them. */
	private void further(final Option option) {
		PlayerModel model = this.sight.foe().model();
		float over = DawnRepertoire.out(option.move);
		double[] left = Coming.left(option.move, option.stride, option.turn, over);
		float[] when = option.move.when();
		List<Map.Entry<Response, Double>> likely = model.responses(option.move.family(), this.sight.near()).entrySet().stream()
			.sorted(Comparator.comparingDouble((Map.Entry<Response, Double> each) -> -each.getValue()).thenComparing(Map.Entry::getKey)).limit(ANSWERS).toList();
		double sum = 0.0;
		double whole = 0.0;
		for (Map.Entry<Response, Double> each : likely) {
			double[] at = new double[3];
			Guess.way(each.getKey(), this.sight.stand(), when == null ? over : when[0], true).at(over, at);
			double[] there = from(left, at[0], at[2]);
			Later later = new Later(there[0], there[1], this.marks(option, left));
			Option best = this.onward(option, later);
			if (best != null) {
				option.line.put(each.getKey(), best);
				sum += each.getValue() * best.worth;
			}
			whole += each.getValue();
		}
		option.worth = option.bare + (whole <= 0.0 ? 0.0 : THEN * sum / whole);
	}

	/** Its prints as they would lie from where this leaves it. */
	private List<double[]> marks(final Option option, final double[] left) {
		List<double[]> marks = new ArrayList<>();
		for (DawnSight.Mark mark : this.sight.marks()) {
			if (mark.print() != option.print && mark.left() > 100) {
				marks.add(from(left, mark.x(), mark.z()));
			}
		}
		if (this.sight.light() >= 0.5F) {
			for (double[] each : DawnTracks.left(option.move, option.stride, option.turn, DawnRepertoire.out(option.move), this.sight.paws())) {
				marks.add(from(left, each[0], each[1]));
			}
		}
		return marks;
	}

	/** The best it could do next, with things standing so. */
	private @Nullable Option onward(final Option was, final Later later) {
		PlayerModel model = this.sight.foe().model();
		double[] off = DawnSight.off(later.x(), later.z());
		Guess.Stand stand = new Guess.Stand(later.x(), this.sight.stand().y(), later.z(), 0.0, 0.0, off[0], off[1], false);
		List<Option> could = new ArrayList<>();
		for (DawnMove move : this.hottest(was, later)) {
			float stride = stride(move, later.z());
			double[] aim = aim(move, later.x(), later.z(), stride);
			if (aim != null) {
				could.add(new Option(move, aim[0], aim[1], stride, 0.0, null, null, 1.0));
			}
		}
		if (this.can.soon(DawnMove.RETURN) && was.move != DawnMove.RETURN) {
			for (double[] mark : later.marks()) {
				double far = Math.hypot(mark[0], mark[1]);
				// only one that they stand between it and
				if (far >= NEAREST && far <= FARTHEST && between(mark, far, later)) {
					could.add(new Option(DawnMove.RETURN, later.x(), later.z(), (float) (far / DawnLight.FAR), Math.atan2(mark[0], mark[1]), null, null, 1.0));
				}
			}
		}
		Option best = null;
		for (Option each : could) {
			Coming blow = each.blow();
			if (blow == null) {
				continue;
			}
			double[] left = Coming.left(each.move, each.stride, each.turn, DawnRepertoire.out(each.move));
			double[] after = new double[1];
			double harm = Guess.expects(blow, stand, model, each.move.family(), off[2], DawnRepertoire.out(each.move), (x, z, chance) -> {
				double[] at = from(left, x, z);
				after[0] += chance * DawnKnows.BLOWS.worth(at[0], at[1], act -> act != each.move && this.can.soon((DawnMove) act));
			});
			each.worth = harm * HARM + after[0] * AFTER;
			if (best == null || each.worth > best.worth + 1.0E-6) {
				best = each;
			}
		}
		return best;
	}

	/** Whether they stand on the way from it to a print. */
	private static boolean between(final double[] mark, final double far, final Later later) {
		double along = (later.x() * mark[0] + later.z() * mark[1]) / far;
		double beside = Math.abs(later.x() * mark[1] - later.z() * mark[0]) / far;
		return along > 0.0 && along < far + 6.0 && beside < 5.0;
	}

	private List<DawnMove> hottest(final Option was, final Later later) {
		List<DawnMove> all = new ArrayList<>();
		for (DawnMove move : DawnMove.values()) {
			if (move.when() != null && move != DawnMove.RETURN && move != was.move && this.can.soon(move) && !DawnRepertoire.great(move)) {
				double gone = (stride(move, later.z()) - 1.0F) * ahead(move);
				if (DawnKnows.BLOWS.heat(move, later.x(), later.z() - gone) > 0.0F) {
					all.add(move);
				}
			}
		}
		all.sort(Comparator.<DawnMove>comparingDouble(move -> -DawnKnows.BLOWS.heat(move, later.x(), later.z()
			- (stride(move, later.z()) - 1.0F) * ahead(move))).thenComparing(Comparator.naturalOrder()));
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
			if (!this.can.may(option.move) || !this.let.test(option.move) || option.print != null && option.print.isRemoved()) {
				// things have moved on while it thought
				continue;
			}
			Coming blow = option.blow();
			if (blow == null) {
				return option;
			}
			asked++;
			if (Guess.leaves(blow, this.sight.stand(), this.sight::inside)) {
				return option;
			}
		}
		return null;
	}

	List<Option> options() {
		return this.options;
	}
}
