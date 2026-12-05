package life.shizune.mistinn.test;

import life.shizune.mistinn.client.anim.Clip;
import life.shizune.mistinn.path.ApostleBind;
import life.shizune.mistinn.path.ApostleMove;
import life.shizune.mistinn.path.BladeBind;
import life.shizune.mistinn.path.BladeBind.State;
import life.shizune.mistinn.path.BladeBind.Terms;
import life.shizune.mistinn.path.BladeBind.Verdict;
import net.minecraft.util.RandomSource;

/**
 * 鎖刃 on paper ({@link BladeBind}): only an answer to the present asking, with a key there is, inside its time, comes
 * to anything; whatever else arrives is nothing and never a wrong answer; what is asked never repeats itself; the
 * hardest terms ask more and wait less; and every take both bodies need is there, each asking starting from where
 * the edges met.
 */
final class BladeBindChecks {
	private BladeBindChecks() {
	}

	static void run() {
		onlyAnAnswerToWhatIsAskedCounts();
		whatIsAskedNeverRepeats();
		theTermsDiffer();
		theTakesAreThere();
	}

	/** A holding asking push, turn, slip from tick 100, waiting 18 each, at this asking and standing. */
	private static State held(final int index, final long asked, final int outcome) {
		int keys = BladeBind.PUSH | BladeBind.TURN << 2 | BladeBind.SLIP << 4;
		return new State(100L, 7, 42, keys, 3, index, asked, 18, 0, outcome, 0.0F);
	}

	private static void onlyAnAnswerToWhatIsAskedCounts() {
		State first = held(0, 100L, BladeBind.HELD);
		check(BladeBind.judge(first, 106L, 7, 0, BladeBind.PUSH) == Verdict.ANSWERED, "the right key in time is an answer, and more is asked");
		check(BladeBind.judge(held(2, 140L, BladeBind.HELD), 146L, 7, 2, BladeBind.SLIP) == Verdict.BROKEN, "the last right answer breaks it");
		check(BladeBind.judge(first, 106L, 7, 0, BladeBind.TURN) == Verdict.CUT, "the wrong key is a wrong answer");
		check(BladeBind.judge(null, 106L, 7, 0, BladeBind.PUSH) == Verdict.IGNORED, "an answer to no holding is nothing");
		check(BladeBind.judge(first, 106L, 6, 0, BladeBind.TURN) == Verdict.IGNORED, "an answer to another holding is nothing, right or wrong");
		check(BladeBind.judge(first, 106L, 7, 1, BladeBind.TURN) == Verdict.IGNORED, "an answer to an asking not yet come is nothing");
		check(BladeBind.judge(held(1, 110L, BladeBind.HELD), 114L, 7, 0, BladeBind.PUSH) == Verdict.IGNORED, "an answer sent twice is nothing the second time");
		check(BladeBind.judge(first, 106L, 7, 0, -1) == Verdict.IGNORED && BladeBind.judge(first, 106L, 7, 0, BladeBind.KEYS) == Verdict.IGNORED
			&& BladeBind.judge(first, 106L, 7, 0, Integer.MAX_VALUE) == Verdict.IGNORED, "a key there is not is nothing");
		check(BladeBind.judge(first, 100L + BladeBind.OPEN - 1, 7, 0, BladeBind.TURN) == Verdict.IGNORED, "a key already down as it is asked is nothing, even the wrong one");
		check(BladeBind.judge(first, 100L + BladeBind.OPEN, 7, 0, BladeBind.PUSH) == Verdict.ANSWERED, "from the tick it opens it counts");
		check(BladeBind.judge(first, 118L, 7, 0, BladeBind.PUSH) == Verdict.ANSWERED, "on the last tick it still counts");
		check(BladeBind.judge(first, 119L, 7, 0, BladeBind.PUSH) == Verdict.IGNORED && BladeBind.judge(first, 119L, 7, 0, BladeBind.TURN) == Verdict.IGNORED,
			"past its time an answer is nothing: the time itself settles it");
		check(!BladeBind.due(first, 118L) && BladeBind.due(first, 119L), "and the time settles it the tick after the last");
		for (int outcome = BladeBind.BROKEN; outcome <= BladeBind.LET_GO; outcome++) {
			State settled = held(0, 100L, outcome);
			check(BladeBind.judge(settled, 106L, 7, 0, BladeBind.PUSH) == Verdict.IGNORED && BladeBind.judge(settled, 106L, 7, 0, BladeBind.TURN) == Verdict.IGNORED
				&& !BladeBind.due(settled, 400L), "once settled nothing settles it again: " + outcome);
		}
		check(!BladeBind.due(null, 400L), "no holding is never due");
	}

