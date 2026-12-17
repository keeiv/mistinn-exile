package life.shizune.mistinn.path;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import life.shizune.mistinn.boss.Observation;
import life.shizune.mistinn.boss.PlayerAction;
import life.shizune.mistinn.boss.Study;
import life.shizune.mistinn.hardship.Ferocity;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * What {@link RustApostle} has in mind while they fight: the one in front of them as last seen (a few ticks late,
 * as anyone sees), the beat of their swings, the moment their arm is out for nothing, what guarding has been worth,
 * which of their own blows have been landing, and how the other has answered each. It decides what the body does
 * between moves ({@link ApostleChoice} holds the reasoning); the moves themselves stay the body's.
 */
final class ApostleMind {
	/** How many of their last blows they keep from repeating. */
	private static final int RECENT = 3;
	/** Ticks a guard is held, and so how long it waits for the blow it was raised against. */
	private static final int GUARD_HELD = 16;
	/** How far a roll, a step aside and a step back carry them, in blocks. */
	private static final double ROLL_FAR = 3.0;
	private static final double STEP_FAR = 1.8;
	private static final double BACK_FAR = 2.4;
	/** How fast they go in under a weapon that is out, as the walk is told it. */
	private static final double WALKS_IN = 1.9;
	/** A sighting after smoke must last long enough for the hunter to be read again. */
	private static final int READ_AGAIN = 5;
	private static final int AFTER_SMOKE = 38;
	private static final double FLASH_PACE = 1.65;

	private final RustApostle self;
	private final ApostleApproach approach;
	private final ApostleFeet feet;
	private final ApostleGuile guile = new ApostleGuile();
	private final ApostleThoughts thoughts;
	private Study study = new Study();
	private @Nullable UUID studied;
	private boolean tempered;
	private int sight = Ferocity.MADE.sight();
	private int late;
	private double sharp = 0.6;
	private ApostleChoice.@Nullable Situation seen;
	private int sinceSwing = 200;
	private long swingSeen = -1;
	private double beat;
	private double closing;
	/** The share of their health the other has left, as last seen. */
	private double theirs = 1.0;
	private long sawAt;
	/** Ticks left of the moment their arm is out for nothing. */
	private int opening;
	private int pause = 20;
	private int reactCooldown;
	private boolean guardedLast;
	private final List<ApostleMove> recent = new ArrayList<>();
	private final double[] rate = new double[ApostleMove.values().length];
	private double guardWorth = 0.8;
	private long guardedAt = -1;
	private boolean guardMet;
	private boolean landed;
	/** Blows made on end without a breath. */
	private int exchanges;
	/** The blow in hand was let go before it was thrown: it is neither a hit nor a miss. */
	private boolean letGo;
	/** And it was let go only because the other was no longer where it could find them: the weight it had sent has to be stopped. */
	private boolean stopped;
	private @Nullable ApostleMove pressing;
	/** Ticks left of going in on foot under a weapon that is out. */
	private int inside;
	/** 歷戰: the one who remembers this hunter ({@link ApostleVeteran}). */
	private boolean veteran;

	ApostleMind(final RustApostle self) {
		this.self = self;
		this.approach = new ApostleApproach(self);
		this.feet = new ApostleFeet(self);
		this.thoughts = new ApostleThoughts(self);
		Arrays.fill(this.rate, 0.5);
	}

	/** How fiercely they fight: how late they see, and so how sharply they read. */
	void temper(final Ferocity fierce) {
		this.tempered = true;
		this.sight = fierce.sight();
		this.sharp = Math.clamp(1.0 - this.sight / 10.0, 0.2, 0.95);
		this.study.sight(this.sight);
	}

	/** Fights as the one who remembers, or not. */
	void veteran(final boolean on) {
		this.veteran = on;
		this.guile.every(on ? ApostleVeteran.FEINT_EVERY : ApostleGuile.FEINT_EVERY);
	}

	/** What has been learned of this hunter, this fight and every one remembered; null if they are not the one studied. */
	life.shizune.mistinn.boss.@Nullable PlayerModel model(final ServerPlayer hunter) {
		return hunter.getUUID().equals(this.studied) ? this.study.model() : null;
	}

