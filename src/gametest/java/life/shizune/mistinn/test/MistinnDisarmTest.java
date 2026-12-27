package life.shizune.mistinn.test;

import life.shizune.mistinn.enemy.Disarm;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** A weapon struck out of a creature's hand: where it goes, and that its owner goes after it. */
public final class MistinnDisarmTest {
	private static void check(final GameTestHelper helper, final boolean ok, final String what) {
		helper.assertTrue(ok, Component.literal(what));
	}

	private static Mob armed(final GameTestHelper helper, final float drops) {
		BlockPos.betweenClosed(0, 1, 0, 7, 1, 7).forEach(pos -> helper.setBlock(pos, Blocks.STONE));
		Mob mob = helper.spawn(EntityTypes.VINDICATOR, new Vec3(3.5, 2.0, 3.5));
		mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_AXE));
		mob.setDropChance(EquipmentSlot.MAINHAND, drops);
		return mob;
	}

	/** It lands some way off, worn; its owner goes and gets it. */
	@GameTest(maxTicks = 200, padding = 8)
	public void itGoesAfterItsWeapon(final GameTestHelper helper) {
		Mob mob = armed(helper, 0.085F);
		check(helper, Disarm.strike(mob, new Vec3(1.0, 0.0, 0.0)), "it had one to lose");
		check(helper, mob.getMainHandItem().isEmpty(), "its hand is empty");
		ItemEntity weapon = helper.getEntities(EntityTypes.ITEM).getFirst();
		check(helper, weapon.getItem().is(Items.IRON_AXE) && weapon.getItem().isDamaged(), "the axe is in the air, and has seen use");
		check(helper, !Disarm.strike(mob, new Vec3(1.0, 0.0, 0.0)), "it has no other");
		helper.runAfterDelay(14, () -> check(helper, weapon.position().distanceTo(mob.position()) > 1.5, "it lands some way off: " + weapon.position().distanceTo(mob.position())));
		helper.succeedWhen(() -> check(helper, mob.isHolding(Items.IRON_AXE) && weapon.isRemoved(), "it has it again"));
	}

	/** One it would never leave behind is gone with it. */
	@GameTest(maxTicks = 60)
	public void oneThatIsOnlyTheirsGoesWithThem(final GameTestHelper helper) {
		Mob mob = armed(helper, 0.0F);
		Disarm.strike(mob, new Vec3(1.0, 0.0, 0.0));
		ItemEntity weapon = helper.getEntities(EntityTypes.ITEM).getFirst();
		mob.kill(helper.getLevel());
		helper.runAfterDelay(3, () -> {
			check(helper, weapon.isRemoved(), "the weapon is gone");
			helper.succeed();
		});
	}

	/** A bow is not struck out of a hand. */
	@GameTest
	public void aBowStays(final GameTestHelper helper) {
		Mob mob = armed(helper, 0.085F);
		mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
		check(helper, !Disarm.strike(mob, new Vec3(1.0, 0.0, 0.0)) && mob.isHolding(Items.BOW), "the bow is still there");
		helper.succeed();
	}
}
