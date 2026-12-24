package life.shizune.mistinn.test;

import java.util.Map;
import life.shizune.mistinn.hunt.Departure;
import life.shizune.mistinn.hunt.HuntLog;
import life.shizune.mistinn.hunt.HuntTrip;
import life.shizune.mistinn.hunt.WayHome;
import life.shizune.mistinn.registry.HuntItems;
import life.shizune.mistinn.salt.SaltService;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** What a hunter has coming from a hunt the game stopped in the middle of. */
public final class MistinnWayHomeTest {
	private static final HuntLog.Line HUNTED = HuntLog.Line.EMPTY.with(1.0F, 4000, true, true);

	/** Out on the hunting ground with a pot between two of a run: home again, with the pot. */
	@GameTest(maxTicks = 20)
	public void homeAgainWithThePot(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		Vec3 from = hunter.position();
		hunter.teleportTo(from.x + 6.0, from.y, from.z);
		hunter.setAttached(WayHome.KEPT, new WayHome(from, true, 0, 5));
		WayHome.settle(hunter);
		helper.assertTrue(hunter.position().distanceTo(from) < 1.0, "back where they set out: " + hunter.position());
		helper.assertTrue(hunter.getInventory().countItem(HuntItems.CORE_SHARD) == 5, "with the pot");
		WayHome.settle(hunter);
		helper.assertTrue(hunter.getInventory().countItem(HuntItems.CORE_SHARD) == 5, "and only once");
		helper.succeed();
	}

	/** Not yet gone when the game stopped: the salt back, and nobody moved. */
	@GameTest(maxTicks = 20)
	public void theSaltOfOneNotBegun(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		Vec3 at = hunter.position();
		SaltService.set(hunter, 10);
		hunter.setAttached(WayHome.KEPT, new WayHome(at.add(6.0, 0.0, 0.0), false, 200, 0));
		WayHome.settle(hunter);
		helper.assertTrue(SaltService.get(hunter) == 210, "the salt is theirs again: " + SaltService.get(hunter));
		helper.assertTrue(hunter.position().distanceTo(at) < 0.5 && !hunter.hasAttached(WayHome.KEPT), "and that is all");
		helper.succeed();
	}

	/** What was paid is kept from the moment it is, and settled by nothing while the hunt goes on. */
	@GameTest(maxTicks = 20)
	public void keptWhileItGoesOn(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		hunter.setAttached(HuntLog.LOG, new HuntLog.Log(Map.of("cinderback", HUNTED)));
		SaltService.set(hunter, 1000);
		helper.assertTrue(Departure.ask(hunter, "cinderback", 0) == Departure.Result.GONE, "off they go");
		int left = SaltService.get(hunter);
		WayHome kept = hunter.getAttached(WayHome.KEPT);
		helper.assertTrue(kept != null && kept.salt() == 1000 - left && !kept.out(), "what they paid is kept: " + kept);
		WayHome.settle(hunter);
		helper.assertTrue(HuntTrip.on(hunter) && SaltService.get(hunter) == left, "and stays so while they look");
		helper.succeed();
	}
}