	/** The other as last seen, null before anything has been. */
	ApostleChoice.@Nullable Situation seen() {
		return this.seen;
	}

	/** Holds off choosing a blow for a while. */
	void rest(final int ticks) {
		this.pause = ticks;
	}

	/** One tick of watching the other: what is seen of them now, their beat, and whether their arm is out for nothing. */
	void watch(final ServerLevel level, final ServerPlayer target, final boolean serious) {
		this.thoughts.turn(level, this.seen, new ThoughtPayload.Counts((float) this.guardWorth, this.pause, this.opening, this.inside, this.reactCooldown));
		if (!this.tempered) {
			this.temper(Ferocity.of(level));
		}
		if (!target.getUUID().equals(this.studied)) {
			// someone else: nothing learned of the last one is true of this one
			this.study = new Study();
			this.study.sight(this.sight + this.late);
			this.studied = target.getUUID();
			// every fight with them before this one is remembered, and the one who remembers it all says so
			ApostleMemory.recall(target, this.study.model());
			if (this.veteran) {
				this.self.say(ApostleVeteran.greeting(this.study.model()));
			}
			this.swingSeen = -1;
			this.beat = 0.0;
			this.closing = 0.0;
			this.self.eyes.changedQuarry();
		}
		long now = level.getGameTime();
		if (this.reactCooldown > 0) {
			this.reactCooldown--;
		}
		if (!this.self.eyes.watch(level, target)) {
			// white-blind or smoke between: nothing new of them is seen, and what was last seen grows old
			this.sinceSwing = Math.min(this.sinceSwing + 1, 200);
			this.opening = 0;
			return;
		}
		int late = this.self.flesh.hurt().late();
		if (late != this.late) {
			// a head that has been struck sees everything a little later
			this.late = late;
			this.study.sight(this.sight + late);
		}
		if (this.opening > 0) {
			this.opening--;
		}
		this.inside = Math.max(0, this.inside - 1);
		this.sinceSwing = Math.min(this.sinceSwing + 1, 200);
		Observation o = this.study.watch(target, now, this.self.position(), target.getHealth() < target.getMaxHealth() * 0.4F);
		if (o == null) {
			this.seen = null;
			return;
		}
		WeaponStyle theirs = WeaponStyle.of(target.getMainHandItem());
		int cooldown = theirs == null ? 12 : Math.max(6, (int) Math.round(20.0 / theirs.attacksPerSecond));
		Vec3 to = this.self.position().subtract(o.pos()).multiply(1.0, 0.0, 1.0);
		double distance = to.length();
		this.sawAt = o.time();
		// their reach is measured to the body's side, the distance to its middle
		double reach = o.reach() + this.self.getBbWidth() / 2.0;
		if (this.study.fresh()) {
			Observation last = this.study.before();
			this.closing = o.velocity().multiply(1.0, 0.0, 1.0).dot(to.normalize());
			if (o.swingBegan(last)) {
				long gap = this.swingSeen < 0 ? 0 : o.time() - this.swingSeen;
				if (gap > 0 && gap <= 40) {
					this.beat = this.beat <= 0.0 ? gap : this.beat * 0.7 + gap * 0.3;
				}
				this.swingSeen = o.time();
				this.sinceSwing = 0;
				ApostleMove mine = this.self.move();
				// short of them, or through them mid-roll: the arm is out for nothing
				if (distance > reach + 0.2 || mine != null && mine.immuneFrom >= 0) {
					this.opening = cooldown;
				}
				if (this.guardedAt >= 0) {
					this.guardMet = true;
				}
			}
		}
		if (this.guardedAt >= 0 && now - this.guardedAt > GUARD_HELD + this.sight + 2) {
			// a guard that met nothing was a guard wasted, and the next is raised less readily
			this.guardWorth = Math.clamp(this.guardWorth + (this.guardMet ? 0.15 : -0.2), 0.2, 1.2);
			this.guardedAt = -1;
		}
		Vec3 look = Vec3.directionFromRotation(0.0F, o.yaw());
		boolean facing = to.lengthSqr() > 1.0E-6 && look.dot(to.normalize()) > 0.5;
		this.theirs = o.health();
		// food or a bottle in their hands is the same chance a wound being tended is
		PlayerAction doing = ApostleGuile.handsFull(target, this.sight + late) ? PlayerAction.TREAT : o.action();
		this.seen = new ApostleChoice.Situation(distance, reach, facing, doing, o.stamina(), this.sinceSwing, cooldown, this.closing,
			(int) Math.round(this.beat), serious, this.sharp);
	}

