package life.shizune.mistinn.test;

import java.util.Map;
import java.util.UUID;
import life.shizune.mistinn.grid.Carried;
import life.shizune.mistinn.hunt.BeastSize;
import life.shizune.mistinn.hunt.Frenzy;
import life.shizune.mistinn.hunt.GreatBeast;
import life.shizune.mistinn.hunt.HuntLog;
import life.shizune.mistinn.hunt.HuntRewards;
import life.shizune.mistinn.hunt.Rageheart;
import life.shizune.mistinn.hunt.Writ;
import life.shizune.mistinn.registry.HuntEntities;
import life.shizune.mistinn.registry.HuntItems;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;

/** What goes into the records of each hunter paid for a beast, and when. */
public final class MistinnHuntRecordsTest {
	/** Gone from the game as it fell: the log, the writ and what a first pays are all there when they are back, and once. */
	@GameTest(maxTicks = 40)
	public void oneWhoWasAwayHasItAll(final GameTestHelper helper) {
		ServerPlayer hunter = hunter(helper, line(0, 0));
		GreatBeast beast = beast(helper);
		Writ writ = Writ.of(Writ.now());
		writ.put(beast);
		Frenzy.drive(beast, 1);
		// paid under a name nobody in the game has, which is then found to be theirs
		UUID here = hunter.getUUID();
		UUID away = UUID.randomUUID();
		HuntRewards.pay(helper.getLevel(), beast, Map.of(away, 100.0F), 10.0F);
		HuntRewards.settle(hunter);
		helper.assertTrue(HuntLog.get(hunter).line("cinderback").frenzy() == 0, "nothing while they are away");
		hunter.setUUID(away);
		HuntRewards.settle(hunter);
		HuntLog.Line now = HuntLog.get(hunter).line("cinderback");
		helper.assertTrue(now.frenzy() == 1 && now.alone() > 0, "in the log: " + now);
		helper.assertTrue(Writ.done(hunter, writ.week()), "the writ done");
		int shards = Carried.count(hunter, HuntItems.CORE_SHARD);
		helper.assertTrue(shards == Writ.SHARDS + Rageheart.shards(1), "and paid: " + shards);
		HuntRewards.settle(hunter);
		helper.assertTrue(Carried.count(hunter, HuntItems.CORE_SHARD) == shards, "once");
		hunter.setUUID(here);
		beast.discard();
		helper.succeed();
	}

	/** An easier one brought down sooner is not the best time of the hardest. */
	@GameTest(maxTicks = 40)
	public void aLevelKeepsItsOwnTime(final GameTestHelper helper) {
		ServerPlayer hunter = hunter(helper, line(7, 9000));
		down(helper, hunter, 1);
		helper.assertTrue(HuntLog.get(hunter).line("cinderback").frenzied() == 9000, "the seventh's time stands: " + HuntLog.get(hunter).line("cinderback"));
		down(helper, hunter, 7);
		helper.assertTrue(HuntLog.get(hunter).line("cinderback").frenzied() < 9000, "until the seventh falls sooner");
		helper.succeed();
	}

	/** A level gone past in one go still pays what its first would have. */
	@GameTest(maxTicks = 40)
	public void noFirstIsMissed(final GameTestHelper helper) {
		ServerPlayer hunter = hunter(helper, line(0, 0));
		hunter.setAttached(HuntLog.LOG, new HuntLog.Log(Map.of("cinderback", line(0, 0), "grindmaw", line(8, 4000))));
		down(helper, hunter, 5);
		int shards = Carried.count(hunter, HuntItems.CORE_SHARD);
		helper.assertTrue(HuntLog.get(hunter).line("cinderback").frenzy() == 5 && shards == Rageheart.shards(5) + 2 * Rageheart.SHARDS, "the second's and the fourth's: " + shards);
		helper.succeed();
	}

	/** A stray blow of another's too light to be paid for takes nothing from one who did it alone; and one who called it has met it. */
	@GameTest(maxTicks = 40)
	public void aStrayBlowCountsForNothing(final GameTestHelper helper) {
		ServerPlayer hunter = hunter(helper, line(0, 0));
		ServerPlayer caller = hunter(helper, line(0, 0));
		GreatBeast beast = beast(helper);
		beast.setSize(GreatBeast.LARGEST);
		BeastSize.settle(beast, caller, 0);
		HuntRewards.pay(helper.getLevel(), beast, Map.of(hunter.getUUID(), 100.0F, caller.getUUID(), 1.0F, UUID.randomUUID(), 1.0F), 10.0F);
		helper.assertTrue(HuntLog.get(hunter).line("cinderback").alone() < 4000, "alone at it: " + HuntLog.get(hunter).line("cinderback"));
		GreatBeast next = beast(helper);
		next.setSize(1.0F);
		BeastSize.settle(next, caller, 0);
		helper.assertTrue(next.crown() == null, "the giant is not there to be called twice");
		beast.discard();
		next.discard();
		helper.succeed();
	}

	/** So many with no new crown, and the next one set out after has the one still wanting; sooner with a tower. */
	@GameTest(maxTicks = 40)
	public void badLuckComesToAnEnd(final GameTestHelper helper) {
		for (int tower : new int[] {0, 2}) {
			ServerPlayer hunter = hunter(helper, new HuntLog.Line(GreatBeast.LARGEST, 1.0F, 4000, 4000, 0, 0, 0));
			int dry = tower == 0 ? BeastSize.DRY : BeastSize.DRY_WATCHED;
			for (int i = 0; i < dry; i++) {
				helper.assertTrue(BeastSize.since(hunter, "cinderback") == i, "counted: " + BeastSize.since(hunter, "cinderback"));
				GreatBeast beast = beast(helper);
				beast.setSize(1.0F);
				HuntRewards.pay(helper.getLevel(), beast, Map.of(hunter.getUUID(), 100.0F), 10.0F);
				beast.discard();
			}
			GreatBeast due = beast(helper);
			due.setSize(1.0F);
			BeastSize.settle(due, hunter, tower);
			helper.assertTrue("gold_small".equals(due.crown()), "the small crown, with a tower of " + tower + ": " + due.size());
			HuntRewards.pay(helper.getLevel(), due, Map.of(hunter.getUUID(), 100.0F), 10.0F);
			helper.assertTrue(BeastSize.since(hunter, "cinderback") == 0, "and the count begins anew");
			due.discard();
		}
		helper.succeed();
	}

	private static HuntLog.Line line(final int frenzy, final int frenzied) {
		return new HuntLog.Line(1.0F, 1.0F, 4000, 4000, 0, frenzy, frenzied);
	}

	private static void down(final GameTestHelper helper, final ServerPlayer hunter, final int level) {
		GreatBeast beast = beast(helper);
		Frenzy.drive(beast, level);
		HuntRewards.pay(helper.getLevel(), beast, Map.of(hunter.getUUID(), 100.0F), 10.0F);
		beast.discard();
	}

	private static GreatBeast beast(final GameTestHelper helper) {
		GreatBeast beast = helper.spawn(HuntEntities.CINDERBACK, new BlockPos(3, 2, 3));
		beast.setNoAi(true);
		return beast;
	}

	private static ServerPlayer hunter(final GameTestHelper helper, final HuntLog.Line line) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		hunter.getInventory().clearContent();
		hunter.setAttached(HuntLog.LOG, new HuntLog.Log(Map.of("cinderback", line)));
		return hunter;
	}
}
