package life.shizune.mistinn.test;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import life.shizune.mistinn.boss.PlayerAction;
import life.shizune.mistinn.boss.Response;
import life.shizune.mistinn.path.ApostleChoice.Situation;
import life.shizune.mistinn.path.ApostleFeet;
import life.shizune.mistinn.path.ApostleGuile;
import life.shizune.mistinn.path.ApostleMove;
import net.minecraft.util.RandomSource;

/**
 * What 3412 does that only a person would ({@link ApostleGuile}, {@link ApostleFeet}), checked on paper: one who always
 * gets out of the way is shown a blow for nothing, one who stands or is open is simply struck; a breath is shorter over
 * one nearly down; and under a ready arm the feet neither stop nor step in.
 */
final class ApostleGuileChecks {
	private ApostleGuileChecks() {
	}

	private static Situation at(final double distance, final int sinceSwing, final PlayerAction action) {
		return new Situation(distance, 3.3, true, action, 100.0F, sinceSwing, 12, 0.0, 0, false, 0.6);
	}

	static void run() {
		Map<Response, Double> rolls = Map.of(Response.ROLL_BACK, 0.9, Response.STAY, 0.1);
		Map<Response, Double> stands = Map.of(Response.STAY, 1.0);
		Situation ready = at(3.0, 40, PlayerAction.IDLE);
		check(ApostleGuile.feint(ApostleMove.CROSS_CUT, ready, rolls) > 0.3, "one who always rolls is shown a blow for nothing");
		check(ApostleGuile.feint(ApostleMove.CROSS_CUT, ready, stands) < 0.06, "one who stands is hardly ever");
		check(ApostleGuile.feint(ApostleMove.CROSS_CUT, at(3.0, 2, PlayerAction.IDLE), rolls) == 0.0, "an arm still out is struck, not fooled");
		check(ApostleGuile.feint(ApostleMove.CROSS_CUT, at(3.0, 40, PlayerAction.TREAT), rolls) == 0.0, "and so are busy hands");
		check(ApostleGuile.feint(ApostleMove.LEAP_CLEAVE, at(8.0, 40, PlayerAction.IDLE), rolls) == 0.0, "a leap is never only shown");
		check(ApostleGuile.breath(0.8, 0.2) < 0.65 && ApostleGuile.breath(0.3, 0.9) > 1.2, "a breath is short over one nearly down, long when losing");
		RandomSource random = RandomSource.create(3412L);
		int lapses = 0;
		for (int i = 0; i < 2000; i++) {
			lapses += ApostleGuile.lapse(0.6, random) ? 1 : 0;
		}
		check(lapses > 140 && lapses < 340, "a swing is misjudged now and then");
		Set<ApostleFeet.Way> under = EnumSet.noneOf(ApostleFeet.Way.class);
		Set<ApostleFeet.Way> open = EnumSet.noneOf(ApostleFeet.Way.class);
		for (int i = 0; i < 400; i++) {
			under.add(ApostleFeet.choose(ready, random));
			open.add(ApostleFeet.choose(at(4.5, 3, PlayerAction.IDLE), random));
		}
		check(!under.contains(ApostleFeet.Way.IN) && !under.contains(ApostleFeet.Way.STAND), "under a ready arm they neither step in nor stand");
		check(open.contains(ApostleFeet.Way.IN) && open.contains(ApostleFeet.Way.STAND), "while it is out they do both");
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError(what);
		}
	}
}
