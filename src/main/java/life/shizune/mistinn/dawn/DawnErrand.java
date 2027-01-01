package life.shizune.mistinn.dawn;

import java.util.List;
import life.shizune.mistinn.hunt.GreatBeast;
import life.shizune.mistinn.wits.Lie;
import life.shizune.mistinn.wits.Quarry;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 圍獵: what it does in a hunt that is not its own. It has not come for the beast, and takes nothing away: whoever is there is
 * game to it, on two feet or on four, and it runs its ring of prints round all of them. Somebody who is hemmed in, or has come
 * away from the others, is the one it picks; it lets them know, goes in, and is out again unless that told. Every time it has
 * been in the ring is a little smaller. Nothing of it is drawn by lot.
 */
public final class DawnErrand {
	/** What it is about just now. */
	enum About {
		ROUND, MARKS, IN, ANSWERS, LEAVES
	}

	/** How far off it goes round at first, how much nearer for every time it has been in, and how near at the nearest. */
	private static final double OFF = 26.0;
	private static final double NEARER = 2.5;
	private static final double NEAREST = 16.0;
	private static final float FAST = 9.5F;
	/** How long it is before it goes in for the first time and between two of them, and how much sooner for every one there has been, in ticks. */
	private static final int FIRST = 260;
	private static final int BETWEEN = 300;
	private static final int SOONER = 30;
	private static final int SOONEST = 180;
	/** How badly placed somebody has to be for it not to wait for that, and how much less it asks for with every tick. */
	private static final double ASKS = 1.0;
	private static final double LESS = 1.0 / 240.0;
	/** The least it waits all the same. */
	private static final int LEAST = 90;
	/** How many moves it goes in for the first time, and how many at most after that; and how long it is in there at most. */
	private static final int ONE = 1;
	private static final int MOST = 3;
	private static final int STAYS = 230;
	/** How long blows of theirs count as one quarrel, how many it puts up with, and for how long it then has no thought for anything else. */
	private static final int QUARREL = 320;
	private static final int PUTS_UP_WITH = 2;
	private static final int MINDS_THEM = 300;
	private static final float SORE = 0.04F;
	/** How long it stays at the most, and with nobody there. */
	private static final int LONGEST = 3600;
	private static final int ALONE = 300;
	/** How far somebody has to be from everybody else to be as good as alone. */
	private static final double APART = 22.0;

	private final Dawnmane dawn;
	private final DawnWill will;
	private final Lie lie;
	private @Nullable GreatBeast quarry;
	private About about = About.ROUND;
	private int since;
	private int been;
	private int alone;
	private @Nullable Quarry marked;
	/** How many moves it had made as it went in, and when that was. */
	private int began;
	private long beganAt;
	private int hits;
	private int hitAt = -QUARREL;
	private float harm;
	private int answers;

	DawnErrand(final Dawnmane dawn, final DawnWill will, final Lie lie) {
		this.dawn = dawn;
		this.will = will;
		this.lie = lie;
	}

	/** It has come to where this one is being hunted. */
	void after(final GreatBeast beast) {
		this.quarry = beast;
		this.since = this.dawn.tickCount;
	}

	About about() {
		return this.about;
	}

	/** How often it has been in among them. */
	int been() {
		return this.been;
	}

	/** Whether it is only in among them for a moment: nobody has given it cause to do all that it can. */
	boolean holdsBack() {
		return this.dawn.visiting() && this.about != About.ANSWERS;
	}

	/** The one it has picked, while it has. */
	@Nullable Quarry marked() {
		return this.about == About.MARKS || this.about == About.IN ? this.marked : null;
	}

	/** A hunter has struck it this hard. */
	void struck(final float much) {
		int now = this.dawn.tickCount;
		if (now - this.hitAt > QUARREL) {
			this.hits = 0;
			this.harm = 0.0F;
		}
		if (now - this.hitAt > 8) {
			this.hits++;
		}
		this.hitAt = now;
		this.harm += much;
	}

	private void turns(final About to) {
		this.about = to;
		this.since = this.dawn.tickCount;
	}

	private int been(final int since) {
		return this.dawn.tickCount - since;
	}

	/** One tick of it; whether it is at somebody. */
	boolean tick(final @Nullable Quarry foe) {
		if (!this.dawn.isAlive() || this.about == About.LEAVES) {
			return false;
		}
		DawnMove doing = this.dawn.doing();
		this.alone = foe == null ? this.alone + 1 : 0;
		boolean over = this.quarry == null || !this.quarry.isAlive() || this.quarry.isRemoved();
		if ((over || this.dawn.tickCount > LONGEST || this.alone > ALONE) && (doing.idle() || doing == DawnMove.MARKS)) {
			this.turns(About.LEAVES);
			this.dawn.leave();
			return false;
		}
		if (foe == null || !foe.known()) {
			if (this.about != About.ROUND) {
				this.turns(About.ROUND);
			}
			return false;
		}
		if (this.quarrels()) {
			return true;
		}
		return switch (this.about) {
			case ROUND -> this.goesRound(foe);
			case MARKS -> this.marks();
			case IN -> this.goesIn();
			case ANSWERS -> this.answers(doing);
			case LEAVES -> false;
		};
	}

