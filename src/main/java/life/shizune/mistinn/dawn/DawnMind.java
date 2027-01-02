package life.shizune.mistinn.dawn;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;
import life.shizune.mistinn.boss.PlayerAction;
import life.shizune.mistinn.boss.Response;
import life.shizune.mistinn.living.Channel;
import life.shizune.mistinn.path.ApostleMemory;
import life.shizune.mistinn.wits.Coming;
import life.shizune.mistinn.wits.Guess;
import life.shizune.mistinn.wits.Lie;
import life.shizune.mistinn.wits.Quarry;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * How it goes about a hunter. It sees them a little late, learns how each of them answers it and remembers that from one
 * meeting to the next, keeps to an intention for a while, and looks three moves on before it makes one. While it is still at
 * one thing it is already thinking of the next, from where the first is going to leave it, so that it goes from the one into
 * the other without a stop. No dice are thrown anywhere in it.
 */
final class DawnMind {
	/** How long it runs about them after a run of moves by how far the fight has gone, in ticks, and how many moves such a run has at most. */
	private static final int[] RESTS = {42, 36, 30, 24};
	private static final int[] RUNS = {2, 3, 4, 4};
	/** What a move has to be worth at first, how much less with every tick it has done nothing, and the least it ever comes to. */
	private static final double ASKS = 0.8;
	private static final double LESS = 0.026;
	private static final double LEAST = -0.5;
	/** What one has to be worth to be gone straight on to. */
	private static final double ON = 0.36;
	/** How long it fights on end before it draws breath, and for how long it does, in ticks. */
	private static final int WINDED = 620;
	private static final int BREATHES = 80;
	/** They have gone this far from where they were taken to be when it began to think, or it has come out this far from where it meant to: it thinks again. */
	private static final double MOVED = 2.8;
	private static final double ASTRAY = 2.0;
	private static final float ASTRAY_TURNED = 14.0F;
	/** How long before a move is over it begins to think what follows it, in seconds. */
	private static final float BEFORE = 0.45F;
	/** The least that has to be left of a windup for it to think better of it, how long into it it may begin to, and how long before it does so again. */
	private static final float LEAVES_OFF = 0.3F;
	private static final float SHOWN = 0.4F;
	private static final int HOLDS = 150;
	/** How long it takes at most to come round to them, and how far to its side they may be for it not to have to. */
	private static final int COMES_ROUND = 30;
	private static final double ASKEW = 17.0;
	private static final double ASKEW_FAR = 10.0;
	/** How near they may be for it to burst into light in front of them, and how long it waits to have the room. */
	private static final double ROOM = 7.0;
	private static final int WANTS_ROOM = 60;
	/** How far off it still minds a hunter. */
	static final double MINDS = 76.0;

	/** Somebody who is told what it has settled on as it does, and what it weighed that against. */
	interface Ear {
		void hears(DawnThought thought, DawnThought.Option chosen, DawnIntent intent);
	}

	private final Dawnmane dawn;
	private final DawnWill will;
	private final Lie lie;
	private final DawnRepertoire can;
	private final DawnPloys ploys;
	private final DawnSteps steps;
	private final Map<UUID, Quarry> known = new LinkedHashMap<>();
	private @Nullable Ear ear;
	/** How many moves it may make on end at the most, whatever it has the breath for. */
	private int lets = Integer.MAX_VALUE;

	private @Nullable Quarry foe;
	private DawnIntent intent = DawnIntent.STALK;
	private int kept;
	private @Nullable DawnThought thought;
	private int again;
	private int rest = 20;
	private int run;
	private int idle;
	private int fought;
	private int breath;
	private int turned;
	private int held;
	private int brims;
	/** What it is about now, how things stood as it was settled on, where it began and since when. */
	private DawnThought.@Nullable Option act;
	private @Nullable DawnSight began;
	private Vec3 from = Vec3.ZERO;
	private float faced;
	private int actTimes;
	private long actBegan;
	/** Whether the run of moves it belongs to is over with it. */
	private boolean settled;
	private boolean wary;

	DawnMind(final Dawnmane dawn, final DawnWill will, final Lie lie) {
		this.dawn = dawn;
		this.will = will;
		this.lie = lie;
		this.can = new DawnRepertoire(dawn);
		this.ploys = new DawnPloys(dawn);
		this.steps = new DawnSteps(dawn, lie);
		DawnKnows.BLOWS.learn();
	}

	/** Has somebody told what it settles on from now on. */
	void tells(final @Nullable Ear who) {
		this.ear = who;
	}

	DawnSteps steps() {
		return this.steps;
	}

