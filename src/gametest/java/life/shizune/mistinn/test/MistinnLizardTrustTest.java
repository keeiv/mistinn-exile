package life.shizune.mistinn.test;

import life.shizune.mistinn.registry.MistinnEntities;
import life.shizune.mistinn.terra.CrystalLizard;
import life.shizune.mistinn.terra.LizardTrust;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;

/** However unlucky the hunter, the third lizard offered grit takes it, and then the count begins again. */
public final class MistinnLizardTrustTest {
	@GameTest(maxTicks = 40)
	public void theThirdAlwaysTakesIt(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		CrystalLizard lizard = helper.spawn(MistinnEntities.CRYSTAL_LIZARD, 4, 2, 4);
		int tamed = 0;
		int refusals = 0;
		for (int i = 0; i < 300; i++) {
			if (LizardTrust.takes(lizard, hunter)) {
				tamed++;
				refusals = 0;
			} else {
				refusals++;
				helper.assertTrue(refusals < 3, "never refused three times running");
			}
		}
		helper.assertTrue(tamed > 120 && tamed < 200, "about one in two, over many: " + tamed);
		lizard.discard();
		helper.succeed();
	}
}
