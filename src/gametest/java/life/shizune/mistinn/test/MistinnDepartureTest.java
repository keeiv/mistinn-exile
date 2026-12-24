package life.shizune.mistinn.test;

import java.util.Map;
import life.shizune.mistinn.hunt.Departure;
import life.shizune.mistinn.hunt.Frenzy;
import life.shizune.mistinn.hunt.HuntLog;
import life.shizune.mistinn.hunt.HuntSpawns;
import life.shizune.mistinn.salt.SaltService;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.GameType;

/** Going after a beast from the hunters' ledger: who may, for what, and what it costs. */
public final class MistinnDepartureTest {
	private static final HuntLog.Line HUNTED = HuntLog.Line.EMPTY.with(1.0F, 4000, true, true);

	/** Only a kind brought down before, and no further into its frenzy than is open. */
	@GameTest(maxTicks = 20)
	public void onlyWhatIsInTheLedger(final GameTestHelper helper) {
		HuntLog.Log log = new HuntLog.Log(Map.of("cinderback", HUNTED));
		helper.assertTrue(Departure.open(log, "cinderback", 0) && Departure.open(log, "cinderback", 1), "plain, and its first level");
		helper.assertTrue(!Departure.open(log, "cinderback", 2) && !Departure.open(log, "cinderback", -1), "no further");
		helper.assertTrue(!Departure.open(log, "grindmaw", 0), "nor a kind never brought down");
		for (HuntSpawns.Rule rule : HuntSpawns.rules()) {
			helper.assertTrue(HuntLog.keeps(rule.type()), EntityType.getKey(rule.type()) + " can be called but is not kept in the log");
		}
		helper.succeed();
	}

	/** Refused, it costs nothing. */
	@GameTest(maxTicks = 20)
	public void aRefusalCostsNothing(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		hunter.setAttached(HuntLog.LOG, new HuntLog.Log(Map.of("cinderback", HUNTED)));
		SaltService.set(hunter, 10);
		helper.assertTrue(Departure.ask(hunter, "cinderback", 1) == Departure.Result.SALT, "too little salt");
		helper.assertTrue(Departure.ask(hunter, "cinderback", 5) == Departure.Result.CLOSED, "a level not open yet");
		helper.assertTrue(Departure.ask(hunter, "zombie", 0) == Departure.Result.UNKNOWN, "no such beast");
		helper.assertTrue(SaltService.get(hunter) == 10, "and nothing was taken");
		helper.assertTrue(Departure.fee(Frenzy.MOST, 0) == 400, "four hundred at the most");
		helper.succeed();
	}
}
