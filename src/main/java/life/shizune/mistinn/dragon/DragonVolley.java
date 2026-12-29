package life.shizune.mistinn.dragon;

import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.boss.PlayerAction;
import org.jspecify.annotations.Nullable;

/**
 * Which of its lamps it lets go, and when, so that they come to somebody at a moment of its choosing: just before a blow of
 * its body, to have them out of a roll as that falls, or just after, when they mean to take what the blow has left open.
 */
final class DragonVolley {
	/** How long it waits between lamps by the stretch of the fight, in ticks. */
	private static final int[] WAITS = {104, 72, 62, 50};
	/** It keeps this many about it whatever it wants of them. */
	private static final int KEEPS = 2;
	/** How fast one goes on the whole, in blocks a second. */
	private static final double GOES = 11.0;
	/** How much later than a blow of its body one comes at the least while that is all they have seen of it. */
	private static final float FIRST = 1.0F;

	private final WhiteDragon dragon;
	private final DragonPeril peril;
	/** How often lamps let go from each quarter have been sent back. */
	private final double[] returned = new double[DragonQuarter.values().length];

	DragonVolley(final WhiteDragon dragon, final DragonPeril peril) {
		this.dragon = dragon;
		this.peril = peril;
	}

	/** One of this quarter's was sent back. */
	void turnedBack(final DragonQuarter quarter) {
		this.returned[quarter.ordinal()] = this.returned[quarter.ordinal()] * 0.8 + 1.0;
	}

	/** Whether it has any to spare just now. */
	boolean may() {
		return this.peril.quiet() >= WAITS[this.dragon.phase().ordinal()] && this.dragon.fires().hanging() > KEEPS && this.peril.planned() == 0 && !this.dragon.fires().doused();
	}

	/** What one is worth sent to them now: what it may do, less what it costs to have it sent back. */
	double worth(final DragonSight sight) {
		DragonQuarry foe = sight.foe();
		double back = foe.returns();
		if (foe.does(PlayerAction.SWING) || foe.does(PlayerAction.TREAT) || foe.does(PlayerAction.ROLL)) {
			// their hands are full
			back *= 0.4;
		}
		if (!foe.looks(sight.feet())) {
			back *= 0.35;
		}
		double few = this.dragon.fires().hanging() <= KEEPS + 2 ? 1.4 : 1.0;
		return 0.24 + 0.6 * foe.meets() * (foe.does(PlayerAction.TREAT) ? 1.7 : 1.0) - 0.8 * back * few;
	}

	/** The lamp it would let go at them; the hidden ones by choice, if it has a mind to hide them. */
	@Nullable DragonLamp pick(final DragonSight sight, final boolean hidden, final @Nullable DragonLamp but) {
		DragonLamp best = null;
		double least = Double.MAX_VALUE;
		for (DragonLamp lamp : DragonLamp.values()) {
			GhostFire fire = this.dragon.fires().at(lamp);
			if (lamp == but || fire == null || fire.state() != GhostFire.State.KEPT) {
				continue;
			}
			double[] at = DragonSight.local(sight.feet(), sight.yaw(), fire.middle());
			double far = Math.hypot(at[0] - sight.stand().x(), at[1] - sight.stand().z());
			double cost = far * 0.05 + this.returned[lamp.quarter.ordinal()] * 0.4 + (lamp == DragonLamp.BREAST ? 0.8 : 0.0);
			if (hidden && !behind(sight, at)) {
				cost += 1.2;
			}
			if (cost < least) {
				least = cost;
				best = lamp;
			}
		}
		return best;
	}

	/** Whether the dragon's own body stands between them and a place about it. */
	private static boolean behind(final DragonSight sight, final double[] at) {
		return at[0] * sight.stand().x() < 0.0 || at[1] < -3.0 && sight.stand().z() > 6.0;
	}

	/** How long one takes from there to somebody who stands here, from when it begins to swell, in seconds. */
	private float takes(final DragonLamp lamp, final DragonSight sight, final double x, final double z) {
		GhostFire fire = this.dragon.fires().at(lamp);
		if (fire == null) {
			return 9.0F;
		}
		double[] at = DragonSight.local(sight.feet(), sight.yaw(), fire.middle());
		boolean seen = sight.foe().looks(fire.middle());
		return (seen ? GhostFire.WINDUP : GhostFire.WINDUP_UNSEEN) * 0.05F + (float) (Math.hypot(at[0] - x, at[1] - z) / GOES);
	}

	/** The lamps that go with a move whose blows fall from this moment to that, if any do; {@code x} and {@code z} are where it takes them to be. */
	List<DragonAct.Send> with(final DragonMove move, final DragonSight sight, final float first, final float last, final double x, final double z, final boolean hidden) {
		if (!this.may() || DragonPeril.great(move) || this.worth(sight) < 0.12) {
			return List.of();
		}
		DragonLamp lamp = this.pick(sight, hidden, null);
		if (lamp == null) {
			return List.of();
		}
		boolean alone = first >= last;
		DragonPhase phase = this.dragon.phase();
		float takes = this.takes(lamp, sight, x, z);
		List<DragonAct.Send> sends = new ArrayList<>();
		float before = first - DragonPeril.BETWEEN - 0.05F - takes;
		if (alone) {
			sends.add(new DragonAct.Send(lamp, 3, 1.0));
		} else if (phase != DragonPhase.WHITE && before >= 0.0F) {
			sends.add(new DragonAct.Send(lamp, Math.round(before * 20.0F), 1.0));
		} else {
			float after = last + (phase == DragonPhase.WHITE ? FIRST : DragonPeril.BETWEEN + 0.05F) - takes;
			sends.add(new DragonAct.Send(lamp, Math.max(0, Math.round(after * 20.0F)), 1.0));
		}
		if ((phase == DragonPhase.DARK || phase == DragonPhase.LAST || alone && phase == DragonPhase.LIT) && this.dragon.fires().hanging() > KEEPS + 2) {
			DragonLamp other = this.pick(sight, hidden, lamp);
			if (other != null) {
				int least = sends.getFirst().after() + DragonPeril.APART + 2;
				float second = (alone ? 0.0F : last + DragonPeril.BETWEEN + 0.1F) - this.takes(other, sight, x, z);
				sends.add(new DragonAct.Send(other, Math.max(least, Math.round(second * 20.0F)), 1.0));
			}
		}
		return List.copyOf(sends);
	}
}
