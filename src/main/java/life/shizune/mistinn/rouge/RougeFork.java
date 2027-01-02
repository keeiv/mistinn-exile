package life.shizune.mistinn.rouge;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import life.shizune.mistinn.boss.PlayerAction;
import life.shizune.mistinn.boss.Response;
import life.shizune.mistinn.wits.Coming;
import life.shizune.mistinn.wits.Guess;
import life.shizune.mistinn.wits.Lie;
import life.shizune.mistinn.wits.Path;
import life.shizune.mistinn.wits.Quarry;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 岔點: the moment at which what it has begun on is settled, one way or the other. Whoever has gone by the look of it has gone
 * somewhere by then, and there may be something that does better for where that is. It goes by what it has seen them do and by
 * nothing else, and it never does anything that they have no way out from under.
 */
final class RougeFork {
	/** How far round it comes in the moment it is between two things, in degrees: as far as something of its length can. */
	static final float COMES_ROUND = 22.0F;
	/** How often it has to have turned to something else before it does so to more than two things, and then to anything. */
	private static final int TAUGHT = 2;
	private static final int TAUGHT_MORE = 6;
	/** How far somebody has to have gone by the fork for that to be an answer. */
	private static final double ANSWERED = 0.9;
	/** How likely somebody has to be to go somewhere for it to go for that. */
	private static final double LIKELY = 0.15;
	/** How much further somebody walks on who has begun to, before they see what is coming, in metres. */
	private static final double WALKS_ON = 1.5;
	/** How far out it allows for being about where somebody will be, in metres. */
	private static final double UNSURE = 1.1;
	/** How late it sees, in seconds. */
	private static final float SIGHT = 0.15F;
	/** How likely somebody it is not looking at is to take it that this is none of theirs, and to stay as they are. */
	private static final double UNAWARE = 0.6;
	/** From how fast on somebody is not going anywhere on their feet, in metres a second. */
	private static final double FLINGS = 6.4;

	private final Rougeveil rouge;
	private final RougeWill will;
	private final Lie lie;
	private final RougeThought.Option none = new RougeThought.Option(RougeMove.NONE, 0.0, 0.0, 1.0F, null);
	/** Whom it is minding, what it is about, how things stood as it was settled on, and where that began. */
	private @Nullable Quarry foe;
	private RougeThought.Option act = this.none;
	private @Nullable RougeSight began;
	private Vec3 from = Vec3.ZERO;
	private float faced;
	/** Who else is about. */
	private List<Quarry> others = List.of();
	/** How often it has thought better of something. */
	private int times;

	RougeFork(final Rougeveil rouge, final RougeWill will, final Lie lie) {
		this.rouge = rouge;
		this.will = will;
		this.lie = lie;
	}

	/** It has just begun on this. */
	void begins(final Quarry one, final RougeThought.Option option, final RougeSight sight, final Vec3 where, final float facing) {
		this.foe = one;
		this.act = option;
		this.began = sight;
		this.from = where;
		this.faced = facing;
	}

	/** What would do better now, for somebody who has already done something about this; null if they have not, or nothing would. */
	@Nullable Turned better(final ServerLevel level, final RougeMove doing, final List<Quarry> others) {
		this.others = others;
		Gone gone = this.gone(this.foe);
		if (gone == null && doing != RougeMove.SHAM) {
			return null;
		}
		if (gone == null) {
			// they have not stirred: then it is as well to be quick
			double[] is = RougeSight.local(this.from, this.faced, this.foe.at());
			gone = new Gone(is[0], is[1], 0.0, 0.0, 0.0, 0.0, 0.0F, 0.0F);
		}
		Coming blow = this.act.blow();
		float still = blow == null ? 0.0F : blow.harm(gone, 0.1);
		Turned best = null;
		for (RougeMove other : this.turns(doing)) {
			double[] at = new double[3];
			gone.at(this.rouge.moment() + RougeThought.BALKS + Guess.REACTS, at);
			Turned one = this.would(level, this.foe, other, RougeThought.BALKS, RougeSight.world(this.from, this.faced, at[0], at[2]));
			if (one != null && (best == null || one.harm > best.harm + 1.0E-6)) {
				best = one;
			}
		}
		for (Quarry each : others) {
			for (RougeMove other : this.turns(doing)) {
				Turned one = this.would(level, each, other, RougeThought.BALKS, this.soon(each, RougeThought.BALKS + Guess.REACTS));
				if (one != null && (best == null || one.harm > best.harm + 1.0E-6)) {
					best = one;
				}
			}
		}
		// what it began on is good enough if it still has them
		if (best == null || best.harm < still * 0.8) {
			return null;
		}
		this.times++;
		return best;
	}

