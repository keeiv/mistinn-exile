package life.shizune.mistinn.rouge;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Predicate;
import life.shizune.mistinn.boss.PlayerModel;
import life.shizune.mistinn.boss.Response;
import life.shizune.mistinn.living.Channel;
import life.shizune.mistinn.stamina.RollService;
import life.shizune.mistinn.wits.Coming;
import life.shizune.mistinn.wits.Guess;
import life.shizune.mistinn.wits.Way;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * One making up of its mind, gone on with over a few ticks. It does not ask where somebody will be so much as what they will
 * think is coming: for everything it could begin on it goes through each answer they have been seen to give to the look of
 * that, and for whoever answers before it is settled it has something else ready, at the place their answer takes them to. What
 * comes of it is a plan with a fork in it, and it is not before the fork that it is known which way it goes; that is for them
 * to say. Nothing in it is left to chance.
 */
final class RougeThought {
	/** How many of what it could do it weighs in a tick. */
	private static final int WEIGHS = 5;
	/** What a point of harm is worth, and what the place they are left at is. */
	private static final double HARM = 0.1;
	private static final double NEXT = 0.03;
	/** Two that are worth this much the same are not told apart by it. */
	private static final double SAME = 0.02;
	private static final double MATTERS = 5.0;
	/** What it is worth that somebody has to do something about a blow, whether or not it lands. */
	private static final double PRESSES = 0.28;
	private static final double TIRES = 0.3;
	/** What harm there is in it to anybody else who is there is worth, beside what there is in it to whoever it is at. */
	private static final double ALSO = 0.5;
	/** An answer less likely than this is not aimed at for itself, and one less likely than this is not thought of at all. */
	private static final double LIKELY = 0.13;
	private static final double RARE = 0.035;
	/** What it has to do to somebody for it to be worth turning to it. */
	private static final double TURNS_FOR = 4.0;
	/** How long after the fork what it turns to begins, in seconds. */
	static final float BALKS = 0.25F;
	/** How soon after an answer begins it can be seen for what it is, in seconds. */
	private static final float SEES = 0.15F;

	/** Something else that it goes over to, for somebody who has gone there. */
	record Turn(RougeMove move, double worth) {
	}

	/** One thing it could do: a move, the place it is meant for in its own frame, how far it is carried, and what it goes over to by what they do before the fork. */
	static final class Option {
		final RougeMove move;
		final double x;
		final double z;
		final float stride;
		final @Nullable Vec3 place;
		final Map<Response, Turn> turns = new EnumMap<>(Response.class);
		double worth;
		/** How much of what it is worth comes of their being taken in. */
		double lies;

		Option(final RougeMove move, final double x, final double z, final float stride, final @Nullable Vec3 place) {
			this.move = move;
			this.x = x;
			this.z = z;
			this.stride = stride;
			this.place = place;
		}

		@Nullable Coming blow() {
			return this.move.strikes() ? Coming.of(RougeKnows.BLOWS, this.move, this.x, this.z, this.stride, 0.0) : null;
		}

		@Override
		public String toString() {
			return String.format(Locale.ROOT, "%s(%.1f, %.1f)x%.2f=%.2f%s", this.move, this.x, this.z, this.stride, this.worth, this.turns.isEmpty() ? "" : " " + this.turns);
		}
	}

	private final RougeSight sight;
	/** The same for everybody else who is about. */
	private final List<RougeSight> others;
	private final RougeMind mind;
	private final RougeRepertoire can;
	private final Predicate<RougeMove> let;
	private final List<Option> options = new ArrayList<>();
	private int weighed;

	RougeThought(final RougeSight sight, final RougeMind mind, final Predicate<RougeMove> let) {
		this.sight = sight;
		this.others = mind.others().stream().map(each -> RougeSight.of(each, sight.lie(), sight.time(), sight.feet(), sight.yaw(), 0, false)).toList();
		this.mind = mind;
		this.can = mind.can();
		this.let = let;
		for (RougeMove move : RougeMove.values()) {
			if (this.can.may(move) && let.test(move)) {
				this.ways(move);
			}
		}
	}

	RougeSight sight() {
		return this.sight;
	}

	// ── What it could do ───────────────────────────────────────────

