package life.shizune.mistinn.path;

import java.util.UUID;
import life.shizune.mistinn.body.Body;
import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.boss.PlayerAction;
import life.shizune.mistinn.medical.InjectorItem;
import life.shizune.mistinn.medical.PainkillerItem;
import life.shizune.mistinn.medical.SurgeryKitItem;
import life.shizune.mistinn.medical.TreatmentService;
import net.minecraft.server.level.ServerPlayer;
import org.jspecify.annotations.Nullable;

/**
 * 手當て: how 3412 tends their own wounds in a fight between equals, with a hunter's own things and by the world's
 * own rules, only quicker: their hands have done this more often than anyone's. Pills first, since they cost the
 * least and hide the most; then the kit, for whichever part that has given out costs this fight the most; then the
 * needle, of which they carry a few and keep the last for when it is needed; a strap last of all, they bleed little.
 * <p>
 * None of it is free. Each takes its time with the weapon put away, and a blow that would break a hunter's hands off
 * breaks theirs. So they make the time first: a hunter who is on their back, tending a wound of their own or simply
 * too far off is time enough; otherwise they put them on their back themselves, or step out of reach, or leave it.
 * What the needle and the kit give back in one fight is capped ({@link Ledger}), and a part brought back comes back
 * weaker each time, until the kit can do no more for it.
 */
public final class ApostleMedic {
	/** Ticks before a treatment is tried again after one is done, and after one is broken off. */
	public static final int AGAIN = 120;
	public static final int AGAIN_BROKEN = 200;
	/** Ticks between two tries at putting the other on their back. */
	public static final int FLOOR_AGAIN = 500;
	/** The least a hunter knocked over by the shoulder stays down. */
	public static final int BARGED = 50;
	/** Treatments done over one hunter on their back before they are let up. */
	public static final int AT_ONCE = 2;
	/** Ticks they take to be out of reach again after standing over someone: two steps back. */
	public static final int AWAY = 2 * ApostleMove.BACKSTEP.length;
	/** Blocks a tick a hunter covers coming in. */
	private static final double CLOSES = 0.22;

	/** What their hands are wanted for. */
	public enum Need {
		PILLS(ApostleMove.PILLS),
		SURGERY(ApostleMove.SURGERY),
		INJECT(ApostleMove.INJECT),
		STRAP(ApostleMove.STRAP);

		public final ApostleMove move;

		Need(final ApostleMove move) {
			this.move = move;
		}
	}

	/** How the time for it is come by. */
	public enum Way {
		/** There is time enough as things stand. */
		NOW,
		/** The shoulder, from close. */
		BARGE,
		/** Across the gap and onto them. */
		POUNCE,
		/** A step out of reach first. */
		BACK_OFF,
		/** Not now: the fight goes on. */
		WAIT
	}

	/**
	 * What one fight's supplies come to: needles and pills carried, and how much part health the needle and the kit
	 * may give back between them before they can give no more. Every part's revivals are counted, each weaker than the
	 * last. When the pills are gone, what has given out is felt again, and stays felt.
	 */
	public static final class Ledger {
		/** What each revival of the same part is worth beside the one before. */
		public static final float WEAKER = 0.6F;
		/** Under this a revival is not worth the kit: the part stays as it is. */
		public static final float LEAST = 8.0F;
		private int needles;
		private int pills;
		private float budget;
		private final int[] revived = new int[BodyPart.values().length];

		public Ledger(final int needles, final int pills, final float budget) {
			this.needles = needles;
			this.pills = pills;
			this.budget = budget;
		}

		public int needles() {
			return this.needles;
		}

		public int pills() {
			return this.pills;
		}

		/** A pill taken. */
		public void swallow() {
			this.pills = Math.max(0, this.pills - 1);
		}

		public float budget() {
			return this.budget;
		}

		/** What the needle would give now: a dose, as much of it as is left to give, nothing without a needle. */
		public float dose() {
			return this.needles <= 0 ? 0.0F : Math.min(InjectorItem.HEAL, this.budget);
		}

