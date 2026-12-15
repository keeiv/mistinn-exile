package life.shizune.mistinn.board;

import java.util.List;
import life.shizune.mistinn.board.Board.Side;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * What one of the board's pieces makes of the moment it is in. Four times a second it weighs what stands round it
 * and settles on one thing to do, in this order: get out when it is nearly done for, or a post has turned on it,
 * or it is outnumbered; go home to spend what it has earned when nothing presses; mend a friend, if mending is its
 * kind; fight a piece it can beat, and never under a post unless the blow would finish it; strike a post while
 * its own pawns stand under it; fell pawns, the one a blow would finish first; and otherwise go where its side
 * wants it. It strikes as often as its kind allows and no oftener, and what it knows it knows from where it stands.
 */
final class BoardMind {
	/** What it has settled on. */
	enum Plan {
		REST, HOME, BACK, MEND, FIGHT, POST, FARM, MARCH
	}

	/** How long it stands still to be taken home, and how long after a blow it cannot begin to. */
	private static final int HOMING = 80;
	private static final int SHAKEN = 60;
	/** Between two mendings, and how much of a friend one gives back. */
	private static final int MEND_REST = 50;
	private static final float MENDS = 0.14F;

	private static final BoardSlot.Buy[][] WANTS = {
		{BoardSlot.Buy.EDGE, BoardSlot.Buy.BODY, BoardSlot.Buy.EDGE, BoardSlot.Buy.COAT, BoardSlot.Buy.STRIDE},
		{BoardSlot.Buy.BODY, BoardSlot.Buy.COAT, BoardSlot.Buy.BODY, BoardSlot.Buy.COAT, BoardSlot.Buy.EDGE},
		{BoardSlot.Buy.EDGE, BoardSlot.Buy.EDGE, BoardSlot.Buy.STRIDE, BoardSlot.Buy.BODY, BoardSlot.Buy.EDGE},
		{BoardSlot.Buy.EDGE, BoardSlot.Buy.EDGE, BoardSlot.Buy.BODY, BoardSlot.Buy.STRIDE, BoardSlot.Buy.EDGE},
		{BoardSlot.Buy.BODY, BoardSlot.Buy.COAT, BoardSlot.Buy.STRIDE, BoardSlot.Buy.BODY, BoardSlot.Buy.COAT},
		{BoardSlot.Buy.STRIDE, BoardSlot.Buy.EDGE, BoardSlot.Buy.EDGE, BoardSlot.Buy.BODY, BoardSlot.Buy.STRIDE}};

	private final BoardPiece self;
	private final BoardSlot slot;
	private Plan plan = Plan.MARCH;
	private @Nullable LivingEntity foe;
	private @Nullable Vec3 goal;
	private List<Vec3> way = List.of();
	private int step;
	private int think;
	private int rest;
	private int mendRest;
	private int homing;
	private int shaken;
	private int still;
	private Vec3 was = Vec3.ZERO;
	/** For tests and for whoever watches: how many ticks it has stood with nothing settled to do. */
	int idle;

	BoardMind(final BoardPiece self, final BoardSlot slot) {
		this.self = self;
		this.slot = slot;
	}

	Plan plan() {
		return this.plan;
	}

	void hurt(final @Nullable Entity by) {
		this.shaken = SHAKEN;
		this.homing = 0;
		if (this.plan == Plan.FARM || this.plan == Plan.MARCH || this.plan == Plan.HOME) {
			this.think = 0;
		}
	}

	void tick(final ServerLevel level) {
		if (this.rest > 0) {
			this.rest--;
		}
		if (this.mendRest > 0) {
			this.mendRest--;
		}
		if (this.shaken > 0) {
			this.shaken--;
		}
		if (--this.think <= 0) {
			this.think = 5;
			this.decide();
			// what guards or mends is done whenever it is wanted, not only between blows
			// while mending, the one held is a friend, not a foe to aim at
			BoardSkill.auto(level, this.self, this.slot, this.plan != Plan.MEND && this.foe != null && this.foe.isAlive() ? this.foe : null);
		}
		this.act(level);
	}