	/** Everywhere this move could be meant for. */
	private void ways(final RougeMove move) {
		double x = this.sight.stand().x();
		double z = this.sight.stand().z();
		if (move == RougeMove.VEIL) {
			for (Vec3 each : this.mind.behind(this.sight)) {
				this.options.add(new Option(move, x, z, 1.0F, each));
			}
			return;
		}
		if (this.sight.up() && move != RougeMove.SCATTER) {
			return;
		}
		if (!move.strikes()) {
			if (move == RougeMove.SHAM && (this.sight.near() > 9.0 || Math.abs(this.sight.round()) > 40.0)) {
				// nobody is taken in by what is not at them
				return;
			}
			if (!this.strays(move, 1.0F)) {
				this.options.add(new Option(move, x, z, 1.0F, null));
			}
			return;
		}
		List<double[]> places = new ArrayList<>();
		Map<Response, double[]> answers = Guess.places(this.sight.stand(), this.sight.foe().model(), move.family(), this.sight.near(), move.when()[0]);
		double[] stays = answers.get(Response.STAY);
		this.put(move, stays[0], stays[1], places);
		if (move.aimed() || carried(move)) {
			answers.entrySet().stream().filter(each -> each.getValue()[2] >= LIKELY && each.getKey() != Response.STAY && each.getKey() != Response.TRADE)
				.sorted(Comparator.comparingDouble((Map.Entry<Response, double[]> each) -> -each.getValue()[2]).thenComparing(Map.Entry::getKey)).limit(2)
				.forEach(each -> this.put(move, each.getValue()[0], each.getValue()[1], places));
		}
	}

	/** A move meant for one place, as near to it as it can be aimed and carried; left out if that is nowhere near, or it has been thought of. */
	private void put(final RougeMove move, final double x, final double z, final List<double[]> places) {
		for (double[] had : places) {
			if (Math.hypot(had[0] - x, had[1] - z) < 1.6) {
				return;
			}
		}
		float stride = stride(move, z);
		double[] aim = aim(move, x, z, stride);
		if (aim != null && !this.strays(move, stride)) {
			places.add(new double[] {x, z});
			this.options.add(new Option(move, aim[0], aim[1], stride, null));
		}
	}

	/** What this has to be aimed at to come to somebody here, carried so far; null if it does not come near them. */
	static double @Nullable [] aim(final RougeMove move, final double x, final double z, final float stride) {
		double gone = (stride - 1.0F) * ahead(move);
		double toX = RougeKnows.BLOWS.aimX(move, x);
		double toZ = RougeKnows.BLOWS.aimZ(move, z - gone);
		Way way = RougeKnows.BLOWS.of(move, toX, toZ);
		if (way == null || move.aimed() && Math.hypot(toX - x, toZ + gone - z) > 4.0 || !move.aimed() && !way.near(x, z - gone, 4.0)) {
			return null;
		}
		return new double[] {toX, toZ};
	}

	private static double ahead(final RougeMove move) {
		return Coming.left(move, 1.0F, 0.0, move.when() == null ? move.ticks() * 0.05F : move.when()[1])[1];
	}

	private static boolean carried(final RougeMove move) {
		return move == RougeMove.POUNCE || move == RougeMove.LUNGE;
	}

	/** How far this is to be carried, beside what it is by nature, to come to somebody that far ahead. */
	static float stride(final RougeMove move, final double z) {
		double ahead = Math.max(0.5, move.clip().at(Channel.GO_AHEAD, move.when() == null ? move.clip().length : move.when()[1]));
		return (float) switch (move.side(true)) {
			case BITE -> Math.clamp(1.0 + (z - 13.0) / ahead, 0.4, 2.8);
			case CLAW_LEFT -> Math.clamp(1.0 + (z - 9.0) / ahead, 0.4, 2.8);
			case TWICE_LEFT -> Math.clamp(1.0 + (z - 10.5) / ahead, 0.4, 2.0);
			case LUNGE -> Math.clamp((z - 3.0) / ahead, 0.4, 1.35);
			case POUNCE -> Math.clamp((z - 7.0) / ahead, 0.15, 1.5);
			default -> 1.0;
		};
	}