		/** What the kit would bring this part back to now, 0 when it can do no more for it. */
		public float revival(final BodyPart part) {
			float worth = (float) (SurgeryKitItem.REVIVE * Math.pow(WEAKER, this.revived[part.ordinal()]));
			return worth < LEAST || worth > this.budget ? 0.0F : worth;
		}

		/** A needle used. Returns the part health it gives. */
		public float inject() {
			float dose = this.dose();
			this.needles = Math.max(0, this.needles - 1);
			this.budget -= dose;
			return dose;
		}

		/** A part brought back. Returns the part health it comes back with. */
		public float revive(final BodyPart part) {
			float worth = this.revival(part);
			if (worth > 0.0F) {
				this.revived[part.ordinal()]++;
				this.budget -= worth;
			}
			return worth;
		}
	}

	private final RustApostle self;
	private Ledger ledger = new Ledger(0, 0, 0.0F);
	private long readyAt;
	private long floorAt;
	private boolean broken;
	private int backedOff;
	private int chain;
	private int away;
	/** The hunter they stand over, while they do. */
	private @Nullable UUID pinned;
	/** How often a treatment has been broken off by a blow, 0 to 1. */
	private double punished;
	/** For tests: treatments finished and broken off. */
	public int treated;
	public int brokenOff;
	/** Reached for pills this fight and found none: said once, and then it is only felt. */
	public boolean dry;

	ApostleMedic(final RustApostle self) {
		this.self = self;
	}

	/** A fight between equals begins: supplies by how much of a blow they take (the harder fight carries more). */
	void wake(final float share) {
		boolean hard = share < 0.7F;
		float whole = BodyPart.MAX * BodyPart.values().length;
		this.ledger = new Ledger(hard ? 3 : 2, hard ? 3 : 2, whole * (hard ? 0.6F : 0.4F));
		this.readyAt = 0L;
		this.floorAt = 0L;
		this.broken = false;
		this.backedOff = 0;
		this.chain = 0;
		this.away = 0;
		this.pinned = null;
		this.punished = 0.0;
		this.dry = false;
		this.self.eyes.supply();
	}

	public Ledger ledger() {
		return this.ledger;
	}

	// ── Pure reckoning ─────────────────────────────────────────────

	/** The part that has given out whose loss costs this fight the most, among those the kit can still bring back. */
	public static @Nullable BodyPart worst(final Body body, final Ledger ledger) {
		BodyPart[] order = {BodyPart.RIGHT_ARM, BodyPart.LEFT_LEG, BodyPart.RIGHT_LEG, BodyPart.LEFT_ARM, BodyPart.HEAD, BodyPart.TORSO};
		for (BodyPart part : order) {
			if (body.destroyed(part) && ledger.revival(part) > 0.0F) {
				return part;
			}
		}
		return null;
	}

	/** Hurt enough to reach for pills, with none holding now: a part given out, or what is felt slowing or weakening them. */
	public static boolean pained(final Body body, final long numbLeft) {
		ApostleHurt felt = ApostleHurt.of(body, false);
		return felt != ApostleHurt.WHOLE && numbLeft < 200 && (body.destroyedCount() > 0 || felt.pace() < 0.85 || felt.power() < 0.85F);
	}

	/**
	 * What their hands are wanted for, or null for nothing: always null for a whole body. {@code numbLeft} is the
	 * ticks of numbness left, {@code bleeding} how many parts bleed, and {@code starving} whether a strap has been
	 * on nearly as long as a limb can stand.
	 */
	public static @Nullable Need want(final Body body, final long numbLeft, final int bleeding, final boolean starving, final Ledger ledger) {
		// a strap that is killing the limb comes off before anything
		if (starving) {
			return Need.SURGERY;
		}
		// pills first: quick, and they hide all of it. Not again while the last still hold, and not once they are gone
		if (ledger.pills() > 0 && pained(body, numbLeft)) {
			return Need.PILLS;
		}
		if (worst(body, ledger) != null) {
			return Need.SURGERY;
		}
		float whole = BodyPart.MAX * BodyPart.values().length;
		float share = body.total() / whole;
		float room = 0.0F;
		for (BodyPart part : BodyPart.values()) {
			room += body.destroyed(part) ? 0.0F : BodyPart.MAX - body.get(part);
		}
		// the needle when there is a dose's worth to mend; the last one kept until it is badly needed
		if (ledger.dose() >= InjectorItem.HEAL * 0.5F && room >= ledger.dose() && share < (ledger.needles() > 1 ? 0.55F : 0.3F)) {
			return Need.INJECT;
		}
		return bleeding >= 2 ? Need.STRAP : null;
	}

