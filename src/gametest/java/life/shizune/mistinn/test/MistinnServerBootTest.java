package life.shizune.mistinn.test;

import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.enemy.StalkGoal;
import life.shizune.mistinn.gear.Flashbang;
import life.shizune.mistinn.registry.MistinnItems;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.zombie.Zombie;

/**
 * A dedicated server with the mod on it, no client anywhere: it starts (nothing the server loads reaches for the
 * client's classes), the mod's items are there, a creature that comes into the world takes on the mod's behaviour,
 * and the server keeps ticking with every one of the mod's systems running for two seconds.
 */
public final class MistinnServerBootTest {
	/** The mod is on the server, and its creatures behave as the mod has them. */
	@GameTest(maxTicks = 100)
	public void boots(final GameTestHelper helper) {
		helper.assertTrue(BuiltInRegistries.ITEM.getKey(MistinnItems.FLASHBANG).equals(Mistinn.id("flashbang")),
			"the mod's items are registered on the server");
		Zombie zombie = helper.spawn(EntityTypes.ZOMBIE, new BlockPos(1, 2, 1));
		helper.assertTrue(zombie.getGoalSelector().getAvailableGoals().stream().anyMatch(g -> g.getGoal() instanceof StalkGoal),
			"a zombie coming into the world stalks as the mod has it");
		helper.assertTrue(zombie.getGoalSelector().getAvailableGoals().stream().anyMatch(g -> g.getGoal() instanceof Flashbang.ThrowGoal),
			"and knows how to throw a flashbang");
		// two seconds of the mod's tick handlers on a server with no client
		helper.runAfterDelay(40, () -> {
			helper.assertTrue(zombie.isAlive(), "the server ticked on, the zombie still standing");
			helper.succeed();
		});
	}
}
