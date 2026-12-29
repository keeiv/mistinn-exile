package life.shizune.mistinn.dragon;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;

/**
 * What it may do now, out of all it can: what the stretch of the fight it is in allows, what its body is still whole enough
 * for, and what it has not done too lately. What it has done most lately it cares for least.
 */
final class DragonRepertoire {
	/** How many of the last things it did it bears in mind, so as not to do them over again. */
	private static final int MINDS = 8;
	/** The most times it lights the ground in a fight. */
	private static final int LIGHTS = 2;
	/** With fewer lamps than this about it, it shakes none loose. */
	private static final int SHAKES = 4;
	/** How long it stays up at most before it comes down, in ticks. */
	static final int ALOFT = 66;
	/** How long it takes at most to come round to them once it is up. */
	private static final int TURNS = 26;
	/** How long after it is up it may still stop to hang there: no longer, or it is out of reach too long by the time it is down. */
	private static final int HANGS = 14;

	private final WhiteDragon dragon;
	private final int[] ready = new int[DragonMove.values().length];
	private final int[] times = new int[DragonMove.values().length];
	private final Deque<DragonMove> lately = new ArrayDeque<>();
	private int rose = -1000;
	private boolean beat;
	private boolean swooped;

	DragonRepertoire(final WhiteDragon dragon) {
		this.dragon = dragon;
	}

	/** How long after it has done something it does it again, in seconds. */
	private static double again(final DragonMove move) {
		return switch (move) {
			case BITES, SIDE_BITE_LEFT, SIDE_BITE_RIGHT, TAKE_LAMP -> 3.0;
			case CLAW_LEFT, CLAW_RIGHT, SEND_LEFT, SEND_RIGHT -> 3.5;
			case KICK_LEFT, KICK_RIGHT, LOOK_BACK_LEFT, LOOK_BACK_RIGHT -> 4.0;
			case STAMP_LEFT, STAMP_RIGHT, TOSS, BACKSTEP -> 6.0;
			case TAIL_DOWN, SIDESTEP_LEFT, SIDESTEP_RIGHT -> 7.0;
			case TAIL_ROUND_LEFT, TAIL_ROUND_RIGHT, WING_DRAG_LEFT, WING_DRAG_RIGHT -> 8.0;
			case CHARGE, BREATH_LINE -> 11.0;
			case BELLY, LEAP_BACK -> 14.0;
			case REAR_FALL -> 16.0;
			case CRY -> 20.0;
			case GATE -> 24.0;
			case DRAW_IN -> 32.0;
			case TAKE_OFF -> 36.0;
			case SHAKE -> 26.0;
			case LIGHT_LEFT, LIGHT_RIGHT -> 40.0;
			case BOW, BOW_CLAWS -> 45.0;
			default -> 0.0;
		};
	}

	/** The name a move is learned under: whichever side it is done to, it is the same to whoever meets it. */
	static String family(final DragonMove move) {
		String name = move.name();
		String stem = name.endsWith("_LEFT") ? name.substring(0, name.length() - 5) : name.endsWith("_RIGHT") ? name.substring(0, name.length() - 6) : name;
		return "dragon." + stem.toLowerCase(java.util.Locale.ROOT);
	}

	/** How long into a move the next may be begun on, in seconds, when it means to go straight on; the length of it for one that it always sees out. */
	static float out(final DragonMove move) {
		float[] when = DragonStrikes.when(move);
		float whole = move.ticks() * 0.05F;
		return switch (move) {
			case REAR_FALL, BOW, BOW_CLAWS, BELLY, CHARGE, LIGHT_LEFT, LIGHT_RIGHT, GATE, BREATH_LINE, DROP, LAND, DRAW_IN, CRY, ROAR, TAKE_OFF, SWOOP -> whole;
			case SIDESTEP_LEFT, SIDESTEP_RIGHT, BACKSTEP -> 1.25F;
			case SEND_LEFT, SEND_RIGHT -> 1.1F;
			case LEAP_BACK, SHAKE, HANG_BEAT -> 2.3F;
			case AIR_SEND -> 1.5F;
			case TAKE_LAMP, SLING_LEFT, SLING_RIGHT -> 1.9F;
			case TAIL_ROUND_LEFT, TAIL_ROUND_RIGHT -> 3.3F;
			default -> when == null ? whole : Math.min(whole, when[1] + 0.6F);
		};
	}