	/**
	 * How the time is come by. {@code ticks} is what the treatment takes, {@code floorReady} whether putting the
	 * other down may be tried, {@code punished} how often they have been struck with their hands full (0 to 1), and
	 * {@code backedOff} the steps already taken back for this.
	 */
	public static Way way(final int ticks, final ApostleChoice.Situation s, final ApostleHurt hurt, final boolean floorReady, final double punished,
		final int backedOff) {
		double time = Math.max(0.0, s.distance() - s.reach()) / CLOSES;
		if (s.open()) {
			time += Math.max(0, s.cooldown() - s.sinceSwing());
		}
		if (s.action() == PlayerAction.TREAT) {
			// their own hands are full
			time += 24.0;
		}
		// struck at it before, they want the whole of the time; never yet, most of it will do
		if (time >= ticks * (punished > 0.3 ? 1.1 : 0.8)) {
			return Way.NOW;
		}
		if (floorReady && s.distance() <= 3.0) {
			return Way.BARGE;
		}
		if (floorReady && s.distance() <= 7.0 && hurt.springs()) {
			return Way.POUNCE;
		}
		return backedOff < 2 ? Way.BACK_OFF : Way.WAIT;
	}

	// ── In the fight ───────────────────────────────────────────────

	private @Nullable Need wanted(final long now) {
		ApostleBody flesh = this.self.flesh;
		int bleeding = 0;
		boolean starving = false;
		for (BodyPart part : BodyPart.values()) {
			bleeding += flesh.bleeding(part) ? 1 : 0;
			starving |= flesh.tiedFor(part, now) > life.shizune.mistinn.body.WoundService.TOURNIQUET_SAFE - 600;
		}
		long numbLeft = flesh.numbLeft(now);
		// the hand goes to the pocket and comes back with nothing: once, out loud
		if (!this.dry && this.ledger.pills() <= 0 && numbLeft <= 0L && pained(flesh.body(), numbLeft)) {
			this.dry = true;
			this.self.say("apostle_duel_dry");
		}
		return want(flesh.body(), numbLeft, bleeding, starving, this.ledger);
	}

	/**
	 * Between moves: the treatment to begin, the move that makes the time for it, or null to go on with the fight.
	 * {@code s} is the other as last seen.
	 */
	@Nullable ApostleMove next(final ServerPlayer target, final ApostleChoice.@Nullable Situation s) {
		long now = this.self.level().getGameTime();
		if (!this.self.flesh.awake() || s == null || now < this.readyAt) {
			return null;
		}
		Need need = this.wanted(now);
		if (need == null) {
			this.backedOff = 0;
			return null;
		}
		if (Floored.is(target)) {
			// on their back: enough of it left to finish and be gone, or not at all
			return Floored.left(target) - Floored.RISE_TICKS >= need.move.length ? need.move : null;
		}
		Way way = way(need.move.length, s, this.self.flesh.hurt(), now >= this.floorAt && Floored.can(target), this.punished, this.backedOff);
		switch (way) {
			case NOW -> {
				this.backedOff = 0;
				return need.move;
			}
			case BARGE, POUNCE -> {
				this.floorAt = now + FLOOR_AGAIN;
				return way == Way.BARGE ? ApostleMove.BARGE : ApostleMove.POUNCE;
			}
			case BACK_OFF -> {
				this.backedOff++;
				return ApostleMove.BACKSTEP;
			}
			default -> {
				// no time to be had: leave it a while rather than hover
				this.readyAt = now + AGAIN;
				this.backedOff = 0;
				return null;
			}
		}
	}

