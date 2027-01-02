package life.shizune.mistinn.star;

import java.util.HashMap;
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
 * How it goes about a hunter. It sees them a little late, learns when each of them moves at the look of a thing and remembers
 * that from one meeting to the next, and sees to it that what it does gets there when they are not looking for it. No dice are
 * thrown anywhere in it.
 */
final class StarMind {
	/** How long it goes round them after a run of moves by how far the fight has gone, in ticks, and how many moves such a run has at most. */
	private static final int[] RESTS = {40, 32, 26};
	private static final int[] RUNS = {1, 2, 3};
	/** What a move has to be worth at first, how much less with every tick it has done nothing, and the least it ever comes to. */
	private static final double ASKS = 0.8;
	private static final double LESS = 0.026;
	private static final double LEAST = -0.5;
	/** What one has to be worth to be gone straight on to. */
	private static final double ON = 0.36;
	/** How long it fights on end before it draws breath, and for how long it does, in ticks. */
	private static final int WINDED = 620;
	private static final int BREATHES = 70;
	/** How long before it means to do something it comes round to them, in ticks. */
	private static final int TURNS = 13;
	/** How much it has to want to go up to come round to somebody for that, and for how long it does, in ticks. */
	private static final double WANTS = 0.6;
	private static final int SQUARES = 44;
	/** They have gone this far from where they were taken to be when it began to think, or it has come out this far from where it meant to: it thinks again. */
	private static final double MOVED = 2.8;
	private static final double ASTRAY = 2.0;
	private static final float BEFORE = 0.45F;
	/** How much sooner it turns to somebody for every tick it has let them be, and how much at the most, in blocks they might as well be nearer. */
	private static final double SLIGHTED = 0.045;
	private static final double FORGOTTEN = 18.0;
	/** How far off it still minds a hunter. */
	static final double MINDS = 76.0;
	private static final double ALSO = 40.0;

	/** Somebody who is told what it has settled on as it does. */
	interface Ear {
		void hears(StarSight sight, StarThought.Option chosen, StarIntent intent);
	}

	private final Starwake star;
	private final StarWill will;
	private final Lie lie;
	private final StarRepertoire can;
	private final StarSteps steps;
	private final Map<UUID, Quarry> known = new LinkedHashMap<>();
	/** When it last did anything about each of them. */
	private final Map<UUID, Integer> minded = new HashMap<>();
	private @Nullable Ear ear;
	private @Nullable Quarry foe;
	private StarIntent intent = StarIntent.MEASURES;
	private int kept;
	private @Nullable StarThought thought;
	private int again;
	private int rest = 20;
	private int run;
	private int idle;
	private int fought;
	private int breath;
	/** What it is about now, where it began and since when. */
	private StarThought.@Nullable Option act;
	private Vec3 from = Vec3.ZERO;
	private float faced;
	private int actTimes;
	private long actBegan;
	private boolean settled;
	private int squares;

	StarMind(final Starwake star, final StarWill will, final Lie lie) {
		this.star = star;
		this.will = will;
		this.lie = lie;
		this.can = new StarRepertoire(star);
		this.steps = new StarSteps(star, lie);
		StarKnows.BLOWS.learn();
	}

	void tells(final @Nullable Ear who) {
		this.ear = who;
	}

	StarRepertoire can() {
		return this.can;
	}

	StarSteps steps() {
		return this.steps;
	}

	@Nullable Quarry foe() {
		return this.foe;
	}

	@Nullable Quarry of(final @Nullable Entity who) {
		return who == null ? null : this.known.get(who.getUUID());
	}

	/** Something of its has hurt one of them. */
	void harmed(final Entity victim) {
		Quarry hurt = this.of(victim);
		if (hurt != null) {
			hurt.struck(this.star.level().getGameTime());
		}
	}

