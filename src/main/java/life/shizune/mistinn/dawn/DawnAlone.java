package life.shizune.mistinn.dawn;

import life.shizune.mistinn.wits.Lie;
import life.shizune.mistinn.wits.Quarry;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * What it does with its days, and how it comes to mind somebody. By itself it goes its round: it noses along its own tracks,
 * calls and listens, runs on a little, and lies down where there would be room for others. Somebody who comes near it goes
 * about for a while, well off, and it leaves its prints about them; and then it either has had enough of looking, or they
 * have come too near. It is the same round every time, and nothing about it is drawn by lot.
 */
final class DawnAlone {
	/** How far off it notices somebody, and how near they may come before it has had enough. */
	private static final double NOTICES = 46.0;
	private static final double TOO_NEAR = 20.0;
	/** How long it goes round them and looks, in ticks, how far off, and how fast. */
	private static final int LOOKS = 230;
	private static final double OFF = 27.0;
	private static final float FAST = 8.5F;
	/** How long it goes on minding somebody who has gone from its sight. */
	private static final int FORGETS = 200;
	/** How far from where it lives it runs, how fast, and how long it takes over that at most. */
	private static final double RANGES = 20.0;
	private static final float TROTS = 5.0F;
	private static final int RUNS = 200;
	/** How far round it goes from one place it makes for to the next, in degrees: it is long before it comes to the same one twice. */
	private static final float NEXT = 137.0F;
	private static final int RESTS = 260;
	private static final int SLEEPS = 900;

	/** What it goes through when there is nobody. */
	private enum Day {
		NOSES, RUNS_ON, CALLS, RUNS_BACK, LIES, SLEEPS, RISES
	}

	private final Dawnmane dawn;
	private final DawnMind mind;
	private final Lie lie;
	private Day day = Day.RUNS_ON;
	private int since;
	private boolean begun;
	private int places;
	private @Nullable Vec3 home;
	private @Nullable Vec3 going;
	/** Whether it is to keep to where it is, and do no more than it is told. */
	private boolean bides;
	private boolean fights;
	private boolean struck;
	private int looked;
	private int gone;

	DawnAlone(final Dawnmane dawn, final DawnMind mind, final Lie lie) {
		this.dawn = dawn;
		this.mind = mind;
		this.lie = lie;
	}

	/** They have laid a hand on it, or on something of its. */
	void struck() {
		this.struck = true;
	}

	/** Has it begin on whoever is there at once. */
	void turns() {
		this.struck = true;
	}

	/** Its round begins with a call, and whoever has come out after it hears where it is. */
	void calls() {
		this.turnsTo(Day.CALLS);
	}

	void bides(final boolean still) {
		this.bides = still;
	}

	boolean fights() {
		return this.fights;
	}

	/** One tick; whether it is fighting somebody. {@code fell} is whether one of them has just died of it. */
	boolean tick(final @Nullable Quarry foe, final boolean fell) {
		if (!this.dawn.isAlive() || this.bides) {
			return false;
		}
		if (this.home == null) {
			this.home = this.dawn.position();
		}
		if (this.fights) {
			this.gone = foe == null ? this.gone + 1 : 0;
			if (this.gone > (fell ? 0 : FORGETS)) {
				this.ends();
			}
			return this.fights;
		}
		if (foe == null || !foe.known() || foe.at().distanceTo(this.dawn.position()) > NOTICES && !this.struck) {
			this.looked = 0;
			this.dawn.lookAt(null);
			this.passes();
			return false;
		}
		return this.looks(foe);
	}

	/** There is nobody left to fight: it calls, and listens. */
	private void ends() {
		this.fights = false;
		this.struck = false;
		this.gone = 0;
		this.looked = 0;
		this.mind.keeps(false);
		this.turnsTo(Day.CALLS);
	}

