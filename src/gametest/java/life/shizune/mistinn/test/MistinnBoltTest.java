package life.shizune.mistinn.test;

import life.shizune.mistinn.enemy.BoltGoal;
import life.shizune.mistinn.enemy.NoiseService;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Wild animals run from a loud noise and look back; an arrow, or a thing with a name, moves none. */
public final class MistinnBoltTest {
	/** Wide enough that a frightened animal soon finds somewhere to run to. */
	private static void meadow(final GameTestHelper helper) {
		for (int x = -6; x < 14; x++) {
			for (int z = -2; z < 14; z++) {
				helper.setBlock(new BlockPos(x, 1, z), Blocks.GRASS_BLOCK);
			}
		}
	}

	private static boolean running(final Animal animal, final Class<? extends Goal> kind) {
		return animal.getGoalSelector().getAvailableGoals().stream().anyMatch(g -> g.isRunning() && kind.isInstance(g.getGoal()));
	}

	@GameTest(maxTicks = 160, padding = 16)
	public void aLoudNoisePutsThemToFlight(final GameTestHelper helper) {
		meadow(helper);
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

	/** One that was already walking somewhere: the stroll it breaks off must not take the way out with it. */
	@GameTest(maxTicks = 160, padding = 16)
	public void oneOutWalkingRunsToo(final GameTestHelper helper) {
		meadow(helper);
		Animal cow = helper.spawn(EntityTypes.COW, new Vec3(6.5, 2.0, 2.5));
		// across the meadow, no further from where the noise will be
		RandomStrollGoal stroll = new RandomStrollGoal(cow, 1.0) {
			@Override
			protected Vec3 getPosition() {
				return helper.absoluteVec(new Vec3(1.5, 2.0, 2.5));
			}

			@Override
			public boolean canContinueToUse() {
				// never done of itself, so the noise always has a walk to break off
				return true;
			}
		};
		cow.getGoalSelector().addGoal(2, stroll);
		stroll.trigger();
		boolean[] heard = {false};
		helper.succeedWhen(() -> {
			if (!heard[0]) {
				helper.assertTrue(running(cow, RandomStrollGoal.class), "it is out walking first");
				NoiseService.hear(helper.getLevel(), helper.absoluteVec(new Vec3(4.0, 2.0, 0.5)), BoltGoal.LOUD + 2.0);
				heard[0] = true;
			}
			helper.assertTrue(running(cow, BoltGoal.class), "the noise breaks off its walk");
			helper.assertFalse(cow.getNavigation().isDone(), "and it has somewhere to run to");
		});
	}
}
