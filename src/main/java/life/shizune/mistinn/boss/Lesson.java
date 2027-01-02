package life.shizune.mistinn.boss;

import java.util.UUID;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * One tell being watched, from its first movement to the end of the move: whom it was aimed at, where they stood,
 * and everything they did about it. Before the blow: a roll and where it went, a skytow line and whether it took them
 * off or in, a jump, a swing begun early, or ground given. After a roll: whether it came out swinging. Through the recovery: whether they were near enough to
 * take it, whether they did, how soon, and for how many swings. What is read goes into the hunter's
 * {@link PlayerModel} as it becomes known, and the rest when the lesson is {@link #finish finished}.
 */
final class Lesson {
	/** Flat speed past which a hunter is taken to be rolling or diving, blocks per tick. */
	private static final double ROLL_SPEED = 0.35;
	/** Ticks a roll is given to carry the hunter before it is read for its direction. */
	private static final int ROLL_SETTLE = 6;
	/** Ticks a skytow line is given to carry them before it is read for its direction. */
	private static final int TOW_SETTLE = 7;
	/** A roll comes out swinging if a swing begins in these ticks after the roll began. */
	private static final int ROLL_OUT = 6;
	private static final int ROLL_OUT_END = 24;
	/** Ground given past this is a retreat; past {@link #FLED}, or at a sprint, a run. */
	private static final double GAVE_GROUND = 1.0;
	private static final double FLED = 3.0;
	/** A walk this far to a side is a step aside. */
	private static final double STEPPED = 0.8;
	/** How far past their reach a hunter still counts as near enough to take a recovery. */
	private static final double NEAR = 1.0;

	final String family;
	final UUID hunter;
	private final long began;
	private final long strike;
	private final long recovery;
	private final long end;
	private final Vec3 boss;
	private final @Nullable Vec3 off;
	private @Nullable Vec3 from;
	private double distance;
	private boolean pressed;
	private long rolledAt = -1;
	private long towedAt = -1;
	private long jumpedAt = -1;
	private long swungAt = -1;
	private boolean answered;
	private boolean rollRead;
	private boolean rollSwung;
	private boolean near;
	private long punishedAt = -1;
	private int swings;
	private boolean finished;

	/** {@code off} is straight off from the boss for one too large to have a middle that says so, or null to go by where the boss is. */
	Lesson(final String family, final UUID hunter, final Vec3 boss, final @Nullable Vec3 off, final long began, final long strike, final long recovery, final long end) {
		this.family = family;
		this.hunter = hunter;
		this.boss = boss;
		this.off = off;
		this.began = began;
		this.strike = strike;
		this.recovery = recovery;
		this.end = end;
	}

	/**
	 * Reads one sighting of the hunter ({@code last}: the one before it), the boss now at {@code bossNow} and the
	 * hunter {@code hardPressed} or not. Returns whether the lesson is over.
	 */
	boolean read(final PlayerModel model, final Observation o, final @Nullable Observation last, final Vec3 bossNow, final boolean hardPressed) {
		if (this.from == null) {
			this.from = o.pos();
			this.distance = flat(o.pos().subtract(this.boss)).length();
			this.pressed = hardPressed;
		}
		boolean swingBegan = o.swingBegan(last);
		if (!this.answered) {
			if (o.action() == PlayerAction.TOW && this.towedAt < 0 && this.rolledAt < 0) {
				this.towedAt = o.time();
			}
			// what a line leaves them flying at is no roll, though it is faster than one
			boolean rolling = o.action() == PlayerAction.ROLL || this.towedAt < 0 && o.velocity().horizontalDistance() > ROLL_SPEED;
			if (rolling && this.rolledAt < 0 && this.towedAt < 0) {
				this.rolledAt = o.time();
			}
			if (!rolling && this.towedAt < 0 && this.jumpedAt < 0 && o.airborne() && last != null && !last.airborne() && o.pos().y >= last.pos().y) {
				this.jumpedAt = o.time();
			}
			if (swingBegan && this.swungAt < 0 && o.time() < this.strike) {
				this.swungAt = o.time();
			}
			boolean settled = this.rolledAt >= 0 && o.time() >= this.rolledAt + ROLL_SETTLE
				|| this.towedAt >= 0 && o.time() >= this.towedAt + TOW_SETTLE;
			if (settled || o.time() >= this.strike + 2) {
				this.answered = true;
				this.learn(model, o);
			}
		}
		if (this.rolledAt >= 0 && !this.rollRead) {
			long since = o.time() - this.rolledAt;
			this.rollSwung |= swingBegan && since >= ROLL_OUT && since <= ROLL_OUT_END;
			if (since > ROLL_OUT_END) {
				this.rollRead = true;
				model.noteRollAttack(this.rollSwung);
			}
		}
		if (o.time() >= this.recovery) {
			this.near |= flat(o.pos().subtract(bossNow)).length() <= o.reach() + NEAR;
			if (swingBegan && this.near) {
				if (this.punishedAt < 0) {
					this.punishedAt = o.time();
				}
				this.swings++;
			}
		}
		if (o.time() >= this.end) {
			this.finish(model);
			return true;
		}
		return false;
	}

	/** Names what the hunter did about the tell, where it found them. */
	private void learn(final PlayerModel model, final Observation o) {
		Vec3 start = this.from == null ? o.pos() : this.from;
		Vec3 away = flat(this.off == null ? start.subtract(this.boss) : this.off);
		away = away.lengthSqr() < 1.0E-6 ? new Vec3(0.0, 0.0, 1.0) : away.normalize();
		// facing the boss, the hunter's left is to the right of the line running away from it
		Vec3 left = new Vec3(-away.z, 0.0, away.x);
		Vec3 moved = flat(o.pos().subtract(start));
		double lateral = moved.dot(left);
		double radial = moved.dot(away);
		Response response;
		if (this.towedAt >= 0) {
			// carried off is off, however far to a side; in past the boss, the line's end may lie as far out as its start
			response = radial > 0.0 ? Response.TOW_OUT : Response.TOW_IN;
		} else if (this.rolledAt >= 0) {
			if (Math.abs(radial) > Math.abs(lateral)) {
				response = radial > 0.0 ? Response.ROLL_BACK : Response.ROLL_IN;
			} else {
				response = lateral > 0.0 ? Response.ROLL_LEFT : Response.ROLL_RIGHT;
			}
			model.learnRoll(this.family, (int) (this.rolledAt - this.began), (int) (this.strike - this.rolledAt));
		} else if (this.jumpedAt >= 0) {
			response = Response.JUMP;
			model.learnJump(this.family, (int) (this.jumpedAt - this.began), (int) (this.strike - this.jumpedAt));
		} else if (this.swungAt >= 0) {
			response = Response.TRADE;
			model.noteTrade((int) (this.strike - this.swungAt));
		} else if (radial > FLED || radial > GAVE_GROUND && o.action() == PlayerAction.SPRINT) {
			response = Response.RUN;
		} else if (radial > GAVE_GROUND) {
			response = Response.BACK_OFF;
		} else if (Math.abs(lateral) > STEPPED) {
			response = lateral > 0.0 ? Response.STEP_LEFT : Response.STEP_RIGHT;
		} else {
			response = Response.STAY;
		}
		model.at(this.distance, this.pressed);
		model.learn(this.family, response);
	}

	/** The lesson is over, run out or cut short by the next move: what was seen of the recovery is counted. */
	void finish(final PlayerModel model) {
		if (this.finished) {
			return;
		}
		this.finished = true;
		if (this.rolledAt >= 0 && !this.rollRead) {
			model.noteRollAttack(this.rollSwung);
		}
		if (this.near) {
			model.learnOpening(this.family, this.swings > 0, (int) Math.max(0, this.punishedAt - this.recovery), this.swings);
		}
	}

	private static Vec3 flat(final Vec3 v) {
		return new Vec3(v.x, 0.0, v.z);
	}
}