	/** Somebody has come: it goes round them, a good way off, and does not take its eyes from them. */
	private boolean looks(final Quarry foe) {
		this.dawn.lookAt(foe.who);
		DawnMove doing = this.dawn.doing();
		if (doing.lies() || doing == DawnMove.LIES_DOWN) {
			this.dawn.perform(DawnMove.GETS_UP);
			return false;
		}
		double far = foe.at().distanceTo(this.dawn.position());
		this.looked++;
		boolean enough = this.struck || far < TOO_NEAR || this.looked > LOOKS;
		if (enough && (doing.idle() || doing.suffered() && this.struck)) {
			this.fights = true;
			this.struck = false;
			this.mind.meets();
			if (far > 9.0 && doing.idle()) {
				this.dawn.aimAt(foe.at().add(0.0, 1.0, 0.0));
				this.dawn.perform(DawnMove.ROAR);
			}
			return true;
		}
		if (doing != DawnMove.NONE) {
			return false;
		}
		DawnSight sight = DawnSight.of(this.dawn, foe, this.lie, this.dawn.level().getGameTime());
		if (this.looked < 34) {
			// first of all it only stands there, with its head to one side
			this.dawn.walks(0.0F, DawnSteps.yaw(this.dawn.position(), foe.at()), false);
			if (this.looked == 20) {
				this.dawn.perform(DawnMove.TILT);
			}
			return false;
		}
		this.mind.steps().about(sight, OFF, FAST, DawnSteps.yaw(sight.feet(), foe.at()));
		return false;
	}

	// ── Its own round ──────────────────────────────────────────────

	private void turnsTo(final Day next) {
		this.day = next;
		this.since = 0;
		this.begun = false;
		this.going = null;
	}

	private void passes() {
		this.since++;
		DawnMove doing = this.dawn.doing();
		switch (this.day) {
			case NOSES -> this.does(DawnMove.SNIFFS, Day.RUNS_ON);
			case CALLS -> this.does(DawnMove.HOWL, Day.RUNS_BACK);
			case RUNS_ON -> this.runs(Day.CALLS);
			case RUNS_BACK -> this.runs(Day.LIES);
			case LIES -> {
				if (doing == DawnMove.NONE) {
					this.dawn.perform(DawnMove.LIES_DOWN);
				} else if (doing == DawnMove.REST && this.since > RESTS) {
					this.dawn.perform(DawnMove.SLEEPS);
					this.turnsTo(Day.SLEEPS);
				}
			}
			case SLEEPS -> {
				if (doing == DawnMove.SLEEPS && this.since > SLEEPS) {
					this.dawn.perform(DawnMove.GETS_UP);
				}
				if (doing == DawnMove.NONE) {
					this.turnsTo(Day.RISES);
				}
			}
			case RISES -> this.does(DawnMove.SHAKE, Day.NOSES);
		}
	}

	/** One thing, and then the next part of its day. */
	private void does(final DawnMove what, final Day next) {
		if (this.dawn.doing() != DawnMove.NONE) {
			return;
		}
		if (this.begun) {
			this.turnsTo(next);
			return;
		}
		this.begun = true;
		this.dawn.perform(what);
	}

	private void runs(final Day next) {
		if (this.dawn.doing() != DawnMove.NONE) {
			return;
		}
		if (this.going == null) {
			this.going = this.place();
		}
		if (this.going == null || this.since > RUNS || this.going.subtract(this.dawn.position()).horizontalDistance() < 4.0) {
			this.turnsTo(next);
			return;
		}
		this.mind.steps().makes(this.going, TROTS, false);
	}

	/** Somewhere about where it lives that it can get to. */
	private @Nullable Vec3 place() {
		Vec3 from = this.dawn.position();
		for (int i = 0; i < 6; i++) {
			Vec3 at = this.home.add(Vec3.directionFromRotation(0.0F, NEXT * ++this.places).scale(RANGES)).with(Direction.Axis.Y, from.y);
			if (this.lie.bears(from, at)) {
				return at;
			}
		}
		return null;
	}
}
