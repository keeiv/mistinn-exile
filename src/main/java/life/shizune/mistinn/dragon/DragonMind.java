package life.shizune.mistinn.dragon;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;
import life.shizune.mistinn.boss.PlayerAction;
import life.shizune.mistinn.boss.PlayerModel;
import life.shizune.mistinn.boss.Response;
import life.shizune.mistinn.living.Channel;
import life.shizune.mistinn.path.ApostleMemory;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The mind of the white dragon. It sees those it fights a little late, learns how each of them answers it, keeps to an
 * intention for a while, weighs all it could do against what they are likely to do about it, and then goes through with
 * what it has settled on. No dice are thrown anywhere in it. What can be seen of its thinking is meant to be: it is torn
 * between two things, it is taken aback by an answer it has not met, it is not pleased when what it had in mind comes to nothing.
 */
final class DragonMind {
	/** How long it waits after a run of moves by the stretch of the fight, in ticks, and how many moves such a run has at most. */
	private static final int[] RESTS = {20, 14, 11, 8};
	private static final int[] RUNS = {2, 3, 3, 4};
	/** What a move has to be worth at first, how much less with every tick it has done nothing, and the least it ever comes to. */
	private static final double ASKS = 0.75;
	private static final double LESS = 0.02;
	private static final double LEAST = -0.6;
	/** What one has to be worth to be gone straight on to. */
	private static final double ON = 0.36;
	/** How long it fights on end before it draws breath, and for how long it does, in ticks. */
	private static final int WINDED = 720;
	private static final int BREATHES = 80;
	/** What shows of its thoughts shows no oftener than this. */
	private static final int SHOWS = 210;
	/** They have gone this far from where they were when it began to think: it thinks again. */
	private static final double MOVED = 2.6;
	/** An answer it had given less than this chance is one it had not looked for. */
	private static final double STRANGE = 0.05;
	/** How long it stands giving ground on purpose before it gives it up. */
	private static final int LURES = 90;
	/** How long it goes after a lamp of its that lies about before it thinks better of it. */
	private static final int FETCHES = 70;
	/** How long it takes at most to come round to somebody far off, and how far to its side they are before it does. */
	private static final int COMES_ROUND = 50;
	private static final double ASKEW = 24.0;
	private static final double ASKEW_FAR = 9.0;

	/** Somebody who is told what it has settled on as it does, and what it weighed that against. */
	interface Ear {
		void hears(DragonThought thought, DragonThought.Option chosen, DragonIntent intent);
	}

	private final WhiteDragon dragon;
	private final DragonWill will;
	private final DragonRepertoire can;
	private final DragonPloys ploys = new DragonPloys();
	private final DragonVolley volley;
	private final DragonLikes likes;
	private final DragonSteps steps;
	private final Map<UUID, DragonQuarry> known = new LinkedHashMap<>();
	private @Nullable Ear ear;
	private boolean awake;
	private int depth = 2;
	private int late = DragonQuarry.SIGHT;
	private float tempo = 1.0F;

	private @Nullable DragonQuarry foe;
	private DragonIntent intent = DragonIntent.PROBE;
	private int kept;
	private @Nullable DragonThought thought;
	private int again;
	private int rest = 30;
	private int run;
	private int idle;
	private int fought;
	private int breath;
	private int showed = -SHOWS;
	private int lures;
	private int fetched;
	private int turned;
	/** What it is about now, and since when; and whether the run of moves it belongs to is over with it. */
	private DragonThought.@Nullable Option act;
	private int actTimes;
	private long actBegan;
	private boolean settled;
	private Map<Response, Double> looked = Map.of();
	private int answered;
	private boolean strange;
	private boolean displeased;
	private int vain;
	private boolean wary;

	DragonMind(final WhiteDragon dragon, final DragonWill will) {
		this.dragon = dragon;
		this.will = will;
		this.can = new DragonRepertoire(dragon);
		this.volley = new DragonVolley(dragon, will.peril);
		this.likes = new DragonLikes(dragon, will.peril, will.turns, this.volley, this.can);
		this.steps = new DragonSteps(dragon);
		DragonHeat.learn();
	}

	/** Has it fight: how many ticks late it sees, how many moves ahead it looks, and how long it rests beside what is usual. */
	void rouse(final int sight, final int ahead, final float rests) {
		this.awake = true;
		this.late = Math.max(DragonQuarry.SIGHT, sight);
		this.depth = Math.clamp(ahead, 1, 3);
		this.tempo = rests;
		this.known.values().forEach(each -> each.study().sight(this.late));
	}