	/** Whether they have done it enough harm that it will have no more of it. */
	private boolean quarrels() {
		if (this.about == About.ANSWERS || this.been(this.hitAt) > QUARREL || this.hits <= PUTS_UP_WITH && this.harm < this.dawn.getMaxHealth() * SORE) {
			return false;
		}
		this.hits = 0;
		this.harm = 0.0F;
		this.answers = this.dawn.tickCount + MINDS_THEM;
		this.will.mind().lets(Integer.MAX_VALUE);
		this.will.mind().meets();
		this.turns(About.ANSWERS);
		return true;
	}

	private boolean answers(final DawnMove doing) {
		if (this.dawn.tickCount < this.answers || !doing.idle()) {
			return true;
		}
		this.turns(About.ROUND);
		return false;
	}

	private double off() {
		return Math.max(NEAREST, OFF - NEARER * this.been);
	}

	/** Round all of them, and a print wherever that leaves the ring open; it does not take its eyes off them. */
	private boolean goesRound(final Quarry foe) {
		this.dawn.lookAt(foe.who);
		if (this.dawn.doing() != DawnMove.NONE) {
			return false;
		}
		DawnSight sight = DawnSight.of(this.dawn, foe, this.lie, this.dawn.level().getGameTime());
		this.will.mind().steps().about(sight, this.off(), FAST, DawnSteps.yaw(sight.feet(), foe.at()));
		int waited = this.been(this.since);
		int wants = this.been == 0 ? FIRST : Math.max(SOONEST, BETWEEN - SOONER * this.been);
		if (waited < LEAST) {
			return false;
		}
		Quarry worst = null;
		double most = waited > wants ? -1.0 : ASKS - LESS * waited;
		for (Quarry each : this.will.mind().all()) {
			double exposed = each.down() || !each.known() ? -2.0 : this.exposed(each);
			if (exposed > most) {
				most = exposed;
				worst = each;
			}
		}
		if (worst != null) {
			this.marked = worst;
			this.dawn.aimAt(worst.at().add(0.0, 1.0, 0.0));
			this.dawn.lookAt(worst.who);
			this.dawn.perform(DawnMove.MARKS);
			this.will.prints().kindle();
			this.turns(About.MARKS);
		}
		return false;
	}

	/**
	 * How badly somebody is placed: with its prints all round them, far from the beast and from everybody else, and with nowhere
	 * to go behind them. That they are hurt makes it a little worse; that they see to it does not.
	 */
	private double exposed(final Quarry one) {
		Vec3 at = one.at();
		double near = this.quarry == null ? APART : this.quarry.position().subtract(at).horizontalDistance();
		for (Quarry each : this.will.mind().all()) {
			if (each != one && !each.down()) {
				near = Math.min(near, each.at().subtract(at).horizontalDistance());
			}
		}
		Vec3 off = at.subtract(this.dawn.position()).multiply(1.0, 0.0, 1.0);
		Vec3 away = off.lengthSqr() < 0.01 ? new Vec3(0.0, 0.0, 1.0) : off.normalize();
		double room = this.lie.room(at, away.x, away.z, DawnSight.LOOKS);
		List<Vec3> round = this.will.prints().round(at);
		return 0.5 * DawnPrints.closed(at, round) + 0.35 * Math.clamp(near / APART, 0.0, 1.0) + 0.25 * (1.0 - room / DawnSight.LOOKS) + (one.health() < 0.4F ? 0.15 : 0.0);
	}

	/** It stands and looks at the one it means, and everything it has left round them is alight. */
	private boolean marks() {
		if (this.dawn.doing() == DawnMove.MARKS) {
			return false;
		}
		if (this.marked == null || this.marked.down() || this.dawn.doing() != DawnMove.NONE) {
			// struck out of it, or too late
			this.turns(About.ROUND);
			return false;
		}
		this.will.mind().lets(this.been == 0 ? ONE : MOST);
		this.will.mind().meets();
		this.began = this.dawn.times();
		this.beganAt = this.dawn.level().getGameTime();
		this.turns(About.IN);
		return true;
	}

	/** In among them: on as long as its blows tell, and out with the first that does not. */
	private boolean goesIn() {
		DawnMove doing = this.dawn.doing();
		int made = this.dawn.times() - this.began;
		boolean told = this.marked != null && this.marked.struckSince(this.beganAt);
		boolean done = made >= 1 && !told || made >= (this.been == 0 ? ONE : MOST) || this.been(this.since) > STAYS || this.marked == null || this.marked.down();
		if (doing != DawnMove.NONE || !done) {
			if (made >= 1 && doing == DawnMove.NONE) {
				// what comes next has to tell for itself
				this.beganAt = this.dawn.level().getGameTime();
			}
			return true;
		}
		this.been++;
		this.will.mind().lets(Integer.MAX_VALUE);
		this.turns(About.ROUND);
		return false;
	}
}