	/**
	 * What to do now, between moves: get out of the way of a swing, make a blow, or neither, in which case the feet
	 * are kept moving here and null is returned.
	 */
	@Nullable ApostleMove next(final ServerPlayer target, final boolean serious) {
		ApostleChoice.Situation s = this.seen;
		RandomSource random = this.self.getRandom();
		if (this.self.eyes.blind()) {
			ApostleMove groped = this.self.eyes.grope(this.self.flesh.hurt(), !Floored.is(target));
			// nothing is cut that cannot stand, seen or not
			return this.thoughts.at(Thought.BLIND, groped != null && groped.blow() && Floored.is(target) ? null : groped);
		}
		if (s == null) {
			// nothing seen of them yet: walk up
			this.self.getNavigation().moveTo(target, 1.0);
			return this.thoughts.at(Thought.UNSEEN, null);
		}
		// going in under an arm that is out, their own closing is not the other's: nothing is answered until that arm is ready
		boolean flashed = this.self.eyes.struck();
		boolean lapsed = false;
		if (this.reactCooldown == 0 && (!flashed || s.action() == PlayerAction.SWING) && (this.inside == 0 || s.ready())) {
			// the same answer twice running is one they can count on: a guard just made is worth less now
			double guard = this.guardWorth * (this.guardedLast ? 0.4 : 1.0);
			ApostleMove away = this.defence(ApostleChoice.answer(s, guard, target.isUsingItem(), this.self.flesh.hurt(), random));
			if (away != null) {
				this.thoughts.answers(ApostleChoice.answers(s, guard, target.isUsingItem(), this.self.flesh.hurt()), s.sharp());
			}
			if (away != null && ApostleGuile.lapse(s.sharp(), random)) {
				// misjudged: by the time it is seen again it may have fallen
				this.reactCooldown = ApostleVeteran.react(this.veteran, 4 + random.nextInt(6));
				lapsed = true;
			} else if (away != null) {
				this.guardedLast = away == ApostleMove.GUARD;
				this.reactCooldown = ApostleVeteran.react(this.veteran, (serious ? 12 : 18) + random.nextInt(11));
				return this.thoughts.at(Thought.ANSWER, away);
			}
		}
		ApostleMove tend = this.self.medic.next(target, s);
		if (tend != null) {
			return this.thoughts.at(Thought.TEND, tend);
		}
		if (Floored.is(target)) {
			// on their back: nothing is cut that cannot stand
			this.feet.walk(target, s);
			return this.thoughts.at(Thought.FLOORED, null);
		}
		Vec3 gap = target.position().subtract(this.self.position());
		double rise = gap.y;
		long now = this.self.level().getGameTime();
		long visible = this.self.eyes.reacquired();
		if (flashed) {
			return this.thoughts.at(Thought.AFTER_FLASH, this.afterFlash(target, s, gap));
		}
		if (visible >= 0 && now - visible < AFTER_SMOKE) {
			ApostleMove press = now - visible >= READ_AGAIN && this.sawAt >= visible ? this.afterSmoke(s, gap) : null;
			if (press != null) {
				this.self.eyes.readAgain();
				this.pressing = press;
				return this.thoughts.at(Thought.AFTER_SMOKE, press);
			}
			this.watchFromHere(target, s, gap);
			return this.thoughts.at(Thought.AFTER_SMOKE, null);
		}
		if (Math.abs(rise) > ApostleActs.HIGH) {
			// above or below where any blow of theirs goes: nothing is cut at the air. One below is leapt down on; else the way round is walked
			if (this.pause > 0) {
				this.pause--;
			} else if (ApostleChoice.fit(ApostleMove.LEAP_CLEAVE, s.distance()) > 0.0 && this.willing(ApostleMove.LEAP_CLEAVE, gap)) {
				return this.thoughts.at(Thought.BLOW, ApostleMove.LEAP_CLEAVE);
			}
			this.self.getNavigation().moveTo(target, 1.2);
			return this.thoughts.at(Thought.HIGH, null);
		}
		ApostleMove caught = this.self.bind.next(target);
		if (caught != null) {
			return this.thoughts.at(Thought.BIND, caught);
		}
		if (this.self.eyes.throwsNow(s)) {
			return this.thoughts.at(Thought.FLASH, ApostleMove.FLASH);
		}
		if (this.inside == 0 && ApostleChoice.rush(s) && this.self.flesh.hurt().roll() > 0.15) {
			// kept off by a longer weapon, and it is out: inside it on foot, for as long as it takes to come back and a little over
			this.inside = s.cooldown() - s.sinceSwing() + 3;
		}
		if (this.inside > 0) {
			ApostleMove quick = this.inHand(this.self.distanceTo(target));
			if (quick != null) {
				this.inside = 0;
				this.opening = 0;
				return this.thoughts.at(Thought.BLOW, quick);
			}
			this.self.getNavigation().moveTo(target, WALKS_IN);
			this.pause = 0;
			return this.thoughts.at(Thought.RUSH, null);
		}
		// their arm out for nothing, their eyes gone to the flash, a wound being tended, no breath left to roll with: no waiting
		boolean chance = this.opening > 0 || s.action() == PlayerAction.TREAT || s.stamina() < ApostleChoice.WINDED && s.action() != PlayerAction.ROLL;
		if (this.pause > 0 && !chance) {
			this.pause--;
			this.feet.walk(target, s);
			return this.thoughts.at(lapsed ? Thought.LAPSE : Thought.WAIT, null);
		}
		ApostleMove blow = ApostleChoice.blow(s, move -> this.study.model().responses(move.id, s.distance()), move -> this.rate[move.ordinal()] * this.inTime(move, s),
			this.recent, this.self.onGround(), this.self.flesh.hurt(), random, move -> !ApostleApproach.crosses(move) || this.willing(move, gap),
			(moves, worth) -> this.thoughts.blows(moves, worth, s.sharp()));
		if (blow == null) {
			// nothing fits today: the feet, not the same wind-up again
			this.feet.walk(target, s);
			return this.thoughts.at(Thought.NO_FIT, null);
		}
		this.opening = 0;
		this.guile.choose(blow, s, this.study.model().responses(blow.id, s.distance()), now, random);
		return this.thoughts.at(this.guile.bluffing() ? Thought.BLUFF : Thought.BLOW, blow);
	}

