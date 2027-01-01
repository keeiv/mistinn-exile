package life.shizune.mistinn.test;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import life.shizune.mistinn.boss.PlayerAction;
import life.shizune.mistinn.boss.Response;
import life.shizune.mistinn.path.ApostleChoice;
import life.shizune.mistinn.path.ApostleChoice.After;
import life.shizune.mistinn.path.ApostleChoice.Answer;
import life.shizune.mistinn.path.ApostleChoice.Situation;
import life.shizune.mistinn.path.ApostleMove;
import net.minecraft.util.RandomSource;

/**
 * How 3412 decides ({@link ApostleChoice}), checked on paper: that they fight as a hunter would. What cannot reach
 * is left alone and what can is answered; an arm left out, a wound being tended and a hunter who keeps rolling the
 * same way each change the blow that comes; a blow that lands is followed and one that misses is not; and the less
 * they see, the more often they read it wrong. A move that crosses the floor is thrown as far as the other stands, and
 * not at one it cannot find; a longer weapon is gone in on while it is out.
 */
final class ApostleChoiceChecks {
	private static final int DRAWS = 400;
	private static final Map<Response, Double> STANDS = Map.of(Response.STAY, 1.0);

	private ApostleChoiceChecks() {
	}

	static void run() {
		whatCannotReachIsLeftAlone();
		aGuardThatKeepsBeingWastedIsRaisedLess();
		anArmLeftOutIsGoneInOn();
		aWoundBeingTendedIsCrossedTo();
		theSameAnswerChangesTheBlow();
		neverTheSameBlowTwiceRunning();
		aHitIsFollowedAndAMissIsNot();
		theLessSeenTheWiderTheChoice();
		whatCrossesGroundReachesOrIsNotThrown();
		aLongWeaponIsGoneInOn();
	}

	/** A hunter with a blade, standing ready and turned this way, {@code distance} off. */
	private static Situation ready(final double distance, final double sharp) {
		return new Situation(distance, 3.3, true, PlayerAction.IDLE, 100.0F, 40, 12, 0.0, 0, false, sharp);
	}

	private static double share(final Predicate<RandomSource> happens) {
		int count = 0;
		for (long seed = 0; seed < DRAWS; seed++) {
			// seeds next to each other begin almost alike: spread them out
			if (happens.test(RandomSource.create(seed * 0x9E3779B97F4A7C15L + 0x632BE59BD9B4E019L))) {
				count++;
			}
		}
		return count / (double) DRAWS;
	}

	private static double blows(final Situation s, final Map<Response, Double> answers, final List<ApostleMove> recent, final Predicate<ApostleMove> which) {
		return share(random -> {
			ApostleMove move = ApostleChoice.blow(s, any -> answers, any -> 0.5, recent, true, random);
			return move != null && which.test(move);
		});
	}

	private static void whatCannotReachIsLeftAlone() {
		check(share(random -> ApostleChoice.answer(ready(6.0, 0.6), 0.8, false, random) != Answer.NONE) == 0.0, "a swing that would fall short is not dodged");
		Situation turned = new Situation(2.5, 3.3, false, PlayerAction.IDLE, 100.0F, 40, 12, 0.0, 0, false, 0.6);
		check(share(random -> ApostleChoice.answer(turned, 0.8, false, random) != Answer.NONE) == 0.0, "nor is one from a hunter looking elsewhere");
		Situation spent = new Situation(2.5, 3.3, true, PlayerAction.IDLE, 100.0F, 3, 12, 0.0, 0, false, 0.6);
		check(ApostleChoice.threat(spent) < ApostleChoice.ALARM, "nor one from an arm that has only just swung");
		check(share(random -> ApostleChoice.answer(ready(2.5, 0.6), 0.8, false, random) != Answer.NONE) == 1.0, "a ready arm in reach is answered");
		check(share(random -> ApostleChoice.answer(ready(2.5, 0.6), 0.8, true, random) == Answer.GUARD) < 0.02, "and a heavy blow is not taken on the guard");
		Situation flailing = new Situation(4.2, 3.3, true, PlayerAction.SWING, 100.0F, 1, 12, 0.0, 4, false, 0.6);
		Situation waiting = new Situation(4.2, 3.3, true, PlayerAction.IDLE, 100.0F, 40, 12, 0.0, 4, false, 0.6);
		check(ApostleChoice.threat(flailing) >= ApostleChoice.ALARM && ApostleChoice.threat(waiting) == 0.0,
			"a hunter swinging over and over just past their reach is taken for one about to step in, and one standing there is not");
		Situation closing = new Situation(4.6, 3.3, true, PlayerAction.SPRINT, 100.0F, 40, 12, 0.25, 0, false, 0.6);
		check(ApostleChoice.threat(closing) >= ApostleChoice.ALARM, "a hunter running in is seen coming before they are in reach");
		Situation onTheBeat = new Situation(2.5, 3.3, true, PlayerAction.IDLE, 100.0F, 9, 12, 0.0, 9, false, 0.6);
		Situation offTheBeat = new Situation(2.5, 3.3, true, PlayerAction.IDLE, 100.0F, 9, 12, 0.0, 30, false, 0.6);
		check(ApostleChoice.threat(onTheBeat) > ApostleChoice.threat(offTheBeat), "a hunter who swings to a beat is expected on it");
	}

