package life.shizune.mistinn.thorn;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;
import life.shizune.mistinn.boss.PlayerAction;
import life.shizune.mistinn.boss.PlayerModel;
import life.shizune.mistinn.living.Channel;
import life.shizune.mistinn.path.ApostleMemory;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * How it goes about a hunter. It sees them a little late, learns how each of them answers it and remembers that from one
 * meeting to the next, keeps to an intention for a while, weighs all it could do against what they are likely to do about
 * it, and then goes through with what it has settled on, unless they have shown it that it would come to nothing. No dice
 * are thrown anywhere in it.
 */
final class ThornMind {
	/** How long it waits after a run of moves by how far the fight has gone, in ticks, and how many moves such a run has at most. */
	private static final int[] RESTS = {22, 16, 12, 9};
	private static final int[] RUNS = {2, 3, 3, 4};
	/** What a move has to be worth at first, how much less with every tick it has done nothing, and the least it ever comes to. */
	private static final double ASKS = 0.75;
	private static final double LESS = 0.022;
	private static final double LEAST = -0.6;
	/** What one has to be worth to be gone straight on to. */
	private static final double ON = 0.34;
	/** How long it fights on end before it draws breath, and for how long it does, in ticks. */
	private static final int WINDED = 640;
	private static final int BREATHES = 76;
	/** They have gone this far from where they were when it began to think: it thinks again. */
	private static final double MOVED = 2.6;
	/** How long it stands giving ground on purpose before it gives it up, and how long before it does it again. */
	private static final int LURES = 70;
	private static final int FEIGNS = 460;
	/** The least that has to be left of a windup for it to think better of it, how long into it it may begin to, and how long before it does so again. */
	private static final float LEAVES_OFF = 0.3F;
	private static final float SHOWN = 0.4F;
	private static final int HOLDS = 150;
	/** How long it takes at most to come round to somebody far off, and how far to its side they are before it does. */
	private static final int COMES_ROUND = 44;
	private static final double ASKEW = 26.0;
	private static final double ASKEW_FAR = 10.0;
	/** How far off it still minds a hunter. */
	private static final double MINDS = 72.0;

	/** Somebody who is told what it has settled on as it does, and what it weighed that against. */
	interface Ear {
		void hears(ThornThought thought, ThornThought.Option chosen, ThornIntent intent);
	}

	private final Thorncrown crown;
	private final ThornWill will;
	private final ThornLie lie;
	private final ThornRepertoire can;
	private final ThornLikes likes;
	private final ThornPloys ploys = new ThornPloys();
	private final ThornSteps steps;
	private final Map<UUID, ThornQuarry> known = new LinkedHashMap<>();
	private @Nullable Ear ear;

	private @Nullable ThornQuarry foe;
	private ThornIntent intent = ThornIntent.PROBE;
	private int kept;
	private @Nullable ThornThought thought;
	private int again;
	private int rest = 24;
	private int run;
	private int idle;
	private int fought;
	private int breath;
	private int lures;
	private int turned;
	private int held;
	/** What it is about now and how things stood as it began, since when, and whether the run of moves it belongs to is over with it. */
	private ThornThought.@Nullable Option act;
	private @Nullable ThornSight began;
	private int actTimes;
	private long actBegan;
	private boolean settled;
	private int vain;
	private boolean wary;

	ThornMind(final Thorncrown crown, final ThornWill will, final ThornLie lie) {
		this.crown = crown;
		this.will = will;
		this.lie = lie;
		this.can = new ThornRepertoire(crown);
		this.likes = new ThornLikes(crown, this.can);
		this.steps = new ThornSteps(crown, lie);
		ThornHeat.learn();
	}

	/** Has somebody told what it settles on from now on. */
	void tells(final @Nullable Ear who) {
		this.ear = who;
	}

	ThornSteps steps() {
		return this.steps;
	}

	ThornIntent intent() {
		return this.intent;
	}

	/** Who it is minding, if anybody. */
	@Nullable ThornQuarry foe() {
		return this.foe;
	}

	Iterable<ThornQuarry> hunters() {
		return this.known.values();
	}

	// ── What it hears of ───────────────────────────────────────────

	@Nullable ThornQuarry of(final @Nullable Entity who) {
		return who == null ? null : this.known.get(who.getUUID());
	}

	/** Something of its has hurt one of them. */
	void harmed(final Entity victim) {
		ThornQuarry hurt = this.of(victim);
		if (hurt != null) {
			hurt.struck(this.crown.level().getGameTime());
		}
	}

