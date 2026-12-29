package life.shizune.mistinn.dragon;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Keeps count of what a hunter has to mind at once, and lets it be no more than anybody can. A blow of its body still to
 * come is one thing to mind, and so is each lamp that swells or flies, and each that lies in wait. Every lamp it lets go is
 * let go through here.
 */
final class DragonPeril {
	static final int MOST = 3;
	/** The most that swell and fly at once, and the most while any lies in wait; the most that lie in wait. */
	private static final int FLYING = 2;
	private static final int FLYING_LAID = 1;
	static final int LAID = 2;
	/** Two are never let go nearer together than this. */
	static final int APART = 12;
	/** None is let go this long before one of its great moves. */
	static final int CLEAR = 30;
	/** The breath of a lamp and a blow of its body never come to somebody nearer together than this, in seconds. */
	static final float BETWEEN = 0.7F;

	/** One to be let go at this tick. */
	private record Planned(DragonLamp lamp, LivingEntity to, int at, double pace) {
	}

	private final WhiteDragon dragon;
	private final List<Planned> planned = new ArrayList<>();
	private int letGo = -100;

	DragonPeril(final WhiteDragon dragon) {
		this.dragon = dragon;
	}

	/** How long into a move the last of its blows comes, or of the fire that comes of it, in seconds; 0 for one that harms nobody. */
	static float last(final DragonMove move) {
		float[] when = DragonStrikes.when(move);
		return switch (move) {
			case LIGHT_LEFT, LIGHT_RIGHT -> 7.6F;
			case BREATH_LINE -> 3.3F;
			case SLING_LEFT, SLING_RIGHT -> 1.6F;
			default -> when == null ? 0.0F : when[1];
		};
	}

	/** Whether it is one of the two that are met alone. */
	static boolean great(final DragonMove move) {
		return move == DragonMove.BOW || move == DragonMove.BOW_CLAWS || move == DragonMove.LIGHT_LEFT || move == DragonMove.LIGHT_RIGHT;
	}

	int body() {
		return this.dragon.moment() < last(this.dragon.doing()) ? 1 : 0;
	}

	int flying() {
		return this.dragon.fires().swelling() + this.dragon.fires().count(GhostFire.State.SENT);
	}

	int laid() {
		return this.dragon.fires().count(GhostFire.State.LAID);
	}

	/** How long it has let none go, in ticks. */
	int quiet() {
		return this.dragon.tickCount - this.letGo;
	}

	/** All there is to mind now. */
	int units() {
		return this.body() + this.flying() + this.laid();
	}

	/** Whether it may begin on this now. */
	boolean allows(final DragonMove move) {
		if (last(move) <= 0.0F) {
			return true;
		}
		if (great(move)) {
			return this.flying() == 0 && this.dragon.tickCount - this.letGo >= CLEAR;
		}
		return this.flying() + this.laid() < MOST;
	}

	/** Whether one more lamp may be let go now. */
	boolean lets() {
		return this.units() < MOST && this.flying() < (this.laid() > 0 ? FLYING_LAID : FLYING) && this.dragon.tickCount - this.letGo >= APART && !great(this.dragon.doing())
			&& !this.dragon.fires().doused();
	}

	/** Whether this many more may be laid in wait now. */
	boolean lays(final int more) {
		return this.laid() + more <= LAID && this.units() + more <= MOST && this.flying() <= FLYING_LAID;
	}

	/** Sets a lamp to swell and go at somebody, if there may be one more; whether it was. */
	boolean send(final DragonLamp lamp, final LivingEntity to, final double pace) {
		return this.lets() && this.go(lamp, to, pace);
	}

	/** The same for those that are part of a great move themselves. */
	boolean go(final DragonLamp lamp, final LivingEntity to, final double pace) {
		GhostFire fire = this.dragon.fires().at(lamp);
		if (fire == null) {
			return false;
		}
		Vec3 toward = fire.middle().subtract(to.getEyePosition()).normalize();
		if (!this.dragon.fires().send(lamp, to, toward.dot(to.getLookAngle()) > 0.3, pace)) {
			return false;
		}
		this.letGo = this.dragon.tickCount;
		this.dragon.will().mind.sent(to);
		return true;
	}

	/** Something was let go that did not go through here: thrown from its teeth. */
	void thrown() {
		this.letGo = this.dragon.tickCount;
	}

	void plan(final List<DragonAct.Send> sends, final LivingEntity to) {
		for (DragonAct.Send each : sends) {
			this.planned.add(new Planned(each.lamp(), to, this.dragon.tickCount + each.after(), each.pace()));
		}
	}

	/** Whatever it had in mind to let go, it does not. */
	void forget() {
		this.planned.clear();
	}

	/** How many it still has in mind to let go. */
	int planned() {
		return this.planned.size();
	}

	void tick() {
		if (this.dragon.fires().doused()) {
			this.planned.clear();
		}
		int now = this.dragon.tickCount;
		this.planned.removeIf(each -> {
			if (now < each.at()) {
				return false;
			}
			// what may not go now is not put off: it was meant for that moment
			if (each.to().isAlive()) {
				this.send(each.lamp(), each.to(), each.pace());
			}
			return true;
		});
	}
}