	// ── Weighing ─────────────────────────────────────────────────

	private static boolean piece(final LivingEntity unit) {
		return unit instanceof BoardPiece || unit instanceof ServerPlayer;
	}

	private static float share(final LivingEntity unit) {
		return BoardSlot.life(unit) / BoardSlot.most(unit);
	}

	/** How much fight a handful of pieces has in it: what each has left, times how hard and how often it strikes. */
	private static double strength(final List<LivingEntity> pieces) {
		double strength = 0.0;
		for (LivingEntity unit : pieces) {
			if (unit instanceof BoardPiece piece) {
				strength += piece.getHealth() * piece.getAttributeValue(Attributes.ATTACK_DAMAGE) * 20.0 / piece.kind().rest;
			} else {
				// a hunter: taken for a strong piece of their place's growth, since who can say
				BoardSlot theirs = BoardPlay.slotOf(unit);
				strength += 60.0 * share(unit) * 6.5 * (1.0 + 0.1 * (theirs == null ? 0 : theirs.grown - 1));
			}
		}
		return strength;
	}

	private @Nullable BoardPost postNear(final Vec3 at, final Side side, final double range) {
		BoardPost best = null;
		double bestAway = range * range;
		for (BoardPost post : BoardPlay.POSTS) {
			if (post.side() == side && post.isAlive() && post.kind() != BoardPost.Kind.HEART && post.position().distanceToSqr(at) <= bestAway) {
				best = post;
				bestAway = post.position().distanceToSqr(at);
			}
		}
		return best;
	}

	private void settle(final Plan next, final @Nullable LivingEntity on, final @Nullable Vec3 to) {
		this.plan = next;
		this.foe = on;
		if (to != null) {
			this.go(to);
		}
		if (next != Plan.HOME) {
			this.homing = 0;
		}
	}

