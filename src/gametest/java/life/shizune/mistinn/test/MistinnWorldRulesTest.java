package life.shizune.mistinn.test;

import life.shizune.mistinn.body.Body;
import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.hardship.Hardship;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.gamerules.GameRules;

/** The world's own rules hold for the hunter's body as they do for vanilla health. */
public final class MistinnWorldRulesTest {
	/** Both halves are looked at within one tick, so that no other test ever sees the rule turned off. */
	@GameTest(maxTicks = 400)
	public void partsMendOnlyWhereHealthDoes(final GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		int interval = Math.max(1, Math.round(BodyService.REGEN_INTERVAL * Hardship.of(server).recovery));
		boolean[] seen = {false};
		helper.onEachTick(() -> {
			if (seen[0] || server.getTickCount() % interval != 0) {
				return;
			}
			seen[0] = true;
			Body hurt = BodyService.get(hunter).with(BodyPart.TORSO, 5.0F);
			BodyService.set(hunter, hurt);
			GameRules rules = helper.getLevel().getGameRules();
			boolean before = rules.get(GameRules.NATURAL_HEALTH_REGENERATION);
			rules.set(GameRules.NATURAL_HEALTH_REGENERATION, false, server);
			BodyService.tick(server);
			float without = BodyService.get(hunter).get(BodyPart.TORSO);
			rules.set(GameRules.NATURAL_HEALTH_REGENERATION, true, server);
			BodyService.tick(server);
			float with = BodyService.get(hunter).get(BodyPart.TORSO);
			rules.set(GameRules.NATURAL_HEALTH_REGENERATION, before, server);
			helper.assertTrue(without == 5.0F, "where health does not come back by itself, no part does: " + without);
			helper.assertTrue(with > 5.0F, "elsewhere it does: " + with);
			helper.succeed();
		});
	}
}