	DawnIntent intent() {
		return this.intent;
	}

	/** Who it is minding, if anybody. */
	@Nullable Quarry foe() {
		return this.foe;
	}

	// ── What it hears of ───────────────────────────────────────────

	@Nullable Quarry of(final @Nullable Entity who) {
		return who == null ? null : this.known.get(who.getUUID());
	}

	/** Something of its has hurt one of them. */
	void harmed(final Entity victim) {
		Quarry hurt = this.of(victim);
		if (hurt != null) {
			hurt.struck(this.dawn.level().getGameTime());
		}
	}

	/** It has run into something it had not looked for. */
	void bumped() {
		this.wary = true;
	}

	/** It is to make no more than so many moves on end. */
	void lets(final int many) {
		this.lets = many;
	}

	/** All of those who are about. */
	Iterable<Quarry> all() {
		return this.known.values();
	}

	/** It is over between them, for this time, and the hunters had the better of it or not: what it came to believe of each is kept for the next. */
	void keeps(final boolean won) {
		for (Quarry each : this.known.values()) {
			if (each.model().answered() > 0 && !each.who.hasDisconnected()) {
				ApostleMemory.keepFoe(each.who, Dawnmane.KIND, each.model(), won);
			}
		}
		this.known.clear();
		this.foe = null;
	}

	/** It is to begin on them afresh. */
	void meets() {
		this.rest = 8;
		this.run = 0;
		this.idle = 0;
		this.fought = 0;
		this.act = null;
		this.thought = null;
		this.intent = DawnIntent.STALK;
		this.kept = 0;
	}

	// ── Each tick ──────────────────────────────────────────────────

	/** Takes in all of those who are about, and settles which it would mind; whether one of them has just gone down for good. */
	boolean watch(final ServerLevel level) {
		long now = level.getGameTime();
		boolean fell = this.known.values().stream().anyMatch(each -> each.who.isDeadOrDying());
		this.known.values().removeIf(each -> each.who.isRemoved() || !each.who.isAlive() || each.who.level() != level);
		Quarry best = null;
		double most = -Double.MAX_VALUE;
		for (ServerPlayer player : level.players()) {
			double far = player.position().distanceTo(this.dawn.position());
			if (!DawnBlows.hurts(player) || far > MINDS || !this.dawn.summons().minds(player)) {
				this.known.remove(player.getUUID());
				continue;
			}
			Quarry one = this.known.computeIfAbsent(player.getUUID(), id -> meets(player));
			one.watch(now, Quarry.nearest(this.dawn, player.position()), this.off(player));
			if (one.down()) {
				continue;
			}
			double wants = -far + (one == this.foe ? 7.0 : 0.0) + (one.does(PlayerAction.TREAT) ? 11.0 : 0.0) + (one.health() < 0.4F ? 5.0 : 0.0) + Math.min(8.0, one.dealt() * 0.08)
				+ (one == this.will.errand().marked() ? 200.0 : 0.0);
			if (wants > most) {
				most = wants;
				best = one;
			}
		}
		if (best == null || this.foe == null || this.foe.down() || !this.known.containsValue(this.foe) || this.dawn.doing() == DawnMove.NONE) {
			this.foe = best;
		}
		return fell;
	}

	/** Somebody comes for it: whatever it came to believe of them the last time, it has not forgotten. */
	private static Quarry meets(final ServerPlayer player) {
		Quarry one = new Quarry(player);
		ApostleMemory.recallFoe(player, Dawnmane.KIND, one.model());
		return one;
	}

	/** How high somebody is over the ground, or over whatever they are riding. */
	private double off(final ServerPlayer player) {
		if (player.onGround() || player.isInWater() || player.level().getFluidState(player.blockPosition()).is(FluidTags.WATER)) {
			return 0.0;
		}
		float top = this.lie.top(player.getX(), player.getZ(), player.getY());
		return Float.isNaN(top) || top > player.getY() + 0.5 ? 24.0 : player.getY() - top;
	}

