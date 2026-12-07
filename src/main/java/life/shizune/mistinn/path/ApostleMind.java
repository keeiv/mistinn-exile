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
import net.minecraft.world.phys.AABB;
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
	/** Ticks a wall found on the way of a lunge is kept in mind. */
	private static final int WALL_KEPT = 80;

	private final RustApostle self;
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
	private double lastDistance = -1.0;
	private double closing;
	/** Ticks left of the moment their arm is out for nothing. */
	private int opening;
	private int pause = 20;
	private int reactCooldown;
	private boolean guardedLast;
	private int strafeSide = 1;
	private int strafeTicks;
	/** Ticks left of a step in to the edge of their reach, to draw the swing that falls short. */
	private int bait;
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
	/** Ticks left of going in on foot under a weapon that is out. */
	private int inside;
	/** Ticks left of knowing there is a wall on the way: the lunge is not begun again for nothing. */
	private int walled;

	ApostleMind(final RustApostle self) {
		this.self = self;
		Arrays.fill(this.rate, 0.5);
	}

	/** How fiercely they fight: how late they see, and so how sharply they read. */
	void temper(final Ferocity fierce) {
		this.tempered = true;
		this.sight = fierce.sight();
		this.sharp = Math.clamp(1.0 - this.sight / 10.0, 0.2, 0.95);
		this.study.sight(this.sight);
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
		if (!this.tempered) {
			this.temper(Ferocity.of(level));
		}
		if (!target.getUUID().equals(this.studied)) {
			// someone else: nothing learned of the last one is true of this one
			this.study = new Study();
			this.study.sight(this.sight + this.late);
			this.studied = target.getUUID();
			this.swingSeen = -1;
			this.beat = 0.0;
			this.lastDistance = -1.0;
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
		this.walled = Math.max(0, this.walled - 1);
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
		// their reach is measured to the body's side, the distance to its middle
		double reach = o.reach() + this.self.getBbWidth() / 2.0;
		if (this.study.fresh()) {
			Observation last = this.study.before();
			if (this.lastDistance >= 0.0 && last != null && o.time() > last.time()) {
				this.closing = (this.lastDistance - distance) / (o.time() - last.time());
			}
			this.lastDistance = distance;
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
		this.seen = new ApostleChoice.Situation(distance, reach, facing, o.action(), o.stamina(), this.sinceSwing, cooldown, this.closing,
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
			ApostleMove groped = this.self.eyes.grope(this.self.flesh.hurt());
			// nothing is cut that cannot stand, seen or not
			return groped != null && groped.blow() && Floored.is(target) ? null : groped;
		}
		if (s == null) {
			// nothing seen of them yet: walk up
			this.self.getNavigation().moveTo(target, 1.0);
			return null;
		}
		// going in under an arm that is out, their own closing is not the other's: nothing is answered until that arm is ready
		if (this.reactCooldown == 0 && (this.inside == 0 || s.ready())) {
			// the same answer twice running is one they can count on: a guard just made is worth less now
			ApostleMove away = this.defence(ApostleChoice.answer(s, this.guardWorth * (this.guardedLast ? 0.4 : 1.0), target.isUsingItem(), this.self.flesh.hurt(), random));
			if (away != null) {
				this.guardedLast = away == ApostleMove.GUARD;
				this.reactCooldown = serious ? 16 : 24;
				return away;
			}
		}
		ApostleMove tend = this.self.medic.next(target, s);
		if (tend != null) {
			return tend;
		}
		if (Floored.is(target)) {
			// on their back: nothing is cut that cannot stand
			this.footwork(target, s);
			return null;
		}
		double rise = target.getY() - this.self.getY();
		if (Math.abs(rise) > ApostleActs.HIGH) {
			// above or below where any blow of theirs goes: nothing is cut at the air. One below is leapt down on; else the way round is walked
			if (this.pause > 0) {
				this.pause--;
			} else if (this.self.onGround() && this.self.flesh.hurt().allows(ApostleMove.LEAP_CLEAVE) && ApostleChoice.fit(ApostleMove.LEAP_CLEAVE, s.distance()) > 0.0
				&& ApostleChoice.reaches(ApostleMove.LEAP_CLEAVE, s.distance(), rise)) {
				return ApostleMove.LEAP_CLEAVE;
			}
			this.self.getNavigation().moveTo(target, 1.2);
			return null;
		}
		ApostleMove caught = this.self.bind.next(target);
		if (caught != null) {
			return caught;
		}
		if (this.self.eyes.throwsNow(s)) {
			return ApostleMove.FLASH;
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
				return quick;
			}
			this.self.getNavigation().moveTo(target, WALKS_IN);
			this.pause = 0;
			return null;
		}
		// their arm out for nothing, their eyes gone to the flash, a wound being tended, no breath left to roll with: no waiting
		boolean chance = this.opening > 0 || this.self.eyes.struck() || s.action() == PlayerAction.TREAT || s.stamina() < ApostleChoice.WINDED && s.action() != PlayerAction.ROLL;
		if (this.pause > 0 && !chance) {
			this.pause--;
			this.footwork(target, s);
			return null;
		}
		ApostleMove blow = ApostleChoice.blow(s, move -> this.study.model().responses(move.id, s.distance()), move -> this.rate[move.ordinal()],
			this.recent, this.self.onGround(), this.self.flesh.hurt(), random);
		if (blow == null || blow == ApostleMove.SPEAR_LUNGE && this.walled > 0) {
			// nothing fits, or the one that does was let go at a wall a moment ago: the feet, not the same wind-up again
			this.footwork(target, s);
			return null;
		}
		this.opening = 0;
		return blow;
	}

	/**
	 * Whether a move that crosses ground is let go as it was about to be thrown: the other is no longer where it
	 * could find them ({@code gap} is from here to them now), or there is a wall or no floor on the way.
	 */
	boolean letsGo(final ApostleMove move, final Vec3 gap, final Vec3 forward) {
		if (move != ApostleMove.SPEAR_LUNGE && move != ApostleMove.LEAP_CLEAVE) {
			return false;
		}
		double flat = gap.multiply(1.0, 0.0, 1.0).length();
		double goes = Math.max(0.5, Math.min(flat, ApostleChoice.LUNGE_FAR) - 2.0);
		boolean shut = move == ApostleMove.SPEAR_LUNGE && !this.clear(forward, goes);
		if (shut) {
			this.walled = WALL_KEPT;
		}
		this.letGo = shut || !ApostleChoice.reaches(move, flat, gap.y);
		return this.letGo;
	}

	/** Whether a blow waited for while the arms were changed still fits where the other is now; one that does not is not begun. */
	boolean still(final ApostleMove move, final @Nullable ServerPlayer target) {
		if (target == null || !ApostleChoice.BLOWS.contains(move)) {
			return true;
		}
		Vec3 gap = target.position().subtract(this.self.position());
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
				if (this.free(back, BACK_FAR)) {
					return ApostleMove.BACKSTEP;
				}
			}
			case STEP -> {
				int side = this.side(right, right.scale(-1.0), STEP_FAR);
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
		int side = this.side(right.scale(0.85).add(back.scale(0.45)).normalize(), right.scale(-0.85).add(back.scale(0.45)).normalize(), ROLL_FAR);
		if (side != 0) {
			return side > 0 ? ApostleMove.ROLL_RIGHT : ApostleMove.ROLL_LEFT;
		}
		// no room either way: stand and take it on the guard
		return ApostleMove.GUARD;
	}

	/** Which side to go to, 1 for the right and -1 for the left, the way they are circling first; 0 when neither has room. */
	private int side(final Vec3 toRight, final Vec3 toLeft, final double far) {
		int first = this.self.getRandom().nextFloat() < 0.65F ? this.strafeSide : -this.strafeSide;
		for (int side : new int[] {first, -first}) {
			if (this.free(side > 0 ? toRight : toLeft, far)) {
				return side;
			}
		}
		return 0;
	}

	/** Whether the whole of the way is open, {@code far} that way: nothing standing anywhere along it, and a floor at the end of it. */
	private boolean clear(final Vec3 way, final double far) {
		AABB body = this.self.getBoundingBox().deflate(0.05);
		for (double gone = 0.5; gone < far; gone += 0.5) {
			if (!this.self.level().noCollision(this.self, body.move(way.scale(gone)))) {
				return false;
			}
		}
		return this.free(way, far);
	}

	/** Whether there is room to go {@code far} that way: nothing in the way there or half way, and a floor at the end of it. */
	private boolean free(final Vec3 way, final double far) {
		AABB body = this.self.getBoundingBox();
		AABB there = body.move(way.scale(far));
		return this.self.level().noCollision(this.self, body.move(way.scale(far / 2.0)).deflate(0.05)) && this.self.level().noCollision(this.self, there.deflate(0.05))
			&& !this.self.level().noCollision(this.self, there.move(0.0, -1.2, 0.0));
	}

	/** Between moves: in the stance, circling just past the other's reach, never standing still and never into a wall. */
	private void footwork(final ServerPlayer target, final ApostleChoice.Situation s) {
		double distance = this.self.distanceTo(target);
		if (distance > 9.0) {
			this.self.getNavigation().moveTo(target, 1.25);
			return;
		}
		this.self.getNavigation().stop();
		RandomSource random = this.self.getRandom();
		Vec3 forward = Vec3.directionFromRotation(0.0F, this.self.getYRot());
		Vec3 right = new Vec3(-forward.z, 0.0, forward.x);
		if (--this.strafeTicks <= 0) {
			this.strafeTicks = 25 + random.nextInt(40);
			this.strafeSide = random.nextBoolean() ? 1 : -1;
		}
		if (!this.free(right.scale(this.strafeSide), 1.0)) {
			this.strafeSide = -this.strafeSide;
		}
		if (this.bait > 0) {
			this.bait--;
		} else if (this.pause > 8 && !s.ready() && random.nextInt(160) == 0) {
			this.bait = 14;
		}
		double keep = this.bait > 0 ? s.reach() + 0.1 : ApostleChoice.keep(s);
		float advance = (float) Math.clamp((distance - keep) * 0.5, -0.6, 0.6);
		this.self.getMoveControl().strafe(advance, 0.42F * this.strafeSide);
	}

	/** A move begins: a blow is remembered and what the other does about it watched; a guard waits for its blow. */
	void began(final ApostleMove move, final long now) {
		this.letGo = false;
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
		if (this.letGo) {
			// not thrown: back in the stance, and what fits now is chosen at once
			this.letGo = false;
			this.pause = 3;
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
		if (then == ApostleChoice.After.ON && this.exchanges >= (serious ? 5 : 3)) {
			// nobody keeps it up without a breath
			then = ApostleChoice.After.REST;
		}
		if (then != ApostleChoice.After.ON) {
			this.exchanges = 0;
		}
		switch (then) {
			case ON -> this.pause = serious ? 1 + random.nextInt(3) : 2 + random.nextInt(5);
			case OUT -> {
				this.pause = this.breath(8 + random.nextInt(12));
				Vec3 back = Vec3.directionFromRotation(0.0F, this.self.getYRot()).scale(-1.0);
				return this.free(back, BACK_FAR) ? ApostleMove.BACKSTEP : null;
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

	/** A chest that has been struck takes longer over each breath. */
	private int breath(final int ticks) {
		return (int) Math.round(ticks * this.self.flesh.hurt().breath());
	}
}
