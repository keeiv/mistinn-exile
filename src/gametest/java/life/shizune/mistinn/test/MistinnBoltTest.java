package life.shizune.mistinn.test;

import life.shizune.mistinn.enemy.BoltGoal;
import life.shizune.mistinn.enemy.NoiseService;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Wild animals run from a loud noise and look back; an arrow, or a thing with a name, moves none. */
public final class MistinnBoltTest {
	@GameTest(maxTicks = 160, padding = 8)
	public void aLoudNoisePutsThemToFlight(final GameTestHelper helper) {
		for (int x = 0; x < 8; x++) {
			for (int z = 0; z < 8; z++) {
				helper.setBlock(new BlockPos(x, 1, z), Blocks.GRASS_BLOCK);
			}
		}
		Animal cow = helper.spawn(EntityTypes.COW, new Vec3(4.0, 2.0, 2.5));
		Animal named = helper.spawn(EntityTypes.SHEEP, new Vec3(6.0, 2.0, 3.0));
		named.setCustomName(Component.literal("Bell"));
		Vec3 from = helper.absoluteVec(new Vec3(4.0, 2.0, 0.5));
		NoiseService.hear(helper.getLevel(), from, BoltGoal.LOUD - 1.0);
		helper.assertFalse(BoltGoal.startled(cow), "a small noise is nothing to it");
		NoiseService.hear(helper.getLevel(), from, BoltGoal.LOUD + 2.0);
		helper.assertTrue(BoltGoal.startled(cow), "a loud one frightens it");
		helper.assertFalse(BoltGoal.startled(named), "one with a name stays");
		double was = cow.position().distanceTo(from);
		helper.succeedWhen(() -> helper.assertTrue(cow.position().distanceTo(from) > was + 1.0, "it runs from the noise: " + cow.position().distanceTo(from)));
	}
}