	/** It has run into something it had not looked for. */
	void bumped() {
		this.wary = true;
	}

	/** It is over between them, for this time, and the hunters had the better of it or not: what it came to believe of each is kept for the next. */
	void keeps(final boolean won) {
		for (ThornQuarry each : this.known.values()) {
			if (each.model().answered() > 0 && !each.who.hasDisconnected()) {
				ApostleMemory.keepFoe(each.who, this.crown.kind(), each.model(), won);
			}
		}
		this.known.clear();
		this.foe = null;
	}

	// ── Each tick ──────────────────────────────────────────────────

	/** Takes in all of those who are about, and settles which it would mind. */
	void watch(final ServerLevel level) {
		long now = level.getGameTime();
		for (ThornQuarry each : this.known.values()) {
			if (each.who.isDeadOrDying()) {
				this.will.errand().fell(each.who.position());
			}
		}
		this.known.values().removeIf(each -> each.who.isRemoved() || !each.who.isAlive() || each.who.level() != level);
		ThornQuarry best = null;
		double most = -Double.MAX_VALUE;
		for (ServerPlayer player : level.players()) {
			double far = player.position().distanceTo(this.crown.position());
			if (!ThornBlows.harms(player) || far > MINDS || !this.crown.minds(player)) {
				this.known.remove(player.getUUID());
				continue;
			}
			ThornQuarry one = this.known.computeIfAbsent(player.getUUID(), id -> this.meets(player));
			one.watch(now, ThornQuarry.nearest(this.crown, player.position()), this.off(player));
			if (one.down()) {
				continue;
			}
			double wants = -far + (one == this.foe ? 7.0 : 0.0) + (one.does(PlayerAction.TREAT) ? 9.0 : 0.0) + (one.health() < 0.4F ? 4.0 : 0.0) + Math.min(8.0, one.dealt() * 0.08);
			if (wants > most) {
				most = wants;
				best = one;
			}
		}
		if (best == null || this.foe == null || this.foe.down() || !this.known.containsValue(this.foe) || this.crown.doing() == ThornMove.NONE) {
			this.foe = best;
		}
	}

	/** Somebody comes for it: whatever it came to believe of them the last time, it has not forgotten. */
	private ThornQuarry meets(final ServerPlayer player) {
		ThornQuarry one = new ThornQuarry(player);
		ApostleMemory.recallFoe(player, this.crown.kind(), one.model());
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
		this.likes.waits();
		this.concludes();
		if (this.foe == null || !this.foe.known() || !ThornHeat.ready()) {
			this.thought = null;
			return;
		}
		this.crown.lookAt(this.foe.who);
		ThornMove doing = this.crown.doing();
		boolean stands = doing == ThornMove.NONE || doing == ThornMove.SWIM;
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
		ThornSight sight = ThornSight.of(this.crown, this.foe, this.lie, level.getGameTime(), this.steps.barred());
		this.minds(sight);
		if (stands) {
			if (this.lures <= 0) {
				this.steps.goes(sight, this.intent);
			}
			if (this.steps.draws() || this.rests(sight)) {
				return;
			}
		}
		this.thinks(sight, on);
	}

	/** Whether it may go straight on from what it is doing to something else: its blows have fallen, and it is not yet out of breath. */
	private boolean goesStraightOn(final ThornMove doing) {
		return !this.winded() && this.run < RUNS[this.will.stage()] && !doing.idle() && !doing.suffered() && this.act != null && this.act.move == doing
			&& this.crown.moment() >= ThornRepertoire.out(doing) && ThornRepertoire.out(doing) < doing.ticks() * 0.05F - 0.2F;
	}

	/** What it did last is over with: what came of it is remembered. */
	private void concludes() {
		if (this.act == null || this.crown.times() == this.actTimes) {
			return;
		}
		boolean landed = this.known.values().stream().anyMatch(each -> each.struckSince(this.actBegan));
		if (ThornStrikes.when(this.act.move) != null) {
			this.likes.came(this.act.move, landed);
			this.vain = landed ? 0 : this.vain + 1;
		}
		if (this.foe != null) {
			this.ploys.judged(this.foe, this.crown.tickCount);
		}
		this.act = null;
		this.run = 0;
		this.settled = false;
		this.idle = 0;
		this.rest = RESTS[this.will.stage()];
		if (this.fought >= WINDED && !this.crown.aloft()) {
			this.fought = 0;
			this.breath = this.crown.tickCount + BREATHES;
			this.rest = 0;
		}
	}