	/** One tick of fighting whoever it is minding. */
	void tick(final ServerLevel level) {
		this.can.waits();
		this.concludes();
		if (this.foe == null || !this.foe.known() || !DawnKnows.BLOWS.ready()) {
			this.thought = null;
			return;
		}
		this.dawn.lookAt(this.foe.who);
		DawnMove doing = this.dawn.doing();
		boolean stands = doing == DawnMove.NONE;
		if (!stands && this.thinksBetter(level, doing)) {
			return;
		}
		boolean on = !stands && !this.settled && this.goesStraightOn(doing);
		if (!stands && !on) {
			this.idle = 0;
			this.thought = null;
			this.fought += doing.idle() ? 0 : 1;
			return;
		}
		this.fought++;
		DawnSight sight = stands ? DawnSight.of(this.dawn, this.foe, this.lie, level.getGameTime()) : this.ahead(level, doing);
		this.minds(sight);
		if (stands) {
			boolean ready = this.rest <= 0 && !this.winded() && !this.will.pack().out();
			if (this.thought == null || sight.near() > 8.0) {
				this.steps.goes(sight, this.intent, ready);
			} else {
				// it holds quite still for the moment it takes to make up its mind about somebody that near
				this.dawn.walks(0.0F, this.dawn.getYRot(), true);
			}
			if (this.steps.draws() || this.kindles(sight) || this.rests(sight)) {
				return;
			}
		}
		this.thinks(sight, doing, on);
	}

	/** Whether it may go straight on from what it is doing to something else: its blows have fallen, and it is not yet out of breath. */
	private boolean goesStraightOn(final DawnMove doing) {
		return !this.winded() && !this.will.pack().out() && (!this.dawn.embers().full() || this.will.errand().holdsBack())
			&& this.run < Math.min(this.lets, RUNS[this.will.stage()]) && !doing.idle() && !doing.suffered() && this.act != null
			&& this.act.move == doing && this.dawn.moment() >= DawnRepertoire.out(doing) - BEFORE && DawnRepertoire.out(doing) < doing.ticks() * 0.05F - 0.2F;
	}

	/** How things will stand by the time it is free to go on from this, from where it is going to be by then. */
	private DawnSight ahead(final ServerLevel level, final DawnMove doing) {
		float out = DawnRepertoire.out(doing);
		int soon = Math.max(0, Math.round((out - this.dawn.moment()) * 20.0F));
		if (soon == 0 || this.act == null) {
			return DawnSight.of(this.dawn, this.foe, this.lie, level.getGameTime());
		}
		double[] left = Coming.left(doing, this.act.stride, this.act.turn, out);
		Vec3 feet = DawnSight.world(this.from, this.faced, left[0], left[1]);
		return DawnSight.of(this.dawn, this.foe, this.lie, level.getGameTime(), new Vec3(feet.x, this.dawn.getY() - this.dawn.high(), feet.z), this.faced - (float) left[2], soon);
	}

	/** What it did last is over with: what came of it is remembered, and it goes about them again for a while. */
	private void concludes() {
		if (this.act == null || this.dawn.times() == this.actTimes) {
			return;
		}
		this.judges();
		this.act = null;
		this.run = 0;
		this.settled = false;
		this.idle = 0;
		this.rest = RESTS[this.will.stage()];
		if (this.fought >= WINDED) {
			this.fought = 0;
			this.breath = this.dawn.tickCount + BREATHES;
			this.rest = 0;
		}
	}

	private void judges() {
		if (this.act == null) {
			return;
		}
		if (this.act.move.when() != null) {
			this.can.came(this.act.move, this.known.values().stream().anyMatch(each -> each.struckSince(this.actBegan)));
		}
		if (this.foe != null) {
			this.ploys.judged(this.foe, this.dawn.tickCount);
		}
	}

	/** Settles what it is about. */
	private void minds(final DawnSight sight) {
		DawnIntent next = DawnIntent.next(this.intent, this.kept, new DawnIntent.Needs(sight, this.will.stage(), this.dawn.wounds().sore(), this.winded()));
		this.kept = next == this.intent ? this.kept + 1 : 0;
		this.intent = next;
	}

	/** With all of its light in it, it wants no more than the room to let it out; whether it has begun on that. */
	private boolean kindles(final DawnSight sight) {
		if (!this.dawn.embers().full() || this.will.pack().out() || this.will.errand().holdsBack()) {
			this.brims = 0;
			return false;
		}
		if (sight.near() < ROOM && ++this.brims < WANTS_ROOM) {
			return false;
		}
		this.brims = 0;
		this.thought = null;
		this.dawn.aimAt(sight.them().add(0.0, 1.0, 0.0));
		this.dawn.perform(DawnMove.IGNITE);
		this.rest = 10;
		return true;
	}

