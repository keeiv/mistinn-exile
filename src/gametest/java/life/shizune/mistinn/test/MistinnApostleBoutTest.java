package life.shizune.mistinn.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

/**
 * Whole bouts with 3412, a minute or three each, against hunters who fight in one way and no other: one who never lets them near,
 * one who stands and trades, one who goes round and round. The lines have to be a part of the fighting and not the whole
 * of it, spent no faster than they come home, and used on the one they are for: whoever keeps out of reach.
 */
public final class MistinnApostleBoutTest {
	private static final int LASTS = 1200;

	/** Three minutes of it, and not one: how often the silk comes out in a single minute is anything from three times to eleven. */
	@GameTest(maxTicks = ApostleBout.READY + 3 * LASTS + 40)
	public void oneWhoKeepsOff(final GameTestHelper helper) {
		ApostleBout bout = new ApostleBout(helper, 175, ApostleBout.Way.KEEPS_OFF, 3 * LASTS);
		bout.over(() -> {
			bout.told();
			helper.assertTrue(bout.lines() >= 12, "whoever keeps out of reach is gone after on the silk: " + bout.made);
			bout.fair();
			helper.succeed();
		});
	}

	@GameTest(maxTicks = ApostleBout.READY + LASTS + 40)
	public void oneWhoTrades(final GameTestHelper helper) {
		ApostleBout bout = new ApostleBout(helper, 200, ApostleBout.Way.TRADES, LASTS);
		bout.over(() -> {
			bout.told();
			helper.assertTrue(bout.lines() * 3 < bout.all(), "beside them already, a line is the exception: " + bout.made);
			bout.fair();
			helper.succeed();
		});
	}

	@GameTest(maxTicks = ApostleBout.READY + LASTS + 40)
	public void oneWhoCircles(final GameTestHelper helper) {
		ApostleBout bout = new ApostleBout(helper, 225, ApostleBout.Way.CIRCLES, LASTS);
		bout.over(() -> {
			bout.told();
			bout.fair();
			helper.succeed();
		});
	}
}