	/** It is over between them, for this time, and the hunters had the better of it or not: what it came to believe of each is kept for the next. */
	void keeps(final boolean won) {
		for (Quarry each : this.known.values()) {
			if (each.model().answered() > 0 && !each.who.hasDisconnected()) {
				ApostleMemory.keepFoe(each.who, Starwake.KIND, each.model(), won);
			}
		}
		this.known.clear();
		this.minded.clear();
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
		this.intent = StarIntent.MEASURES;
		this.kept = 0;
	}

	// ── Each tick ──────────────────────────────────────────────────

	/** Takes in all of those who are about, and settles which it would mind. */
	void watch(final ServerLevel level) {
		long now = level.getGameTime();
		this.known.values().removeIf(each -> each.who.isRemoved() || !each.who.isAlive() || each.who.level() != level);
		Quarry best = null;
		double most = -Double.MAX_VALUE;
		for (ServerPlayer player : level.players()) {
			double far = player.position().distanceTo(this.star.position());
			if (!StarBlows.hurts(player) || far > MINDS) {
				this.known.remove(player.getUUID());
				continue;
			}
			Quarry one = this.known.computeIfAbsent(player.getUUID(), id -> meets(player));
			one.watch(now, Quarry.nearest(this.star, player.position()), this.off(player));
			if (one.down()) {
				continue;
			}
			double wants = -far + (one == this.foe ? 7.0 : 0.0) + (one.does(PlayerAction.TREAT) ? 11.0 : 0.0) + (one.draws() ? 6.0 : 0.0) + Math.min(8.0, one.dealt() * 0.08)
				+ Math.min(FORGOTTEN, (this.star.tickCount - this.minded.getOrDefault(player.getUUID(), this.star.tickCount)) * SLIGHTED);
			this.minded.putIfAbsent(player.getUUID(), this.star.tickCount);
			if (wants > most) {
				most = wants;
				best = one;
			}
		}
		if (best == null || this.foe == null || this.foe.down() || !this.known.containsValue(this.foe) || this.star.doing() == StarMove.NONE && !this.star.aloft()) {
			this.foe = best;
		}
	}

	private static Quarry meets(final ServerPlayer player) {
		Quarry one = new Quarry(player);
		ApostleMemory.recallFoe(player, Starwake.KIND, one.model());
		return one;
	}

	/** Everybody else who is near enough for it to come to them as well. */
	List<Quarry> others() {
		if (this.known.size() < 2) {
			return List.of();
		}
		return this.known.values().stream().filter(each -> each != this.foe && each.known() && !each.down() && each.at().distanceTo(this.star.position()) < ALSO).toList();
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
		if (this.foe == null || !this.foe.known() || !StarKnows.BLOWS.ready()) {
			this.thought = null;
			return;
		}
		this.star.lookAt(this.foe.who);
		StarMove doing = this.star.doing();
		if (this.star.aloft() && doing == StarMove.NONE) {
			this.fought++;
			this.will.pilot().tick(level, this.foe);
			return;
		}
		boolean stands = doing == StarMove.NONE;
		boolean on = !stands && !this.settled && this.goesStraightOn(doing);
		if (!stands && !on) {
			this.idle = 0;
			this.thought = null;
			this.fought += doing.idle() ? 0 : 1;
			return;
		}
		this.fought++;
		StarSight sight = stands ? StarSight.of(this.star, this.foe, this.lie, level.getGameTime(), this.steps.barred()) : this.ahead(level, doing);
		this.minds(sight);
		if (stands) {
			if (this.thought == null || sight.near() > 8.0) {
				this.steps.goes(sight, this.intent.keeps(), this.rest <= TURNS && !this.winded());
			} else {
				// it holds quite still for the moment it takes to make up its mind about somebody that near
				this.star.walks(0.0F, this.star.getYRot(), true);
			}
			if (this.will.rises(sight) || this.rests(sight) || this.squaresUp(sight)) {
				return;
			}
		}
		this.thinks(sight, doing, on);
	}

