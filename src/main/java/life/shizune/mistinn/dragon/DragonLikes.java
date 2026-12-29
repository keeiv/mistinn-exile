package life.shizune.mistinn.dragon;

import java.util.Arrays;
import life.shizune.mistinn.boss.PlayerAction;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * What it thinks of the moves that strike nobody, and what it has come to think of those that do: how often each has landed
 * on the ones it is fighting, and how long it has been wanting to do the great ones.
 */
final class DragonLikes {
	/** How far a move's landing or not settles what is thought of it. */
	private static final double LEARNS = 0.3;
	/** The most it comes to want something for having waited for it, and how long that takes, in ticks. */
	private static final double WANTS = 0.55;
	private static final double LONG = 420.0;
	/** What it is worth that they have never seen a thing; less with every time they have. */
	private static final double NEW = 0.2;

	private final WhiteDragon dragon;
	private final DragonPeril peril;
	private final DragonTurns turns;
	private final DragonVolley volley;
	private final DragonRepertoire can;
	private final double[] lands = new double[DragonMove.values().length];
	private final int[] since = new int[DragonMove.values().length];

	DragonLikes(final WhiteDragon dragon, final DragonPeril peril, final DragonTurns turns, final DragonVolley volley, final DragonRepertoire can) {
		this.dragon = dragon;
		this.peril = peril;
		this.turns = turns;
		this.volley = volley;
		this.can = can;
		Arrays.fill(this.lands, 0.5);
	}

	/** How often this has landed, as far as it goes by: between never and always. */
	double lands(final DragonMove move) {
		return this.lands[move.ordinal()];
	}

	void came(final DragonMove move, final boolean landed) {
		for (DragonMove each : new DragonMove[] {move, move.other()}) {
			this.lands[each.ordinal()] += ((landed ? 1.0 : 0.0) - this.lands[each.ordinal()]) * (each == move ? LEARNS : LEARNS * 0.5);
		}
	}

	/** Once a tick: what it could be doing and is not, it wants the more. */
	void waits() {
		for (DragonMove move : DragonMove.values()) {
			if (saved(move)) {
				this.since[move.ordinal()] = this.can.soon(move) ? this.since[move.ordinal()] + 1 : 0;
			}
		}
	}

	private static boolean saved(final DragonMove move) {
		return DragonPeril.great(move) || move == DragonMove.GATE || move == DragonMove.SHAKE || move == DragonMove.TAKE_OFF || move == DragonMove.REAR_FALL || move == DragonMove.CHARGE;
	}

	/** What it adds that it has waited for this, and that they have seen little of it. */
	double eager(final DragonMove move) {
		double fed = this.dragon.fed() && (move == DragonMove.BOW || move == DragonMove.BOW_CLAWS) ? 0.3 : 0.0;
		return Math.min(WANTS, this.since[move.ordinal()] / LONG * WANTS) + NEW / (1.0 + this.can.times(move) + (move.other() == move ? 0 : this.can.times(move.other()))) + fed;
	}

	/** Whether there is anything in doing this just now, for one that strikes nobody. */
	boolean takes(final DragonMove move) {
		return switch (move) {
			case TAKE_LAMP -> this.dragon.fires().held() == null && this.dragon.fires().nearest(this.dragon.where("jaw"), DragonDeeds.TAKES * 1.4) != null;
			case SLING_LEFT, SLING_RIGHT -> this.dragon.fires().held() != null;
			case DRAW_IN -> this.turns.mayDraw();
			case SEND_LEFT, SEND_RIGHT, AIR_SEND -> this.volley.may();
			case SHAKE -> this.peril.lays(2);
			case BLOW_OUT -> this.warm() != null;
			case ROAR, CRY -> false;
			default -> true;
		};
	}

	/** A lamp burning against it that it could blow out from where it stands. */
	private @Nullable Vec3 warm() {
		DragonGlims glims = this.dragon.will().glims;
		Vec3 flame = glims == null ? null : glims.burning();
		return flame != null && glims.reaches(flame) ? flame : null;
	}

	/** What doing it is worth, for one that strikes nobody, but for where it leaves them. */
	double of(final DragonMove move, final DragonSight sight) {
		DragonQuarry foe = sight.foe();
		double round = sight.round();
		// it would sooner have them before it than let anything go with its back to them
		return this.worth(move, sight, foe, round) - (Math.abs(round) > 75.0 && sight.near() > 6.0 ? 0.35 : 0.0);
	}

	private double worth(final DragonMove move, final DragonSight sight, final DragonQuarry foe, final double round) {
		boolean left = move.name().endsWith("_LEFT");
		return switch (move) {
			case SEND_LEFT, SEND_RIGHT -> this.volley.worth(sight) + (left == round > 0.0 ? 0.03 : -0.03) - (sight.near() < 3.0 ? 0.15 : 0.0);
			case AIR_SEND -> 0.3 + this.volley.worth(sight);
			case TAKE_LAMP -> 0.7 - (sight.near() < 3.0 ? 0.2 : 0.0);
			case SLING_LEFT, SLING_RIGHT -> Math.abs(round) < 65.0 && sight.far() < 30.0 ? 1.3 + (left == round > 0.0 ? 0.05 : 0.0) : 0.2;
			// the more so the more of its own it keeps from it, and not with somebody close enough to make the most of it
			case BLOW_OUT -> 0.24 + 0.24 * this.dragon.will().glims.keeps() - (sight.near() < 5.0 ? 0.42 : 0.0) + (sight.near() > 12.0 ? 0.12 : 0.0);
			case DRAW_IN -> 0.3 + 0.12 * this.dragon.fires().count(GhostFire.State.LOST) - (sight.near() < 5.0 ? 0.3 : 0.0);
			case SHAKE -> 0.42 - (sight.near() < 3.0 ? 0.15 : 0.0);
			// out from under somebody it cannot get at, and never merely for something to do
			case SIDESTEP_LEFT, SIDESTEP_RIGHT -> (left ? round < -40.0 : round > 40.0) && sight.near() < 4.0 ? 0.24 : -0.25;
			case BACKSTEP -> sight.stand().z() < 9.0 && Math.abs(round) < 50.0 && sight.near() < 5.0 ? 0.22 : -0.3;
			case LEAP_BACK -> sight.near() < 4.0 && foe.does(PlayerAction.SWING) ? 0.18 : -0.3;
			case TAKE_OFF -> 0.36 + (sight.near() < 4.0 ? 0.12 : 0.0);
			case HANG_BEAT -> sight.far() < 14.0 ? 0.62 : 0.1;
			case LAND -> this.can.high() ? 0.7 : -0.3;
			default -> -0.5;
		};
	}
}