	private static void whatIsAskedNeverRepeats() {
		RandomSource random = RandomSource.create(3412L);
		int[] seen = new int[BladeBind.KEYS];
		for (int round = 0; round < 400; round++) {
			int asks = 3 + round % 2;
			int keys = BladeBind.asked(random, asks);
			State state = new State(0L, 1, 1, keys, asks, 0, 0L, 18, 0, BladeBind.HELD, 0.0F);
			for (int i = 0; i < asks; i++) {
				check(state.key(i) >= 0 && state.key(i) < BladeBind.KEYS, "what is asked is one of the three");
				check(i == 0 || state.key(i) != state.key(i - 1), "and never the same thing twice running");
				seen[state.key(i)]++;
			}
		}
		for (int key = 0; key < BladeBind.KEYS; key++) {
			check(seen[key] > 200, "each of the three is asked about as often as the others: " + key + " " + seen[key]);
		}
	}

	private static void theTermsDiffer() {
		check(Terms.NIGHTMARE.asks() > Terms.SPAR.asks() && Terms.NIGHTMARE.window() < Terms.SPAR.window(), "the hardest fight asks more and waits less");
		check(Terms.NIGHTMARE.cut() > Terms.SPAR.cut() && Terms.NIGHTMARE.heave() > Terms.SPAR.heave() && Terms.NIGHTMARE.cooldown() < Terms.SPAR.cooldown(),
			"and costs more, more often");
		check(Terms.NIGHTMARE.window() - BladeBind.OPEN >= 6 && Terms.SPAR.window() - BladeBind.OPEN >= 12, "with time enough to see it and answer");
		check(Terms.SPAR.most() < ApostleMove.BIND_HOLD.length && Terms.NIGHTMARE.most() < ApostleMove.BIND_HOLD.length, "and the holding outlasts all of its askings");
		check(life.shizune.mistinn.duel.DuelLevel.SPAR.apostleBind == Terms.SPAR && life.shizune.mistinn.duel.DuelLevel.NIGHTMARE.apostleBind == Terms.NIGHTMARE
			&& life.shizune.mistinn.duel.DuelLevel.TRIAL.apostleBind == null, "each fight is fought on its own terms, and the lightest has none");
		check(BladeBind.COUNTER_AT < BladeBind.AFTER && BladeBind.AFTER < ApostleMove.BIND_BROKEN.length && ApostleBind.CUT_AT < BladeBind.AFTER,
			"what comes of it lands while it is still being played out");
		check(ApostleBind.CATCH < ApostleMove.BIND.length && ApostleBind.CATCH > ApostleMove.BIND.lock, "the edges meet after the step is committed and before it is over");
	}

	private static void theTakesAreThere() {
		String[] tracks = {"third_person.arm_x", "third_person.body_y", "third_person.item_x", "root.pitch", "root.z"};
		Clip met = Clip.find("apostle/bind_hold");
		check(met != null, "met has its take");
		for (String asked : new String[] {"push", "turn", "slip"}) {
			Clip theirs = Clip.find("apostle/bind_" + asked);
			Clip own = Clip.find("bound/" + asked);
			check(theirs != null && own != null, asked + " has a take for each of them");
			for (String track : tracks) {
				check(Math.abs(theirs.at(track, 0.0F) - met.at(track, 0.0F)) < 3.0F, asked + " begins where the edges met: " + track);
			}
			check(Math.abs(own.at("limbs.right_arm_x", 0.0F) - Clip.find("bound/push").at("limbs.right_arm_x", 0.0F)) < 3.0F, asked + " begins as the others do for the hunter");
			// by the end of its time something has given: it is not the same picture it began as
			float moved = Math.abs(own.at("root.pitch", 1.0F) - own.at("root.pitch", 0.0F)) + Math.abs(own.at("limbs.body_y", 1.0F) - own.at("limbs.body_y", 0.0F))
				+ Math.abs(own.at("limbs.body_x", 1.0F) - own.at("limbs.body_x", 0.0F));
			check(moved > 12.0F, asked + " bends the hunter by the end of its time: " + moved);
		}
		for (String went : new String[] {"counter", "cut", "heave"}) {
			check(Clip.find("bound/" + went) != null, "the hunter has a take for how it went: " + went);
		}
		for (ApostleMove move : ApostleMove.values()) {
			if (move.binds()) {
				Clip clip = Clip.find("apostle/" + move.id);
				check(clip != null && clip.flag("own") && clip.flag("planted"), move.id + " has its take, whole, on its own feet");
			}
		}
		for (ApostleMove move : new ApostleMove[] {ApostleMove.BIND, ApostleMove.BIND_BROKEN, ApostleMove.BIND_CUT, ApostleMove.BIND_HEAVE}) {
			Clip clip = Clip.find("apostle/" + move.id);
			Clip stance = Clip.find("apostle/ready_blade");
			check(clip.number("length", 0.0F) == move.length, move.id + " is as long as the move");
			check(Math.abs(clip.at("third_person.arm_x", 1.0F) - stance.at("third_person.arm_x", 0.0F)) < 4.0F
				&& Math.abs(clip.at("third_person.item_x", 1.0F) - stance.at("third_person.item_x", 0.0F)) < 4.0F, move.id + " ends in the stance");
		}
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError(what);
		}
	}
}
