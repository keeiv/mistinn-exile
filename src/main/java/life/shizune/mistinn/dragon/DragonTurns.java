package life.shizune.mistinn.dragon;

import net.minecraft.server.level.ServerLevel;

/**
 * The turns the fight takes: when its body is due for the next stretch of it, what comes of its last lamp going out, and how
 * it comes by lamps again.
 */
final class DragonTurns {
	/** How many are lit again the first time it is left with none, and after that, before the stretch is over. */
	private static final int LIT_FIRST = 4;
	private static final int LIT_AFTER = 2;
	/** When in its roar the lamps are lit, and when after it has been left with none. */
	private static final float ROARS = 1.3F;
	private static final float RISES = 6.3F;
	private static final float STEADIES = 1.8F;
	/** It does not draw breath for lamps again within this many ticks. */
	static final int DRAWS_AGAIN = 480;
	/** With no more than this many it wants more. */
	static final int WANTS = 2;
	/** The most it is lit by one breath. */
	private static final int BREATHES = 2;

	private final WhiteDragon dragon;
	private int emptied;
	private int owed;
	private int drewAt = -DRAWS_AGAIN;
	private int seen = -1;

	DragonTurns(final WhiteDragon dragon) {
		this.dragon = dragon;
	}

	/** Whether its body is due for the next stretch of the fight. */
	boolean due() {
		return DragonPhase.at(this.dragon.getHealth() / this.dragon.getMaxHealth()).ordinal() > this.dragon.phase().ordinal();
	}

	/** Goes on to the stretch it is due for, and says so. */
	void goesOn() {
		DragonPhase next = DragonPhase.at(this.dragon.getHealth() / this.dragon.getMaxHealth());
		this.dragon.phase(next);
		this.emptied = 0;
		this.owed = next.lamps;
		this.dragon.perform(DragonMove.ROAR);
	}

	/** Its last lamp has gone out. */
	void emptied() {
		this.emptied++;
		boolean first = this.emptied == 1;
		this.owed = this.dragon.phase() == DragonPhase.LAST ? 0 : first ? LIT_FIRST : LIT_AFTER;
		if (this.dragon.aloft()) {
			this.dragon.shotDown(DragonQuarter.CHEST);
		} else if (!this.dragon.doing().down()) {
			this.dragon.perform(first ? DragonMove.EMPTY : DragonMove.STAGGER);
		}
	}

	/** Whether it may draw breath for lamps now. */
	boolean mayDraw() {
		return this.dragon.phase() != DragonPhase.LAST && this.dragon.fires().hanging() <= WANTS && this.dragon.tickCount - this.drewAt >= DRAWS_AGAIN;
	}

	void tick(final ServerLevel level) {
		DragonMove move = this.dragon.doing();
		float now = this.dragon.moment();
		if (this.dragon.times() != this.seen) {
			this.seen = this.dragon.times();
			if (move == DragonMove.DRAW_IN) {
				// it has had its chance whatever comes of it
				this.drewAt = this.dragon.tickCount;
			}
		}
		if (move == DragonMove.DRAW_IN && this.dragon.phase() != DragonPhase.DARK && now >= 2.0F && now < 2.06F) {
			this.owed = Math.max(this.owed, this.dragon.fires().count() + BREATHES);
		}
		if (this.owed > 0 && this.lights(move, now) && this.dragon.tickCount % 3 == 0) {
			this.dragon.fires().light(level, Math.min(this.owed, this.dragon.fires().count() + 1));
			if (this.dragon.fires().count() >= this.owed) {
				this.owed = 0;
			}
		}
	}

	/** Whether what is owed it may be lit at this moment. */
	private boolean lights(final DragonMove move, final float now) {
		return switch (move) {
			case ROAR -> now >= ROARS;
			case EMPTY -> now >= RISES;
			case STAGGER -> now >= STEADIES;
			case DRAW_IN -> now >= 2.0F;
			default -> !move.suffered();
		};
	}
}
