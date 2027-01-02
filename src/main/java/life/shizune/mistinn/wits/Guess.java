package life.shizune.mistinn.wits;

import java.util.EnumMap;
import java.util.Map;
import life.shizune.mistinn.boss.PlayerModel;
import life.shizune.mistinn.boss.Response;
import life.shizune.mistinn.stamina.RollService;

/**
 * What somebody may do about a blow that is coming, and where that takes them: the thirteen answers that are learned of
 * hunters, gone through as a way across the ground. Everything is in its own frame, x to its left and z ahead,
 * in metres and seconds from the moment the blow is begun on.
 */
public final class Guess {
	/** Nobody answers sooner than this after a tell begins. */
	public static final float REACTS = 0.35F;
	/** How much later somebody answers who is in the middle of something. */
	private static final float BUSY = 0.3F;
	private static final double STEPS = 3.4;
	private static final double STEPS_MOST = 3.0;
	private static final double BACKS = 3.2;
	public static final double RUNS = 5.4;
	private static final double ROLLS = Response.ROLL_DISTANCE / 0.5;
	private static final double TOWS = 11.0;
	private static final double TOW_FAR = 7.5;
	/** How long a roll keeps them from harm, and how long before the blow one that is timed for it begins. */
	private static final float SPARES = RollService.ROLL_TICKS * 0.05F;
	private static final float TIMED = 0.22F;
	private static final float JUMPS = 0.28F;
	private static final double HIGH = 1.2;
	private static final Response[] ANSWERS = Response.values();
	/** Answers less likely than this are left out. */
	private static final double RARE = 0.035;

	/** Where somebody stands as it begins and how far above its own feet, which way and how fast they are going, the way straight off from it, and how long they are taken up. */
	public record Stand(double x, double y, double z, double vx, double vz, double awayX, double awayZ, boolean busy) {
		float reacts() {
			return this.busy ? REACTS + BUSY : REACTS;
		}
	}

	/** One way through it: on as they were until they answer, then this way, this fast and this far. */
	public record Going(Stand from, float starts, double toX, double toZ, double speed, double most, float spareFrom, float spareTo, float highFrom, float highTo) implements Path {
		@Override
		public void at(final float time, final double[] into) {
			double before = Math.min(time, this.starts);
			double gone = time <= this.starts ? 0.0 : Math.min(this.most, this.speed * (time - this.starts));
			into[0] = this.from.x + this.from.vx * before + this.toX * gone;
			into[1] = this.from.y + (time > this.highFrom && time < this.highTo ? HIGH : 0.0);
			into[2] = this.from.z + this.from.vz * before + this.toZ * gone;
		}

		@Override
		public boolean spared(final float time) {
			return time >= this.spareFrom && time <= this.spareTo;
		}

		public static Going run(final Stand from, final float starts, final double toX, final double toZ, final double speed, final double most) {
			return new Going(from, starts, toX, toZ, speed, most, 9.0F, 0.0F, 9.0F, 0.0F);
		}

		public static Going roll(final Stand from, final float starts, final double toX, final double toZ) {
			return new Going(from, starts, toX, toZ, ROLLS, Response.ROLL_DISTANCE, starts, starts + SPARES, 9.0F, 0.0F);
		}
	}

	/** Somebody asking what becomes of them once it is over: told where each answer has taken them, and how likely that was. */
	public interface Ends {
		void at(double x, double z, double chance);
	}

	private Guess() {
	}

	/** One answer to a blow that first falls at this moment; {@code timed} is whether what has to be timed is. */
	public static Going way(final Response answer, final Stand from, final float first, final boolean timed) {
		double leftX = -from.awayZ;
		double leftZ = from.awayX;
		float reacts = from.reacts();
		float on = Math.max(reacts, timed ? first - TIMED : Math.min(reacts, first - SPARES - 0.1F));
		return switch (answer) {
			case ROLL_LEFT -> Going.roll(from, on, leftX, leftZ);
			case ROLL_RIGHT -> Going.roll(from, on, -leftX, -leftZ);
			case ROLL_BACK -> Going.roll(from, on, from.awayX, from.awayZ);
			case ROLL_IN -> Going.roll(from, on, -from.awayX, -from.awayZ);
			case STEP_LEFT -> Going.run(from, reacts, leftX, leftZ, STEPS, STEPS_MOST);
			case STEP_RIGHT -> Going.run(from, reacts, -leftX, -leftZ, STEPS, STEPS_MOST);
			case BACK_OFF -> Going.run(from, reacts, from.awayX, from.awayZ, BACKS, 6.0);
			case RUN -> Going.run(from, reacts, from.awayX, from.awayZ, RUNS, 40.0);
			case TOW_OUT -> Going.run(from, reacts + 0.1F, from.awayX, from.awayZ, TOWS, TOW_FAR);
			case TOW_IN -> Going.run(from, reacts + 0.1F, -from.awayX, -from.awayZ, TOWS, TOW_FAR);
			case JUMP -> new Going(from, reacts, 0.0, 0.0, 0.0, 0.0, 9.0F, 0.0F, timed ? first - JUMPS : reacts, timed ? first + JUMPS : reacts + 2.0F * JUMPS);
			case TRADE, STAY -> Going.run(from, reacts, 0.0, 0.0, 0.0, 0.0);
		};
	}