	private boolean goesStraightOn(final StarMove doing) {
		return !this.winded() && this.run < RUNS[this.will.stage()] && !doing.idle() && !doing.suffered() && this.act != null && this.act.move == doing && !doing.winged() && !doing.stays()
			&& this.star.moment() >= StarRepertoire.out(doing) - BEFORE && StarRepertoire.out(doing) < doing.ticks() * 0.05F - 0.2F;
	}

	/** How things will stand by the time it is free to go on from this, from where it is going to be by then. */
	private StarSight ahead(final ServerLevel level, final StarMove doing) {
		float out = StarRepertoire.out(doing);
		int soon = Math.max(0, Math.round((out - this.star.moment()) * 20.0F));
		if (soon == 0 || this.act == null) {
			return StarSight.of(this.star, this.foe, this.lie, level.getGameTime(), this.steps.barred());
		}
		double[] left = Coming.left(doing, this.act.stride, 0.0, out);
		Vec3 feet = StarSight.world(this.from, this.faced, left[0], left[1]);
		return StarSight.of(this.foe, this.lie, level.getGameTime(), new Vec3(feet.x, this.star.getY() - this.star.high(), feet.z), this.faced - (float) left[2], soon, false);
	}

	/** What it did last is over with: what came of it is remembered, and it goes round them again for a while. */
	private void concludes() {
		if (this.act == null || this.star.times() == this.actTimes) {
			return;
		}
		this.judges();
		this.act = null;
		if (this.star.aloft()) {
			return;
		}
		this.run = 0;
		this.settled = false;
		this.idle = 0;
		this.squares = 0;
		this.rest = RESTS[this.will.stage()];
		if (this.fought >= WINDED) {
			this.fought = 0;
			this.breath = this.star.tickCount + BREATHES;
			this.rest = 0;
		}
	}

	private void judges() {
		if (this.act != null && this.act.move.when() != null) {
			this.can.came(this.act.move, this.known.values().stream().anyMatch(each -> each.struckSince(this.actBegan)));
		}
	}

	private void minds(final StarSight sight) {
		StarIntent next = StarIntent.next(this.intent, this.kept, new StarIntent.Needs(sight, sight.foe().model().rollsOnTheTell(), this.winded()));
		this.kept = next == this.intent ? this.kept + 1 : 0;
		this.intent = next;
	}

	/** Whether it does nothing yet but go round them and look. */
	private boolean rests(final StarSight sight) {
		if (this.winded()) {
			return sight.near() > 3.5 && sight.near() < 15.0 || this.breath - this.star.tickCount > BREATHES - 40;
		}
		Quarry one = sight.foe();
		boolean chance = one.does(PlayerAction.TREAT) || one.does(PlayerAction.SWING) && sight.near() > 3.5;
		boolean far = one.draws() || sight.near() > 11.0 && one.model().preferredDistance() > 10.0;
		this.rest -= chance ? 5 : far ? 2 : 1;
		if (this.rest > 0) {
			return true;
		}
		this.idle++;
		return false;
	}

	private boolean winded() {
		return this.star.tickCount < this.breath;
	}

	/** It would go up, and has first to have them before it: it comes round to them and does nothing else, for as long as that may take. */
	private boolean squaresUp(final StarSight sight) {
		StarPilot pilot = this.will.pilot();
		if (pilot.wants() < WANTS || !pilot.may() || pilot.fits(StarMove.RECOIL, sight) || pilot.fits(StarMove.TAKE_OFF, sight) || ++this.squares > SQUARES) {
			this.squares = this.squares > SQUARES * 4 ? 0 : this.squares;
			return false;
		}
		this.star.comesRound(StarSteps.yaw(sight.feet(), sight.them()));
		this.thought = null;
		return true;
	}