	/** Has somebody told what it settles on from now on. */
	void tells(final @Nullable Ear who) {
		this.ear = who;
	}

	boolean awake() {
		return this.awake;
	}

	// ── What it hears of ───────────────────────────────────────────

	@Nullable DragonQuarry of(final LivingEntity who) {
		return this.known.get(who.getUUID());
	}

	/** Something of its has hurt one of them. */
	void harmed(final LivingEntity victim) {
		DragonQuarry hurt = this.of(victim);
		if (hurt != null) {
			hurt.struck(this.dragon.level().getGameTime());
		}
	}

	/** A lamp of its is on its way to one of them; has met them; has been sent back by them. */
	void sent(final LivingEntity to) {
		DragonQuarry foe = this.of(to);
		if (foe != null) {
			foe.sent();
		}
	}

	void met(final LivingEntity victim) {
		DragonQuarry foe = this.of(victim);
		if (foe != null) {
			foe.met();
		}
	}

	void turnedBack(final LivingEntity by, final DragonQuarter from) {
		this.volley.turnedBack(from);
		DragonQuarry foe = this.of(by);
		if (foe != null) {
			foe.turnedBack();
		}
	}

	/** It has run into something it had not thought of. */
	void bumped() {
		this.wary = true;
	}

	/** Whether it has learnt to look for what stands in its way before it runs. */
	boolean wary() {
		return this.wary;
	}

	/** What is believed of one of them, null for a stranger. */
	@Nullable PlayerModel model(final LivingEntity who) {
		DragonQuarry foe = this.of(who);
		return foe == null ? null : foe.model();
	}

	DragonIntent intent() {
		return this.intent;
	}

	DragonPloys ploys() {
		return this.ploys;
	}

	// ── Each tick ──────────────────────────────────────────────────

	void tick(final ServerLevel level) {
		if (!this.awake || !this.dragon.isAlive()) {
			return;
		}
		this.watch(level);
		this.likes.waits();
		this.concludes();
		if (this.foe == null || !this.foe.known() || !DragonHeat.ready()) {
			this.thought = null;
			return;
		}
		this.dragon.lookAt(this.foe.who);
		DragonMove doing = this.dragon.doing();
		boolean stands = doing == DragonMove.NONE;
		boolean on = !stands && !this.settled && this.goesStraightOn(doing);
		if (stands) {
			this.fought++;
		} else if (!on) {
			this.idle = 0;
			this.thought = null;
			if (!doing.idle()) {
				this.fought++;
			}
			return;
		}
		if (this.will.turns.due() && !this.dragon.aloft()) {
			this.changes();
			return;
		}
		DragonSight sight = DragonSight.of(this.dragon, this.foe, this.will.field(), level.getGameTime());
		this.minds(sight);
		if (stands) {
			if (this.dragon.aloft()) {
				this.steps.flies(sight);
				if (this.can.rising() && Math.abs(sight.leads()) > 9.0) {
					return;
				}
			} else if (this.lures <= 0) {
				this.steps.goes(sight, this.intent, this.will.field());
			}
			if (this.rests(sight)) {
				return;
			}
		}
		this.thinks(sight, on);
	}

	/** Takes in all of those who have come for it, and settles which it is minding. */
	private void watch(final ServerLevel level) {
		long now = level.getGameTime();
		List<LivingEntity> here = new ArrayList<>();
		DragonField field = this.will.field();
		for (Player player : level.players()) {
			if (DragonBlows.harms(player) && player.position().subtract(field.middle()).horizontalDistance() < field.reach() + 16.0) {
				here.add(player);
			}
		}
		here.addAll(this.will.crowd.standing());
		this.known.values().removeIf(each -> !here.contains(each.who) && !each.who.isAlive());
		for (LivingEntity each : here) {
			this.known.computeIfAbsent(each.getUUID(), id -> this.meets(each)).watch(now, DragonQuarry.nearest(this.dragon, each.position()));
		}
		boolean hunted = here.stream().anyMatch(each -> each instanceof Player && !this.known.get(each.getUUID()).down());
		DragonQuarry best = null;
		double most = -Double.MAX_VALUE;
		for (LivingEntity each : here) {
			DragonQuarry one = this.known.get(each.getUUID());
			if (one.down()) {
				continue;
			}
			double wants = this.will.crowd.wants(each, hunted) - one.at().distanceTo(this.dragon.position()) + (one == this.foe ? 7.0 : 0.0) + (one.does(PlayerAction.TREAT) ? 6.0 : 0.0);
			if (wants > most) {
				most = wants;
				best = one;
			}
		}
		if (!this.will.crowd.alone() && this.foe != null && !this.foe.down() && this.dragon.doing() != DragonMove.NONE) {
			// what it has begun on somebody it finishes on them
			return;
		}
		if (best != this.foe) {
			this.foe = best;
			this.answered = best == null ? 0 : best.model().answered();
			this.looked = Map.of();
		}
	}

