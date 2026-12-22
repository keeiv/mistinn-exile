package life.shizune.mistinn.test;

import java.util.function.Supplier;
import life.shizune.mistinn.expedition.Expedition;
import life.shizune.mistinn.expedition.Grounds;
import life.shizune.mistinn.expedition.Lapse;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.GlobalPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;

/** A dropped line on an expedition costs no time, up to three minutes, however often it drops. */
public final class MistinnLapseTest {
	@GameTest(maxTicks = 200)
	public void theTimeGoneComesBack(final GameTestHelper helper) {
		ServerPlayer player = MockHunter.in(helper, GameType.SURVIVAL);
		Supplier<Long> clock = () -> helper.getLevel().getServer().overworld().getGameTime();
		long ends = clock.get() + 2000L;
		Expedition.Away away = new Expedition.Away(Grounds.DAM, GlobalPos.of(helper.getLevel().dimension(), player.blockPosition()), ends, 1, 0L);
		player.setAttached(Expedition.AWAY, away);
		helper.assertTrue(Lapse.returned(player, away).ends() == ends, "nothing comes back to one who never dropped out");

		helper.assertTrue(Lapse.owed(Lapse.GRACE * 2L, 0L) == Lapse.GRACE, "never more than three minutes");
		helper.assertTrue(Lapse.owed(1000L, Lapse.GRACE - 400L) == 400L && Lapse.owed(1000L, Lapse.GRACE) == 0L, "over the whole expedition, not each time");

		long left = clock.get();
		Lapse.dropped(player, away);
		helper.runAfterDelay(60, () -> {
			long gone = clock.get() - left;
			Expedition.Away back = Lapse.returned(player, away);
			helper.assertTrue(gone >= 60L && back.ends() == ends + gone, "the time gone comes back: " + gone + " against " + (back.ends() - ends));
			helper.assertTrue(player.getAttachedOrThrow(Expedition.AWAY).equals(back), "and the hunter's clock says so");
			helper.assertTrue(Lapse.returned(player, back).ends() == back.ends(), "only once");
			helper.succeed();
		});
	}
}