	/** Whether it does nothing yet but go about them and look. */
	private boolean rests(final DawnSight sight) {
		if (this.will.pack().out()) {
			// the last of them is itself: it is there as soon as they are done
			this.rest = 0;
			this.idle = 24;
			return true;
		}
		if (this.winded()) {
			// it is not to be come at for nothing while it breathes
			return sight.near() > 3.5 && sight.near() < 15.0 || this.breath - this.dawn.tickCount > BREATHES - 40;
		}
		Quarry one = sight.foe();
		boolean chance = one.does(PlayerAction.TREAT) || one.does(PlayerAction.SWING) && sight.near() > 3.5 && sight.near() < 7.0;
		// nor is somebody let be who has made themselves comfortable a long way off
		boolean far = one.draws() || sight.near() > 11.0 && one.model().preferredDistance() > 10.0;
		this.rest -= chance ? 5 : far ? 2 : 1;
		if (this.rest > 0) {
			return true;
		}
		if (this.turned < COMES_ROUND && sight.near() > 6.0 && Math.abs(sight.leads()) > (sight.near() > 15.0 ? ASKEW_FAR : ASKEW)) {
			// somebody far off at its side is worth nothing to it till it has them before it
			this.turned++;
			return true;
		}
		this.idle++;
		return false;
	}

	/** Whether it is getting its breath back. */
	private boolean winded() {
		return this.dawn.tickCount < this.breath;
	}

	/** Goes on making up its mind, and acts on it once it has and may. */
	private void thinks(final DawnSight sight, final DawnMove doing, final boolean on) {
		if (this.again > 0) {
			this.again--;
			return;
		}
		if (this.thought != null && this.stale(this.thought.sight(), sight)) {
			this.thought = null;
		}
		if (this.thought == null) {
			this.thought = this.about(sight, on ? this.meant(sight) : null, move -> !on || move != doing);
		}
		if (!this.thought.on() || on && this.dawn.moment() < DawnRepertoire.out(doing)) {
			return;
		}
		DawnThought done = this.thought;
		this.thought = null;
		DawnThought.Option best = done.best(on ? ON : Math.max(LEAST, ASKS - this.idle * LESS));
		if (best == null) {
			// nothing is worth it yet: a run of moves is over with this one, or it looks again in a moment
			this.settled |= on;
			this.again = 3;
			return;
		}
		this.begins(done, best);
	}

	/** Whether things are no longer as they were taken to be. */
	private boolean stale(final DawnSight was, final DawnSight now) {
		return was.them().subtract(now.them()).horizontalDistance() > MOVED || was.feet().subtract(now.feet()).horizontalDistance() > ASTRAY
			|| Math.abs(net.minecraft.util.Mth.wrapDegrees(was.yaw() - now.yaw())) > ASTRAY_TURNED;
	}

	private DawnThought about(final DawnSight sight, final @Nullable DawnMove meant, final Predicate<DawnMove> let) {
		return new DawnThought(this.dawn.tickCount, sight, this.intent, this.ploys, this.can, this.wary, meant, let);
	}

	/** What it had meant to go on with, if they did what they look to have done. */
	private @Nullable DawnMove meant(final DawnSight sight) {
		if (this.act == null || this.began == null || this.act.line.isEmpty()) {
			return null;
		}
		float over = DawnRepertoire.out(this.act.move);
		float[] when = this.act.move.when();
		Vec3 them = sight.them();
		return this.act.line.entrySet().stream().min(Comparator.comparingDouble((Map.Entry<Response, DawnThought.Option> each) -> {
			double[] at = new double[3];
			Guess.way(each.getKey(), this.began.stand(), when == null ? over : when[0], true).at(over, at);
			return this.began.world(at[0], at[2]).subtract(them).horizontalDistanceSqr();
		}).thenComparing(Map.Entry::getKey)).map(each -> each.getValue().move).orElse(null);
	}

	// ── What it does to be believed ────────────────────────────────

	/**
	 * With both paws still over them: if they have already thrown themselves clear of where those would fall, it does not let
	 * them fall. It does something else, where they have come to rest, and that is told by its own windup as anything is.
	 */
	private boolean thinksBetter(final ServerLevel level, final DawnMove doing) {
		boolean slow = doing == DawnMove.SMASH || doing == DawnMove.SICKLE_DOWN;
		if (!slow || this.act == null || this.began == null || this.act.move != doing || this.dawn.tickCount < this.held || !this.foe.does(PlayerAction.ROLL)) {
			return false;
		}
		float moment = this.dawn.moment();
		float falls = doing.when()[0];
		if (moment < SHOWN || falls - moment < LEAVES_OFF || !this.ploys.may(DawnPloys.Ploy.HOLDS, this.dawn.tickCount)) {
			return false;
		}
		Vec3 there = this.foe.at(level.getGameTime(), Math.round((falls - moment) * 20.0F));
		double[] at = DawnSight.local(this.from, this.faced, there);
		Coming blow = this.act.blow();
		if (blow == null || blow.harm(Guess.Going.run(new Guess.Stand(at[0], there.y - this.from.y, at[1], 0.0, 0.0, 0.0, 1.0, false), 0.0F, 0.0, 0.0, 0.0, 0.0), 0.3) > 0.0F) {
			return false;
		}
		DawnSight sight = DawnSight.of(this.dawn, this.foe, this.lie, level.getGameTime());
		DawnThought quick = this.about(sight, null, move -> move == DawnMove.BITE || move.side(true) == DawnMove.CLAW_LEFT || move.side(true) == DawnMove.PASS_LEFT);
		for (int i = 0; i < 4 && !quick.on(); i++) {
			// there is no time to be long about it
		}
		DawnThought.Option best = quick.best(0.2);
		if (best == null) {
			return false;
		}
		this.held = this.dawn.tickCount + HOLDS;
		best.ploy = DawnPloys.Ploy.HOLDS;
		this.begins(quick, best);
		return true;
	}

