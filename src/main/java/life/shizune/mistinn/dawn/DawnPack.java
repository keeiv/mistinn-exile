package life.shizune.mistinn.dawn;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import life.shizune.mistinn.wits.Coming;
import life.shizune.mistinn.wits.Guess;
import life.shizune.mistinn.wits.Lie;
import life.shizune.mistinn.wits.Quarry;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 喚群: it has called, and out of each of its prints something gets up and goes for them, one after another, and the last of
 * them is itself. Who goes next is whoever stands where the last one will have sent them: that is told by how they have been
 * seen to answer it before, and it is weighed anew each time. None goes that they have no way out from under.
 */
final class DawnPack {
	/** How many there are at most, and with a horn gone. */
	private static final int MOST = 5;
	private static final int FEW = 3;
	/** When in the call the first of them goes, in seconds, and how long there is from one to the next, in ticks. */
	private static final float FIRST = 1.5F;
	private static final int BETWEEN = 17;
	private static final int BETWEEN_ALIGHT = 14;
	/** How long one waits for there to be a way out for them before it goes out instead. */
	private static final int WAITS = 12;
	/** What of its own it goes over the ground with when it stands up out of a print. */
	private static final DawnMove[] GOES = {DawnMove.POUNCE, DawnMove.PASS_LEFT, DawnMove.PASS_RIGHT};

	private final Dawnmane dawn;
	private final Lie lie;
	private final List<DawnPrint> stand = new ArrayList<>();
	private int next;
	private int waited;
	private boolean called;

	DawnPack(final Dawnmane dawn, final Lie lie) {
		this.dawn = dawn;
		this.lie = lie;
	}

	/** Whether any of them is still to come. */
	boolean out() {
		return this.called;
	}

	/** Its howl has gone out, and all of its prints that are near enough stand up. */
	void calls(final Quarry foe) {
		Vec3 them = foe.at();
		this.stand.clear();
		this.dawn.prints().all().stream().filter(each -> each.state() == DawnPrint.State.LIES && DawnPrints.stands(each.position(), them))
			.sorted(Comparator.comparingDouble(each -> each.position().distanceToSqr(them))).limit(this.dawn.embers().ringed() ? MOST : FEW).forEach(each -> {
				each.turns(DawnPrint.State.CALLS);
				this.stand.add(each);
			});
		this.called = !this.stand.isEmpty();
		this.next = this.dawn.tickCount + Math.round((FIRST - this.dawn.moment()) * 20.0F);
		this.waited = 0;
	}

	/** It has been struck down in the middle of it, or there is nobody any more: whoever has not gone does not go. */
	void silenced() {
		this.stand.stream().filter(each -> !each.isRemoved()).forEach(each -> each.turns(DawnPrint.State.LIES));
		this.stand.clear();
		this.called = false;
	}

	void tick(final ServerLevel level, final @Nullable Quarry foe) {
		if (!this.called) {
			return;
		}
		this.stand.removeIf(DawnPrint::isRemoved);
		if (foe == null || this.dawn.doing().suffered()) {
			this.silenced();
			return;
		}
		if (this.stand.isEmpty()) {
			this.called = false;
			return;
		}
		if (this.dawn.tickCount < this.next) {
			return;
		}
		Leaves best = this.best(foe, level.getGameTime());
		if (best == null) {
			if (++this.waited > WAITS) {
				this.waited = 0;
				this.stand.removeFirst().turns(DawnPrint.State.LIES);
			}
			return;
		}
		this.waited = 0;
		this.next = this.dawn.tickCount + (this.dawn.embers().burning() ? BETWEEN_ALIGHT : BETWEEN);
		this.stand.remove(best.print);
		this.dawn.prints().spent(best.print);
		DawnShade.up(this.dawn, best.print.position(), best.at, best.move, best.stride);
		this.dawn.will().shows(foe, best.move);
	}

	/** One of them going: from which print, at what place, how, and how far; and what it is likely to come to. */
	private record Leaves(DawnPrint print, Vec3 at, DawnMove move, float stride, double worth) {
	}

	private @Nullable Leaves best(final Quarry foe, final long time) {
		List<Leaves> could = new ArrayList<>();
		for (DawnPrint print : this.stand) {
			for (DawnMove move : GOES) {
				Leaves one = this.goes(print, move, foe, time);
				if (one != null) {
					could.add(one);
				}
			}
		}
		could.sort(Comparator.comparingDouble((Leaves each) -> -each.worth).thenComparing(each -> each.move).thenComparingInt(each -> each.print.getId()));
		return could.isEmpty() ? null : could.getFirst();
	}

	private @Nullable Leaves goes(final DawnPrint print, final DawnMove move, final Quarry foe, final long time) {
		Vec3 feet = print.position();
		Vec3 now = foe.at(time, 0);
		float first = move.when()[0];
		// it is turned to where they are likely to be once it can be on them
		Vec3 going = foe.going().scale(20.0 * 0.5);
		Vec3 there = now.add(going.x * first, 0.0, going.z * first);
		float yaw = DawnSteps.yaw(feet, there);
		double[] at = DawnSight.local(feet, yaw, now);
		double[] way = DawnSight.local(Vec3.ZERO, yaw, going);
		double[] off = DawnSight.off(at[0], at[1]);
		Guess.Stand stand = new Guess.Stand(at[0], now.y - feet.y, at[1], way[0], way[1], off[0], off[1], foe.busy());
		float stride = DawnThought.stride(move, DawnSight.local(feet, yaw, there)[1]);
		Coming blow = Coming.of(DawnKnows.BLOWS, move, at[0], at[1], stride, 0.0);
		if (blow == null || Math.abs(stand.y()) > 3.0) {
			return null;
		}
		double[] left = Coming.left(move, stride, 0.0, move.ticks() * 0.05F);
		if (!this.lie.lands(DawnSight.world(feet, yaw, left[0], left[1]))) {
			return null;
		}
		double[] ends = new double[1];
		double harm = Guess.expects(blow, stand, foe.model(), move.family(), off[2], blow.last(), (x, z, chance) -> ends[0] += chance * this.meets(DawnSight.world(feet, yaw, x, z), print));
		if (harm <= 0.0 || !Guess.leaves(blow, stand, (x, z) -> this.lie.walks(now, DawnSight.world(feet, yaw, x, z)))) {
			return null;
		}
		return new Leaves(print, there, move, stride, harm + 4.0 * ends[0]);
	}

	/** How well somebody who ends up here is met by those who are still to come: 1 with one of them right before them. */
	private double meets(final Vec3 at, final DawnPrint but) {
		double most = 0.0;
		for (DawnPrint each : this.stand) {
			if (each != but) {
				double far = each.position().subtract(at).horizontalDistance();
				most = Math.max(most, Math.clamp(1.0 - Math.abs(far - 15.0) / 12.0, 0.0, 1.0));
			}
		}
		return most;
	}
}