	/** Goes on making up its mind, and acts on it once it has and may. */
	private void thinks(final StarSight sight, final StarMove doing, final boolean on) {
		if (this.again > 0) {
			this.again--;
			return;
		}
		if (this.thought != null && this.stale(this.thought.sight(), sight)) {
			this.thought = null;
		}
		if (this.thought == null) {
			this.thought = new StarThought(sight, this, move -> !on || !move.family().equals(doing.family()) && move.strikes());
		}
		if (!this.thought.on() || on && this.star.moment() < StarRepertoire.out(doing)) {
			return;
		}
		StarThought done = this.thought;
		this.thought = null;
		StarThought.Option best = done.best(on ? ON : Math.max(LEAST, ASKS - this.idle * LESS));
		if (best == null) {
			this.settled |= on;
			this.again = 3;
			return;
		}
		this.begins(done.sight(), best);
	}

	private boolean stale(final StarSight was, final StarSight now) {
		return was.them().subtract(now.them()).horizontalDistance() > MOVED || was.feet().subtract(now.feet()).horizontalDistance() > ASTRAY
			|| Math.abs(Mth.wrapDegrees(was.yaw() - now.yaw())) > 14.0F;
	}

	// ── What it does about it ──────────────────────────────────────

	double favours(final StarMove move) {
		return this.intent.favours(move);
	}

	/** What doing this is worth, for one that strikes nobody with its body. */
	double of(final StarThought.Option option, final StarSight sight) {
		double round = sight.round();
		boolean left = option.move.name().endsWith("_LEFT");
		return switch (option.move) {
			case INTAKE -> 0.25 + 0.3 * (this.will.most() - this.star.gas()) + (sight.near() > 8.0 ? 0.25 : sight.near() < 3.0 ? -0.35 : 0.0);
			// somebody who has gone up something, or stands a long way off with a bow, has only so much use for that
			case RECOIL, TAKE_OFF -> !this.will.pilot().fits(option.move, sight) ? -9.0 : 1.0 + this.will.pilot().wants() + (sight.up() ? 1.4 : 0.0) + (sight.foe().draws() ? 0.3 : 0.0)
				+ 0.1 * (this.star.gas() - 2);
			case HOP_LEFT, HOP_RIGHT -> (left ? round < -50.0 : round > 50.0) && sight.near() < 4.0 ? 0.3 : -0.3;
			default -> -0.5;
		};
	}

	/** Goes through with it. */
	void begins(final StarSight sight, final StarThought.Option option) {
		this.judges();
		this.minded.put(sight.foe().who.getUUID(), this.star.tickCount);
		if (this.ear != null) {
			this.ear.hears(sight, option, this.intent);
		}
		Quarry one = sight.foe();
		StarMove move = option.move;
		Coming blow = option.blow();
		double gone = move.clip() == null ? 0.0 : (option.stride - 1.0F) * move.clip().at(Channel.GO_AHEAD, move.clip().length);
		Vec3 at = (move.aimed() || move.leads() ? sight.world(option.x, option.z + gone) : sight.them()).add(0.0, one.at().y - sight.feet().y, 0.0);
		this.star.aimAt(at.add(0.0, 1.0, 0.0));
		this.star.perform(move);
		this.star.goes(option.stride);
		this.will.begun(option);
		this.run += blow == null ? 0 : 1;
		this.can.did(move);
		this.act = option;
		if (blow != null) {
			this.shows(one, move, blow, sight);
		}
		this.from = sight.feet();
		this.faced = this.star.getYRot();
		this.actTimes = this.star.times();
		this.actBegan = this.star.level().getGameTime();
		this.settled = false;
		this.idle = 0;
	}

	/** Goes by what they do about this from now on. */
	private void shows(final Quarry one, final StarMove move, final Coming blow, final StarSight sight) {
		long now = this.star.level().getGameTime();
		int strikes = Math.round(blow.comes(Guess.way(Response.STAY, sight.stand(), blow.first(), true)) * 20.0F);
		int open = Math.max(strikes, Math.round(blow.last() * 20.0F));
		one.study().lesson(move.family(), one.who.getUUID(), one.at(), sight.away(), sight.near(), now, now + strikes, now + open + 1, now + Math.min(move.ticks() + 12, open + 40));
	}
}