	private void decide() {
		Side me = this.slot.side;
		Side them = me.other();
		Vec3 at = this.self.position();
		float health = share(this.self);
		BoardSlot.Kind kind = this.slot.kind;
		List<LivingEntity> foes = BoardPlay.near(at, them, 14.0, BoardMind::piece);
		List<LivingEntity> friends = BoardPlay.near(at, me, 12.0, BoardMind::piece);
		double mine = strength(friends);
		double theirs = strength(foes);
		BoardPost post = this.postNear(at, them, BoardPost.REACH + 4.0);
		boolean under = post != null && post.distanceToSqr(this.self) <= (BoardPost.REACH + 0.5) * (BoardPost.REACH + 0.5);
		int pawnsUnder = post == null ? 0 : BoardPlay.pawnsNear(post, me, BoardPost.REACH);
		BlockPos heart = BoardGround.heart(me);
		boolean home = at.distanceToSqr(heart.getX() + 0.5, at.y, heart.getZ() + 0.5) <= (BoardGround.COURT - 2.0) * (BoardGround.COURT - 2.0);

		if (home) {
			this.spend();
			if (health < 0.92F && BoardPlay.near(at, them, 10.0, unit -> true).isEmpty()) {
				this.settle(Plan.REST, null, BoardRoutes.home(me));
				return;
			}
		}
		if (health < 0.3F || health < 0.45F && theirs > mine * 1.2) {
			this.settle(foes.isEmpty() && this.shaken == 0 && !under ? Plan.HOME : Plan.BACK, null, this.safe());
			return;
		}
		if (under && (post.aim() == this.self && (pawnsUnder == 0 || health < 0.55F) || pawnsUnder == 0 && !this.finishing(foes))) {
			this.settle(Plan.BACK, null, this.outOf(post));
			return;
		}
		if (foes.size() >= friends.size() + 2 || theirs > mine * 1.6 && !foes.isEmpty()) {
			this.settle(Plan.BACK, null, this.safe());
			return;
		}
		int price = this.price();
		if (!home && price > 0 && this.slot.salt >= price + (health < 0.7F ? 0 : 220) && foes.isEmpty() && this.slot.duty != BoardDirector.Duty.HEART
			&& this.slot.duty != BoardDirector.Duty.DEFEND) {
			this.settle(Plan.HOME, null, this.safe());
			return;
		}
		if (kind == BoardSlot.Kind.MENDER && this.mendRest <= 10) {
			LivingEntity worst = null;
			for (LivingEntity friend : friends) {
				if (friend != this.self && share(friend) < 0.65F && (worst == null || share(friend) < share(worst))) {
					worst = friend;
				}
			}
			if (worst != null) {
				this.settle(Plan.MEND, worst, null);
				return;
			}
		}
		// far from where it is wanted in a hurry: it goes, and fights only what gets in the way
		boolean called = (this.slot.duty == BoardDirector.Duty.HEART || this.slot.duty == BoardDirector.Duty.DEFEND) && at.distanceToSqr(this.wanted()) > 24.0 * 24.0;
		double sight = called ? kind.reach + 2.0 : kind.ranged() ? 16.0 : 10.0;
		LivingEntity mark = null;
		for (LivingEntity other : foes) {
			if (other.distanceToSqr(this.self) > sight * sight) {
				continue;
			}
			BoardPost theirPost = this.postNear(other.position(), them, BoardPost.REACH);
			boolean guarded = theirPost != null && BoardPlay.pawnsNear(theirPost, me, BoardPost.REACH) == 0;
			boolean finish = BoardSlot.life(other) <= this.self.getAttributeValue(Attributes.ATTACK_DAMAGE) * 3.0 && health > 0.6F;
			if (guarded && !finish) {
				continue;
			}
			if (mark == null || share(other) < share(mark) - 0.1F || Math.abs(share(other) - share(mark)) <= 0.1F && other.distanceToSqr(this.self) < mark.distanceToSqr(this.self)) {
				mark = other;
			}
		}
		if (mark != null && mine >= theirs * 0.75) {
			this.settle(Plan.FIGHT, mark, null);
			return;
		}
		if (called) {
			this.settle(Plan.MARCH, null, this.wanted());
			return;
		}
		if (post != null && BoardPlay.open(post) && pawnsUnder >= 2 && (foes.isEmpty() || mine >= theirs)) {
			this.settle(Plan.POST, post, null);
			return;
		}
		// a heart or a court's post with the road open and nobody to stop it
		for (BoardPost last : BoardPlay.POSTS) {
			if (last.side() == them && last.kind() == BoardPost.Kind.HEART && BoardPlay.open(last) && last.distanceToSqr(this.self) < 22.0 * 22.0
				&& this.postNear(last.position(), them, BoardPost.REACH + 6.0) == null) {
				this.settle(Plan.POST, last, null);
				return;
			}
		}
		LivingEntity pawn = null;
		double blow = this.self.getAttributeValue(Attributes.ATTACK_DAMAGE);
		for (LivingEntity other : BoardPlay.near(at, them, kind.ranged() ? 12.0 : 8.0, unit -> unit instanceof BoardPawn)) {
			BoardPost theirPost = this.postNear(other.position(), them, BoardPost.REACH - 1.0);
			if (theirPost != null && BoardPlay.pawnsNear(theirPost, me, BoardPost.REACH) == 0) {
				continue;
			}
			boolean last = BoardSlot.life(other) <= blow;
			if (pawn == null || last && pawn.getHealth() > blow || last == pawn.getHealth() <= blow && BoardSlot.life(other) < pawn.getHealth()) {
				pawn = other;
			}
		}
		if (pawn != null) {
			this.settle(Plan.FARM, pawn, null);
			return;
		}
		this.settle(Plan.MARCH, null, this.wanted());
	}

