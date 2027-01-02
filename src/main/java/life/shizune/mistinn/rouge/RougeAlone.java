package life.shizune.mistinn.rouge;

import life.shizune.mistinn.wits.Lie;
import life.shizune.mistinn.wits.Quarry;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * What it does with its days, and how it comes to mind somebody. By itself it goes a little way, listens, sees to what it
 * wears, sings, and sleeps with all its tails about it. Somebody who comes near it looks at with its head up, and lets look;
 * and then they have come too near, or have looked long enough. It is the same round every time.
 */
final class RougeAlone {
	/** How far off it notices somebody, how near they may come, and how long it lets them look, in ticks. */
	private static final double NOTICES = 42.0;
	private static final double TOO_NEAR = 17.0;
	private static final int LOOKS = 180;
	/** How long it goes on minding somebody who has gone from its sight. */
	private static final int FORGETS = 200;
	/** How far from where it lives it goes, how fast, and how long it takes over that at most. */
	private static final double RANGES = 16.0;
	private static final float STROLLS = 2.6F;
	private static final int WALKS = 220;
	/** How far round it goes from one place it makes for to the next, in degrees. */
	private static final float NEXT = 137.0F;
	private static final int SLEEPS = 800;

	/** What it goes through when there is nobody. */
	private enum Day {
		WALKS, LISTENS, PREENS, SINGS, WALKS_BACK, SLEEPS
	}

	private final Rougeveil rouge;
	private final RougeMind mind;
	private final Lie lie;
	private Day day = Day.LISTENS;
	private int since;
	private boolean begun;
	private int places;
	private @Nullable Vec3 home;
	private @Nullable Vec3 going;
	private boolean bides;
	private boolean fights;
	private boolean struck;
	private int looked;
	private int gone;

	RougeAlone(final Rougeveil rouge, final RougeMind mind, final Lie lie) {
		this.rouge = rouge;
		this.mind = mind;
		this.lie = lie;
	}

	/** They have laid a hand on it. */
	void struck() {
		this.struck = true;
	}

	/** Its round begins with what it sings, and whoever has come out after it hears where it is. */
	void sings() {
		this.turnsTo(Day.SINGS);
	}

	/** Whether it is to keep to where it is, and do no more than it is told. */
	void bides(final boolean still) {
		this.bides = still;
	}

	boolean fights() {
		return this.fights;
	}

	/** One tick; whether it is fighting somebody. {@code fell} is whether one of them has just died of it. */
	boolean tick(final @Nullable Quarry foe, final boolean fell) {
		if (!this.rouge.isAlive() || this.bides) {
			return false;
		}
		if (this.home == null) {
			this.home = this.rouge.position();
		}
		if (this.fights) {
			this.gone = foe == null ? this.gone + 1 : 0;
			if (this.gone > (fell ? 0 : FORGETS)) {
				this.fights = false;
				this.struck = false;
				this.gone = 0;
				this.looked = 0;
				this.mind.keeps(false);
				this.turnsTo(Day.PREENS);
			}
			return this.fights;
		}
		if (foe == null || !foe.known() || foe.at().distanceTo(this.rouge.position()) > NOTICES && !this.struck) {
			this.looked = 0;
			this.rouge.lookAt(null);
			this.passes();
			return false;
		}
		return this.looks(foe);
	}

	/** Somebody has come: it lifts its head, and turns as they go by. */
	private boolean looks(final Quarry foe) {
		this.rouge.lookAt(foe.who);
		RougeMove doing = this.rouge.doing();
		if (doing.lies()) {
			this.rouge.perform(RougeMove.GETS_UP);
			return false;
		}
		double far = foe.at().distanceTo(this.rouge.position());
		this.looked++;
		boolean enough = this.struck || far < TOO_NEAR || this.looked > LOOKS;
		if (enough && (doing.idle() || doing.suffered() && this.struck)) {
			this.fights = true;
			this.struck = false;
			this.mind.meets();
			if (far > 9.0 && doing.idle()) {
				this.rouge.aimAt(foe.at().add(0.0, 1.0, 0.0));
				this.rouge.perform(RougeMove.ROAR);
			}
			return true;
		}
		if (doing == RougeMove.NONE) {
			this.rouge.walks(0.0F, RougeSteps.yaw(this.rouge.position(), foe.at()), false);
			if (this.looked == 50) {
				this.rouge.perform(RougeMove.LISTENS);
			}
		}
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
		RougeMove doing = this.rouge.doing();
		switch (this.day) {
			case WALKS -> this.walks(Day.PREENS);
			case LISTENS -> this.does(RougeMove.LISTENS, Day.WALKS);
			case PREENS -> this.does(RougeMove.PREENS, Day.SINGS);
			case SINGS -> this.does(RougeMove.SONG, Day.WALKS_BACK);
			case WALKS_BACK -> this.walks(Day.SLEEPS);
			case SLEEPS -> {
				if (doing == RougeMove.NONE) {
					if (this.begun) {
						this.turnsTo(Day.LISTENS);
					} else {
						this.begun = true;
						this.rouge.perform(RougeMove.LIES_DOWN);
					}
				} else if (doing == RougeMove.SLEEPS && this.since > SLEEPS) {
					this.rouge.perform(RougeMove.GETS_UP);
				}
			}
		}
	}

	/** One thing, and then the next part of its day. */
	private void does(final RougeMove what, final Day next) {
		if (this.rouge.doing() != RougeMove.NONE) {
			return;
		}
		if (this.begun) {
			this.turnsTo(next);
			return;
		}
		this.begun = true;
		this.rouge.perform(what);
	}

	private void walks(final Day next) {
		if (this.rouge.doing() != RougeMove.NONE) {
			return;
		}
		if (this.going == null) {
			this.going = this.place();
		}
		if (this.going == null || this.since > WALKS || this.going.subtract(this.rouge.position()).horizontalDistance() < 4.0) {
			this.turnsTo(next);
			return;
		}
		this.mind.steps().makes(this.going, STROLLS, false);
	}

	/** Somewhere about where it lives that it can get to. */
	private @Nullable Vec3 place() {
		Vec3 from = this.rouge.position();
		for (int i = 0; i < 6; i++) {
			Vec3 at = this.home.add(Vec3.directionFromRotation(0.0F, NEXT * ++this.places).scale(RANGES)).with(Direction.Axis.Y, from.y);
			if (this.lie.bears(from, at)) {
				return at;
			}
		}
		return null;
	}
}