	/** What changing arms costs a blow: much of it while the other's arm is out, since that is over by the time the new one is up. */
	private double inTime(final ApostleMove move, final ApostleChoice.Situation s) {
		return move.style == null || move.style == this.self.held() ? 1.0 : s.open() ? 0.5 : 0.85;
	}

	/** Fills the gap on foot while the flash lasts, then cuts with the weapon already in hand. */
	private @Nullable ApostleMove afterFlash(final ServerPlayer target, final ApostleChoice.Situation s, final Vec3 gap) {
		double distance = gap.horizontalDistance();
		if (Math.abs(gap.y) <= 1.2 && s.action() != PlayerAction.ROLL && this.approach.feet(gap, Math.clamp(distance - 1.0, 0.5, 2.5))) {
			ApostleMove quick = this.inHand(distance);
			if (quick != null && this.self.eyes.flashLeft() > ApostleChoice.first(quick)) {
				return quick;
			}
			if (distance <= 12.0 && this.self.eyes.flashLeft() > 9.0 + Math.max(0.0, distance - 2.6) / 0.25) {
				this.self.getNavigation().moveTo(target, FLASH_PACE);
				return null;
			}
		}
		this.watchFromHere(target, s, gap);
		return null;
	}

	/** Keep reading the opening, staying on this footing if the way ahead has no safe step. */
	private void watchFromHere(final ServerPlayer target, final ApostleChoice.Situation s, final Vec3 gap) {
		if (this.approach.feet(gap, 1.0)) {
			this.feet.walk(target, s);
		} else {
			this.self.getNavigation().stop();
			this.self.getMoveControl().strafe(0.0F, 0.0F);
		}
	}