	/** Where each answer has taken them by this moment, and how likely it is, if they time it for the blow. */
	public static Map<Response, double[]> places(final Stand from, final PlayerModel model, final String family, final double far, final float when) {
		return places(from, model, family, far, when, true);
	}

	/** The same, for when they have been seen to roll: whoever does at the first look of it is all the way there by then, and whoever waits for it has only just begun. */
	public static Map<Response, double[]> ends(final Stand from, final PlayerModel model, final String family, final double far, final float when) {
		return places(from, model, family, far, when, model.dodge(family, Math.max(1, Math.round(when * 20.0F)), 0, RollService.ROLL_TICKS) >= 0.5);
	}

	private static Map<Response, double[]> places(final Stand from, final PlayerModel model, final String family, final double far, final float when, final boolean waits) {
		Map<Response, double[]> places = new EnumMap<>(Response.class);
		model.responses(family, far).forEach((answer, chance) -> {
			double[] at = new double[3];
			way(answer, from, when, waits || !answer.roll()).at(when, at);
			places.put(answer, new double[] {at[0], at[2], chance});
		});
		return places;
	}

	/** What a blow is likely to cost somebody who answers as they have been seen to. */
	public static double expects(final Coming blow, final Stand from, final PlayerModel model, final String family, final double far, final float over, final Ends ends) {
		Map<Response, Double> chances = model.responses(family, far);
		int windup = Math.max(1, Math.round(blow.first() * 20.0F));
		double sum = 0.0;
		double whole = 0.0;
		double[] at = new double[3];
		for (Response answer : ANSWERS) {
			double chance = chances.getOrDefault(answer, 0.0);
			if (chance < RARE) {
				continue;
			}
			whole += chance;
			Going timed = way(answer, from, blow.first(), true);
			double harm;
			if (answer.roll() || answer == Response.JUMP) {
				double right = answer.roll() ? model.dodge(family, windup, 0, RollService.ROLL_TICKS) : model.clears(family, windup, 0);
				harm = right * blow.harm(timed, 0.0) + (1.0 - right) * blow.harm(way(answer, from, blow.first(), false), 0.0);
			} else {
				harm = blow.harm(timed, 0.0);
			}
			sum += chance * harm;
			timed.at(over, at);
			ends.at(at[0], at[2], chance);
		}
		return whole <= 0.0 ? 0.0 : sum / whole;
	}

	/**
	 * Whether somebody who stands so has a way out of this on their own feet: a run to somewhere it does not reach, or a roll
	 * as it falls. {@code inside} says whether a place is one they can stand at. No line of theirs is counted on.
	 */
	public static boolean leaves(final Coming blow, final Stand from, final Inside inside) {
		double[] at = new double[3];
		float reacts = from.reacts();
		for (double most : new double[] {0.0, 3.0, 6.0, 10.0, 14.0}) {
			for (int i = 0; i < (most == 0.0 ? 1 : 16); i++) {
				double turn = i * Math.PI / 8.0;
				Going run = Going.run(from, reacts, Math.sin(turn), Math.cos(turn), RUNS, most);
				run.at(20.0F, at);
				if (inside.has(at[0], at[2]) && blow.harm(run, 0.6) <= 0.0F) {
					return true;
				}
			}
		}
		for (int i = 0; i < 8; i++) {
			double turn = i * Math.PI / 4.0;
			Going roll = Going.roll(from, Math.max(reacts, blow.first() - TIMED), Math.sin(turn), Math.cos(turn));
			roll.at(20.0F, at);
			if (inside.has(at[0], at[2]) && blow.harm(roll, 0.15) <= 0.0F) {
				return true;
			}
		}
		return false;
	}

	/** Whether a place is one somebody could stand at. */
	public interface Inside {
		boolean has(double x, double z);
	}
}