	/** Whether there is no going where this would take it. */
	private boolean strays(final RougeMove move, final float stride) {
		double[] left = Coming.left(move, stride, 0.0, move.ticks() * 0.05F);
		Vec3 feet = this.sight.feet();
		if (move == RougeMove.POUNCE && !this.sight.lie().open(feet, 7.0)) {
			return true;
		}
		if (Math.hypot(left[0], left[1]) < 1.5) {
			return false;
		}
		Vec3 to = this.sight.world(left[0], left[1]);
		if (move == RougeMove.POUNCE || move == RougeMove.SPRING_BACK || move.side(true) == RougeMove.SLIP_LEFT) {
			float top = this.sight.lie().top(to.x, to.z, feet.y);
			return Float.isNaN(top) || Math.abs(top - feet.y) > 2.5 || !this.sight.lie().lands(to);
		}
		return !this.sight.lie().bears(feet, to);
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
		this.options.sort(Comparator.<Option>comparingDouble(each -> -Math.round(each.worth / SAME)).thenComparingInt(each -> this.can.times(each.move)).thenComparing(each -> each.move)
			.thenComparingDouble(each -> each.x).thenComparingDouble(each -> each.z));
		return true;
	}

	private void weigh(final Option option) {
		RougeMove move = option.move;
		PlayerModel model = this.sight.foe().model();
		Coming blow = option.blow();
		double worth = this.mind.favours(move, this.sight) - TIRES * this.can.tires(move);
		if (move == RougeMove.SHAM) {
			// it comes to whatever it will have gone over to by then, and to nothing of itself
			double harm = this.shams(option, model);
			option.lies = harm;
			option.worth = worth + harm * HARM * (1.0 + this.mind.deceives()) + this.can.eager(move) * Math.min(1.0, harm / MATTERS);
			return;
		}
		if (blow == null) {
			option.worth = worth + this.mind.of(option, this.sight) + this.can.eager(move) * 0.6;
			return;
		}
		double[] sum = this.answers(option, blow, model);
		option.lies = sum[1];
		worth += sum[0] * HARM * (0.4 + 1.2 * this.can.lands(move)) + this.can.eager(move) * Math.min(1.0, sum[0] / MATTERS);
		// what it gets out of whoever goes by what they are shown is worth more to it than the harm there is in it
		worth += sum[1] * HARM * this.mind.deceives();
		for (RougeSight each : this.others) {
			worth += each.harm(blow) * HARM * ALSO;
		}
		worth += PRESSES * Math.min(1.0, blow.harm(Guess.way(Response.STAY, this.sight.stand(), blow.first(), true), 0.0) / MATTERS) * (this.sight.near() > 9.0 ? 1.7 : 1.0);
		double open = Math.max(0.0, move.ticks() * 0.05 - blow.last());
		worth -= 0.075 * open * model.punishes(move.family()) * Math.clamp(1.0 - sum[3] / 9.0, 0.0, 1.0);
		worth -= 0.03 * blow.first();
		option.worth = worth + sum[2] * NEXT;
	}

	/** What comes of something that is only for show: whatever there is to go over to, for each of the ways they may have gone about it, and for whoever has not gone at all. */
	private double shams(final Option option, final PlayerModel model) {
		double sum = 0.0;
		double whole = 0.0;
		for (Map.Entry<Response, Double> each : model.responses(option.move.family(), this.sight.near()).entrySet()) {
			Guess.Going way = Guess.way(each.getKey(), this.sight.stand(), option.move.fork() + 0.4F, false);
			Turn turn = each.getValue() < RARE ? null : this.turn(option, each.getKey(), way, model);
			whole += each.getValue();
			if (turn != null) {
				option.turns.put(each.getKey(), turn);
				sum += each.getValue() * turn.worth();
			}
		}
		return whole <= 0.0 ? 0.0 : sum / whole;
	}

