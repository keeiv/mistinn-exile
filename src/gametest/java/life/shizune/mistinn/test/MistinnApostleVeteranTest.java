package life.shizune.mistinn.test;

import java.util.EnumMap;
import java.util.Map;
import life.shizune.mistinn.boss.PlayerModel;
import life.shizune.mistinn.boss.Response;
import life.shizune.mistinn.path.ApostleChoice;
import life.shizune.mistinn.path.ApostleMove;
import life.shizune.mistinn.path.ApostleSetup;
import life.shizune.mistinn.path.ApostleVeteran;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.RandomSource;

/**
 * The 3412 met at 歷戰 fights like someone, not like a clock: their breaths between blows keep no beat, some not taken at
 * all and some drawn out into a long look that invites a blow; and a habit the hunter keeps falling back on is named aloud.
 */
public final class MistinnApostleVeteranTest {
	/** Breaths are often skipped, sometimes long, short on the whole, and never the same twice for long. */
	@GameTest(maxTicks = 20)
	public void noSteadyBeat(final GameTestHelper helper) {
		RandomSource random = RandomSource.create(41);
		int rolls = 20000;
		int none = 0;
		int looks = 0;
		double sum = 0.0;
		double squares = 0.0;
		for (int i = 0; i < rolls; i++) {
			float roll = random.nextFloat();
			double beat = ApostleVeteran.beat(roll);
			sum += beat;
			squares += beat * beat;
			none += beat == 0.0 ? 1 : 0;
			looks += ApostleVeteran.stares(roll) ? 1 : 0;
			helper.assertTrue(ApostleVeteran.stares(roll) == beat > 1.0, "only a long look is longer than a breath: " + beat);
		}
		double mean = sum / rolls;
		double spread = Math.sqrt(squares / rolls - mean * mean);
		helper.assertTrue(Math.abs(none / (double) rolls - 0.25) < 0.02, "about a quarter of the breaths are not taken: " + none);
		helper.assertTrue(Math.abs(looks / (double) rolls - 0.15) < 0.02, "and about one in seven is a long look: " + looks);
		helper.assertTrue(mean < 0.7, "they breathe well under what a plain 3412 does (1.0): " + mean);
		helper.assertTrue(spread > 0.35, "with no steady beat to learn (a plain 3412's spread is 0 here): " + spread);
		helper.succeed();
	}

	/** Three answers on end the same way, and the habit is named; not before, not too often, and not once it is broken. */
	@GameTest(maxTicks = 20)
	public void namesTheHabit(final GameTestHelper helper) {
		PlayerModel model = new PlayerModel();
		model.learn("cut", Response.ROLL_LEFT);
		model.learn("cut", Response.ROLL_LEFT);
		helper.assertTrue(ApostleVeteran.callOut(model, 1000) == null, "twice is not yet a habit");
		model.learn("thrust", Response.ROLL_LEFT);
		helper.assertTrue("apostle_veteran_again_left".equals(ApostleVeteran.callOut(model, 1000)), "three times is: " + ApostleVeteran.callOut(model, 1000));
		helper.assertTrue(ApostleVeteran.callOut(model, 100) == null, "but not straight after something else was said");
		model.learn("cut", Response.JUMP);
		helper.assertTrue(model.streak() == 1 && ApostleVeteran.callOut(model, 1000) == null, "a different answer breaks it");
		model.learn("cut", Response.JUMP);
		model.learn("cut", Response.JUMP);
		model.learn("cut", Response.JUMP);
		helper.assertTrue("apostle_veteran_again_jump".equals(ApostleVeteran.callOut(model, 1000)), "and the next habit is named for what it is");
		PlayerModel kept = new PlayerModel();
		kept.load(model.save());
		helper.assertTrue(kept.streak() == 0 && kept.last() == null, "what was done last is of this fight only, not kept for the next");
		helper.succeed();
	}

	/**
	 * A habit is built on: a blow the hunter always rolls back from is thrown for where the roll ends, with the blow for
	 * there already chosen, and is worth more for it; a hunter who answers every way alike gives nothing to build on, and
	 * one who stands under a blow needs no second.
	 */
	@GameTest(maxTicks = 20)
	public void buildsOnTheHabit(final GameTestHelper helper) {
		Map<Response, Double> back = new EnumMap<>(Response.class);
		back.put(Response.ROLL_BACK, 4.0);
		back.put(Response.ROLL_LEFT, 1.0);
		back.put(Response.STAY, 1.0);
		helper.assertTrue(ApostleSetup.sure(back) == Response.ROLL_BACK, "four times in six is a habit");
		helper.assertTrue(Math.abs(ApostleSetup.away(Response.ROLL_BACK, 3.0) - 3.0 - Response.ROLL_DISTANCE) < 1.0E-6, "a roll back ends a roll further off");
		helper.assertTrue(ApostleSetup.away(Response.ROLL_IN, 3.0) < 1.0 && ApostleSetup.away(Response.ROLL_LEFT, 3.0) > 4.0,
			"one in ends under the arm, one aside a little further off than it began");
		ApostleSetup.Plan plan = ApostleSetup.plan(ApostleMove.CROSS_CUT, 3.0, back);
		helper.assertTrue(plan != null && plan.expects() == Response.ROLL_BACK && plan.then() != ApostleMove.CROSS_CUT, "so a cut at them is planned past: " + plan);
		double there = ApostleSetup.away(Response.ROLL_BACK, 3.0);
		helper.assertTrue(ApostleChoice.fit(plan.then(), there) > 0.0 && ApostleSetup.second(plan.then(), Response.ROLL_BACK, there) >= ApostleSetup.WORTH_IT,
			"with a blow that reaches where the roll ends, and falls when it is over: " + plan.then());
		helper.assertTrue(ApostleSetup.second(ApostleMove.HILT_CHECK, Response.ROLL_BACK, there) == 0.0, "not one that would fall short of them");
		helper.assertTrue(ApostleSetup.lift(ApostleMove.CROSS_CUT, 3.0, back) > 1.2, "and the cut is worth more for it: " + ApostleSetup.lift(ApostleMove.CROSS_CUT, 3.0, back));
		Map<Response, Double> split = new EnumMap<>(Response.class);
		split.put(Response.ROLL_BACK, 1.0);
		split.put(Response.ROLL_LEFT, 1.0);
		split.put(Response.ROLL_RIGHT, 1.0);
		helper.assertTrue(ApostleSetup.plan(ApostleMove.CROSS_CUT, 3.0, split) == null && ApostleSetup.lift(ApostleMove.CROSS_CUT, 3.0, split) == 1.0,
			"a hunter who answers three ways alike gives nothing to build on");
		Map<Response, Double> stands = new EnumMap<>(Response.class);
		stands.put(Response.STAY, 3.0);
		stands.put(Response.ROLL_BACK, 1.0);
		helper.assertTrue(ApostleSetup.plan(ApostleMove.CROSS_CUT, 3.0, stands) == null, "and one who stands under the cut needs no second");
		helper.succeed();
	}
}
