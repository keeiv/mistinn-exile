package life.shizune.mistinn.test;

import life.shizune.mistinn.achievement.Achievement;
import life.shizune.mistinn.achievement.AchievementService;
import life.shizune.mistinn.registry.MistinnEntities;
import life.shizune.mistinn.rift.RiftChild;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** A great foe brought down together is everyone's kill who had a hand in it. */
public final class MistinnGreatKillTest {
	/** Whoever wounded a great foe is remembered for it, not only whoever struck last. */
	@GameTest(maxTicks = 40)
	public void aGreatKillIsEveryones(final GameTestHelper helper) {
		ServerPlayer first = hunter(helper);
		ServerPlayer last = hunter(helper);
		ServerPlayer idle = hunter(helper);
		RiftChild child = helper.spawn(MistinnEntities.RIFT_CHILD, new BlockPos(2, 2, 2));
		child.setNoAi(true);
		child.hurtServer(helper.getLevel(), first.damageSources().playerAttack(first), 20.0F);
		child.hurtServer(helper.getLevel(), last.damageSources().playerAttack(last), 50000.0F);
		helper.assertTrue(child.isDeadOrDying(), "it falls to the second blow");
		helper.assertTrue(AchievementService.has(first, Achievement.RIFT_CHILD_SLAIN) && AchievementService.has(last, Achievement.RIFT_CHILD_SLAIN),
			"both who struck are remembered");
		helper.assertTrue(!AchievementService.has(idle, Achievement.RIFT_CHILD_SLAIN), "and who only watched is not");
		helper.succeed();
	}

	private static ServerPlayer hunter(final GameTestHelper helper) {
		ServerPlayer player = MockHunter.in(helper, GameType.SURVIVAL);
		player.snapTo(helper.absoluteVec(new Vec3(1.5, 2.0, 1.5)));
		return player;
	}
}
