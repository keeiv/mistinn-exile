package life.shizune.mistinn.rouge;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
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
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * How it goes about a hunter. It sees them a little late, learns what each of them does at the look of a thing and remembers
 * that from one meeting to the next. Most of what it begins on could still become something else, up to the moment its flower
 * lights; and which of the two it is to be is settled by what they have done by then. After that it changes nothing any more.
 * No dice are thrown anywhere in it.
 */
final class RougeMind {
	/** How long it goes to and fro before them after a run of moves by how far the fight has gone, in ticks, and how many moves such a run has at most. */
	private static final int[] RESTS = {42, 36, 30, 24};
	private static final int[] RUNS = {1, 2, 3, 3};
	private static final int RESTS_OPEN = 8;
	/** What a move has to be worth at first, how much less with every tick it has done nothing, and the least it ever comes to. */
	private static final double ASKS = 0.8;
	private static final double LESS = 0.026;
	private static final double LEAST = -0.5;
	/** What one has to be worth to be gone straight on to. */
	private static final double ON = 0.36;
	/** How long it fights on end before it draws breath, and for how long it does, in ticks. */
	private static final int WINDED = 640;
	private static final int BREATHES = 80;
	/** They have gone this far from where they were taken to be when it began to think, or it has come out this far from where it meant to: it thinks again. */
	private static final double MOVED = 2.8;
	private static final double ASTRAY = 2.0;
	private static final float BEFORE = 0.45F;
	/** How far about somebody it comes up again out of its petals, where there is room for that, and how far over or under them at the most. */
	private static final double[] ABOUT = {12.5, 16.5, 9.5};
	private static final double LEVEL = 6.0;
	/** How soon it sets its flowers again for somebody it cannot come to, in ticks. */
	private static final int AGAIN_UP = 120;
	/** How far off it still minds a hunter. */
	static final double MINDS = 72.0;
	private static final double ALSO = 34.0;

	/** Somebody who is told what it has settled on as it does. */
	interface Ear {
		void hears(RougeSight sight, RougeThought.Option chosen, boolean turned, RougeIntent intent);
	}

	private final Rougeveil rouge;
	private final RougeWill will;
	private final Lie lie;
	private final RougeRepertoire can;
	private final RougeSteps steps;
	private final RougeFork fork;
	private final Map<UUID, Quarry> known = new LinkedHashMap<>();
	private @Nullable Ear ear;
	/** How many moves it may make on end at the most, and how many it has begun on. */
	private int lets = Integer.MAX_VALUE;
	private int acts;
	private @Nullable Quarry foe;
	private RougeIntent intent = RougeIntent.COURTS;
	private int kept;
	private @Nullable RougeThought thought;
	private int again;
	private int rest = 20;
	private int run;
	private int idle;
	private int fought;
	private int breath;
	/** What it is about now, how things stood as it was settled on, where it began and since when. */
	private RougeThought.@Nullable Option act;
	private @Nullable RougeSight began;
	private Vec3 from = Vec3.ZERO;
	private float faced;
	private int actTimes;
	private long actBegan;
	private boolean settled;
	/** Whether it is past the fork of what it is about, what it is going over to, and whether what it is about now is what it went over to. */
	private boolean forked;
	private RougeFork.@Nullable Turned over;
	private boolean turned;

	RougeMind(final Rougeveil rouge, final RougeWill will, final Lie lie) {
		this.rouge = rouge;
		this.will = will;
		this.lie = lie;
		this.can = new RougeRepertoire(rouge);
		this.steps = new RougeSteps(rouge, lie);
		this.fork = new RougeFork(rouge, will, lie);
		RougeKnows.BLOWS.learn();
	}

	void tells(final @Nullable Ear who) {
		this.ear = who;
	}

	/** It is to make no more than so many moves on end. */
	void lets(final int many) {
		this.lets = many;
	}

	/** How many moves it has begun on that were meant for somebody. */
	int acts() {
		return this.acts;
	}

	/** All of those who are about. */
	Iterable<Quarry> all() {
		return this.known.values();
	}

	RougeRepertoire can() {
		return this.can;
	}

	RougeFork fork() {
		return this.fork;
	}

	RougeSteps steps() {
		return this.steps;
	}

	RougeIntent intent() {
		return this.intent;
	}