	/** Goes through with it. */
	private void begins(final DawnThought by, final DawnThought.Option option) {
		if (this.ear != null) {
			this.ear.hears(by, option, this.intent);
		}
		this.judges();
		DawnSight sight = by.sight();
		Quarry one = sight.foe();
		DawnMove move = option.move;
		Coming blow = option.blow();
		double gone = (option.stride - 1.0F) * move.clip().at(Channel.GO_AHEAD, move.clip().length);
		Vec3 at = (move.aimed() ? sight.world(option.x, option.z + gone) : sight.them()).add(0.0, one.at().y - sight.feet().y, 0.0);
		this.dawn.aimAt(at.add(0.0, 1.0, 0.0));
		this.dawn.perform(move);
		this.dawn.goes(option.stride, move.turned() ? (float) Math.toDegrees(option.turn) / DawnLight.ROUND : 1.0F);
		if (move == DawnMove.RETURN) {
			this.goesBack(option, one);
		}
		if (blow != null) {
			this.shows(one, move, blow);
			this.run++;
		}
		this.can.did(move);
		this.ploys.tries(option.ploy, this.dawn.level().getGameTime());
		this.act = option;
		this.began = sight;
		this.from = new Vec3(this.dawn.getX(), this.dawn.getY() - this.dawn.high(), this.dawn.getZ());
		this.faced = this.dawn.getYRot();
		this.actTimes = this.dawn.times();
		this.actBegan = this.dawn.level().getGameTime();
		this.settled = false;
		this.idle = 0;
		this.turned = 0;
	}

	/** Has the print it means to be in show itself; and one other, if they have come to go by that and not by where it looks. */
	private void goesBack(final DawnThought.Option option, final Quarry one) {
		int now = this.dawn.tickCount;
		DawnPrint other = null;
		if (option.print != null && this.can.times(DawnMove.RETURN) >= 2 && this.dawn.prints().count() >= 3 && this.ploys.may(DawnPloys.Ploy.DECOY, now)) {
			Vec3 them = one.at();
			Vec3 real = option.print.position().subtract(them).multiply(1.0, 0.0, 1.0).normalize();
			// the one that has them turn their back on where it is coming from
			other = this.dawn.prints().all().stream().filter(each -> each != option.print && each.state() == DawnPrint.State.LIES && DawnPrints.stands(each.position(), them))
				.min(Comparator.comparingDouble((DawnPrint each) -> each.position().subtract(them).multiply(1.0, 0.0, 1.0).normalize().dot(real)).thenComparingInt(Entity::getId)).orElse(null);
			if (other != null) {
				option.ploy = DawnPloys.Ploy.DECOY;
			}
		}
		this.dawn.prints().means(option.print, other);
		this.dawn.embers().spend(DawnRepertoire.RETURNS);
	}

	/** Goes by what they do about this from now on. */
	void shows(final Quarry one, final DawnMove move, final Coming blow) {
		long now = this.dawn.level().getGameTime();
		int strikes = Math.round(blow.first() * 20.0F);
		int open = Math.max(strikes, Math.round(blow.last() * 20.0F));
		float yaw = this.dawn.getYRot();
		double[] at = DawnSight.local(this.dawn.position(), yaw, one.at());
		double[] off = DawnSight.off(at[0], at[1]);
		Vec3 away = DawnSight.world(Vec3.ZERO, yaw, off[0], off[1]);
		one.study().lesson(move.family(), one.who.getUUID(), one.at(), away, off[2], now, now + strikes, now + open + 1, now + Math.min(move.ticks() + 12, open + 40));
	}
}