	private static void aGuardThatKeepsBeingWastedIsRaisedLess() {
		double trusted = share(random -> ApostleChoice.answer(ready(2.0, 0.6), 1.2, false, random) == Answer.GUARD);
		double wasted = share(random -> ApostleChoice.answer(ready(2.0, 0.6), 0.2, false, random) == Answer.GUARD);
		check(trusted > 0.5 && wasted < 0.1, "a guard that keeps meeting nothing is raised less: " + trusted + " then " + wasted);
		double edge = share(random -> ApostleChoice.answer(ready(3.2, 0.6), 0.5, false, random) == Answer.OUT);
		double close = share(random -> ApostleChoice.answer(ready(1.5, 0.6), 0.5, false, random) == Answer.OUT);
		check(edge > close + 0.2, "at the edge of their reach a step back is enough: " + edge + " against " + close);
	}

	private static void anArmLeftOutIsGoneInOn() {
		Situation out = new Situation(3.0, 3.3, true, PlayerAction.SWING, 100.0F, 2, 12, 0.0, 0, false, 0.6);
		double quickWhenOut = blows(out, STANDS, List.of(), move -> ApostleChoice.first(move) <= 8);
		double quickWhenReady = blows(ready(3.0, 0.6), STANDS, List.of(), move -> ApostleChoice.first(move) <= 8);
		check(quickWhenOut > 0.85 && quickWhenOut > quickWhenReady, "an arm left out is answered with what gets there first: " + quickWhenOut + " against " + quickWhenReady);
		Situation winded = new Situation(3.0, 3.3, true, PlayerAction.IDLE, 5.0F, 40, 12, 0.0, 0, false, 0.6);
		double strings = blows(winded, STANDS, List.of(), move -> move.hits.size() >= 3);
		check(strings > blows(ready(3.0, 0.6), STANDS, List.of(), move -> move.hits.size() >= 3), "a hunter out of breath gets the long strings");
		Situation rolling = new Situation(3.0, 3.3, true, PlayerAction.ROLL, 60.0F, 40, 12, 0.0, 0, false, 0.6);
		check(blows(rolling, STANDS, List.of(), move -> ApostleChoice.first(move) >= 13 || allRound(move)) > 0.8,
			"a hunter mid-roll is met as they come up or by a cut that comes all round, not cut at through the roll");
	}

	/** Whether any cut of a blow comes all the way round: whatever arm it is made with, now or later. */
	private static boolean allRound(final ApostleMove move) {
		return move.hits.stream().anyMatch(hit -> hit.arc() >= 360.0F);
	}

	private static void aWoundBeingTendedIsCrossedTo() {
		Situation tending = new Situation(8.0, 3.3, false, PlayerAction.TREAT, 100.0F, 40, 12, 0.0, 0, false, 0.6);
		check(blows(tending, STANDS, List.of(), move -> move == ApostleMove.SPEAR_LUNGE || move == ApostleMove.LEAP_CLEAVE) == 1.0,
			"a hunter tending a wound across the room is crossed to");
		check(ApostleChoice.blow(ready(30.0, 0.6), any -> STANDS, any -> 0.5, List.of(), true, RandomSource.create(1)) == null, "nothing reaches across thirty blocks");
		check(ApostleChoice.blow(ready(14.0, 0.6), any -> STANDS, any -> 0.5, List.of(), false, RandomSource.create(1)) == null, "and a leap needs the ground under it");
	}

