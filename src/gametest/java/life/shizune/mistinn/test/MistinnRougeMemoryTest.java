package life.shizune.mistinn.test;

import java.util.Locale;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.boss.PlayerModel;
import life.shizune.mistinn.boss.Response;
import life.shizune.mistinn.path.ApostleMemory;
import life.shizune.mistinn.rouge.RougeSpar;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** What the rougeveil has learned of somebody it still knows the next time they meet. */
public final class MistinnRougeMemoryTest {
	private static final int SETTLES = 70;
	private static final int LASTS = 1900;
	private static final String[] SHOWN = {"rougeveil.lunge", "rougeveil.sweep", "rougeveil.coil"};

	/** Whoever rolled to their left at the first look of everything is taken, the next time, for somebody who does just that. */
	@GameTest(maxTicks = 2500)
	public void itKnowsThemAgain(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos middle = MistinnRougeTest.ground(level, 17);
		ServerPlayer[] who = {null};
		RougeSpar[] met = {null};
		int[] at = {-20};
		helper.onEachTick(() -> {
			if (at[0] > SETTLES + LASTS || who[0] == null && !MistinnDawnmaneTest.ready(level, middle)) {
				return;
			}
			who[0] = who[0] == null ? MockHunter.in(level, GameType.SURVIVAL) : who[0];
			if (++at[0] < 0) {
				MistinnRougeTest.stands(level, who[0], middle, new Vec3(0.0, 0.0, 24.0));
				return;
			}
			met[0] = met[0] == null ? MistinnRougeTest.meet(level, middle, who[0], RougeSpar.Style.EARLY, 1.0F, 0.0F, 0) : met[0];
			if (at[0] == SETTLES) {
				met[0].begins();
			}
			met[0].goes(level);
			if (at[0] <= SETTLES + LASTS) {
				return;
			}
			met[0].rouge.leave();
			met[0].rouge.discard();
			PlayerModel kept = new PlayerModel();
			ApostleMemory.recallFoe(who[0], "rougeveil", kept);
			PlayerModel anybody = new PlayerModel();
			int fights = ApostleMemory.fights(who[0], "rougeveil");
			level.getServer().getPlayerList().remove(who[0]);
			helper.assertTrue(fights == 1, "it has kept nothing of them: " + fights);
			StringBuilder told = new StringBuilder();
			double left = 0.0;
			double other = 0.0;
			for (String shown : SHOWN) {
				double rolls = kept.responses(shown, 5.0).getOrDefault(Response.ROLL_LEFT, 0.0);
				told.append(String.format(Locale.ROOT, " %s %.2f for %.2f", shown, rolls, anybody.responses(shown, 5.0).getOrDefault(Response.ROLL_LEFT, 0.0)));
				left += rolls;
				other = Math.max(other, kept.responses(shown, 5.0).getOrDefault(Response.ROLL_BACK, 0.0));
			}
			Mistinn.LOGGER.info("[rouge again]{}, on the tell {}", told, kept.rollsOnTheTell());
			helper.assertTrue(left / SHOWN.length > 0.3 && left / SHOWN.length > other, "it does not know which way they go:" + told);
			helper.assertTrue(kept.rollsOnTheTell() > 0.5, "nor that they go at once: " + kept.rollsOnTheTell());
			helper.succeed();
		});
	}
}
