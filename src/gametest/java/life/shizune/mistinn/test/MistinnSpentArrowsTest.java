package life.shizune.mistinn.test;

import java.util.List;
import life.shizune.mistinn.weapon.SpentArrows;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;

/** What becomes of an arrow that struck home. */
public final class MistinnSpentArrowsTest {
	private static void hit(final GameTestHelper helper, final ServerPlayer hunter, final Mob mob, final boolean own, final float amount) {
		Arrow arrow = new Arrow(helper.getLevel(), hunter, new ItemStack(Items.ARROW), new ItemStack(Items.BOW));
		arrow.pickup = own ? AbstractArrow.Pickup.ALLOWED : AbstractArrow.Pickup.CREATIVE_ONLY;
		mob.damageCooldownTime = 0;
		mob.hurtServer(helper.getLevel(), helper.getLevel().damageSources().arrow(arrow, hunter), amount);
	}

	@GameTest(maxTicks = 40)
	public void theyLieByIt(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		Mob cow = helper.spawnWithNoFreeWill(EntityTypes.COW, new BlockPos(3, 2, 3));
		SpentArrows.certain = true;
		int before;
		int stuck;
		try {
			hit(helper, hunter, cow, true, 1.0F);
			hit(helper, hunter, cow, true, 1.0F);
			// one off a bow that never runs out was never there to have back
			hit(helper, hunter, cow, false, 1.0F);
			before = lying(helper).size();
			stuck = SpentArrows.in(cow);
			hit(helper, hunter, cow, true, 100.0F);
		} finally {
			SpentArrows.certain = false;
		}
		int after = lying(helper).stream().mapToInt(item -> item.getItem().getCount()).sum();
		hunter.level().getServer().getPlayerList().remove(hunter);
		helper.assertTrue(cow.isDeadOrDying(), "the last one brings it down");
		helper.assertTrue(before == 0 && stuck == 2, "while it lives they are in it: " + stuck + ", and " + before + " on the ground");
		helper.assertTrue(after == 3, "and when it falls all three lie by it: " + after);
		helper.succeed();
	}

	private static List<ItemEntity> lying(final GameTestHelper helper) {
		return helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(new BlockPos(3, 2, 3))).inflate(4.0), item -> item.getItem().is(Items.ARROW));
	}
}