	private static void theSameAnswerChangesTheBlow() {
		Map<Response, Double> rollsAside = new EnumMap<>(Response.class);
		rollsAside.put(Response.ROLL_LEFT, 0.9);
		rollsAside.put(Response.STAY, 0.1);
		double against = blows(ready(3.2, 0.6), rollsAside, List.of(), ApostleChoiceChecks::allRound);
		double plain = blows(ready(3.2, 0.6), STANDS, List.of(), ApostleChoiceChecks::allRound);
		check(against > plain + 0.2, "a hunter who keeps rolling aside gets the cuts that come all round: " + against + " against " + plain);
		Map<Response, Double> rollsBack = Map.of(Response.ROLL_BACK, 0.9, Response.STAY, 0.1);
		Predicate<ApostleMove> longOnes = move -> move == ApostleMove.SPEAR_TRIPLE || move == ApostleMove.REAPER_SPIN || move == ApostleMove.BLADE_STRING;
		check(blows(ready(3.6, 0.6), rollsBack, List.of(), longOnes) > blows(ready(3.6, 0.6), STANDS, List.of(), longOnes),
			"and one who keeps rolling back gets the ones that follow");
		double kept = share(random -> ApostleChoice.blow(ready(3.0, 0.6), any -> STANDS, move -> move == ApostleMove.CROSS_CUT ? 1.0 : 0.0, List.of(), true, random)
			== ApostleMove.CROSS_CUT);
		check(kept > blows(ready(3.0, 0.6), STANDS, List.of(), move -> move == ApostleMove.CROSS_CUT), "a blow that has been landing is made more than one that has not");
	}

	private static void neverTheSameBlowTwiceRunning() {
		for (ApostleMove last : List.of(ApostleMove.CROSS_CUT, ApostleMove.BLADE_STRING, ApostleMove.DAGGER_DANCE)) {
			check(blows(ready(3.0, 0.6), STANDS, List.of(last), move -> move == last) < 0.03, last + " is not made twice running");
		}
	}

	private static void aHitIsFollowedAndAMissIsNot() {
		Situation s = new Situation(3.0, 3.3, true, PlayerAction.IDLE, 100.0F, 3, 12, 0.0, 0, false, 0.6);
		double on = share(random -> ApostleChoice.after(true, 0.1, s, false, random) == After.ON);
		double out = share(random -> ApostleChoice.after(false, 0.8, s, false, random) == After.OUT);
		check(on > 0.6, "a blow that lands on a hunter who does not answer is followed: " + on);
		check(out > 0.6, "a blow that misses a hunter who answers is got away from: " + out);
		check(share(random -> ApostleChoice.after(true, 0.9, s, false, random) == After.ON) < on, "and a hunter who strikes back after every blow is given less of it");
		check(share(random -> ApostleChoice.after(false, 0.1, s, false, random) == After.FLICK) == 0.0, "the blade is not wiped after a miss");
	}

	private static void theLessSeenTheWiderTheChoice() {
		Situation out = new Situation(3.0, 3.3, true, PlayerAction.SWING, 100.0F, 2, 12, 0.0, 0, false, 0.95);
		Situation dull = new Situation(3.0, 3.3, true, PlayerAction.SWING, 100.0F, 2, 12, 0.0, 0, false, 0.2);
		Predicate<ApostleMove> best = move -> ApostleChoice.first(move) <= 8;
		double sharp = blows(out, STANDS, List.of(), best);
		double wide = blows(dull, STANDS, List.of(), best);
		check(sharp > wide && wide < 0.97, "read dully, the wrong blow is sometimes made: " + sharp + " against " + wide);
	}

