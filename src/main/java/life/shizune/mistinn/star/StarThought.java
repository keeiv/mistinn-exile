package life.shizune.mistinn.star;

import java.util.ArrayList;
import java.util.Comparator;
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
import life.shizune.mistinn.wits.Path;
import life.shizune.mistinn.wits.Way;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * One making up of its mind, gone on with over a few ticks. What it asks of everything it could do is when that would get to
 * them, and what they will be at just then: whether whoever goes as soon as they see it begin has been and is standing there
 * again, or whoever waits for it is late for it. Of two things that begin alike and come at different times it takes the one
 * they are not ready for. Nothing in it is left to chance.
 */
final class StarThought {
	/** How many of what it could do it weighs in a tick. */
	private static final int WEIGHS = 6;
	/** What a point of harm is worth, and what the place they are left at is. */
	private static final double HARM = 0.1;
	private static final double NEXT = 0.03;
	/** Two that are worth this much the same are not told apart by it. */
	private static final double SAME = 0.02;
	private static final double MATTERS = 5.0;
	/** What it is worth that somebody has to do something about a blow, whether or not it lands. */
	private static final double PRESSES = 0.28;
	private static final double TIRES = 0.5;
	/** What harm there is in it to anybody else who is there is worth, beside what there is in it to whoever it is at. */
	private static final double ALSO = 0.5;
	/** An answer less likely than this is not aimed at for itself, and one less likely than this is not thought of at all. */
	private static final double LIKELY = 0.13;
	private static final double RARE = 0.035;
	/** How much it goes by whether they go by the look of a thing in choosing between one that comes at once and one that comes later. */
	private static final double WHEN = 2.6;
	/** How much nearer or further off than that it still comes to somebody with its blades, in metres. */
	private static final double REACHES = 5.0;
	/** How long there has to be between what burns on it coming back and the blow, and how long before any at all, in seconds. */
	private static final float NOTICE = 0.64F;
	private static final float LEAST = 0.62F;

	/** One thing it could do: a move, the place it is meant for in its own frame, and how far it is carried. */
	static final class Option {
		final StarMove move;
		final double x;
		final double z;
		final float stride;
		double worth;

		Option(final StarMove move, final double x, final double z, final float stride) {
			this.move = move;
			this.x = x;
			this.z = z;
			this.stride = stride;
		}

		@Nullable Coming blow() {
			return this.move.strikes() && this.move != StarMove.COMET ? Coming.of(StarKnows.BLOWS, this.move, this.x, this.z, this.stride, 0.0) : null;
		}

		@Override
		public String toString() {
			return String.format(Locale.ROOT, "%s(%.1f, %.1f)x%.2f=%.2f", this.move, this.x, this.z, this.stride, this.worth);
		}
	}

	private final StarSight sight;
	/** The same for everybody else who is about. */
	private final List<StarSight> others;
	private final StarMind mind;
	private final StarRepertoire can;
	private final Predicate<StarMove> let;
	private final List<Option> options = new ArrayList<>();
	private int weighed;

	StarThought(final StarSight sight, final StarMind mind, final Predicate<StarMove> let) {
		this.sight = sight;
		this.others = mind.others().stream().map(each -> StarSight.of(each, sight.lie(), sight.time(), sight.feet(), sight.yaw(), 0, false)).toList();
		this.mind = mind;
		this.can = mind.can();
		this.let = let;
		for (StarMove move : StarMove.values()) {
			if (this.can.may(move) && let.test(move) && (move.lights() <= 0.0F || this.shown(move))) {
				this.ways(move);
			}
		}
	}

	StarSight sight() {
		return this.sight;
	}

	/** Nobody is held out on who has not been shown what it looks like when it is not. */
	private boolean shown(final StarMove late) {
		for (StarMove each : StarMove.values()) {
			if (each != late && each.later() == late) {
				return this.can.times(each) > 0;
			}
		}
		return true;
	}

	// ── What it could do ───────────────────────────────────────────

	/** Everywhere this move could be meant for. */
	private void ways(final StarMove move) {
		double x = this.sight.stand().x();
		double z = this.sight.stand().z();
		if (!move.strikes()) {
			if (!this.strays(move, 1.0F)) {
				this.options.add(new Option(move, x, z, move == StarMove.RECOIL || move == StarMove.TAKE_OFF ? StarPilot.stride(move, z) : 1.0F));
			}
			return;
		}
		if (this.sight.up() && !move.winged()) {
			return;
		}
		List<double[]> places = new ArrayList<>();
		Map<Response, double[]> answers = Guess.places(this.sight.stand(), this.sight.foe().model(), move.family(), this.sight.near(), move.when()[0]);
		double[] stays = answers.get(Response.STAY);
		this.put(move, stays[0], stays[1], places);
		if (move.aimed() || move == StarMove.BURST || move.side(true) == StarMove.STAB_LEFT) {
			answers.entrySet().stream().filter(each -> each.getValue()[2] >= LIKELY && each.getKey() != Response.STAY && each.getKey() != Response.TRADE)
				.sorted(Comparator.comparingDouble((Map.Entry<Response, double[]> each) -> -each.getValue()[2]).thenComparing(Map.Entry::getKey)).limit(2)
				.forEach(each -> this.put(move, each.getValue()[0], each.getValue()[1], places));
		}
	}

