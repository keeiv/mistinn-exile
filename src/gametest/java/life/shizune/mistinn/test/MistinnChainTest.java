package life.shizune.mistinn.test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import life.shizune.mistinn.hunt.Departure;
import life.shizune.mistinn.hunt.Frenzy;
import life.shizune.mistinn.hunt.HuntChain;
import life.shizune.mistinn.hunt.HuntLog;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.RandomSource;

/** 連續狩獵: how the pot grows, when it is paid out, and what is offered next. */
public final class MistinnChainTest {
	@GameTest(maxTicks = 20)
	public void thePotGrowsAndIsPaidOnce(final GameTestHelper helper) {
		HuntChain chain = new HuntChain();
		int[] pots = {0, 2, 5, 4, 10};
		int all = 0;
		for (int i = 0; i < HuntChain.MOST; i++) {
			chain.won(5);
			helper.assertTrue(chain.pot() == pots[i], "after " + (i + 1) + ": " + chain.pot());
			if (chain.pays()) {
				all += chain.take();
				helper.assertTrue(chain.pot() == 0 && chain.take() == 0, "paid once");
			}
		}
		helper.assertTrue(all == 15, "fifteen in all: " + all);
		helper.assertTrue(HuntChain.worth(5, 0) == 8 && HuntChain.worth(5, Frenzy.MOST) == 23, "half for plain ones, and half as much again at the last level");
		chain = new HuntChain();
		for (int level : new int[] {10, 10, 10}) {
			chain.won(level);
		}
		chain.take();
		chain.won(0);
		helper.assertTrue(chain.pot() == 0, "an easy one last brings it down, and never under nothing: " + chain.pot());
		helper.succeed();
	}

	/** Two others are offered, one of them a level on, and never what is not open; with one kind alone it is that one again. */
	@GameTest(maxTicks = 20)
	public void whatComesNextIsOpen(final GameTestHelper helper) {
		RandomSource random = RandomSource.create(7L);
		Map<String, HuntLog.Line> lines = new HashMap<>();
		lines.put("cinderback", line(6));
		HuntLog.Log one = new HuntLog.Log(lines);
		helper.assertTrue(HuntChain.after(one, "cinderback", 4, random).equals(List.of(new HuntChain.Next("cinderback", 4), new HuntChain.Next("cinderback", 5))), "the same, there being no other");
		lines.put("grindmaw", line(0));
		lines.put("stormhide", line(9));
		HuntLog.Log log = new HuntLog.Log(lines);
		for (int i = 0; i < 40; i++) {
			List<HuntChain.Next> nexts = HuntChain.after(log, "cinderback", 6, random);
			helper.assertTrue(nexts.size() == 2 && !nexts.getFirst().kind().equals(nexts.getLast().kind()), "two, and not of one kind: " + nexts);
			for (HuntChain.Next next : nexts) {
				helper.assertTrue(!next.kind().equals("cinderback") && Departure.open(log, next.kind(), next.level()) && next.level() >= 6, next + " is open, another kind, and no easier");
			}
		}
		helper.succeed();
	}

	private static HuntLog.Line line(final int frenzy) {
		return new HuntLog.Line(1.0F, 1.0F, 4000, 4000, 1, frenzy, 4000);
	}
}
