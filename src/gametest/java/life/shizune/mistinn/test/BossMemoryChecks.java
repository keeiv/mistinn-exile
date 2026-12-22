package life.shizune.mistinn.test;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import life.shizune.mistinn.boss.BossBrain;
import life.shizune.mistinn.boss.BossMove;
import life.shizune.mistinn.boss.MoveSet;
import life.shizune.mistinn.boss.Observation;
import life.shizune.mistinn.boss.Planner;
import life.shizune.mistinn.boss.PlayerAction;
import life.shizune.mistinn.boss.PlayerModel;
import life.shizune.mistinn.boss.PlayerTrace;
import life.shizune.mistinn.boss.Response;
import life.shizune.mistinn.keeper.SnufferMoves;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import static life.shizune.mistinn.test.MistinnBossTest.check;

/**
 * What a boss remembers of one hunter, checked on paper: that each habit it counts is told apart from the ones
 * beside it, and that each changes what the planner expects of a move. Two hunters in the same spot who answer
 * differently must be fought differently, or the counting is for nothing.
 */
public final class BossMemoryChecks {
	private static final MoveSet SWEEPS = new MoveSet(List.of(SnufferMoves.SWEEP, SnufferMoves.LEG_SWEEP), List.of());

	private BossMemoryChecks() {
	}

	static void run() {
		whereTheyStoodMatters();
		theLatestAnswerWins();
		onTheTellOrOnTheBlow();
		aHeldBlowCatchesOnlyTheEarly();
		jumpersClearALowSweep();
		greedMakesARecoveryCostly();
		tradersMakeALongTellCostly();
		aLightLevelBelievesLittle();
		theDistanceKeptIsDriftedBackTo();
		aRollInIsNotAStrike();
		aLineIsNotARoll();
		aJumpIsSeen();
		anEarlySwingIsATrade();
		aTakenRecoveryIsCounted();
	}

	/** A family never seen is answered as everything is answered from that spot: near, this hunter trades; far, they run. */
	private static void whereTheyStoodMatters() {
		PlayerModel model = new PlayerModel();
		for (int i = 0; i < 5; i++) {
			model.at(1.5, false);
			model.learn("sweep", Response.TRADE);
			model.at(7.0, false);
			model.learn("thrust", Response.RUN);
		}
		Map<Response, Double> near = model.responses("hook", 1.5);
		Map<Response, Double> far = model.responses("hook", 7.0);
		check(near.get(Response.TRADE) > near.get(Response.RUN) * 2.0, "near, a trader is expected to trade: " + near);
		check(far.get(Response.RUN) > far.get(Response.TRADE) * 2.0, "far, the same hunter is expected to run: " + far);
		double total = 0.0;
		for (double p : near.values()) {
			total += p;
		}
		check(Math.abs(total - 1.0) < 1.0E-9, "the answers add up to one, not " + total);
	}

	/** A hunter who changes their answer is believed within a few tells. */
	private static void theLatestAnswerWins() {
		PlayerModel model = new PlayerModel();
		for (int i = 0; i < 8; i++) {
			model.learn("sweep", Response.ROLL_LEFT);
		}
		for (int i = 0; i < 5; i++) {
			model.learn("sweep", Response.ROLL_RIGHT);
		}
		Map<Response, Double> now = model.responses("sweep");
		check(now.get(Response.ROLL_RIGHT) > now.get(Response.ROLL_LEFT), "five rolls right after eight left: right is the likelier now, " + now);
	}

	/** One who rolls four ticks into every tell goes by the tell; one who rolls five before every blow goes by the blow. */
	private static void onTheTellOrOnTheBlow() {
		PlayerModel early = new PlayerModel();
		PlayerModel late = new PlayerModel();
		for (int windup : new int[] {10, 14, 18, 22, 12, 20}) {
			early.learnRoll("sweep", 4, windup - 4);
			late.learnRoll("sweep", windup - 5, 5);
		}
		check(early.rollsOnTheTell() > 0.9, "the same count after every tell is rolling on the tell: " + early.rollsOnTheTell());
		check(late.rollsOnTheTell() < 0.1, "the same count before every blow is rolling on the blow: " + late.rollsOnTheTell());
	}