	/** Goes through every answer there is to the look of this: what it does to them in all, how much of that by turning to something else, and how they are left. */
	private double[] answers(final Option option, final Coming blow, final PlayerModel model) {
		RougeMove move = option.move;
		Guess.Stand stand = this.sight.stand();
		Map<Response, Double> chances = model.responses(move.family(), this.sight.near());
		// whoever times it goes by when it gets to them
		float comes = blow.comes(Guess.way(Response.STAY, stand, blow.first(), true));
		int windup = Math.max(1, Math.round(comes * 20.0F));
		float over = RougeRepertoire.out(move);
		double[] left = Coming.left(move, option.stride, 0.0, over);
		double[] at = new double[3];
		double[] sum = new double[4];
		double whole = 0.0;
		for (Response answer : Response.values()) {
			double chance = chances.getOrDefault(answer, 0.0);
			if (chance < RARE) {
				continue;
			}
			whole += chance;
			Guess.Going timed = Guess.way(answer, stand, comes, true);
			Guess.Going soon = Guess.way(answer, stand, comes, false);
			// how much of the time whoever does this does it as the blow falls, and not as soon as they see it begin
			double late = answer.roll() ? model.dodge(move.family(), windup, 0, RollService.ROLL_TICKS) : answer == Response.JUMP ? model.clears(move.family(), windup, 0)
				: walks(answer) ? 0.0 : 1.0;
			double harm = blow.harm(timed, 0.0) * late;
			double early = blow.harm(soon, 0.0);
			if (late < 1.0 && move.fork() > 0.0F && soon.starts() + SEES <= move.fork()) {
				Turn turn = this.turn(option, answer, soon, model);
				if (turn != null && turn.worth() > early + 1.0) {
					option.turns.put(answer, turn);
					sum[1] += chance * (1.0 - late) * turn.worth();
					early = turn.worth();
				}
			}
			sum[0] += chance * (harm + (1.0 - late) * early);
			timed.at(over, at);
			double[] next = from(left, at[0], at[2]);
			sum[2] += chance * RougeKnows.BLOWS.worth(next[0], next[1], act -> this.can.soon((RougeMove) act));
			sum[3] += chance * RougeSight.off(next[0], next[1])[2];
		}
		for (int i = 0; i < 4; i++) {
			sum[i] = whole <= 0.0 ? 0.0 : sum[i] / whole;
		}
		return sum;
	}

	/** Whether this is an answer that somebody begins on as soon as they see anything, and not one they time. */
	private static boolean walks(final Response answer) {
		return switch (answer) {
			case STEP_LEFT, STEP_RIGHT, BACK_OFF, RUN, TOW_OUT, TOW_IN -> true;
			default -> false;
		};
	}

	/** The best there is to go over to at the fork, for somebody who has gone this way by then. */
	private @Nullable Turn turn(final Option option, final Response answer, final Guess.Going way, final PlayerModel model) {
		float fork = option.move.fork();
		double[] left = Coming.left(option.move, option.stride, 0.0, fork);
		Turn best = null;
		for (RougeMove other : this.mind.fork().turns(option.move)) {
			double[] at = new double[3];
			way.at(fork + BALKS + other.when()[0] * 0.5F, at);
			double[] there = from(left, at[0], at[2]);
			float stride = stride(other, there[1]);
			double[] aim = aim(other, there[0], there[1], stride);
			Coming blow = aim == null ? null : Coming.of(RougeKnows.BLOWS, other, aim[0], aim[1], stride, 0.0);
			if (blow == null) {
				continue;
			}
			double[] off = RougeSight.off(there[0], there[1]);
			Guess.Stand stand = new Guess.Stand(there[0], this.sight.stand().y(), there[1], 0.0, 0.0, off[0], off[1], false);
			double harm = Guess.expects(blow, stand, model, other.family(), off[2], RougeRepertoire.out(other), (x, z, chance) -> {
			});
			if (harm >= TURNS_FOR && (best == null || harm > best.worth + 1.0E-6)) {
				best = new Turn(other, harm);
			}
		}
		return best;
	}

	/** A place of the frame it began in, in the one it is left in. */
	static double[] from(final double[] left, final double x, final double z) {
		double turned = Math.toRadians(left[2]);
		double dx = x - left[0];
		double dz = z - left[1];
		// turned to its left, whatever was ahead of it is to its right
		return new double[] {dx * Math.cos(turned) - dz * Math.sin(turned), dx * Math.sin(turned) + dz * Math.cos(turned)};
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
			Coming blow = option.blow();
			if (blow == null) {
				return option;
			}
			asked++;
			if (Guess.leaves(blow, this.sight.stand(), this.sight::inside) && this.others.stream().allMatch(each -> each.spares(blow))) {
				return option;
			}
		}
		return null;
	}

	List<Option> options() {
		return this.options;
	}
}