	/** Whether one of these could be finished by a few blows: reason enough to step under a post for a moment. */
	private boolean finishing(final List<LivingEntity> foes) {
		for (LivingEntity other : foes) {
			if (BoardSlot.life(other) <= this.self.getAttributeValue(Attributes.ATTACK_DAMAGE) * 3.0 && share(this.self) > 0.6F
				&& other.distanceToSqr(this.self) < 36.0) {
				return true;
			}
		}
		return false;
	}

	/** Where its side wants it. */
	private Vec3 wanted() {
		Side me = this.slot.side;
		int road = Math.clamp(this.slot.dutyRoad, 0, BoardGround.ROADS.size() - 1);
		BoardGround.Road way = BoardGround.ROADS.get(road);
		return switch (this.slot.duty) {
			case HEART -> Vec3.atBottomCenterOf(me.turn(0, BoardGround.FLOOR + 1, BoardGround.HEART_Z - 10));
			case WELL -> new Vec3((this.slot.dutyRoad == 0 ? -1 : 1) * BoardGround.WELL_X + 0.5 + me.z * 3.0, BoardGround.FLOOR + 1.0, 0.5);
			case DEFEND -> {
				BoardPost post = BoardPlay.outermost(me, road);
				yield post == null ? BoardRoutes.along(way, me, 0.06) : BoardRoutes.along(way, me, BoardRoutes.share(way, me, post.position()) - 0.02);
			}
			case HOLD, PUSH -> {
				// with its own wave, a few paces behind the foremost; never past the other side's standing post without one
				double front = BoardPlay.front(me, road);
				BoardPost theirs = BoardPlay.outermost(me.other(), road);
				double limit = theirs == null ? 0.97 : BoardRoutes.share(way, me, theirs.position()) - 0.075;
				boolean wave = !BoardPlay.near(BoardRoutes.along(way, me, front), me, 10.0, unit -> unit instanceof BoardPawn).isEmpty();
				double keeps = this.slot.kind.ranged() || this.slot.kind == BoardSlot.Kind.MENDER ? 0.035 : 0.015;
				yield BoardRoutes.along(way, me, wave ? Math.min(front - keeps, limit + 0.06) : Math.min(front, limit));
			}
		};
	}

	/** Somewhere to fall back to: its own nearest standing post on the road it is on, or the row it was pressed on. */
	private Vec3 safe() {
		Side me = this.slot.side;
		int road = BoardDirector.roadOf(this.self.position());
		if (road >= 0 && share(this.self) >= 0.3F) {
			BoardGround.Road way = BoardGround.ROADS.get(road);
			double here = BoardRoutes.share(way, me, this.self.position());
			for (BoardPost.Kind kind : new BoardPost.Kind[] {BoardPost.Kind.OUTER, BoardPost.Kind.INNER}) {
				double at = kind == BoardPost.Kind.OUTER ? BoardPosts.OUTER_AT : BoardPosts.INNER_AT;
				if (BoardPlay.stands(me, road, kind) && at < here - 0.03) {
					return BoardRoutes.along(way, me, at - 0.03);
				}
			}
		}
		return BoardRoutes.home(me);
	}

	/** A place just out of a post's reach, on its own side of it. */
	private Vec3 outOf(final BoardPost post) {
		if (post.road() < 0) {
			// a post of the court stands on no road: straight out from under it and towards home, never along whichever
			// road happens to be nearest, which near the gate runs on past the post's own foot
			Vec3 from = post.position();
			Vec3 away = this.self.position().subtract(from).multiply(1.0, 0.0, 1.0);
			Vec3 homeward = BoardRoutes.home(this.slot.side).subtract(from).multiply(1.0, 0.0, 1.0);
			Vec3 way = (away.lengthSqr() < 1.0E-4 ? Vec3.ZERO : away.normalize()).add(homeward.lengthSqr() < 1.0E-4 ? Vec3.ZERO : homeward.normalize());
			return way.lengthSqr() < 1.0E-4 ? this.safe() : from.add(way.normalize().scale(BoardPost.REACH + 3.0));
		}
		int road = post.road();
		BoardGround.Road way = BoardGround.ROADS.get(road);
		double at = BoardRoutes.share(way, this.slot.side, post.position());
		return BoardRoutes.along(way, this.slot.side, at - 0.09);
	}

