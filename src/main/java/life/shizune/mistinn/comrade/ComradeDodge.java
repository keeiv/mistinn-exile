package life.shizune.mistinn.comrade;

import life.shizune.mistinn.dragon.DragonOmen;
import life.shizune.mistinn.stamina.StaminaService;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * How they get out of a blow: every way there is, held against where the blow goes, and the one that costs them least taken.
 * A walk out of it comes before a roll through it, a place they can strike from again before one they cannot, and what they
 * have no breath for is not thought of.
 */
final class ComradeDodge {
	/** What an answer comes to: a move of theirs, or only a run; which way, how far, how long from now, and what it is worth. */
	record Answer(@Nullable ComradeMove move, Vec3 way, double most, float starts, float harm, double cost) {
	}

	/** How much wider the blow is thought than it is by somebody who runs from it, and by somebody who rolls through it. */
	private static final double WIDE = 0.45;
	private static final double NARROW = 0.1;
	/** How long before the blow a roll and a guard are begun. */
	private static final float[] TIMED = {0.22F, 0.1F, 0.36F};
	private static final float RAISED = 0.16F;
	/** The share of a blow of its that comes through a guard timed to it. */
	private static final float THROUGH = 0.3F;
	/** What each point of harm is held to cost, and what being put off the place they wanted does, a block. */
	private static final double HARMS = 0.22;
	private static final double OFF = 0.03;
	private static final double[] RUNS = {1.6, 3.2, 5.5, 9.0, 13.0};
	private static final int WAYS = 12;
	/** How long it is until they slip by something the same way again, in ticks. */
	private static final int SLIPS = 100;

	private ComradeDodge() {
	}

	/**
	 * The best way out for somebody who stands here and can first do something about it this many seconds from now; {@code falls}
	 * is how long it is until it would strike them there.
	 */
	static Answer best(final Comrade self, final DragonOmen omen, final long now, final Vec3 from, final float falls, final float can, final Vec3 wanted) {
		double speed = ComradeFeet.RUN * 20.0 * self.flesh.hurt().pace();
		Answer best = new Answer(null, Vec3.ZERO, 0.0, can, omen.harm(new ComradeWays.Stand(from), now, WIDE), Double.MAX_VALUE);
		for (int i = 0; i < WAYS; i++) {
			Vec3 way = new Vec3(Math.sin(i * Math.PI * 2.0 / WAYS), 0.0, Math.cos(i * Math.PI * 2.0 / WAYS));
			for (double most : RUNS) {
				ComradeWays.Run run = new ComradeWays.Run(from, way, most, can, speed);
				best = better(self, best, omen, now, run, null, way, most, can, WIDE, 0.012 * most, run.ends(), wanted);
			}
		}
		if (self.breath.has(StaminaService.ROLL) && self.flesh.hurt().roll() > 0.15) {
			for (float before : TIMED) {
				float starts = Math.max(can, falls - before);
				for (int i = 0; i < WAYS; i += 2) {
					Vec3 way = new Vec3(Math.sin(i * Math.PI * 2.0 / WAYS), 0.0, Math.cos(i * Math.PI * 2.0 / WAYS));
					ComradeWays.Roll roll = new ComradeWays.Roll(from, way, starts, speed);
					best = better(self, best, omen, now, roll, ComradeMove.ROLL_LEFT, way, ComradeWays.FAR, starts, NARROW, 0.4, roll.at(starts + 0.6F), wanted);
				}
			}
		}
		Vec3 toward = self.faces();
		ComradeMove slip = ComradeMove.of(ComradeMove.Kind.SLIP, self.who(), self.arm());
		if (slip != null && self.breath.has(slip.price) && self.rested(slip, SLIPS)) {
			float starts = Math.max(can, falls - slip.spares() * 0.05F - 0.15F);
			ComradeWays.Does by = new ComradeWays.Does(from, toward, slip, starts, 0.0);
			best = better(self, best, omen, now, by, slip, toward, 0.0, starts, NARROW, 0.1, by.at(starts + slip.length * 0.05F), wanted);
		}
		ComradeMove guard = ComradeMove.of(ComradeMove.Kind.GUARD, self.who(), self.arm());
		if (guard != null && self.breath.has(guard.price)) {
			float starts = Math.max(can, falls - RAISED);
			float through = omen.harm(new ComradeWays.Stand(from), now, NARROW) * THROUGH;
			double cost = through * HARMS + 0.3;
			if (cost < best.cost) {
				best = new Answer(guard, toward, 0.0, starts, through, cost);
			}
		}
		return best;
	}

	private static Answer better(final Comrade self, final Answer best, final DragonOmen omen, final long now, final DragonOmen.Way way, final @Nullable ComradeMove move, final Vec3 toward,
		final double most, final float starts, final double wide, final double takes, final Vec3 ends, final Vec3 wanted) {
		double cost = takes + ends.distanceTo(wanted) * OFF;
		if (cost >= best.cost || !self.stands(ends)) {
			return best;
		}
		float harm = omen.harm(way, now, wide);
		cost += harm * HARMS + (harm > 0.0F ? 0.5 : 0.0);
		return cost < best.cost ? new Answer(move, toward, most, starts, harm, cost) : best;
	}
}