	/** After a fresh read, take a gap only if the other is open or the strike is quick enough to beat their answer. */
	private @Nullable ApostleMove afterSmoke(final ApostleChoice.Situation s, final Vec3 gap) {
		if (!safeOpening(s)) {
			return null;
		}
		double distance = gap.horizontalDistance();
		boolean exposed = !s.facing() || s.open() || s.action() == PlayerAction.TREAT || s.stamina() < ApostleChoice.WINDED;
		if (exposed && distance >= 2.8 && distance <= 4.4 && Math.abs(gap.y) <= 0.75 && this.approach.feet(gap, 2.8)) {
			return ApostleMove.BARGE;
		}
		if (distance >= 4.5 && this.willing(ApostleMove.SPEAR_LUNGE, gap)) {
			if (exposed || distance > s.reach() + 2.0 && this.self.held() == WeaponStyle.THRUST) {
				return ApostleMove.SPEAR_LUNGE;
			}
		}
		if (exposed && distance >= 6.0 && this.willing(ApostleMove.LEAP_CLEAVE, gap)) {
			return ApostleMove.LEAP_CLEAVE;
		}
		return exposed && Math.abs(gap.y) <= 1.2 && this.approach.feet(gap, 0.5) ? this.inHand(distance) : null;
	}

	private static boolean safeOpening(final ApostleChoice.Situation s) {
		return !s.ready() && ApostleChoice.threat(s) < ApostleChoice.ALARM && s.action() != PlayerAction.ROLL;
	}

	/** Takes the time to get a different weapon out into account before starting its wind-up. */
	private boolean willing(final ApostleMove move, final Vec3 gap) {
		int delay = move.lock + (this.self.held() == move.style ? 0 : ApostleMove.SWAP.length);
		return this.approach.willing(move, gap, this.closing, delay);
	}

	/**
	 * Whether a move is let go before it is thrown: a feint at the end of its wind-up, or one that crosses ground when the other is no longer where it
	 * could find them ({@code gap} is from here to them now), or there is a wall or no floor on the way.
	 */
	boolean letsGo(final ApostleMove move, final int tick, final Vec3 gap, final Vec3 forward, final double leapTravel) {
		if (this.guile.drops(move, tick, this.self.level().getGameTime())) {
			this.letGo = true;
			this.stopped = false;
			this.thoughts.at(Thought.FEINTED, null);
			// the same wind-up may come again at once, and this time fall
			this.recent.remove(move);
			// and it was shown to be followed up: nothing short of that is answered meanwhile
			this.reactCooldown = 16;
			return true;
		}
		boolean crossing = ApostleApproach.crosses(move) && tick == move.lock;
		boolean barge = move == ApostleMove.BARGE && move == this.pressing && tick == move.impulses.getFirst().tick();
		if (!crossing && !barge) {
			return false;
		}
		boolean unsafe = move == this.pressing && (this.seen == null || !safeOpening(this.seen));
		boolean fails = barge ? gap.horizontalDistance() > 4.6 || Math.abs(gap.y) > 0.75 || !this.approach.feet(gap, 2.8)
			: !this.approach.crossing(move, gap, forward, leapTravel);
		this.letGo = this.self.eyes.blind() || unsafe || fails;
		// blind, or answering a hunter set to meet it, it is back in the stance at once; a reach that finds nobody costs its weight
		this.stopped = fails && !this.self.eyes.blind() && !unsafe;
		if (this.letGo) {
			this.thoughts.at(Thought.LET_GO, null);
		}
		if (crossing && this.letGo) {
			this.approach.refused(move);
		} else if (crossing) {
			this.approach.committed(move);
		}
		return this.letGo;
	}