	private BoardSlot.@Nullable Buy next() {
		BoardSlot.Buy[] wants = WANTS[this.slot.kind.ordinal()];
		int had = 0;
		for (int have : this.slot.bought) {
			had += have;
		}
		for (int i = 0; i < wants.length * BoardSlot.Buy.TIERS; i++) {
			BoardSlot.Buy want = wants[(had + i) % wants.length];
			if (this.slot.bought[want.ordinal()] < BoardSlot.Buy.TIERS) {
				return want;
			}
		}
		return null;
	}

	/** What the next thing it wants costs, or 0 when it has everything. */
	private int price() {
		BoardSlot.Buy want = this.next();
		return want == null ? 0 : BoardSlot.Buy.cost(this.slot.bought[want.ordinal()]);
	}

	private void spend() {
		boolean bought = false;
		for (BoardSlot.Buy want = this.next(); want != null && this.slot.buy(want); want = this.next()) {
			bought = true;
		}
		if (bought) {
			this.self.refit();
			this.self.playSound(SoundEvents.ARMOR_EQUIP_IRON.value(), 0.8F, 1.0F);
		}
	}

	// ── Doing ────────────────────────────────────────────────────

	private void go(final Vec3 to) {
		if (this.goal == null || this.goal.distanceToSqr(to) > 9.0 || this.way.isEmpty()) {
			this.goal = to;
			this.way = BoardRoutes.way(this.self.position(), to);
			this.step = 0;
		}
	}

	private void walk(final double pace) {
		if (this.goal == null || this.way.isEmpty()) {
			return;
		}
		Vec3 at = this.self.position();
		while (this.step < this.way.size() - 1 && at.distanceToSqr(this.way.get(this.step)) < 6.25) {
			this.step++;
		}
		Vec3 next = this.way.get(Math.min(this.step, this.way.size() - 1));
		if (this.step >= this.way.size() - 1 && at.distanceToSqr(next) < 2.25) {
			this.still = 0;
			return;
		}
		this.self.getMoveControl().setWantedPosition(next.x, next.y, next.z, pace);
		if (this.self.tickCount % 20 == 0) {
			if (at.distanceToSqr(this.was) < 0.25) {
				// held up on something: over it, and the way worked out again from here
				if (++this.still >= 2) {
					this.self.getJumpControl().jump();
					this.way = BoardRoutes.way(at, this.goal);
					this.step = 0;
				}
			} else {
				this.still = 0;
			}
			this.was = at;
		}
	}

	private void act(final ServerLevel level) {
		this.self.aiming(false);
		switch (this.plan) {
			case FIGHT, FARM, POST -> this.strike(level);
			case MEND -> this.mend(level);
			case HOME -> this.home(level);
			default -> {
				this.walk(this.plan == Plan.BACK ? 1.15 : 1.0);
				boolean arrived = this.goal != null && this.self.position().distanceToSqr(this.goal) < 9.0;
				this.idle = arrived && this.plan == Plan.MARCH ? this.idle + 1 : 0;
			}
		}
		if (this.plan != Plan.MARCH) {
			this.idle = 0;
		}
	}

