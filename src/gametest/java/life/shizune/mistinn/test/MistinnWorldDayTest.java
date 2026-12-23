package life.shizune.mistinn.test;

import life.shizune.mistinn.bounty.BountyService;
import life.shizune.mistinn.naval.RaidService;
import life.shizune.mistinn.rift.RiftService;
import life.shizune.mistinn.tide.CorpseRoad;
import life.shizune.mistinn.tide.TideService;
import life.shizune.mistinn.world.WorldDay;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

/** The days are counted the way the guide counts them: the day of arrival is the first. */
public final class MistinnWorldDayTest {
	@GameTest
	public void theFirstDayIsTheFirst(final GameTestHelper helper) {
		check(helper, WorldDay.of(0L) == 1L && WorldDay.of(18000L) == 1L && WorldDay.of(23999L) == 1L, "the first day and its night");
		check(helper, WorldDay.of(24000L) == 2L && WorldDay.of(3L * 24000L) == 4L, "each sunrise begins the next");
		// what the guide and the station's notes promise
		check(helper, RiftService.FIRST_DAY == 4L && CorpseRoad.FIRST_NIGHT == 4L, "the sky and the road, from the fourth day");
		check(helper, TideService.FIRST_NIGHT == 3L && RaidService.FIRST_NIGHT == 3L && BountyService.FIRST_DAY == 2L, "the tide and the raids from the third, bounties from the second");
		helper.succeed();
	}

	private static void check(final GameTestHelper helper, final boolean condition, final String what) {
		helper.assertTrue(condition, net.minecraft.network.chat.Component.literal(what));
	}
}