	/** Somebody comes for it: whatever it came to believe of them the last time, it has not forgotten. */
	private DragonQuarry meets(final LivingEntity who) {
		DragonQuarry foe = new DragonQuarry(who, this.late);
		if (who instanceof ServerPlayer player) {
			ApostleMemory.recallFoe(player, this.dragon.kind(), foe.model());
		}
		return foe;
	}

	/** Whether it may go straight on from what it is doing to something else: its blows have fallen, and it is not yet out of breath. */
	private boolean goesStraightOn(final DragonMove doing) {
		// it does not hang about up there: whatever it has begun it goes on to the end of
		boolean may = this.dragon.aloft() || !this.winded() && this.run < RUNS[this.dragon.phase().ordinal()];
		return may && !doing.idle() && !doing.suffered() && this.act != null && this.act.move == doing
			&& this.dragon.moment() >= DragonRepertoire.out(doing) && DragonRepertoire.out(doing) < doing.ticks() * 0.05F - 0.2F;
	}

	/** What it did last is over with: what came of it is remembered. */
	private void concludes() {
		if (this.foe != null && this.foe.model().answered() != this.answered) {
			this.answered = this.foe.model().answered();
			Response gave = this.foe.model().last();
			this.strange = gave != null && this.answered > 8 && this.looked.getOrDefault(gave, 1.0) < STRANGE;
			this.looked = Map.of();
		}
		if (this.act == null || this.dragon.times() == this.actTimes) {
			return;
		}
		DragonMove was = this.act.move;
		boolean landed = this.known.values().stream().anyMatch(each -> each.struckSince(this.actBegan));
		if (DragonPeril.last(was) > 0.0F) {
			this.likes.came(was, landed);
			this.vain = landed ? 0 : this.vain + 1;
		}
		if (this.foe != null) {
			this.displeased |= this.ploys.judged(this.foe, this.dragon.tickCount);
		}
		this.act = null;
		this.run = 0;
		this.settled = false;
		this.idle = 0;
		this.rest = Math.round(RESTS[this.dragon.phase().ordinal()] * this.tempo);
		if (this.fought >= WINDED * Math.max(1.0F, 2.0F - this.tempo) && !this.dragon.aloft()) {
			this.fought = 0;
			this.breath = this.dragon.tickCount + BREATHES;
			this.rest = 0;
		}
	}

	private void changes() {
		this.thought = null;
		this.act = null;
		this.run = 0;
		this.lures = 0;
		this.breath = 0;
		this.fought = 0;
		this.rest = 16;
		this.will.turns.goesOn();
	}

	/** Settles what it is about. */
	private void minds(final DragonSight sight) {
		DragonIntent.Needs needs = new DragonIntent.Needs(sight, this.dragon.phase(), this.dragon.fires().hanging(), Math.max(4, this.dragon.phase().lamps - 3),
			this.dragon.fires().count(GhostFire.State.LOST), this.dragon.fires().count(GhostFire.State.LAID), this.dragon.wounds().sorest(), this.dragon.tickCount, sight.foe().model().answered(),
			this.winded());
		DragonIntent next = DragonIntent.next(this.intent, this.kept, needs);
		this.kept = next == this.intent ? this.kept + 1 : 0;
		this.intent = next;
	}