	private void strike(final ServerLevel level) {
		LivingEntity target = this.foe;
		if (target == null || !target.isAlive()) {
			this.think = 0;
			return;
		}
		BoardSlot.Kind kind = this.slot.kind;
		double reach = kind.reach + target.getBbWidth() * 0.5;
		double away = this.self.distanceTo(target);
		this.self.getLookControl().setLookAt(target, 40.0F, 40.0F);
		if (away > reach) {
			Vec3 to = target.position();
			if (BoardRoutes.clear(this.self.position(), to)) {
				this.self.getMoveControl().setWantedPosition(to.x, to.y, to.z, 1.1);
			} else {
				this.go(to);
				this.walk(1.1);
			}
			return;
		}
		if (kind.ranged()) {
			this.self.aiming(this.rest <= 12);
			// something with a blade too near: back off while the next shot is made ready
			LivingEntity near = BoardPlay.nearest(this.self, this.slot.side.other(), 4.5, unit -> !(unit instanceof BoardPost));
			if (near != null && this.rest > 6) {
				Vec3 off = this.self.position().subtract(near.position()).normalize().scale(4.0).add(this.self.position());
				if (BoardGround.open((int) Math.floor(off.x), (int) Math.floor(off.z))) {
					this.self.getMoveControl().setWantedPosition(off.x, off.y, off.z, 1.1);
				}
			} else {
				this.self.getNavigation().stop();
			}
		}
		if (this.rest > 0) {
			return;
		}
		this.rest = kind.rest;
		this.self.swing(InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, true);
		if (kind.ranged()) {
			BoardPlay.bolt(level, this.self.getEyePosition(), target.getBoundingBox().getCenter(), this.slot.side);
			level.playSound(null, this.self.getX(), this.self.getY(), this.self.getZ(), kind == BoardSlot.Kind.GUN ? SoundEvents.FIREWORK_ROCKET_BLAST : SoundEvents.ARROW_SHOOT,
				SoundSource.HOSTILE, kind == BoardSlot.Kind.GUN ? 1.4F : 0.9F, kind == BoardSlot.Kind.GUN ? 0.6F : 1.0F);
		}
		target.hurtServer(level, this.self.damageSources().mobAttack(this.self), BoardSkill.blow(this.self, this.slot));
		BoardSkill.auto(level, this.self, this.slot, target);
		if (!target.isAlive()) {
			this.think = 0;
		}
	}

	private void mend(final ServerLevel level) {
		LivingEntity friend = this.foe;
		if (friend == null || !friend.isAlive() || share(friend) > 0.9F) {
			this.think = 0;
			return;
		}
		this.self.getLookControl().setLookAt(friend, 40.0F, 40.0F);
		if (this.self.distanceToSqr(friend) > 49.0) {
			this.go(friend.position());
			this.walk(1.1);
			return;
		}
		if (this.mendRest > 0) {
			return;
		}
		this.mendRest = MEND_REST;
		this.self.swing(InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, true);
		// a hunter's place is mended as a piece's is: what a blow takes on the board is taken from the place, not the body
		BoardSlot.mend(friend, MENDS);
		level.sendParticles(ParticleTypes.HAPPY_VILLAGER, friend.getX(), friend.getY() + 1.0, friend.getZ(), 8, 0.4, 0.6, 0.4, 0.0);
		level.playSound(null, friend.getX(), friend.getY(), friend.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.HOSTILE, 0.8F, 1.4F);
	}

	/** Stands still a while with nothing near, and is taken home; walks there if anything is near. */
	private void home(final ServerLevel level) {
		Side me = this.slot.side;
		if (this.shaken > 0 || !BoardPlay.near(this.self.position(), me.other(), 12.0, unit -> !(unit instanceof BoardPost)).isEmpty()) {
			this.homing = 0;
			this.go(this.safe());
			this.walk(1.15);
			return;
		}
		this.self.getNavigation().stop();
		if (this.homing++ % 5 == 0) {
			level.sendParticles(ParticleTypes.WHITE_ASH, this.self.getX(), this.self.getY() + 1.0, this.self.getZ(), 10, 0.4, 0.8, 0.4, 0.0);
		}
		if (this.homing >= HOMING) {
			this.homing = 0;
			BlockPos at = BoardGround.press(me, this.slot.index);
			this.self.teleportTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
			this.goal = null;
			this.way = List.of();
			this.think = 0;
		}
	}
}