	/** Settles what it is about. */
	private void minds(final ThornSight sight) {
		ThornWounds wounds = this.crown.wounds();
		ThornIntent next = ThornIntent.next(this.intent, this.kept,
			new ThornIntent.Needs(sight, this.will.stage(), this.will.stakes.count(), wounds.bare(), wounds.sore(), wounds.ripe(), this.winded()));
		this.kept = next == this.intent ? this.kept + 1 : 0;
		this.intent = next;
	}

	/** Whether it does nothing yet but wait and look. */
	private boolean rests(final ThornSight sight) {
		if (this.winded()) {
			// it is not to be come at for nothing while it breathes
			return sight.near() > 3.5 && sight.near() < 15.0 || this.breath - this.crown.tickCount > BREATHES - 40;
		}
		if (this.lures > 0) {
			// it has given ground, and waits to see whether that is believed
			this.crown.walks(0.0F, ThornSteps.yaw(sight.feet(), sight.world(sight.stand().x(), sight.stand().z())), true);
			this.lures = sight.near() < 6.5 ? 0 : this.lures - 1;
			this.idle = this.lures == 0 && sight.near() < 6.5 ? 60 : 0;
			return this.lures > 0;
		}
		ThornQuarry one = sight.foe();
		boolean chance = one.does(PlayerAction.TREAT) || one.does(PlayerAction.SWING) && sight.near() > 3.5 && sight.near() < 7.0;
		this.rest -= chance ? 4 : 1;
		if (this.rest > 0) {
			return true;
		}
		if (this.turned < COMES_ROUND && sight.near() > 8.0 && Math.abs(sight.leads()) > (sight.near() > 15.0 ? ASKEW_FAR : ASKEW)) {
			// somebody far off at its side is worth nothing to it till it has them before it
			this.turned++;
			return true;
		}
		this.idle++;
		return false;
	}

	/** Whether it is getting its breath back. */
	private boolean winded() {
		return this.crown.tickCount < this.breath;
	}

	/** Goes on making up its mind, and acts on it once it has. */
	private void thinks(final ThornSight sight, final boolean on) {
		if (this.again > 0) {
			this.again--;
			return;
		}
		if (this.thought != null && Math.hypot(this.thought.sight().stand().x() - sight.stand().x(), this.thought.sight().stand().z() - sight.stand().z()) > MOVED) {
			this.thought = null;
		}
		if (this.thought == null) {
			this.thought = this.about(sight, move -> true);
		}
		if (!this.thought.on()) {
			return;
		}
		ThornThought done = this.thought;
		this.thought = null;
		ThornThought.Option best = done.best(on ? ON : Math.max(LEAST, ASKS - this.idle * LESS));
		if (best == null) {
			// nothing is worth it yet: a run of moves is over with this one, or it looks again in a moment
			this.settled |= on;
			this.again = 3;
			return;
		}
		if (on || !this.feigns(done)) {
			this.begins(done, best);
		}
	}

	private ThornThought about(final ThornSight sight, final Predicate<ThornMove> let) {
		return new ThornThought(this.crown.tickCount, sight, this.intent, this.ploys, this.can, this.likes, this.wary, let);
	}

	// ── What it does to be believed ────────────────────────────────

	/** Gives ground for them to follow, if they have been making the most of it whenever it is open and nothing else has come to much. */
	private boolean feigns(final ThornThought from) {
		ThornSight sight = from.sight();
		int now = this.crown.tickCount;
		if (this.vain < 2 || sight.near() > 7.0 || !this.ploys.may(ThornPloys.Ploy.FEIGN, now) || sight.foe().model().punishes("thorncrown.any") < 0.42 || Math.abs(sight.round()) > 50.0
			|| !this.can.may(ThornMove.BACKSTEP) || !this.lie.lands(sight.world(0.0, -9.0))) {
			return false;
		}
		this.ploys.waits(ThornPloys.Ploy.FEIGN, now + FEIGNS);
		this.vain = 0;
		this.lures = LURES;
		ThornThought.Option back = new ThornThought.Option(ThornMove.BACKSTEP, sight.stand().x(), sight.stand().z(), 1.0F, null, 1.0, false);
		back.ploy = ThornPloys.Ploy.FEIGN;
		this.begins(from, back);
		// and what comes of it is told by the move after
		this.settled = true;
		return true;
	}