	/** Whether it does nothing yet but wait, look and show what it is thinking. */
	private boolean rests(final DragonSight sight) {
		if (this.winded()) {
			if (this.shows(this.breathes(sight), sight)) {
				return true;
			}
			// it is not to be come at for nothing while it breathes
			return sight.near() > 3.5 && sight.near() < 15.0 || this.breath - this.dragon.tickCount > BREATHES - 40;
		}
		if (this.displeased && !this.dragon.aloft()) {
			this.displeased = false;
			if (this.shows(DragonMove.SNORT, sight)) {
				return true;
			}
		}
		if (this.strange && !this.dragon.aloft()) {
			this.strange = false;
			if (this.shows(DragonMove.TILT_LEFT.side(sight.stand().x() > 0.0), sight)) {
				return true;
			}
		}
		if (this.lures > 0) {
			// it has given ground, and waits to see whether that is believed
			this.dragon.walks(0.0F, DragonSteps.yaw(sight.feet(), sight.world(sight.stand().x(), sight.stand().z())), true);
			this.lures = sight.near() < 6.5 ? 0 : this.lures - 1;
			this.idle = this.lures == 0 && sight.near() < 6.5 ? 60 : 0;
			return this.lures > 0;
		}
		DragonQuarry foe = sight.foe();
		boolean chance = foe.does(PlayerAction.TREAT) || foe.does(PlayerAction.SWING) && sight.near() > 3.5 && sight.near() < 7.0;
		this.rest -= chance ? 3 : 1;
		if (this.rest > 0 && !this.dragon.aloft()) {
			return true;
		}
		if (!this.dragon.aloft() && !this.steps.fetching() && this.turned < COMES_ROUND && sight.near() > 9.0 && Math.abs(sight.leads()) > (sight.near() > 15.0 ? ASKEW_FAR : ASKEW)) {
			// somebody far off at its side is worth nothing to it till it has them before it
			this.turned++;
			return true;
		}
		this.idle++;
		if (this.intent == DragonIntent.LAMPS && this.fetched < FETCHES && sight.near() > 4.0 && !this.dragon.aloft() && this.steps.fetching()) {
			this.fetched++;
			this.idle = Math.min(this.idle, 10);
			return true;
		}
		return false;
	}

	/** Whether it is getting its breath back, whatever else it lets be seen meanwhile. */
	private boolean winded() {
		return this.dragon.tickCount < this.breath;
	}

	/** What it does to be seen drawing breath. */
	private DragonMove breathes(final DragonSight sight) {
		boolean left = sight.stand().x() > 0.0;
		return sight.near() < 9.0 ? DragonMove.GROWL : this.dragon.fires().count(GhostFire.State.LOST) > 0 ? DragonMove.LOOK_LEFT.side(left) : DragonMove.PAW_LEFT.side(left);
	}

	/** Lets something of its thoughts be seen, if that has not been too lately; whether it does. */
	private boolean shows(final DragonMove what, final DragonSight sight) {
		if (this.dragon.tickCount - this.showed < SHOWS || sight.near() < 2.5) {
			return false;
		}
		this.showed = this.dragon.tickCount;
		this.thought = null;
		this.dragon.perform(what);
		return true;
	}

	/** Goes on making up its mind, and acts on it once it has. */
	private void thinks(final DragonSight sight, final boolean on) {
		if (this.again > 0) {
			this.again--;
			return;
		}
		if (this.thought != null && Math.hypot(this.thought.sight().stand().x() - sight.stand().x(), this.thought.sight().stand().z() - sight.stand().z()) > MOVED) {
			this.thought = null;
		}
		if (this.thought == null) {
			this.thought = this.about(sight);
		}
		if (!this.thought.on()) {
			return;
		}
		DragonThought done = this.thought;
		this.thought = null;
		// nothing is waited for in the air
		DragonThought.Option best = done.best(this.dragon.aloft() ? -9.0 : on ? ON : Math.max(LEAST, ASKS - this.idle * LESS));
		if (best == null) {
			// nothing is worth it yet: a run of moves is over with this one, or it looks again in a moment
			this.settled |= on;
			this.again = 3;
			return;
		}
		if (!on && done.torn() && !this.dragon.aloft() && sight.near() > 4.0 && this.shows(DragonMove.WAVER_LEFT.side(best.x > 0.0), sight)) {
			return;
		}
		if (!on && this.feigns(sight, done)) {
			return;
		}
		this.begins(done, best);
	}

	/** What it has to think through, with somebody placed as this has them. */
	DragonThought about(final DragonSight sight) {
		return new DragonThought(this.dragon, sight, this.intent, this.ploys, this.can, this.likes, this.depth, this.let());
	}