	/**
	 * The way somebody has already gone about what it is doing, on from where it last saw them: in the frame it began in, this way,
	 * this fast, and no further than that; and for how much of it they are out of harm's way.
	 */
	private record Gone(double x, double z, double toX, double toZ, double fast, double most, float since, float spared) implements Path {
		@Override
		public void at(final float time, final double[] into) {
			double far = Math.clamp((time - this.since) * this.fast, 0.0, this.most);
			into[0] = this.x + this.toX * far;
			into[1] = 0.0;
			into[2] = this.z + this.toZ * far;
		}

		@Override
		public boolean spared(final float time) {
			return time < this.spared;
		}
	}

	/** Which way they have gone, by where they are and how they are going, seen a little late as all of it is; null if that is nowhere yet. */
	private @Nullable Gone gone(final Quarry one) {
		float since = this.rouge.moment() - SIGHT;
		Vec3 seen = one.at();
		double moved = one == this.foe ? seen.subtract(this.began.them()).horizontalDistance() : 0.0;
		Vec3 going = one.going().multiply(1.0, 0.0, 1.0).scale(20.0);
		double fast = going.length();
		boolean rolls = one.does(PlayerAction.ROLL) || one.does(PlayerAction.TOW) || fast > FLINGS;
		if (!rolls && moved < ANSWERED && one == this.foe) {
			return null;
		}
		double[] at = RougeSight.local(this.from, this.faced, seen);
		double[] way = fast < 0.5 ? new double[] {0.0, 0.0} : RougeSight.local(Vec3.ZERO, this.faced, going.scale(1.0 / fast));
		double left = rolls ? Math.max(0.0, Response.ROLL_DISTANCE - moved) : WALKS_ON;
		return new Gone(at[0], at[1], way[0], way[1], fast, left, since, rolls ? since + (float) (left / Math.max(1.0, fast)) : 0.0F);
	}

	/** What a move would come to, begun on so soon from now: where it has to be aimed, and how far carried. */
	record Turned(RougeMove move, double[] aim, float stride, RougeSight sight, Vec3 place, double harm) {
	}

	/** The same; null if it would do nothing to them, or if they would have no way out from under it. */
	private @Nullable Turned would(final ServerLevel level, final Quarry one, final RougeMove other, final float soon, final Vec3 there) {
		if (one.aloft()) {
			return null;
		}
		RougeSight now = RougeSight.of(one, this.lie, level.getGameTime(), this.rouge.position(), this.rouge.getYRot(), there);
		List<Vec3> places = new ArrayList<>(List.of(there));
		// and where they would go from there, if they do about this what they do about it at other times
		Guess.places(now.stand(), one.model(), other.family(), now.near(), other.when()[0]).entrySet().stream().filter(each -> each.getValue()[2] >= LIKELY && each.getKey() != Response.STAY)
			.sorted(Comparator.comparingDouble((Map.Entry<Response, double[]> each) -> -each.getValue()[2]).thenComparing(Map.Entry::getKey)).limit(2)
			.forEach(each -> places.add(now.world(each.getValue()[0], each.getValue()[1])));
		Turned best = null;
		for (Vec3 place : places) {
			// with its head over to one side it comes round a little, to where they will be
			float off = Mth.wrapDegrees(RougeSteps.yaw(this.rouge.position(), place) - this.rouge.getYRot());
			float yaw = this.rouge.getYRot() + (soon <= 0.0F ? 0.0F : Math.clamp(off, -COMES_ROUND, COMES_ROUND));
			RougeSight sight = RougeSight.of(one, this.lie, level.getGameTime(), this.rouge.position(), yaw, there);
			double[] at = RougeSight.local(sight.feet(), yaw, place);
			float stride = RougeThought.stride(other, at[1]);
			double[] aim = RougeThought.aim(other, at[0], at[1], stride);
			Coming blow = aim == null ? null : Coming.of(RougeKnows.BLOWS, other, aim[0], aim[1], stride, 0.0);
			if (blow == null || !Guess.leaves(blow, sight.stand(), sight::inside) || !this.sparesThem(level, blow, one, yaw)) {
				continue;
			}
			double harm = this.expects(blow, sight, other);
			if (harm >= 2.0 && (best == null || harm > best.harm + 1.0E-6)) {
				best = new Turned(other, aim, stride, sight, place, harm);
			}
		}
		return best;
	}

