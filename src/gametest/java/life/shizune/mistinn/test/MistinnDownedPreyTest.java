package life.shizune.mistinn.test;

import life.shizune.mistinn.team.DownService;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.level.GameType;

/** What was after a hunter lets go as they fall, and nothing can be set on them while they lie there. */
public final class MistinnDownedPreyTest {
	@GameTest(maxTicks = 40)
	public void nothingHuntsTheDowned(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		Zombie zombie = helper.spawn(EntityTypes.ZOMBIE, 5, 2, 5);
		zombie.setTarget(hunter);
		helper.assertTrue(zombie.getTarget() == hunter, "a standing hunter is prey");
		DownService.knockDown(hunter);
		helper.assertTrue(zombie.getTarget() == null, "it lets go as they fall");
		zombie.setTarget(hunter);
		helper.assertTrue(zombie.getTarget() == null, "and cannot be set on them again");
		hunter.removeAttached(DownService.DOWN);
		zombie.setTarget(hunter);
		helper.assertTrue(zombie.getTarget() == hunter, "until they stand");
		zombie.discard();
		helper.succeed();
	}
}