	/**
	 * With an arm still over them: if they have already thrown themselves clear of where it would fall, it does not let it
	 * fall. It does something else, where they have come to rest, and that is told by its own windup as anything is.
	 */
	private boolean thinksBetter(final ServerLevel level, final ThornMove doing) {
		boolean slow = doing.side(true) == ThornMove.SLAM_LEFT || doing == ThornMove.SLAMS || doing == ThornMove.TAIL_DOWN;
		if (!slow || this.act == null || this.began == null || this.act.move != doing || this.crown.tickCount < this.held || !this.foe.does(PlayerAction.ROLL)) {
			return false;
		}
		float moment = this.crown.moment();
		float falls = ThornStrikes.when(doing)[0];
		if (moment < SHOWN || falls - moment < LEAVES_OFF) {
			return false;
		}
		Vec3 there = this.foe.at(level.getGameTime(), Math.round((falls - moment) * 20.0F));
		double[] at = ThornSight.local(this.began.feet(), this.began.yaw(), there);
		ThornComing blow = ThornComing.of(doing, this.act.x, this.act.z, this.act.stride);
		if (blow == null || blow.harm(ThornGuess.Going.run(new ThornGuess.Stand(at[0], there.y - this.began.feet().y, at[1], 0.0, 0.0, 0.0, 1.0, false), 0.0F, 0.0, 0.0, 0.0, 0.0), 0.3) > 0.0F) {
			return false;
		}
		ThornSight sight = ThornSight.of(this.crown, this.foe, this.lie, level.getGameTime(), this.steps.barred());
		ThornThought quick = this.about(sight, move -> move == ThornMove.SNAP || move.side(true) == ThornMove.RAKE_LEFT || move == ThornMove.BRISTLES);
		for (int i = 0; i < 4 && !quick.on(); i++) {
			// there is no time to be long about it
		}
		ThornThought.Option best = quick.best(0.2);
		if (best == null) {
			return false;
		}
		this.held = this.crown.tickCount + HOLDS;
		best.ploy = ThornPloys.Ploy.HOLDS;
		this.begins(quick, best);
		return true;
	}

	/** Goes through with it. */
	private void begins(final ThornThought from, final ThornThought.Option option) {
		if (this.ear != null) {
			this.ear.hears(from, option, this.intent);
		}
		ThornSight sight = from.sight();
		ThornQuarry one = sight.foe();
		ThornMove move = option.move;
		long now = this.crown.level().getGameTime();
		ThornComing blow = option.flung || move == ThornMove.SOAR ? null : ThornComing.of(move, option.x, option.z, option.stride);
		double gone = (option.stride - 1.0F) * move.clip.at(Channel.GO_AHEAD, move.clip.length);
		// where a move goes that is not aimed is no matter of where it looks
		boolean aimed = blow != null && ThornReach.of(move).size() > 1;
		Vec3 at = (aimed ? sight.world(option.x, option.z + gone) : sight.world(sight.stand().x(), sight.stand().z())).add(0.0, one.at().y - sight.feet().y, 0.0);
		int strikes = blow != null ? Math.round(blow.first() * 20.0F) : option.flung ? ThornStakes.LEAVES + (int) (sight.far() / ThornStakes.FAST) : move == ThornMove.RECALL ? ThornStakes.COMES : 0;
		if (strikes > 0) {
			int open = Math.max(strikes, blow == null ? strikes + 4 : Math.round(blow.last() * 20.0F));
			String family = option.flung ? "thorncrown.flung" : ThornRepertoire.family(move);
			one.study().lesson(family, one.who.getUUID(), ThornQuarry.nearest(this.crown, one.at()), now, now + strikes, now + open + 1, now + Math.min(move.ticks() + 12, open + 40));
		}
		this.crown.aimAt(at.add(0.0, 1.0, 0.0));
		this.crown.perform(move);
		this.crown.goes(option.stride, 1.0F);
		this.will.begun(move, option.flung, one);
		this.can.did(move);
		this.ploys.tries(option.ploy, now);
		this.act = option;
		this.began = sight;
		this.actTimes = this.crown.times();
		this.actBegan = now;
		this.settled = false;
		this.idle = 0;
		this.turned = 0;
		if (blow != null || option.flung) {
			this.run++;
		}
	}

	/** What it believes of a hunter, null for a stranger. */
	@Nullable PlayerModel model(final Entity who) {
		ThornQuarry one = this.of(who);
		return one == null ? null : one.model();
	}
}