	/** What a blow is likely to do to them, seeing that nobody is ever quite where they are taken to be: one that is good to either side of that as well is the better for it. */
	private double expects(final Coming blow, final RougeSight sight, final RougeMove move) {
		double sum = 0.0;
		for (int i = -1; i <= 1; i++) {
			Guess.Stand at = sight.stand();
			Guess.Stand by = new Guess.Stand(at.x() - at.awayZ() * i * UNSURE, at.y(), at.z() + at.awayX() * i * UNSURE, at.vx(), at.vz(), at.awayX(), at.awayZ(), at.busy());
			sum += Guess.expects(blow, by, sight.foe().model(), move.family(), sight.near(), RougeRepertoire.out(move), (x, z, chance) -> {
			});
		}
		double harm = sum / 3.0;
		return sight.foe() == this.foe ? harm : harm + (sight.harm(blow) - harm) * UNAWARE;
	}

	/** Whether whoever else it would come to has a way out from under it as well. */
	private boolean sparesThem(final ServerLevel level, final Coming blow, final Quarry one, final float yaw) {
		for (Quarry each : this.others) {
			if (each != one && !RougeSight.of(each, this.lie, level.getGameTime(), this.rouge.position(), yaw, 0, false).spares(blow)) {
				return false;
			}
		}
		return one == this.foe || RougeSight.of(this.foe, this.lie, level.getGameTime(), this.rouge.position(), yaw, 0, false).spares(blow);
	}

	/** Where somebody will be so many seconds from now. */
	private Vec3 soon(final Quarry one, final float from) {
		Gone gone = this.gone(one);
		if (gone == null) {
			return one.at();
		}
		double[] at = new double[3];
		gone.at(this.rouge.moment() + from, at);
		return RougeSight.world(this.from, this.faced, at[0], at[2]);
	}

	/** The same, now that it comes to that: what it had in mind, or whatever else does if they are not where it had taken them to be; null if nothing does. */
	@Nullable Turned now(final ServerLevel level, final Turned over) {
		Quarry who = over.sight.foe();
		Turned now = this.would(level, who, over.move, 0.0F, this.soon(who, Guess.REACTS));
		if (now != null) {
			return now;
		}
		for (RougeMove each : this.turns(this.act.move)) {
			Turned one = this.would(level, who, each, 0.0F, this.soon(who, Guess.REACTS));
			if (one != null && (now == null || one.harm > now.harm + 1.0E-6)) {
				now = one;
			}
		}
		return now;
	}

	/** What it may go over to from this, as far as it lets them see that yet: two things at first, and more once they have met those. */
	List<RougeMove> turns(final RougeMove from) {
		// one that is over at once, and one that is a while in coming: whoever is quick is caught by the second and not by the first
		List<RougeMove> all = new ArrayList<>(List.of(RougeMove.TWICE_LEFT, RougeMove.TWICE_RIGHT, from == RougeMove.LUNGE ? RougeMove.POUNCE : RougeMove.LUNGE));
		if (this.times >= TAUGHT || this.will.stage() > 0) {
			all.add(RougeMove.BITE);
		}
		if (this.times >= TAUGHT_MORE || this.will.stage() > 1) {
			all.add(RougeMove.CLAW_LEFT);
			all.add(RougeMove.CLAW_RIGHT);
			all.add(RougeMove.SWEEP_LEFT);
			all.add(RougeMove.SWEEP_RIGHT);
		}
		all.removeIf(each -> each == from || each.other() == from);
		return all;
	}
}