	/** A blow meant to put the other down has landed: they go over, and under a pounce they are stood on. */
	void landed(final ServerPlayer target, final ApostleMove move, final int tick) {
		if (!move.floors()) {
			return;
		}
		Need need = this.wanted(this.self.level().getGameTime());
		int hands = need == null ? 0 : need.move.length;
		this.chain = 0;
		if (move == ApostleMove.BARGE) {
			// long enough on their back for what the hands are wanted for, and no longer
			if (Floored.floor(target, this.self, Math.max(BARGED, move.length - tick + hands + Floored.RISE_TICKS + 4), false)) {
				// a shoulder through them: they do not fall where they stood
				Floored.thrown(target, SHOVED);
				ApostleKit.brought(this.self, target);
			}
		} else if (Floored.floor(target, this.self, move.length - tick + hands + AWAY, true)) {
			// taken down where they stood: the blow itself knocks them nowhere
			Floored.thrown(target, 0.0);
			this.pinned = target.getUUID();
			ApostleKit.brought(this.self, target);
		}
	}

	/** How fast a barge sends them back along the floor, in blocks a tick: a little over a block before they lie still. */
	public static final double SHOVED = 0.9;
	/** How far a pounce and a barge carry at most, in blocks. */
	static final double FAR_POUNCE = 6.5;
	static final double FAR_BARGE = 2.6;
	/** How high a pounce passes over the ground at the middle of its way, in blocks. */
	public static final double ARC = 0.55;
	/** Where the body was thrown from and to, while it is on its way. */
	private net.minecraft.world.phys.@Nullable Vec3 from;
	private net.minecraft.world.phys.@Nullable Vec3 to;

	/**
	 * One tick of the move in hand. Returns true when a treatment is to be broken off: struck with their hands
	 * full, or the other on them before it could take hold.
	 */
	boolean run(final @Nullable ServerPlayer target, final ApostleMove move, final int tick, final ApostleChoice.@Nullable Situation s) {
		ApostleKit.tick(this.self, move, tick);
		if (target != null && target.getUUID().equals(this.pinned)) {
			if (Floored.is(target) && (move.treats() || move == ApostleMove.POUNCE)) {
				// a foot on them: the middle of where they lie is where this is done, looking down at their face
				Floored.State down = Floored.get(target);
				net.minecraft.world.phys.Vec3 on = Floored.over(target, down);
				this.self.setPos(on.x, on.y, on.z);
				this.self.setDeltaMovement(0.0, 0.0, 0.0);
				this.self.setYRot(down.yaw() + 180.0F);
				this.self.setYBodyRot(down.yaw() + 180.0F);
				this.self.setYHeadRot(down.yaw() + 180.0F);
			} else {
				this.pinned = null;
			}
		}
		int thrown = move.floors() ? move.impulses.getFirst().tick() : -1;
		int lands = move.floors() ? move.hits.getFirst().tick() : -1;
		if (move.floors() && target != null && tick == thrown) {
			// thrown at where they stand now, to arrive against the front of them and no further: one who has moved
			// by the time it lands is not there, and one who has not is met exactly
			net.minecraft.world.phys.Vec3 gap = target.position().subtract(this.self.position()).multiply(1.0, 0.0, 1.0);
			double far = gap.length();
			double most = move == ApostleMove.POUNCE ? FAR_POUNCE : FAR_BARGE;
			double go = Math.clamp(far - Floored.REACHED, 0.0, most);
			this.from = this.self.position();
			this.to = far > 1.0E-3 ? this.from.add(gap.scale(go / far)) : this.from;
			this.self.getEntityData().set(RustApostle.DATA_LUNGE, this.to.subtract(this.from).toVector3f());
		}
		if (move.floors() && this.to != null && tick >= thrown && tick < lands) {
			// carried along the way it was thrown, quick out of the feet and slowing into them
			double next = (double) (tick + 1 - thrown) / (lands - thrown);
			double eased = 1.0 - (1.0 - next) * (1.0 - next);
			net.minecraft.world.phys.Vec3 want = this.from.lerp(this.to, eased).subtract(this.self.position());
			// a pounce leaves the ground and comes down onto them; a barge stays on its feet
			double rise = move == ApostleMove.POUNCE ? this.from.y + 4.0 * ARC * next * (1.0 - next) - this.self.getY() : this.self.getDeltaMovement().y;
			this.self.setDeltaMovement(want.x, rise, want.z);
			this.self.syncVelocity = true;
		} else if (tick >= lands) {
			this.to = null;
		}
		if (!move.treats()) {
			this.broken = false;
			return false;
		}
		long now = this.self.level().getGameTime();
		boolean lying = target != null && Floored.is(target);
		// on them before it could take hold: better dropped than finished under a blade
		boolean crowded = !lying && s != null && s.ready() && tick < move.treated() - 6;
		if (this.broken || crowded) {
			this.broken = false;
			this.brokenOff++;
			this.punished = Math.min(1.0, this.punished * 0.6 + 0.4);
			this.readyAt = now + AGAIN_BROKEN;
			return true;
		}
		if (tick == move.treated()) {
			this.finish(move, now);
		}
		return false;
	}