	/** Holding a blow finds the early roller's dodge spent, and gains nothing on one who waits for the blow. */
	private static void aHeldBlowCatchesOnlyTheEarly() {
		PlayerModel early = new PlayerModel();
		PlayerModel late = new PlayerModel();
		for (int windup : new int[] {10, 14, 18, 22, 12, 20}) {
			early.learnRoll("sweep", 4, windup - 4);
			late.learnRoll("sweep", windup - 5, 5);
		}
		double earlyPlain = early.dodge("sweep", 10, 0, 10);
		double earlyHeld = early.dodge("sweep", 10, 8, 10);
		double lateHeld = late.dodge("sweep", 16, 8, 10);
		check(earlyPlain > 0.7, "a ten-tick tell falls inside an early roll: " + earlyPlain);
		check(earlyHeld < 0.25, "held eight ticks more, it falls after the roll: " + earlyHeld);
		check(lateHeld > 0.7, "one who waits for the blow dodges it however long it is held: " + lateHeld);
	}

	/** A hunter who jumps tells is expected to clear the leg sweep, and still to be caught by the high one. */
	private static void jumpersClearALowSweep() {
		PlayerModel jumper = new PlayerModel();
		for (int i = 0; i < 8; i++) {
			jumper.learn("legsweep", Response.JUMP);
			jumper.learn("sweep", Response.JUMP);
			jumper.learnJump("legsweep", 6, 4);
			jumper.learnJump("sweep", 12, 4);
		}
		Planner planner = new Planner(SWEEPS, RandomSource.create(1));
		Vec3 spot = new Vec3(0.0, 0.0, 3.0);
		double lowFresh = planner.landing(at(spot, new PlayerModel()), SnufferMoves.LEG_SWEEP);
		double lowJumper = planner.landing(at(spot, jumper), SnufferMoves.LEG_SWEEP);
		double highJumper = planner.landing(at(spot, jumper), SnufferMoves.SWEEP);
		check(lowJumper < lowFresh - 0.3, "a jumper clears the leg sweep: " + lowJumper + " against " + lowFresh);
		check(highJumper > lowJumper + 0.3, "and is still caught by the sweep at chest height: " + highJumper + " against " + lowJumper);
	}

	/** One who takes every recovery at once, for three swings, makes a slow recovery cost more than one who never does. */
	private static void greedMakesARecoveryCostly() {
		PlayerModel greedy = new PlayerModel();
		PlayerModel shy = new PlayerModel();
		for (int i = 0; i < 6; i++) {
			greedy.learnOpening("sweep", true, 2, 3);
			shy.learnOpening("sweep", false, 0, 0);
		}
		check(greedy.punishes("sweep") > 0.8 && greedy.greed("sweep") > 2.5 && greedy.counterDelay("sweep") <= 3,
			"six recoveries taken at once for three swings: " + greedy.punishes("sweep") + " " + greedy.greed("sweep") + " " + greedy.counterDelay("sweep"));
		check(shy.punishes("sweep") < 0.1, "six recoveries let go: " + shy.punishes("sweep"));
		check(Math.abs(greedy.punishes("hook") - greedy.punishes("sweep")) < 1.0E-9, "a family never seen is taken as the rest are");
		Planner planner = new Planner(SWEEPS, RandomSource.create(1));
		Vec3 spot = new Vec3(0.0, 0.0, 2.5);
		double fromGreedy = planner.exposure(at(spot, greedy), SnufferMoves.SWEEP);
		double fromFresh = planner.exposure(at(spot, new PlayerModel()), SnufferMoves.SWEEP);
		double fromShy = planner.exposure(at(spot, shy), SnufferMoves.SWEEP);
		check(fromGreedy > fromFresh * 2.0, "the sweep's recovery costs far more against the greedy: " + fromGreedy + " against " + fromFresh);
		check(fromShy < fromFresh * 0.5, "and far less against one who never takes it: " + fromShy + " against " + fromFresh);
	}

	/** One who swings into tells makes the long tell the costly one. */
	private static void tradersMakeALongTellCostly() {
		PlayerModel trader = new PlayerModel();
		for (int i = 0; i < 8; i++) {
			trader.learn("sweep", Response.TRADE);
			trader.learn("legsweep", Response.TRADE);
			trader.noteTrade(4);
		}
		Planner planner = new Planner(SWEEPS, RandomSource.create(1));
		Vec3 spot = new Vec3(0.0, 0.0, 2.5);
		double longTell = planner.exposure(at(spot, trader), SnufferMoves.SWEEP) - planner.exposure(at(spot, new PlayerModel()), SnufferMoves.SWEEP);
		double shortTell = planner.exposure(at(spot, trader), SnufferMoves.LEG_SWEEP) - planner.exposure(at(spot, new PlayerModel()), SnufferMoves.LEG_SWEEP);
		check(longTell > 0.1, "a trader makes the sweep's long tell cost more: " + longTell);
		check(longTell > shortTell, "and more than the quick leg sweep's: " + longTell + " against " + shortTell);
	}