	private static void whatCrossesGroundReachesOrIsNotThrown() {
		for (double off : new double[] {3.5, 5.0, 7.0, ApostleChoice.LUNGE_FAR}) {
			// 4.3 is what the lunge carries thrown as written, 3.1 how far its point finds a body from there
			double carried = ApostleChoice.drive(ApostleMove.SPEAR_LUNGE, off) * 4.3;
			check(carried <= off - 0.6 && off - carried <= 3.1, "a lunge at " + off + " arrives before them and in reach, not short and not through: carried " + carried);
		}
		check(ApostleChoice.fit(ApostleMove.SPEAR_LUNGE, ApostleChoice.LUNGE_FAR + 1.0) == 0.0 && ApostleChoice.fit(ApostleMove.LEAP_CLEAVE, ApostleChoice.LEAP_FAR + 1.0) == 0.0,
			"neither is chosen for one it could not cross to");
		check(ApostleChoice.reaches(ApostleMove.SPEAR_LUNGE, 6.0, 0.0) && !ApostleChoice.reaches(ApostleMove.SPEAR_LUNGE, 11.0, 0.0),
			"a lunge at one gone out of its length is not thrown");
		check(!ApostleChoice.reaches(ApostleMove.SPEAR_LUNGE, 6.0, 3.0) && !ApostleChoice.reaches(ApostleMove.LEAP_CLEAVE, 9.0, 4.0),
			"nor is either at one standing well above them");
		check(!ApostleChoice.reaches(ApostleMove.LEAP_CLEAVE, 15.0, 0.0) && ApostleChoice.reaches(ApostleMove.LEAP_CLEAVE, 10.0, -2.0), "a leap goes down to one below, and not past its length");
		check(ApostleChoice.reaches(ApostleMove.CROSS_CUT, 9.0, 0.0), "a short cut is thrown all the same: one who backed out of it has earned the opening");
		// the riposte carries a block thrown as written, and its cut finds a body 3.9 from there
		for (double off : new double[] {2.0, 4.0, 5.4}) {
			check(off - ApostleChoice.drive(ApostleMove.RIPOSTE, off) * 1.0 <= 3.9, "a riposte reaches back along a weapon " + off + " long");
		}
		check(ApostleChoice.drive(ApostleMove.CROSS_CUT, 9.0) == 1.0, "every other move is thrown as written");
	}

	private static void aLongWeaponIsGoneInOn() {
		// a spear: reach 4.8 to the body's side, eighteen ticks from one thrust to the next
		Situation thrust = new Situation(5.0, 4.8, true, PlayerAction.SWING, 100.0F, 1, 18, 0.0, 0, false, 0.6);
		Situation readyAgain = new Situation(5.0, 4.8, true, PlayerAction.IDLE, 100.0F, 17, 18, 0.0, 0, false, 0.6);
		Situation late = new Situation(5.0, 4.8, true, PlayerAction.SWING, 100.0F, 9, 18, 0.0, 0, false, 0.6);
		check(ApostleChoice.rush(thrust), "a spear just thrust from beyond their blows is gone in on");
		check(!ApostleChoice.rush(readyAgain) && !ApostleChoice.rush(late), "but not once it is ready again, nor with too little of the time left");
		Situation far = new Situation(9.0, 4.8, true, PlayerAction.SWING, 100.0F, 1, 18, 0.0, 0, false, 0.6);
		check(!ApostleChoice.rush(far), "nor from further off than can be walked in that time");
		Situation near = new Situation(3.0, 4.8, true, PlayerAction.SWING, 100.0F, 1, 18, 0.0, 0, false, 0.6);
		check(!ApostleChoice.rush(near), "inside it already there is nothing to walk");
		Situation blade = new Situation(4.4, 3.5, true, PlayerAction.SWING, 100.0F, 3, 12, 0.0, 0, false, 0.6);
		check(!ApostleChoice.rush(blade), "a quick blade is back before they could be there");
		Situation dull = new Situation(5.0, 4.8, true, PlayerAction.SWING, 100.0F, 1, 18, 0.0, 0, false, 0.2);
		Situation sharp = new Situation(5.0, 4.8, true, PlayerAction.SWING, 100.0F, 4, 18, 0.0, 0, false, 0.95);
		check(!ApostleChoice.rush(dull) && ApostleChoice.rush(sharp), "read dully the chance is let go; read sharply it is taken even a little late");
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError(what);
		}
	}
}
