package life.shizune.mistinn.test;

import life.shizune.mistinn.enemy.StaggerService;
import life.shizune.mistinn.enemy.WindupService;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** A creature rocked back on its heels does nothing at all until it has its feet again, whatever way it fights. */
public final class MistinnRockedTest {
	private static final Vec3 BLOW = new Vec3(1.0, 0.0, 0.0);

	@GameTest(maxTicks = 200)
	public void aRockedSkeletonLoosesNothing(final GameTestHelper helper) {
		Mob skeleton = helper.spawn(EntityTypes.SKELETON, new BlockPos(1, 2, 1));
		skeleton.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
		skeleton.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
		Mob golem = helper.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, new BlockPos(6, 2, 6));
		int[] rocked = {-1};
		helper.onEachTick(() -> {
			skeleton.setTarget(golem);
			if (rocked[0] < 0 && skeleton.getTicksUsingItem() >= 15) {
				StaggerService.stagger(skeleton, 20, BLOW);
				rocked[0] = 0;
			} else if (rocked[0] >= 0 && ++rocked[0] <= 19) {
				// only its own: the tests beside this one shoot too
				helper.assertTrue(helper.getLevel().getEntitiesOfClass(AbstractArrow.class, skeleton.getBoundingBox().inflate(16.0), arrow -> arrow.getOwner() == skeleton).isEmpty(),
					"it shot, " + rocked[0] + " ticks rocked");
			} else if (rocked[0] == 21) {
				skeleton.discard();
				helper.succeed();
			}
		});
	}

	@GameTest(maxTicks = 200)
	public void aRockedCreeperLosesItsFuse(final GameTestHelper helper) {
		Creeper creeper = helper.spawn(EntityTypes.CREEPER, new BlockPos(3, 2, 3));
		Mob golem = helper.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, new BlockPos(5, 2, 3));
		int[] lit = {0};
		int[] rocked = {-1};
		helper.onEachTick(() -> {
			creeper.setTarget(golem);
			if (rocked[0] < 0) {
				lit[0] = creeper.getSwellDir() > 0 ? lit[0] + 1 : 0;
				if (lit[0] >= 22) {
					StaggerService.stagger(creeper, 20, BLOW);
					rocked[0] = 0;
				}
				return;
			}
			if (++rocked[0] <= 19) {
				helper.assertTrue(creeper.isAlive() && creeper.getSwellDir() < 0, "its fuse burns on, " + rocked[0] + " ticks rocked");
			} else {
				creeper.discard();
				helper.succeed();
			}
		});
	}

	@GameTest
	public void aBlowOnItsWayIsBrokenOffAndALongDazeIsNotCutShort(final GameTestHelper helper) {
		Mob zombie = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, new BlockPos(1, 2, 1));
		zombie.setAttached(WindupService.WINDUP, new WindupService.Windup(helper.getLevel().getGameTime(), 40, zombie.getId(), false));
		StaggerService.stagger(zombie, 40, BLOW);
		helper.assertTrue(!WindupService.winding(zombie), "a blow being wound up is lost");
		StaggerService.stagger(zombie, 8, BLOW);
		helper.assertTrue(StaggerService.remaining(zombie) == 40, "another knock does not end the first: " + StaggerService.remaining(zombie));
		helper.succeed();
	}
}