	/** At the lightest level the same six rolls are counted and little is made of them. */
	private static void aLightLevelBelievesLittle() {
		PlayerModel model = new PlayerModel();
		for (int i = 0; i < 6; i++) {
			model.learn("sweep", Response.ROLL_LEFT);
		}
		double keen = model.responses("sweep").get(Response.ROLL_LEFT);
		model.insight(0.3);
		double dull = model.responses("sweep").get(Response.ROLL_LEFT);
		check(keen > 0.6 && dull < keen - 0.15, "a boss that believes little expects the left roll less: " + dull + " against " + keen);
	}

	/** A hunter seen keeping seven blocks off is expected back there once left alone. */
	private static void theDistanceKeptIsDriftedBackTo() {
		PlayerModel model = new PlayerModel();
		Vec3 near = new Vec3(0.0, 0.0, 3.0);
		check(model.drift(Vec3.ZERO, near, 40).distanceTo(near) < 1.0E-9, "nothing seen, nothing is assumed");
		for (int i = 0; i < 8; i++) {
			model.noteDistance(7.0);
		}
		check(model.drift(Vec3.ZERO, near, 5).distanceTo(near) < 1.0E-9, "for a moment they stand their ground");
		double later = model.drift(Vec3.ZERO, near, 40).z;
		check(later > 5.0 && later <= 7.0, "two seconds on they are most of the way back to seven: " + later);
	}

	/** A roll in past the boss is its own answer: it used to be counted as striking back. */
	private static void aRollInIsNotAStrike() {
		Map<Response, Double> seen = watch(6, (t, hunter) -> {
			boolean rolling = t >= 6 && t < 12;
			Vec3 pos = t < 6 ? new Vec3(0.0, 0.0, 3.5) : new Vec3(0.0, 0.0, 3.5 - 0.55 * Math.min(6, t - 5));
			return new Observation(0, pos, Vec3.ZERO, 180.0F, rolling ? PlayerAction.ROLL : PlayerAction.IDLE, 100.0F, false, 3.0);
		});
		check(seen.get(Response.ROLL_IN) > 0.6, "six rolls in toward the boss: " + seen);
	}

	/** A skytow line is faster than any roll and is not one: it covers no blow, and what it leaves them flying at is no run. */
	private static void aLineIsNotARoll() {
		for (int way : new int[] {1, -1}) {
			Map<Response, Double> seen = watch(6, (t, hunter) -> {
				boolean towed = t >= 6 && t < 13;
				Vec3 pos = new Vec3(0.0, towed ? 1.0 : 0.0, 3.5 + way * 1.1 * Math.clamp(t - 5, 0, 7));
				return new Observation(0, pos, Vec3.ZERO, 180.0F, towed ? PlayerAction.TOW : PlayerAction.IDLE, 100.0F, false, 3.0, towed, Observation.NO_SWING, 1.0F);
			});
			Response expected = way > 0 ? Response.TOW_OUT : Response.TOW_IN;
			check(seen.get(expected) > 0.6, "six lines cast " + (way > 0 ? "away" : "in past the boss") + ": " + seen);
		}
		PlayerTrace trace = new PlayerTrace();
		trace.sight(0);
		for (int t = 0; t < 4; t++) {
			trace.record(new Observation(t, new Vec3(0.0, 1.0, 3.0 + 1.15 * t), new Vec3(0.0, 0.0, 1.15), 180.0F, PlayerAction.TOW, 100.0F, false, 3.0));
		}
		double far = new PlayerModel().predict(trace, 3, 20).z;
		check(far > 7.0 && far < 13.0, "a second on, the line's end is where it was going, not twenty blocks past it: " + far);
	}

	/** Feet off the ground a few ticks into the tell, with no roll: a jump. */
	private static void aJumpIsSeen() {
		Map<Response, Double> seen = watch(6, (t, hunter) -> {
			boolean up = t >= 8 && t < 18;
			Vec3 pos = new Vec3(0.0, up ? 0.6 : 0.0, 3.5);
			return new Observation(0, pos, Vec3.ZERO, 180.0F, PlayerAction.IDLE, 100.0F, false, 3.0, up, Observation.NO_SWING, 1.0F);
		});
		check(seen.get(Response.JUMP) > 0.6, "six jumps over the sweep: " + seen);
	}

