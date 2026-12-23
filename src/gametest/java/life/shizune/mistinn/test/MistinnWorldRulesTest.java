package life.shizune.mistinn.test;

import life.shizune.mistinn.body.Body;
import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.hardship.Hardship;
import life.shizune.mistinn.weapon.ElementArrow;
import life.shizune.mistinn.weapon.SkeletonAmmo;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.skeleton.Skeleton;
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

	/** What the mod adds to a creature's leavings stays away with the rest, where creatures leave nothing. */
	@GameTest
	public void creaturesLeaveNothingWhereNoneDo(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		MinecraftServer server = level.getServer();
		boolean before = level.getGameRules().get(GameRules.MOB_DROPS);
		level.getGameRules().set(GameRules.MOB_DROPS, false, server);
		int without = arrows(helper);
		level.getGameRules().set(GameRules.MOB_DROPS, true, server);
		int with = arrows(helper);
		level.getGameRules().set(GameRules.MOB_DROPS, before, server);
		helper.assertTrue(without == 0, "nothing is left: " + without);
		helper.assertTrue(with > 0, "elsewhere they leave their arrows");
		helper.succeed();
	}

	/** How many stacks of its own arrows a dozen skeletons leave. */
	private static int arrows(final GameTestHelper helper) {
		ElementArrow.Kind kind = ElementArrow.Kind.FROST;
		int left = 0;
		for (int i = 0; i < 12; i++) {
			Skeleton skeleton = helper.spawn(EntityTypes.SKELETON, 1, 1, 1);
			skeleton.setAttached(SkeletonAmmo.AMMO, kind.name());
			skeleton.kill(helper.getLevel());
			for (ItemEntity item : helper.getLevel().getEntitiesOfClass(ItemEntity.class, skeleton.getBoundingBox().inflate(2.0))) {
				left += item.getItem().is(kind.item()) ? 1 : 0;
				item.discard();
			}
			skeleton.discard();
		}
		return left;
	}
}