	/** Which moves it may think of at all just now. */
	private Predicate<DragonMove> let() {
		boolean held = this.dragon.fires().held() != null;
		return move -> this.will.peril.allows(move) && (this.foe == null || DragonCrowd.may(move, this.foe.who))
			&& (!held || DragonPloys.sends(move) || DragonPeril.last(move) <= 0.0F) && !(this.will.turns.due() && move == DragonMove.TAKE_OFF);
	}

	/** Gives ground for them to follow, if they have been making the most of it whenever it is open and nothing else has come to much. */
	private boolean feigns(final DragonSight sight, final DragonThought thought) {
		int now = this.dragon.tickCount;
		PlayerModel model = sight.foe().model();
		if (this.dragon.aloft() || this.vain < 2 || sight.near() > 7.0 || !this.ploys.may(DragonPloys.Ploy.FEIGN, now) || model.punishes("dragon.any") < 0.42 || sight.room() < 8.0
			|| Math.abs(sight.round()) > 50.0 || !this.can.may(DragonMove.BACKSTEP)) {
			return false;
		}
		this.ploys.waits(DragonPloys.Ploy.FEIGN, now + DragonPloys.FEIGNS);
		this.vain = 0;
		this.lures = LURES;
		DragonThought.Option back = new DragonThought.Option(DragonMove.BACKSTEP, sight.stand().x(), sight.stand().z(), 1.0F, SaltFire.NONE, null, 1.0);
		back.ploy = DragonPloys.Ploy.FEIGN;
		this.begins(thought, back);
		// and what comes of it is told by the move after
		this.settled = true;
		return true;
	}

	/** Goes through with it. */
	private void begins(final DragonThought from, final DragonThought.Option option) {
		if (this.ear != null) {
			this.ear.hears(from, option, this.intent);
		}
		DragonSight sight = from.sight();
		DragonQuarry foe = sight.foe();
		DragonMove move = option.move;
		long now = this.dragon.level().getGameTime();
		DragonComing blow = DragonComing.of(move, option.x, option.z, option.stride, option.lane, this.dragon.fed());
		double gone = (option.stride - 1.0F) * move.clip.at(Channel.GO_AHEAD, move.clip.length);
		// where a move goes that is not aimed is no matter of where it looks
		boolean aimed = DragonReach.of(move).size() > 1 || move == DragonMove.BREATH_LINE;
		Vec3 at = (aimed ? sight.world(option.x, option.z + gone) : sight.world(sight.stand().x(), sight.stand().z())).add(0.0, foe.at().y - sight.feet().y, 0.0);
		boolean hidden = option.ploy == DragonPloys.Ploy.HIDDEN || foe.returnedRunning() >= 2;
		float first = blow == null ? 0.0F : blow.first();
		float last = blow == null ? 0.0F : blow.last();
		boolean lets = blow != null || DragonPloys.sends(move);
		List<DragonAct.Send> sends = lets && this.dragon.fires().held() == null ? this.volley.with(move, sight, first, last, sight.stand().x(), sight.stand().z(), hidden) : List.of();
		String family = DragonRepertoire.family(move);
		int strikes = blow != null ? Math.round(first * 20.0F) : sends.isEmpty() ? 0 : sends.getFirst().after() + GhostFire.WINDUP + (int) Math.round(sight.far() * 1.8);
		if (strikes > 0) {
			int open = Math.max(strikes, Math.round(last * 20.0F));
			this.looked = foe.model().responses(family, sight.near());
			this.answered = foe.model().answered();
			foe.study().lesson(family, foe.who.getUUID(), DragonQuarry.nearest(this.dragon, foe.at()), now, now + strikes, now + open + 1, now + Math.min(move.ticks() + 12, open + 40));
		}
		Vec3 flame = move == DragonMove.BLOW_OUT && this.will.glims != null ? this.will.glims.burning() : null;
		this.dragon.aimAt(flame != null ? flame : at.add(0.0, 1.0, 0.0));
		this.will.begins(new DragonAct(move, foe.who, at, option.stride, 1.0F, sight.yaw() + option.lane, sends));
		this.can.did(move);
		this.ploys.tries(option.ploy, now);
		this.act = option;
		this.actTimes = this.dragon.times();
		this.actBegan = now;
		this.settled = false;
		this.idle = 0;
		this.fetched = 0;
		this.turned = 0;
		if (blow != null) {
			this.run++;
		}
	}
}