	/** It begins on this. */
	void did(final DragonMove move) {
		int now = this.dragon.tickCount;
		int until = now + (int) (again(move) * 20.0);
		this.ready[move.ordinal()] = until;
		this.ready[move.other().ordinal()] = Math.max(this.ready[move.other().ordinal()], until - 20);
		this.times[move.ordinal()]++;
		this.lately.addFirst(move);
		if (this.lately.size() > MINDS) {
			this.lately.removeLast();
		}
		switch (move) {
			case TAKE_OFF -> {
				this.rose = now + move.ticks();
				this.beat = false;
				this.swooped = false;
			}
			case HANG_BEAT, AIR_SEND -> this.beat = true;
			case SWOOP -> this.swooped = true;
			case LEAP_BACK -> this.ready[DragonMove.TAKE_OFF.ordinal()] = Math.max(this.ready[DragonMove.TAKE_OFF.ordinal()], now + 120);
			case BOW, BOW_CLAWS, LIGHT_LEFT, LIGHT_RIGHT -> {
				// its great moves are never met one upon the other
				for (DragonMove great : new DragonMove[] {DragonMove.BOW, DragonMove.BOW_CLAWS, DragonMove.LIGHT_LEFT, DragonMove.LIGHT_RIGHT}) {
					this.ready[great.ordinal()] = Math.max(this.ready[great.ordinal()], now + 440);
				}
			}
			default -> {
			}
		}
	}

	/** Whether it could do this from where it stands, if somebody were rightly placed for it. */
	boolean may(final DragonMove move) {
		return !move.staged() && this.dragon.tickCount >= this.ready[move.ordinal()] && this.whole(move) && this.due(move) && this.dragon.aloft() == flown(move);
	}

	/** The same, a little later: it is to be ready by then. */
	boolean soon(final DragonMove move) {
		return !move.staged() && this.dragon.tickCount + 40 >= this.ready[move.ordinal()] && this.whole(move) && this.due(move) && !flown(move);
	}

	static boolean flown(final DragonMove move) {
		return move == DragonMove.SWOOP || move == DragonMove.HANG_BEAT || move == DragonMove.DROP || move == DragonMove.LAND || move == DragonMove.AIR_SEND;
	}

	/** Whether its body is whole enough for it. */
	private boolean whole(final DragonMove move) {
		return switch (move) {
			case GATE, TAKE_OFF -> !this.dragon.broken(DragonQuarter.WING_LEFT) && !this.dragon.broken(DragonQuarter.WING_RIGHT);
			case WING_DRAG_LEFT -> !this.dragon.broken(DragonQuarter.WING_LEFT);
			case WING_DRAG_RIGHT -> !this.dragon.broken(DragonQuarter.WING_RIGHT);
			case CLAW_LEFT, STAMP_LEFT -> !this.dragon.broken(DragonQuarter.FORE_LEFT);
			case CLAW_RIGHT, STAMP_RIGHT -> !this.dragon.broken(DragonQuarter.FORE_RIGHT);
			case TAIL_DOWN -> !this.dragon.broken(DragonQuarter.TAIL);
			case BOW -> !this.dragon.broken(DragonQuarter.HEAD);
			case BOW_CLAWS -> this.dragon.broken(DragonQuarter.HEAD);
			default -> true;
		};
	}

	/** Whether this stretch of the fight has it, and what it has done allows it. */
	private boolean due(final DragonMove move) {
		DragonPhase phase = this.dragon.phase();
		int up = this.dragon.tickCount - this.rose;
		return switch (move) {
			case GATE, BOW, BOW_CLAWS -> phase != DragonPhase.WHITE;
			case SHAKE -> phase != DragonPhase.WHITE && this.dragon.fires().hanging() >= SHAKES && this.dragon.fires().count(GhostFire.State.LAID) == 0;
			case LIGHT_LEFT, LIGHT_RIGHT -> phase == DragonPhase.DARK && this.times[DragonMove.LIGHT_LEFT.ordinal()] + this.times[DragonMove.LIGHT_RIGHT.ordinal()] < LIGHTS;
			case TAKE_OFF -> phase == DragonPhase.LIT || phase == DragonPhase.DARK;
			case HANG_BEAT, AIR_SEND -> !this.beat && !this.swooped && up < HANGS;
			case SWOOP -> !this.swooped;
			case DROP -> !this.swooped;
			case LAND -> this.swooped || this.beat || up > ALOFT - 50;
			default -> true;
		};
	}

	/** Whether it has been up long enough. */
	boolean high() {
		return this.dragon.tickCount - this.rose > ALOFT - 40 || this.swooped;
	}

	/** Whether it has only just risen, and may still be coming round to face them. */
	boolean rising() {
		return this.dragon.tickCount - this.rose < TURNS;
	}

	/** How little it cares to do this, having done it lately: nothing for what it has not. */
	double tires(final DragonMove move) {
		double sum = 0.0;
		double each = 1.0;
		for (DragonMove was : this.lately) {
			if (was == move || was == move.other()) {
				sum += each;
			}
			each *= 0.8;
		}
		return sum;
	}

	/** How often it has done this in the fight. */
	int times(final DragonMove move) {
		return this.times[move.ordinal()];
	}

	/** Forgets what it has done: another fight begins. */
	void fresh() {
		Arrays.fill(this.ready, 0);
		Arrays.fill(this.times, 0);
		this.lately.clear();
	}
}
