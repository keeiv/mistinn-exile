package life.shizune.mistinn.test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import life.shizune.mistinn.achievement.Achievement;
import life.shizune.mistinn.achievement.AchievementService;
import life.shizune.mistinn.body.Body;
import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.stamina.StaminaService;
import life.shizune.mistinn.hunt.Departure;
import life.shizune.mistinn.hunt.Frenzy;
import life.shizune.mistinn.hunt.HuntChain;
import life.shizune.mistinn.hunt.HuntLog;
import life.shizune.mistinn.hunt.RunRecord;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.GameType;

/** 連續狩獵: how the pot grows, when it is paid out, and what is offered next. */
public final class MistinnChainTest {
	@GameTest(maxTicks = 20)
	public void thePotGrowsAndIsPaidOnce(final GameTestHelper helper) {
		HuntChain chain = new HuntChain();
		int[] pots = {0, 2, 5, 4, 10};
		int all = 0;
		for (int i = 0; i < HuntChain.MOST; i++) {
			chain.won(5, 0);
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
			chain.won(level, 0);
		}
		chain.take();
		chain.won(0, 0);
		helper.assertTrue(chain.pot() == 2, "an easy one last adds a little, and takes nothing back: " + chain.pot());
		chain.stake(HuntChain.STAKE);
		chain.won(10, 0);
		helper.assertTrue(chain.pot() == 11 + HuntChain.STAKE, "and what was staked is not lost in it: " + chain.pot());
		helper.succeed();
	}

	/** Gone on without a rest, the pot is that much bigger, and it is paid out with the rest of it. */
	@GameTest(maxTicks = 20)
	public void whatIsStakedIsInThePot(final GameTestHelper helper) {
		HuntChain chain = new HuntChain();
		chain.won(5, 0);
		chain.stake(HuntChain.STAKE);
		chain.won(5, 0);
		helper.assertTrue(chain.pot() == 2 + HuntChain.STAKE, "two and the stake: " + chain.pot());
		chain.stake(HuntChain.STAKE);
		chain.won(5, 0);
		helper.assertTrue(chain.take() == 5 + 2 * HuntChain.STAKE && chain.pot() == 0, "all of it at the third");
		helper.succeed();
	}

	@GameTest(maxTicks = 20)
	public void aRestGivesAQuarterBack(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		Body body = BodyService.get(hunter);
		float whole = body.total();
		for (BodyPart part : BodyPart.values()) {
			body = body.with(part, BodyService.max(hunter) * 0.4F);
		}
		BodyService.set(hunter, body);
		float before = BodyService.get(hunter).total();
		StaminaService.spend(hunter, StaminaService.get(hunter));
		HuntChain.rested(hunter, HuntChain.RESTED);
		float back = BodyService.get(hunter).total() - before;
		helper.assertTrue(Math.abs(back - whole * HuntChain.RESTED) < 0.5F, "a quarter of " + whole + ": " + back);
		helper.assertTrue(StaminaService.get(hunter) == StaminaService.max(hunter), "and all their breath");
		helper.succeed();
	}

	@GameTest(maxTicks = 20)
	public void aLongRunIsRemembered(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		HuntChain chain = new HuntChain();
		for (int win = 1; win <= HuntChain.MOST; win++) {
			chain.won(1, 0);
			chain.remembered(hunter);
			helper.assertTrue(AchievementService.has(hunter, Achievement.RUN_THREE) == win >= HuntChain.USUAL
				&& AchievementService.has(hunter, Achievement.RUN_FIVE) == win >= HuntChain.MOST, "after " + win);
		}
		helper.succeed();
	}

	/** Two others are offered, one of them a level on, and never what is not open; with one kind alone it is that one again. */
	@GameTest(maxTicks = 20)
	public void whatComesNextIsOpen(final GameTestHelper helper) {
		RandomSource random = RandomSource.create(7L);
		Map<String, HuntLog.Line> lines = new HashMap<>();
		lines.put("cinderback", line(6));
		HuntLog.Log one = new HuntLog.Log(lines);
		List<HuntChain.Next> same = List.of(new HuntChain.Next("cinderback", 4, false), new HuntChain.Next("cinderback", 5, false));
		helper.assertTrue(HuntChain.after(one, "cinderback", 4, random).equals(same), "the same, there being no other");
		lines.put("grindmaw", line(0));
		lines.put("stormhide", line(9));
		HuntLog.Log log = new HuntLog.Log(lines);
		for (int i = 0; i < 40; i++) {
			List<HuntChain.Next> nexts = HuntChain.after(log, "cinderback", 6, random);
			helper.assertTrue(nexts.size() == 2 && !nexts.getFirst().kind().equals(nexts.getLast().kind()), "two, and not of one kind: " + nexts);
			helper.assertTrue(HuntChain.after(log, "cinderback", 9, random).getFirst().equals(new HuntChain.Next("stormhide", 9, false)), "one open so far comes before one that is not");
			for (HuntChain.Next next : nexts) {
				helper.assertTrue(!next.kind().equals("cinderback") && Departure.open(log, next.kind(), next.level()) && next.level() >= 6, next + " is open, another kind, and no easier");
			}
		}
		helper.succeed();
	}

	private static HuntLog.Line line(final int frenzy) {
		return new HuntLog.Line(1.0F, 1.0F, 4000, 4000, 1, frenzy, 4000);
	}

	@GameTest
	public void theBestRunIsKept(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		HuntChain three = new HuntChain();
		three.met(100);
		for (int i = 1; i <= HuntChain.USUAL; i++) {
			three.won(4, 100 + 1000 * i);
		}
		three.over(hunter, 0);
		three.over(hunter, 0);
		helper.assertTrue(RunRecord.of(hunter).equals(new RunRecord(3, 0, 0, 0)), "three, and said once: " + RunRecord.of(hunter));
		RunRecord whole = RunRecord.of(hunter).with(HuntChain.MOST, 2, 9000).with(HuntChain.MOST, 1, 12000).with(HuntChain.MOST, 6, 8000).with(1, 10, 20);
		helper.assertTrue(whole.equals(new RunRecord(5, 3, 6, 8000)), "the hardest, the quickest, and a short run spoils neither: " + whole);
		HuntChain none = new HuntChain();
		none.met(1);
		none.over(hunter, 0);
		helper.assertTrue(RunRecord.of(hunter).most() == 3, "none beaten is no run");
		helper.succeed();
	}
}