	private void finish(final ApostleMove move, final long now) {
		ApostleBody flesh = this.self.flesh;
		switch (move) {
			case PILLS -> {
				this.ledger.swallow();
				flesh.numbFor(this.self, now + PainkillerItem.NUMB_TICKS);
			}
			case INJECT -> flesh.inject(this.ledger.inject());
			case STRAP -> {
				BodyPart worst = null;
				for (BodyPart part : BodyPart.values()) {
					if (flesh.bleeding(part) && (worst == null || flesh.body().get(part) < flesh.body().get(worst))) {
						worst = part;
					}
				}
				if (worst != null) {
					flesh.strap(worst, now);
				}
			}
			case SURGERY -> {
				BodyPart part = worst(flesh.body(), this.ledger);
				if (part != null) {
					flesh.operate(this.self, part, this.ledger.revive(part));
				} else {
					// nothing to bring back: the oldest strap off and the wound under it closed
					for (BodyPart tied : SurgeryKitItem.ORDER) {
						if (flesh.tied(tied) || flesh.bleeding(tied)) {
							flesh.operate(this.self, tied, 0.0F);
							break;
						}
					}
				}
			}
			default -> {
			}
		}
		this.treated++;
		this.punished *= 0.8;
		this.readyAt = now + AGAIN;
	}

	/** A blow has taken {@code amount} of their health: with their hands full, one a hunter would flinch at breaks it off. */
	void struck(final float amount) {
		ApostleMove move = this.self.move();
		if (move != null && move.treats() && amount >= TreatmentService.FLINCH) {
			this.broken = true;
		}
	}

	/**
	 * What follows a move at once, if this has a say: the treatment a hunter put down was put down for, the next
	 * one while they still lie there, and then out of reach before they are up. Null to leave it to the fight.
	 */
	@Nullable ApostleMove then(final ApostleMove finished, final @Nullable ServerPlayer target) {
		if (finished == ApostleMove.BACKSTEP && this.away > 0) {
			// the second step: out of reach as they get up
			this.away--;
			return ApostleMove.BACKSTEP;
		}
		if (target == null || !finished.floors() && !finished.treats()) {
			return null;
		}
		boolean lying = Floored.is(target);
		if (lying && this.chain < AT_ONCE) {
			Need need = this.wanted(this.self.level().getGameTime());
			int over = Floored.left(target) - Floored.RISE_TICKS;
			boolean stoodOn = target.getUUID().equals(this.pinned);
			if (need != null && (over >= need.move.length || stoodOn)) {
				if (stoodOn) {
					// they stay under the foot for as long as this takes, and the two steps away after it
					Floored.keep(target, need.move.length + AWAY);
				}
				this.chain++;
				return need.move;
			}
		}
		boolean stoodOver = this.pinned != null;
		this.pinned = null;
		if (!finished.treats() && !lying) {
			return null;
		}
		// done, or nothing to do: out of reach before they are up, two steps from on top of them
		this.away = stoodOver ? 1 : 0;
		return ApostleMove.BACKSTEP;
	}
}