	@Nullable Quarry foe() {
		return this.foe;
	}

	@Nullable Quarry of(final @Nullable Entity who) {
		return who == null ? null : this.known.get(who.getUUID());
	}

	/** Whether what it is doing now is what it went over to, for somebody who had gone by the other. */
	boolean turned() {
		return this.turned;
	}

	/** Whether its flower is lit: what it is doing is what it will do. */
	boolean meant(final RougeMove doing, final float moment) {
		return doing.strikes() && (doing.fork() <= 0.0F || this.turned || this.forked) || doing == RougeMove.SCATTER && moment > 0.7F || doing == RougeMove.NINE;
	}

	/** Something of its has hurt one of them. */
	void harmed(final Entity victim) {
		Quarry hurt = this.of(victim);
		if (hurt != null) {
			hurt.struck(this.rouge.level().getGameTime());
		}
	}

	/** It is over between them, for this time, and the hunters had the better of it or not: what it came to believe of each is kept for the next. */
	void keeps(final boolean won) {
		for (Quarry each : this.known.values()) {
			if (each.model().answered() > 0 && !each.who.hasDisconnected()) {
				ApostleMemory.keepFoe(each.who, Rougeveil.KIND, each.model(), won);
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
		this.over = null;
		this.turned = false;
		this.intent = RougeIntent.COURTS;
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
			double far = player.position().distanceTo(this.rouge.position());
			if (!RougeBlows.hurts(player) || far > MINDS || !this.rouge.summons().minds(player)) {
				this.known.remove(player.getUUID());
				continue;
			}
			Quarry one = this.known.computeIfAbsent(player.getUUID(), id -> meets(player));
			one.watch(now, Quarry.nearest(this.rouge, player.position()), this.off(player));
			if (one.down()) {
				continue;
			}
			double wants = -far + (one == this.foe ? 7.0 : 0.0) + (one.does(PlayerAction.TREAT) ? 11.0 : 0.0) + (one.health() < 0.4F ? 4.0 : 0.0) + Math.min(8.0, one.dealt() * 0.08)
				+ (one == this.will.errand().marked() ? 200.0 : 0.0);
			if (wants > most) {
				most = wants;
				best = one;
			}
		}
		if (best == null || this.foe == null || this.foe.down() || !this.known.containsValue(this.foe) || this.rouge.doing() == RougeMove.NONE) {
			this.foe = best;
		}
		return fell;
	}

	private static Quarry meets(final ServerPlayer player) {
		Quarry one = new Quarry(player);
		ApostleMemory.recallFoe(player, Rougeveil.KIND, one.model());
		return one;
	}

	/** Everybody else who is near enough for it to come to them as well. */
	List<Quarry> others() {
		if (this.known.size() < 2) {
			return List.of();
		}
		return this.known.values().stream().filter(each -> each != this.foe && each.known() && !each.down() && each.at().distanceTo(this.rouge.position()) < ALSO).toList();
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
		if (this.foe == null || !this.foe.known() || !RougeKnows.BLOWS.ready()) {
			this.thought = null;
			return;
		}
		this.rouge.lookAt(this.over == null ? this.foe.who : this.over.sight().foe().who);
		RougeMove doing = this.rouge.doing();
		if (this.turns(level, doing)) {
			return;
		}
		boolean stands = doing == RougeMove.NONE;
		boolean on = !stands && !this.settled && this.goesStraightOn(doing);
		if (!stands && !on) {
			this.idle = 0;
			this.thought = null;
			this.fought += doing.idle() ? 0 : 1;
			return;
		}
		this.fought++;
		RougeSight sight = stands ? RougeSight.of(this.rouge, this.foe, this.lie, level.getGameTime(), this.steps.barred()) : this.ahead(level, doing);
		this.minds(sight);
		if (stands) {
			if (this.thought == null || sight.near() > 8.0) {
				this.steps.goes(sight, this.intent.keeps(), this.rest <= 0 && !this.winded());
			} else {
				// it holds quite still for the moment it takes to make up its mind about somebody that near
				this.rouge.walks(0.0F, this.rouge.getYRot(), true);
			}
			if (this.will.opens(sight) || this.rests(sight)) {
				return;
			}
		}
		this.thinks(sight, doing, on);
	}

	private boolean goesStraightOn(final RougeMove doing) {
		int most = Math.min(this.lets, RUNS[this.will.stage()] + (this.rouge.open() ? 1 : 0));
		return !this.winded() && this.run < most && !doing.idle() && !doing.suffered() && this.act != null && this.act.move == doing
			&& !this.will.tails().closes() && this.rouge.moment() >= RougeRepertoire.out(doing) - BEFORE && RougeRepertoire.out(doing) < doing.ticks() * 0.05F - 0.2F;
	}

	/** How things will stand by the time it is free to go on from this, from where it is going to be by then. */
	private RougeSight ahead(final ServerLevel level, final RougeMove doing) {
		float out = RougeRepertoire.out(doing);
		int soon = Math.max(0, Math.round((out - this.rouge.moment()) * 20.0F));
		if (soon == 0 || this.act == null || doing == RougeMove.VEIL) {
			return RougeSight.of(this.rouge, this.foe, this.lie, level.getGameTime(), this.steps.barred());
		}
		double[] left = Coming.left(doing, this.act.stride, 0.0, out);
		Vec3 feet = RougeSight.world(this.from, this.faced, left[0], left[1]);
		return RougeSight.of(this.foe, this.lie, level.getGameTime(), new Vec3(feet.x, this.rouge.getY() - this.rouge.high(), feet.z), this.faced - (float) left[2], soon, false);
	}

	/** What it did last is over with: what came of it is remembered, and it goes to and fro before them again for a while. */
	private void concludes() {
		if (this.act == null || this.rouge.times() == this.actTimes) {
			return;
		}
		this.judges();
		this.act = null;
		this.over = null;
		this.turned = false;
		this.run = 0;
		this.settled = false;
		this.idle = 0;
		this.rest = this.rouge.open() ? RESTS_OPEN : RESTS[this.will.stage()];
		if (this.fought >= WINDED) {
			this.fought = 0;
			this.breath = this.rouge.tickCount + BREATHES;
			this.rest = 0;
		}
	}

	private void judges() {
		if (this.act != null && this.act.move.when() != null) {
			this.can.came(this.act.move, this.known.values().stream().anyMatch(each -> each.struckSince(this.actBegan)));
		}
	}

	private void minds(final RougeSight sight) {
		RougeIntent next = RougeIntent.next(this.intent, this.kept, new RougeIntent.Needs(sight, sight.foe().model().rollsOnTheTell(), this.rouge.wounds().sore(), this.winded()));
		this.kept = next == this.intent ? this.kept + 1 : 0;
		this.intent = next;
	}

	/** Whether it does nothing yet but go to and fro before them and look. */
	private boolean rests(final RougeSight sight) {
		if (this.winded()) {
			return sight.near() > 3.5 && sight.near() < 15.0 || this.breath - this.rouge.tickCount > BREATHES - 40;
		}
		Quarry one = sight.foe();
		boolean chance = one.does(PlayerAction.TREAT) || one.does(PlayerAction.SWING) && sight.near() > 3.5 && sight.near() < 7.0;
		boolean far = one.draws() || sight.near() > 11.0 && one.model().preferredDistance() > 10.0;
		this.rest -= chance ? 5 : far ? 2 : 1;
		if (this.rest > 0) {
			return true;
		}
		this.idle++;
		return false;
	}

	private boolean winded() {
		return this.rouge.tickCount < this.breath;
	}

	/** Goes on making up its mind, and acts on it once it has and may. */
	private void thinks(final RougeSight sight, final RougeMove doing, final boolean on) {
		if (this.again > 0) {
			this.again--;
			return;
		}
		if (this.thought != null && this.stale(this.thought.sight(), sight)) {
			this.thought = null;
		}
		if (this.thought == null) {
			this.thought = new RougeThought(sight, this, move -> !(on || this.will.errand().holdsBack()) || move != doing && move != RougeMove.SONG);
		}
		if (!this.thought.on() || on && this.rouge.moment() < RougeRepertoire.out(doing)) {
			return;
		}
		RougeThought done = this.thought;
		this.thought = null;
		RougeThought.Option best = done.best(on ? ON : Math.max(LEAST, ASKS - this.idle * LESS));
		if (best == null) {
			this.settled |= on;
			this.again = 3;
			return;
		}
		this.begins(done.sight(), best);
	}

	private boolean stale(final RougeSight was, final RougeSight now) {
		return was.them().subtract(now.them()).horizontalDistance() > MOVED || was.feet().subtract(now.feet()).horizontalDistance() > ASTRAY
			|| Math.abs(Mth.wrapDegrees(was.yaw() - now.yaw())) > 14.0F;
	}

	// ── The fork ───────────────────────────────────────────────────

	/** Settles at the fork whether it goes on with what it began; whether it is taken up with that. */
	private boolean turns(final ServerLevel level, final RougeMove doing) {
		if (this.act == null) {
			return false;
		}
		if (doing == RougeMove.BALK && this.over != null) {
			if (this.rouge.moment() >= RougeThought.BALKS) {
				this.goesOver(level);
			} else {
				this.rouge.comesRound(this.over.sight().yaw());
			}
			return true;
		}
		if (this.forked || this.turned || doing != this.act.move || doing.fork() <= 0.0F || this.rouge.moment() < doing.fork()) {
			return false;
		}
		this.forked = true;
		RougeFork.Turned other = this.fork.better(level, doing, this.others());
		if (other == null && doing == RougeMove.SHAM) {
			this.rouge.perform(RougeMove.NONE);
			return true;
		}
		if (other == null) {
			// it is this, and its flower says so
			this.will.rings();
			return false;
		}
		this.over = other;
		if (this.rouge.open()) {
			this.goesOver(level);
		} else {
			this.rouge.perform(RougeMove.BALK);
			this.actTimes = this.rouge.times();
		}
		return true;
	}

	/** And now it is something else. */
	private void goesOver(final ServerLevel level) {
		RougeFork.Turned now = this.fork.now(level, this.over);
		this.over = null;
		if (now == null) {
			// they are not where that would be any good after all: it lets it go
			this.rouge.perform(RougeMove.NONE);
			return;
		}
		this.turned = true;
		this.foe = now.sight().foe();
		this.goes(now.sight(), new RougeThought.Option(now.move(), now.aim()[0], now.aim()[1], now.stride(), null));
	}

	/** It has been struck while it was making them believe something; whether that was it. */
	boolean caught() {
		RougeMove doing = this.rouge.doing();
		return doing == RougeMove.BALK || this.turned && this.act != null && doing == this.act.move && this.rouge.moment() < 0.3F;
	}

	// ── What it does about it ──────────────────────────────────────

	/** How much more it is worth to it to have struck somebody who went by what they were shown than to have struck them. */
	double deceives() {
		return this.intent == RougeIntent.TEMPTS || this.intent == RougeIntent.COURTS ? 2.2 : 0.8;
	}

	double favours(final RougeMove move, final RougeSight sight) {
		return this.intent.favours(move);
	}

	/** What doing this is worth, for one that strikes nobody with its body. */
	double of(final RougeThought.Option option, final RougeSight sight) {
		double round = sight.round();
		boolean left = option.move.name().endsWith("_LEFT");
		return switch (option.move) {
			// whoever waits for a thing to be there cannot roll out of what is only there once they have waited
			case SCATTER -> 0.55 + 0.5 * (1.0 - sight.foe().model().rollsOnTheTell()) + (sight.up() ? 1.0 : 0.0) + (sight.foe().draws() ? 0.3 : 0.0) - (sight.near() < 2.0 ? 0.4 : 0.0);
			case VEIL -> 0.15 + 0.7 * this.unseen(sight, option.place) + (sight.up() ? 1.4 : 0.0) + (sight.foe().draws() ? 0.4 : 0.0);
			case SONG -> this.will.dreams() ? -2.0 : sight.near() > 9.0 ? 0.8 + 0.02 * Math.min(20.0, sight.near()) : -0.3;
			case SLIP_LEFT, SLIP_RIGHT -> (left ? round < -40.0 : round > 40.0) && sight.near() < 4.0 ? 0.24 : -0.2;
			case SPRING_BACK -> sight.stand().z() < 9.0 && Math.abs(round) < 50.0 && sight.near() < 4.0 ? 0.24 : -0.3;
			default -> -0.5;
		};
	}

	/** How far round behind somebody a place is: 0 right before their eyes, 1 at their back. */
	private double unseen(final RougeSight sight, final Vec3 place) {
		Vec3 looks = sight.foe().who.getLookAngle().multiply(1.0, 0.0, 1.0).normalize();
		return 0.5 - 0.5 * looks.dot(place.subtract(sight.them()).multiply(1.0, 0.0, 1.0).normalize());
	}

	/** Where it could come up out of its petals about somebody: those they see least of first, and before any those it could go on to them from. */
	List<Vec3> behind(final RougeSight sight) {
		Vec3 them = sight.foe().at();
		Map<Vec3, Double> all = new LinkedHashMap<>();
		for (int i = 0; i < ABOUT.length * 8 && (i % 8 > 0 || all.size() < 2); i++) {
			double turn = i * Math.PI / 4.0;
			double off = ABOUT[i / 8];
			float top = this.lie.top(them.x + Math.sin(turn) * off, them.z + Math.cos(turn) * off, them.y);
			Vec3 there = new Vec3(them.x + Math.sin(turn) * off, top, them.z + Math.cos(turn) * off);
			if (!Float.isNaN(top) && Math.abs(top - them.y) < LEVEL && this.lie.lands(there) && this.lie.open(there, 1.0) && there.distanceTo(sight.feet()) > 6.0) {
				all.put(there, this.unseen(sight, there) - (this.lie.bears(there, them) ? 0.0 : 1.0));
			}
		}
		return all.entrySet().stream().sorted(Comparator.comparingDouble(each -> -each.getValue())).limit(2).map(Map.Entry::getKey).toList();
	}

	/** Goes through with it. */
	private void begins(final RougeSight sight, final RougeThought.Option option) {
		this.judges();
		this.turned = false;
		this.goes(sight, option);
	}

	private void goes(final RougeSight sight, final RougeThought.Option option) {
		if (this.ear != null) {
			this.ear.hears(sight, option, this.turned, this.intent);
		}
		Quarry one = sight.foe();
		RougeMove move = option.move;
		Coming blow = option.blow();
		double gone = move.clip() == null ? 0.0 : (option.stride - 1.0F) * move.clip().at(Channel.GO_AHEAD, move.clip().length);
		Vec3 at = (move.aimed() ? sight.world(option.x, option.z + gone) : sight.them()).add(0.0, one.at().y - sight.feet().y, 0.0);
		this.rouge.aimAt(at.add(0.0, 1.0, 0.0));
		this.rouge.perform(move);
		this.rouge.goes(option.stride);
		this.will.begun(option, sight);
		// to have gone somewhere else is only the beginning of something
		this.run += blow == null && move != RougeMove.SCATTER ? 0 : 1;
		this.acts += (blow != null || move == RougeMove.SCATTER || move == RougeMove.SHAM) && !this.turned ? 1 : 0;
		this.can.did(move);
		if (move == RougeMove.SCATTER && sight.up()) {
			// there is little else it can do about them, and they are to have no peace for that
			this.can.holds(move, AGAIN_UP);
		}
		this.act = option;
		this.began = sight;
		if (blow != null) {
			this.shows(one, move, blow);
		} else if (move == RougeMove.SHAM) {
			long now = this.rouge.level().getGameTime();
			int seems = Math.round(move.fork() * 20.0F) + 8;
			one.study().lesson(move.family(), one.who.getUUID(), one.at(), sight.away(), sight.near(), now, now + seems, now + seems + 4, now + seems + 10);
		}
		this.from = new Vec3(this.rouge.getX(), this.rouge.getY() - this.rouge.high(), this.rouge.getZ());
		this.faced = this.rouge.getYRot();
		this.fork.begins(one, option, sight, this.from, this.faced);
		this.actTimes = this.rouge.times();
		this.actBegan = this.rouge.level().getGameTime();
		this.forked = false;
		this.settled = false;
		this.idle = 0;
	}

	/** Goes by what they do about this from now on. */
	private void shows(final Quarry one, final RougeMove move, final Coming blow) {
		long now = this.rouge.level().getGameTime();
		int strikes = Math.round(blow.comes(Guess.way(Response.STAY, this.began.stand(), blow.first(), true)) * 20.0F);
		int open = Math.max(strikes, Math.round(blow.last() * 20.0F));
		one.study().lesson(move.family(), one.who.getUUID(), one.at(), this.began.away(), this.began.near(), now, now + strikes, now + open + 1, now + Math.min(move.ticks() + 12, open + 40));
	}
}