	/** Whether a blow waited for while the arms were changed still fits where the other is now; one that does not is not begun. */
	boolean still(final ApostleMove move, final @Nullable ServerPlayer target) {
		if (target == null || !ApostleChoice.BLOWS.contains(move)) {
			return true;
		}
		Vec3 gap = target.position().subtract(this.self.position());
		if (ApostleApproach.crosses(move)) {
			boolean ready = !this.self.eyes.blind() && ApostleChoice.fit(move, gap.horizontalDistance()) > 0.0 && this.willing(move, gap);
			if (!ready) {
				this.approach.refused(move);
			}
			return ready;
		}
		boolean fits = ApostleChoice.fit(move, gap.multiply(1.0, 0.0, 1.0).length()) > 0.0 && Math.abs(gap.y) <= ApostleActs.HIGH;
		if (!fits) {
			this.pause = 2;
		}
		return fits;
	}

	/**
	 * Gone in under a weapon that is out: the quick blow that needs no change of arms and reaches from here, or null
	 * while there is still ground to cover. The blade's own cross, the short blades' dance, or the butt of whatever
	 * is in hand.
	 */
	private @Nullable ApostleMove inHand(final double distance) {
		WeaponStyle held = this.self.held();
		if (held == WeaponStyle.SLASH && distance <= 3.8) {
			return ApostleMove.CROSS_CUT;
		}
		if (held == WeaponStyle.FLURRY && distance <= 3.4) {
			return ApostleMove.DAGGER_DANCE;
		}
		return distance <= ApostleChoice.INSIDE ? ApostleMove.HILT_CHECK : null;
	}

	/** The move that carries out an answer, by where there is room to go; null for none. */
	private @Nullable ApostleMove defence(final ApostleChoice.Answer answer) {
		Vec3 forward = Vec3.directionFromRotation(0.0F, this.self.getYRot());
		Vec3 right = new Vec3(-forward.z, 0.0, forward.x);
		Vec3 back = forward.scale(-1.0);
		switch (answer) {
			case NONE -> {
				return null;
			}
			case GUARD -> {
				return ApostleMove.GUARD;
			}
			case OUT -> {
				if (this.feet.free(back, BACK_FAR)) {
					return ApostleMove.BACKSTEP;
				}
			}
			case STEP -> {
				int side = this.feet.side(right, right.scale(-1.0), STEP_FAR);
				if (side != 0) {
					return side > 0 ? ApostleMove.STEP_RIGHT : ApostleMove.STEP_LEFT;
				}
			}
			default -> {
			}
		}
		if (this.self.flesh.hurt().roll() <= 0.15) {
			// no legs to roll on: stand and take it on the guard
			return ApostleMove.GUARD;
		}
		// a roll goes to the side and a little back
		int side = this.feet.side(right.scale(0.85).add(back.scale(0.45)).normalize(), right.scale(-0.85).add(back.scale(0.45)).normalize(), ROLL_FAR);
		if (side != 0) {
			return side > 0 ? ApostleMove.ROLL_RIGHT : ApostleMove.ROLL_LEFT;
		}
		// no room either way: stand and take it on the guard
		return ApostleMove.GUARD;
	}

	/** A move begins: a blow is remembered and what the other does about it watched; a guard waits for its blow. */
	void began(final ApostleMove move, final long now) {
		this.letGo = false;
		if (move != this.pressing && move != ApostleMove.SWAP) {
			this.pressing = null;
		}
		this.self.eyes.began(move);
		this.guile.began(move);
		if (move == ApostleMove.GUARD) {
			this.guardedAt = now;
			this.guardMet = false;
		} else if (move == ApostleMove.ROLL_LEFT || move == ApostleMove.ROLL_RIGHT) {
			this.self.flesh.rolled(this.self, now);
		}
		if (!move.blow() || move == ApostleMove.IAI) {
			return;
		}
		this.landed = false;
		this.recent.add(move);
		if (this.recent.size() > RECENT) {
			this.recent.removeFirst();
		}
		if (this.studied != null && ApostleChoice.BLOWS.contains(move)) {
			int last = move.hits.isEmpty() ? ApostleChoice.first(move) : move.hits.getLast().tick();
			this.study.lesson(move.id, this.studied, this.self.position(), now, now + ApostleChoice.first(move), now + last + 2, now + move.length + 12);
		}
	}