	/** A move meant for one place, as near to it as it can be aimed and carried; left out if that is nowhere near, or it has been thought of. */
	private void put(final StarMove move, final double x, final double z, final List<double[]> places) {
		for (double[] had : places) {
			if (Math.hypot(had[0] - x, had[1] - z) < 1.6) {
				return;
			}
		}
		float stride = stride(move, z);
		double[] aim = aim(move, x, z, stride);
		if (aim != null && !this.strays(move, stride)) {
			places.add(new double[] {x, z});
			this.options.add(new Option(move, aim[0], aim[1], stride));
		}
	}

	/** What this has to be aimed at to come to somebody here, carried so far; null if it does not come near them. */
	private static double @Nullable [] aim(final StarMove move, final double x, final double z, final float stride) {
		double gone = (stride - 1.0F) * ahead(move);
		double toX = StarKnows.BLOWS.aimX(move, x);
		double toZ = move.leads() ? StarKnows.AHEAD : StarKnows.BLOWS.aimZ(move, z - gone);
		Way way = StarKnows.BLOWS.of(move, toX, toZ);
		if (move.leads() && (Math.abs(toX - x) > 1.0 || Math.abs(z - gone - toZ) > REACHES)) {
			return null;
		}
		if (way == null || move.aimed() && Math.hypot(toX - x, toZ + gone - z) > 2.0 || !move.aimed() && !way.near(x, z - gone, 3.0)) {
			return null;
		}
		return new double[] {toX, toZ};
	}

	private static double ahead(final StarMove move) {
		return Coming.left(move, 1.0F, 0.0, move.when() == null ? move.ticks() * 0.05F : move.when()[1])[1];
	}

	/** How far this is to be carried, beside what it is by nature, to come to somebody that far ahead: what each of them comes to of itself is measured, and lies there. */
	static float stride(final StarMove move, final double z) {
		double ahead = Math.max(0.5, move.clip().at(Channel.GO_AHEAD, move.when() == null ? move.clip().length : move.when()[1]));
		return (float) switch (move.side(true)) {
			case BITE -> Math.clamp(1.0 + (z - 14.0) / ahead, 0.3, 2.6);
			case STAB_LEFT, HELD_LEFT -> Math.clamp(1.0 + (z - 18.0) / ahead, 0.2, 2.6);
			case TWICE_LEFT -> Math.clamp(1.0 + (z - 19.0) / ahead, 0.3, 2.0);
			case RAKE_LEFT -> Math.clamp(1.0 + (z - 9.0) / ahead, 0.3, 2.0);
			case CRUSH, LOOM -> Math.clamp(1.0 + (z - 16.0) / ahead, 0.3, 2.4);
			case BURST -> Math.clamp((z - 2.0) / ahead, 0.45, 1.35);
			default -> 1.0;
		};
	}

