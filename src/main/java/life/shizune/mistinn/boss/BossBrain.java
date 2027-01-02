package life.shizune.mistinn.boss;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import life.shizune.mistinn.body.BodyService;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A boss's mind over one fight. Every tick it watches the hunters in its room (seeing them a little late, as
 * {@link PlayerTrace} does), picks which one to go after, and at each decision point (no move running, the
 * window where a move may hand over to the next, or every few ticks of a movement) thinks ahead with the
 * {@link Planner} and takes the first step only. Whenever a tell begins it watches what the hunter does about
 * it, through the blow and the recovery after ({@link Lesson}), and learns ({@link PlayerModel}). A signal it shows
 * binds its next attack. When its room has had no living hunter for {@link #FIGHT_END} ticks, the fight is
 * over and everything it learned is forgotten. Each boss has its own brain; nothing is shared.
 */
public final class BossBrain {
	/** Ticks without a living hunter in the room before the fight counts as over. */
	public static final int FIGHT_END = 600;
	/** The most a decision may think for; it averages far less. */
	private static final long BUDGET = 3_000_000L;
	/** How long a blow taken is held against the hunter who dealt it, when choosing whom to go after. */
	private static final int GRUDGE = 60;
	/** Stamina and health under which a hunter is hard pressed, and how long a blow taken keeps them so. */
	private static final float WINDED = 30.0F;
	private static final float HURT = 0.35F;
	private static final int SHAKEN = 40;
	/** The sight past which a boss makes nothing of what it learns: one that sees a tick late makes nearly all of it. */
	private static final double BLIND = 14.0;
	/** How often the distance a hunter keeps is noted, while the boss is not attacking. */
	private static final int DISTANCE_EVERY = 20;

	/** The move to begin, and how long to hold its blow at the end of the tell. */
	public record Decision(BossMove move, int delay) {
	}

	/** What the brain keeps on one hunter. */
	private static final class Hunter {
		final PlayerTrace trace = new PlayerTrace();
		final PlayerModel model = new PlayerModel();
		@Nullable Observation latest;
		// long ago, but not so long that the time since runs over
		long struckUs = Long.MIN_VALUE / 2;
		long hurtAt = Long.MIN_VALUE / 2;
		/** Whether what was kept of them from earlier fights has been given back. */
		boolean recalled;
	}

	private final MoveSet set;
	private final Planner planner;
	private life.shizune.mistinn.hardship.Ferocity ferocity = life.shizune.mistinn.hardship.Ferocity.MADE;
	private @Nullable MoveRunner timing;
	private final Map<UUID, Hunter> hunters = new HashMap<>();
	private final Map<String, Long> readyAt = new HashMap<>();
	/** Gives back what was kept of a hunter from earlier fights, for a boss that remembers; null for one that does not. */
	private java.util.function.@Nullable BiConsumer<ServerPlayer, PlayerModel> recall;
	private @Nullable UUID target;
	private @Nullable String signal;
	private long signalUntil;
	private int empty;
	private @Nullable Lesson watch;
	private Vec3 centre = Vec3.ZERO;
	private double radius;

	public BossBrain(final MoveSet set, final Planner planner) {
		this.set = set;
		this.planner = planner;
	}

	/**
	 * How fiercely this boss fights ({@link life.shizune.mistinn.hardship.Ferocity}): how late it sees, how often
	 * it thinks on the move, what it values and how long it may hold a blow; {@code timing} is the runner whose tempo
	 * its moves run at, so what it learns from a tell is timed as the tell really runs.
	 */
	public void temper(final life.shizune.mistinn.hardship.Ferocity fierce, final MoveRunner timing) {
		this.timing = timing;
		if (fierce == this.ferocity) {
			return;
		}
		this.ferocity = fierce;
		this.planner.temper(fierce.weights(), fierce.longHold());
		for (Hunter hunter : this.hunters.values()) {
			hunter.trace.sight(fierce.sight());
			hunter.model.insight(this.insight());
		}
	}

	/** How late this boss sees its hunters, in ticks. */
	public int sight() {
		return this.ferocity.sight();
	}

	/** Makes this a boss that remembers: each hunter, first seen, is given what was kept of them by {@code recall}. */
	public void remembers(final java.util.function.BiConsumer<ServerPlayer, PlayerModel> recall) {
		this.recall = recall;
	}

	private Hunter newHunter() {
		Hunter hunter = new Hunter();
		hunter.trace.sight(this.ferocity.sight());
		hunter.model.insight(this.insight());
		return hunter;
	}

	/** How much of what it learns this boss can use: the later it sees, the less. */
	private double insight() {
		return Math.clamp(1.0 - this.ferocity.sight() / BLIND, 0.3, 1.0);
	}

	/** Ticks a move takes as it really runs (at the runner's tempo). */
	private int real(final BossMove move, final int tick) {
		return this.timing == null ? tick : this.timing.realTicks(move, tick);
	}

	/** Whether a player counts as a hunter: alive, not watching, under the body rules (not creative), and on their feet. */
	public static boolean hunts(final Player player) {
		return player.isAlive() && !player.isSpectator() && BodyService.applies(player) && !life.shizune.mistinn.team.DownService.isDown(player);
	}

	// ── Seeing ────────────────────────────────────────────────────

	/** Watches every hunter in the room the boss can notice (its follow range), and picks whom to go after. */
	public void observe(final ServerLevel level, final Mob boss, final Vec3 centre, final double radius) {
		this.centre = centre;
		this.radius = radius;
		long now = level.getGameTime();
		double notice = boss.getAttributeValue(Attributes.FOLLOW_RANGE);
		// a square room's corners lie further out than its radius: a hunter backed into one is still in the room
		double room = radius * Planner.ROOM_REACH + 4.0;
		List<ServerPlayer> present = level.getPlayers(player -> hunts(player)
			&& player.position().distanceTo(centre) <= room && player.distanceTo(boss) <= notice);
		if (present.isEmpty()) {
			this.target = null;
			if (++this.empty >= FIGHT_END) {
				this.forget();
			}
			return;
		}
		this.empty = 0;
		LivingEntity struck = boss.getLastHurtByMob();
		boolean fresh = boss.tickCount - boss.getLastHurtByMobTimestamp() < GRUDGE;
		for (ServerPlayer player : present) {
			Hunter hunter = this.hunters.computeIfAbsent(player.getUUID(), id -> this.newHunter());
			if (!hunter.recalled && this.recall != null) {
				hunter.recalled = true;
				this.recall.accept(player, hunter.model);
			}
			this.see(player.getUUID(), Observation.of(player, now, hunter.latest), boss.position(), now);
			if (fresh && struck == player) {
				hunter.struckUs = now;
			}
		}
		this.target = this.choose(present, boss, now);
	}

	/** One sighting of a hunter: kept for prediction, and read against the tell being watched. */
	public void see(final UUID id, final Observation observation, final Vec3 boss, final long now) {
		Hunter hunter = this.hunters.computeIfAbsent(id, key -> this.newHunter());
		Observation last = hunter.latest;
		hunter.trace.record(observation);
		hunter.latest = observation;
		if (last != null && observation.health() < last.health()) {
			hunter.hurtAt = now;
		}
		boolean pressed = observation.stamina() < WINDED || observation.health() < HURT || now - hunter.hurtAt < SHAKEN;
		Lesson lesson = this.watch;
		if (lesson != null && lesson.hunter.equals(id) && lesson.read(hunter.model, observation, last, boss, pressed)) {
			this.watch = null;
		}
		double distance = observation.pos().subtract(boss).horizontalDistance();
		hunter.model.at(distance, pressed);
		if (this.watch == null && id.equals(this.target) && now % DISTANCE_EVERY == 0) {
			hunter.model.noteDistance(distance);
		}
	}

	/** Who to go after: the nearest, unless someone has just struck it, or is healing, spent, or on dead legs. */
	private @Nullable UUID choose(final List<ServerPlayer> present, final Mob boss, final long now) {
		UUID best = null;
		double bestScore = Double.NEGATIVE_INFINITY;
		for (ServerPlayer player : present) {
			Hunter hunter = this.hunters.get(player.getUUID());
			Observation seen = hunter.trace.seen(now);
			double score = -boss.distanceTo(player);
			if (now - hunter.struckUs < GRUDGE) {
				score += 4.0;
			}
			if (seen != null) {
				score += seen.action() == PlayerAction.TREAT ? 4.0 : 0.0;
				score += seen.stamina() < 30.0F ? 3.0 : 0.0;
				score += seen.legsGone() ? 3.0 : 0.0;
			}
			// it keeps after whom it is after unless someone else is clearly better
			score += player.getUUID().equals(this.target) ? 2.0 : 0.0;
			if (score > bestScore) {
				bestScore = score;
				best = player.getUUID();
			}
		}
		return best;
	}

	/**
	 * A move has begun (chosen by this brain, or forced): its cooldown starts, a signal it shows binds the next
	 * attack, and a tell it shows is watched against the hunter it was aimed at.
	 */
	public void started(final BossMove move, final int delay, final @Nullable UUID aimedAt, final Vec3 boss, final long now) {
		int length = this.real(move, move.length());
		this.readyAt.put(move.id(), now + length + delay + move.cooldown());
		if (move.kind() == BossMove.Kind.SIGNAL && move.signals() != null) {
			this.signal = move.signals();
			this.signalUntil = now + length + Planner.SIGNAL_TICKS;
		} else if (!move.strikes().isEmpty() && this.signal != null && move.in(this.signal)) {
			this.signal = null;
		}
		if (move.plannable() && move != Planner.WALK) {
			this.planner.commit(move);
		}
		boolean tells = move.kind() == BossMove.Kind.ATTACK || move.kind() == BossMove.Kind.FEINT || !move.strikes().isEmpty();
		if (tells && aimedAt != null) {
			int tell = this.real(move, move.windup());
			long strike = now + tell + delay;
			int swing = this.real(move, move.windup() + move.active()) - tell;
			this.endLesson();
			this.watch = new Lesson(this.planner.family(move), aimedAt, boss, null, now, strike, strike + swing, now + length + delay);
		}
	}

	/** A lesson cut short by the next move still counts what it saw. */
	private void endLesson() {
		Lesson lesson = this.watch;
		Hunter hunter = lesson == null ? null : this.hunters.get(lesson.hunter);
		if (lesson != null && hunter != null) {
			lesson.finish(hunter.model);
		}
		this.watch = null;
	}

	// ── Deciding ──────────────────────────────────────────────────

	/**
	 * Thinks, if this is a moment to: nothing running, a move in the window where it may hand over, or a
	 * movement due for another look. Returns what to begin, or null to carry on (or to walk, when idle and the
	 * plan says so: {@link Planner#WALK}).
	 */
	public @Nullable Decision decide(final ServerLevel level, final Mob boss, final MoveRunner runner, final String phase) {
		long now = level.getGameTime();
		BossMove current = runner.current();
		if (current != null) {
			int replan = Math.max(1, this.ferocity.replan());
			boolean chain = runner.inChainWindow() || current.kind() == BossMove.Kind.MOVEMENT && runner.ticks() % replan == 0;
			if (!chain || this.set.followUps(current, runner.ticks()).isEmpty()) {
				return null;
			}
		}
		Hunter hunter = this.target == null ? null : this.hunters.get(this.target);
		Observation seen = hunter == null ? null : hunter.trace.seen(now);
		if (seen == null) {
			return null;
		}
		Map<String, Integer> cooldowns = new HashMap<>();
		for (Map.Entry<String, Long> ready : this.readyAt.entrySet()) {
			if (ready.getValue() > now) {
				cooldowns.put(ready.getKey(), (int) (ready.getValue() - now));
			}
		}
		String owed = this.signal != null && now < this.signalUntil ? this.signal : null;
		Planner.Situation situation = new Planner.Situation(boss.position(), boss.getYRot(), phase, cooldowns, current, runner.ticks(),
			hunter.model.predict(hunter.trace, now, 0), seen.velocity(), seen.action(), seen.stamina(), hunter.model,
			owed, owed == null ? 0 : (int) (this.signalUntil - now), this.centre, this.radius);
		Planner.Plan plan = this.planner.plan(situation, BUDGET);
		BossMove first = plan.first();
		if (first == null || current != null && first == Planner.WALK) {
			return null;
		}
		return new Decision(first, plan.firstDelay());
	}

	/** The hunter it is after, if any is in its room. */
	public @Nullable UUID target() {
		return this.target;
	}

	/** What it has learned of one hunter this fight, or null if it has not watched them. */
	public @Nullable PlayerModel model(final UUID hunter) {
		Hunter known = this.hunters.get(hunter);
		return known == null ? null : known.model;
	}

	/** The fight is over: everything learned about the hunters goes. */
	public void forget() {
		this.hunters.clear();
		this.readyAt.clear();
		this.target = null;
		this.signal = null;
		this.watch = null;
		this.empty = 0;
		this.planner.forget();
	}
}