	/** An arm that starts swinging before the blow has fallen: a trade. */
	private static void anEarlySwingIsATrade() {
		Map<Response, Double> seen = watch(6, (t, hunter) -> {
			int swing = t >= 9 && t < 15 ? (t - 9) * 16 : Observation.NO_SWING;
			return new Observation(0, new Vec3(0.0, 0.0, 2.5), Vec3.ZERO, 180.0F, swing == Observation.NO_SWING ? PlayerAction.IDLE : PlayerAction.SWING,
				100.0F, false, 3.0, false, swing, 1.0F);
		});
		check(seen.get(Response.TRADE) > 0.6, "six swings into the tell: " + seen);
	}

	/** Two swings begun in the recovery, from within reach: the opening is taken, soon, and for two. */
	private static void aTakenRecoveryIsCounted() {
		BossBrain brain = new BossBrain(SnufferMoves.SET, new Planner(SnufferMoves.SET, RandomSource.create(1)));
		UUID hunter = UUID.randomUUID();
		BossMove sweep = SnufferMoves.SWEEP;
		int recovery = sweep.windup() + sweep.active();
		long time = 0;
		for (int round = 0; round < 6; round++) {
			brain.started(sweep, 0, hunter, Vec3.ZERO, time);
			for (int t = 0; t < sweep.length(); t++) {
				int into = t - recovery - 3;
				int swing = into >= 0 && into < 12 ? into % 6 * 16 : Observation.NO_SWING;
				brain.see(hunter, new Observation(time, new Vec3(0.0, 0.0, 2.5), Vec3.ZERO, 180.0F, PlayerAction.IDLE, 100.0F, false, 3.0, false, swing, 1.0F),
					Vec3.ZERO, time);
				time++;
			}
		}
		PlayerModel model = brain.model(hunter);
		check(model != null, "the brain keeps a model of the hunter it watched");
		// a brain at the plain level believes about seven tenths of what it saw
		check(model.punishes("sweep") > 0.65, "six recoveries taken: " + model.punishes("sweep"));
		check(model.greed("sweep") > 1.5, "two swings each time: " + model.greed("sweep"));
		check(model.counterDelay("sweep") >= 2 && model.counterDelay("sweep") <= 7, "three ticks in: " + model.counterDelay("sweep"));
	}

	/** One sighting of a hunter at tick {@code t} of a sweep; its time is filled in by {@link #watch}. */
	@FunctionalInterface
	private interface Sighting {
		Observation at(int t, UUID hunter);
	}

	/** Shows a brain {@code rounds} sweeps with the hunter doing the same thing each time; returns what it then expects of a sweep. */
	private static Map<Response, Double> watch(final int rounds, final Sighting sighting) {
		BossBrain brain = new BossBrain(SnufferMoves.SET, new Planner(SnufferMoves.SET, RandomSource.create(1)));
		UUID hunter = UUID.randomUUID();
		long time = 0;
		for (int round = 0; round < rounds; round++) {
			brain.started(SnufferMoves.SWEEP, 0, hunter, Vec3.ZERO, time);
			Vec3 last = null;
			for (int t = 0; t < SnufferMoves.SWEEP.length(); t++) {
				Observation o = sighting.at(t, hunter);
				Vec3 velocity = last == null ? Vec3.ZERO : o.pos().subtract(last);
				brain.see(hunter, new Observation(time, o.pos(), velocity, o.yaw(), o.action(), o.stamina(), o.legsGone(), o.reach(), o.airborne(), o.swing(),
					o.health()), Vec3.ZERO, time);
				last = o.pos();
				time++;
			}
		}
		PlayerModel model = brain.model(hunter);
		check(model != null, "the brain keeps a model of the hunter it watched");
		return model.responses("sweep");
	}

	private static Planner.Situation at(final Vec3 hunter, final PlayerModel model) {
		return new Planner.Situation(Vec3.ZERO, 0.0F, "light", Map.of(), null, 0, hunter, Vec3.ZERO, PlayerAction.IDLE, 100.0F, model, null, 0, Vec3.ZERO, 12.0);
	}
}