	/** Whether there is no going where this would take it. */
	private boolean strays(final StarMove move, final float stride) {
		if (move.winged() || move == StarMove.RECOIL || move == StarMove.TAKE_OFF) {
			// that is looked to by whoever flies it
			return false;
		}
		double[] left = Coming.left(move, stride, 0.0, move.ticks() * 0.05F);
		Vec3 feet = this.sight.feet();
		if (Math.hypot(left[0], left[1]) < 1.5) {
			return false;
		}
		Vec3 to = this.sight.world(left[0], left[1]);
		if (move.side(true) == StarMove.HOP_LEFT) {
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
		StarMove move = option.move;
		PlayerModel model = this.sight.foe().model();
		Coming blow = option.blow();
		double worth = this.mind.favours(move) - TIRES * this.can.tires(move);
		if (blow == null) {
			option.worth = worth + this.mind.of(option, this.sight) + this.can.eager(move) * 0.6;
			return;
		}
		double[] sum = this.answers(option, blow, model);
		worth += sum[0] * HARM * (0.6 + 0.8 * this.can.lands(move)) + this.can.eager(move) * Math.min(1.0, sum[0] / MATTERS);
		if (move.later() != move || move.lights() > 0.0F) {
			// whoever has gone by the look of it every time is not waited for by what comes at once, nor the other way about
			double early = model.rollsOnTheTell() - 0.5;
			worth += (move.lights() > 0.0F ? early : -early) * WHEN;
		}
		for (StarSight each : this.others) {
			worth += each.harm(blow) * HARM * ALSO;
		}
		worth += PRESSES * Math.min(1.0, blow.harm(Guess.way(Response.STAY, this.sight.stand(), blow.first(), true), 0.0) / MATTERS) * (this.sight.near() > 9.0 ? 1.7 : 1.0);
		double open = Math.max(0.0, move.ticks() * 0.05 - blow.last());
		worth -= move.winged() ? 0.0 : 0.075 * open * model.punishes(move.family()) * Math.clamp(1.0 - sum[2] / 9.0, 0.0, 1.0);
		worth -= 0.03 * blow.first() + 0.08 * (move.winged() ? 0 : move.costs());
		option.worth = worth + sum[1] * NEXT;
	}

	/** Goes through every answer there is to the look of this: what it does to them in all, and how they are left. */
	private double[] answers(final Option option, final Coming blow, final PlayerModel model) {
		StarMove move = option.move;
		Guess.Stand stand = this.sight.stand();
		Map<Response, Double> chances = model.responses(move.family(), this.sight.near());
		// whoever times it goes by when it gets to them
		float comes = blow.comes(Guess.way(Response.STAY, stand, blow.first(), true));
		int windup = Math.max(1, Math.round(comes * 20.0F));
		float over = StarRepertoire.out(move);
		double[] left = Coming.left(move, option.stride, 0.0, over);
		double[] at = new double[3];
		double[] sum = new double[3];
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
			if (move.lights() > 0.0F) {
				// it looks where they are once more as it lights up again, and it is there that it goes
				sum[0] += chance * held(blow, move, answer, stand, comes, model, windup);
				timed.at(over, at);
				this.leaves(left, at, chance, sum);
				continue;
			}
			double late = answer.roll() ? model.dodge(move.family(), windup, 0, RollService.ROLL_TICKS) : answer == Response.JUMP ? model.clears(move.family(), windup, 0) : 1.0;
			sum[0] += chance * (blow.harm(timed, 0.0) * late + blow.harm(soon, 0.0) * (1.0 - late));
			timed.at(over, at);
			this.leaves(left, at, chance, sum);
		}
		for (int i = 0; i < 3; i++) {
			sum[i] = whole <= 0.0 ? 0.0 : sum[i] / whole;
		}
		return sum;
	}

	/** How they are left by it, and how good that is for it. */
	private void leaves(final double[] left, final double[] at, final double chance, final double[] sum) {
		double[] next = from(left, at[0], at[2]);
		sum[1] += chance * StarKnows.BLOWS.worth(next[0], next[1], act -> !((StarMove) act).winged() && this.can.soon((StarMove) act));
		sum[2] += chance * StarSight.off(next[0], next[1])[2];
	}

	/** What one that is held out does to somebody who answers so: whoever has gone by the look of it has gone, and stands there; and whoever waits for it is as well off as ever. */
	private static double held(final Coming blow, final StarMove move, final Response answer, final Guess.Stand stand, final float comes, final PlayerModel model, final int windup) {
		double late = answer.roll() ? model.dodge(move.family(), windup, 0, RollService.ROLL_TICKS) : answer == Response.JUMP ? model.clears(move.family(), windup, 0) : 1.0;
		return late * blow.harm(new Found(Guess.way(answer, stand, comes, true), stand, move.lights()), 0.0)
			+ (1.0 - late) * blow.harm(new Found(Guess.way(answer, stand, comes, false), stand, move.lights()), 0.0);
	}

	/** Somebody's way as it is for what goes, from this moment on, wherever they are by then. */
	private record Found(Guess.Going way, Guess.Stand from, float when) implements Path {
		@Override
		public void at(final float time, final double[] into) {
			this.way.at(this.when, into);
			double x = into[0];
			double z = into[2];
			this.way.at(time, into);
			into[0] += this.from.x() - x;
			into[2] += this.from.z() - z;
		}

		@Override
		public boolean spared(final float time) {
			return this.way.spared(time);
		}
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
			if (option.worth < least || asked >= 5) {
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
			if (tells(option.move, blow, this.sight) && Guess.leaves(blow, this.sight.stand(), this.sight::inside) && this.others.stream().allMatch(each -> each.spares(blow))) {
				return option;
			}
		}
		return null;
	}

	/** Whether there is time enough between the last there is to be seen of it and when it gets to them. */
	static boolean tells(final StarMove move, final Coming blow, final StarSight sight) {
		float comes = blow.comes(Guess.way(Response.STAY, sight.stand(), blow.first(), true));
		return comes >= LEAST && (move.lights() <= 0.0F || comes - move.lights() >= NOTICE);
	}

	List<Option> options() {
		return this.options;
	}
}
