package life.shizune.mistinn.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

/**
 * 3412 against one who steps out at every wind-up and back in after it: between blows the feet are never one steady circle
 * (they stop, shift, come in and go out again), and now and then a wind-up is shown that is never thrown, with a true blow
 * soon after it. Four and a half minutes of it: a single bout of a minute and a half may go by with none.
 */
public final class MistinnApostleGuileTest {
	private static final int LASTS = 5400;

	@GameTest(maxTicks = ApostleBout.READY + LASTS + 40)
	public void oneWhoStepsOut(final GameTestHelper helper) {
		ApostleBout bout = new ApostleBout(helper, 275, ApostleBout.Way.STEPS_OUT, LASTS);
		bout.over(() -> {
			bout.told();
			helper.assertTrue(bout.swings >= 36, "they keep fighting: " + bout.swings);
			helper.assertTrue(bout.feints >= 2 && bout.feints <= bout.swings / 2, "a wind-up is shown and not thrown, now and then: " + bout.feints + " of " + bout.swings);
			helper.assertTrue(bout.answered >= 1, "and a true blow comes after one: " + bout.answered);
			helper.assertTrue(bout.turns >= 18, "they change sides often: " + bout.turns);
			helper.assertTrue(bout.farthest - bout.nearest > 1.5, "and come in and go out: " + bout.nearest + " to " + bout.farthest);
			bout.fair();
			helper.succeed();
		});
	}
}