	/** One cut of the blow in hand found the other, or did not. */
	void cut(final boolean found) {
		this.landed |= found;
	}

	/**
	 * A move is over: how long before the next, and the move that follows at once, if one does (out again, or the
	 * blade wiped). {@code slash} is whether the blade in hand is the one that gets wiped.
	 */
	@Nullable ApostleMove after(final ApostleMove finished, final boolean serious, final boolean slash) {
		RandomSource random = this.self.getRandom();
		this.pressing = null;
		if (this.letGo) {
			// not thrown: back in the stance, and what fits now is chosen at once
			this.letGo = false;
			if (this.stopped) {
				this.stopped = false;
				return ApostleMove.LET_GO;
			}
			this.pause = this.guile.justFeinted(this.self.level().getGameTime(), 2) ? 2 + random.nextInt(6) : 3;
			return null;
		}
		if (finished == ApostleMove.LET_GO) {
			// stopped and set again: what fits is chosen as soon as the feet are under them
			this.pause = 1 + random.nextInt(3);
			return null;
		}
		if (!finished.blow() || finished == ApostleMove.IAI) {
			// out of the way of a swing: back in while their arm is still out
			this.pause = this.opening > 0 ? 1 + random.nextInt(4) : 4 + random.nextInt(8);
			return null;
		}
		this.rate[finished.ordinal()] = this.rate[finished.ordinal()] * 0.7 + (this.landed ? 0.3 : 0.0);
		this.exchanges++;
		ApostleChoice.Situation s = this.seen;
		if (s == null) {
			this.pause = 14;
			return null;
		}
		ApostleChoice.After then = ApostleChoice.after(this.landed, this.study.model().punishes(finished.id), s, slash, random);
		int most = (serious ? 5 : 3) + (this.veteran ? ApostleVeteran.LONGER : 0);
		if (this.veteran && s.action() == PlayerAction.ROLL && this.exchanges < most) {
			this.pause = 0;
			return null;
		}
		if (then == ApostleChoice.After.ON && this.exchanges >= most) {
			// nobody keeps it up without a breath
			then = ApostleChoice.After.REST;
		}
		if (then != ApostleChoice.After.ON) {
			this.exchanges = 0;
		}
		this.thoughts.at(Thought.valueOf(then.name()), null);
		switch (then) {
			case ON -> this.pause = serious ? 1 + random.nextInt(3) : 2 + random.nextInt(5);
			case OUT -> {
				this.pause = this.breath(8 + random.nextInt(12));
				Vec3 back = Vec3.directionFromRotation(0.0F, this.self.getYRot()).scale(-1.0);
				return this.feet.free(back, BACK_FAR) ? ApostleMove.BACKSTEP : null;
			}
			case FLICK -> {
				this.pause = this.breath(6 + random.nextInt(10));
				return ApostleMove.FLICK;
			}
			case REST -> this.pause = serious ? 8 + random.nextInt(12) : 16 + random.nextInt(24);
		}
		this.pause = this.breath(this.pause);
		return null;
	}

	/** A chest that has been struck takes longer over each breath; how the fight goes, and no habit, settles the rest. */
	private int breath(final int ticks) {
		return (int) Math.round(ticks * this.self.flesh.hurt().breath() * (this.veteran ? ApostleVeteran.BREATH : 1.0)
			* ApostleGuile.breath(this.self.getHealth() / this.self.getMaxHealth(), this.theirs) * ApostleGuile.uneven(this.self.getRandom()));
	}
}
