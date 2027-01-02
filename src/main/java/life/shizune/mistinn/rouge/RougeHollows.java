package life.shizune.mistinn.rouge;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import life.shizune.mistinn.boss.PlayerModel;
import life.shizune.mistinn.boss.Response;
import life.shizune.mistinn.wits.Coming;
import life.shizune.mistinn.wits.Guess;
import life.shizune.mistinn.wits.Lie;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * 空身: the others of it that are there while its song lasts. None of them does anything to anybody. What they are for is that
 * somebody gets out of the way of one: so one is put where that takes them to where it is going to be itself.
 */
final class RougeHollows {
	/** What they begin on, and how far off from somebody they stand. */
	private static final RougeMove[] SHOW = {RougeMove.LUNGE, RougeMove.POUNCE, RougeMove.BITE};
	private static final double[] OFF = {17.0, 19.0, 14.0};
	private static final int ROUND = 8;
	/** How much more has to come of what it does itself for one to be worth it. */
	private static final double MORE = 0.5;
	private static final int AGAIN = 50;

	private final Rougeveil rouge;
	private final Lie lie;
	private final List<RougeHollow> out = new ArrayList<>();
	private int next;

	RougeHollows(final Rougeveil rouge, final Lie lie) {
		this.rouge = rouge;
		this.lie = lie;
	}

	void tick() {
		this.out.removeIf(RougeHollow::isRemoved);
		this.out.forEach(RougeHollow::follows);
	}

	/** One of it at each of these places, looking at somebody and doing as it does itself, for so long. */
	void stand(final List<Vec3> places, final LivingEntity at, final int ticks) {
		for (Vec3 place : places) {
			RougeHollow hollow = RougeHollow.of(this.rouge, place, at.position(), RougeMove.NONE);
			if (hollow != null) {
				hollow.stands(at, ticks);
				this.out.add(hollow);
			}
		}
	}

	/** How many of them there are. */
	int count() {
		return this.out.size();
	}

	void scatter() {
		this.out.stream().filter(each -> !each.isRemoved()).toList().forEach(RougeHollow::scatters);
		this.out.clear();
	}

	/** It has just begun on something: another of it begins on something else, where that does most for what it does itself. No more than {@code most} are there at once. */
	void beside(final RougeThought.Option option, final RougeSight sight, final int most) {
		Coming blow = option.blow();
		if (blow == null || this.out.size() >= most || this.rouge.tickCount < this.next || sight.up()) {
			return;
		}
		PlayerModel model = sight.foe().model();
		double least = Guess.expects(blow, sight.stand(), model, option.move.family(), sight.near(), blow.last(), (x, z, chance) -> {
		}) + MORE;
		Vec3 them = sight.foe().at();
		Vec3 best = null;
		RougeMove shows = null;
		for (int i = 0; i < SHOW.length * ROUND; i++) {
			RougeMove move = SHOW[i % SHOW.length];
			double turn = i / SHOW.length * Math.PI * 2.0 / ROUND;
			Vec3 from = them.add(Math.sin(turn) * OFF[i % SHOW.length], 0.0, Math.cos(turn) * OFF[i % SHOW.length]);
			if (from.subtract(sight.feet()).horizontalDistance() < 12.0 || !this.lie.lands(from)) {
				continue;
			}
			double harm = this.would(blow, sight, model, move, from);
			if (harm > least) {
				least = harm;
				best = from;
				shows = move;
			}
		}
		if (best == null) {
			return;
		}
		RougeHollow hollow = RougeHollow.of(this.rouge, best.with(net.minecraft.core.Direction.Axis.Y, this.lie.top(best.x, best.z, them.y)), them, shows);
		if (hollow != null) {
			this.out.add(hollow);
			this.next = this.rouge.tickCount + AGAIN;
		}
	}

	/** What its own blow would come to for somebody who does about one of them, begun on from here, what they always do about that. */
	private double would(final Coming blow, final RougeSight sight, final PlayerModel model, final RougeMove shown, final Vec3 from) {
		double[] at = RougeSight.local(sight.feet(), sight.yaw(), from);
		double dx = sight.stand().x() - at[0];
		double dz = sight.stand().z() - at[1];
		double far = Math.max(0.1, Math.hypot(dx, dz));
		Guess.Stand stand = new Guess.Stand(sight.stand().x(), sight.stand().y(), sight.stand().z(), sight.stand().vx(), sight.stand().vz(), dx / far, dz / far, sight.stand().busy());
		double sum = 0.0;
		double whole = 0.0;
		for (Map.Entry<Response, Double> each : model.responses(shown.family(), far - 9.0).entrySet()) {
			whole += each.getValue();
			sum += each.getValue() * blow.harm(Guess.way(each.getKey(), stand, shown.when()[0], true), 0.0);
		}
		return whole <= 0.0 ? 0.0 : sum / whole;
	}
}
