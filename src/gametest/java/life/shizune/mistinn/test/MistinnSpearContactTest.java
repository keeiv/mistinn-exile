package life.shizune.mistinn.test;

import java.lang.reflect.Field;
import life.shizune.mistinn.fix.VanillaFixes;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.KineticWeapon;
import net.minecraft.world.phys.Vec3;

/**
 * A spear's charge that reaches a target too slowly to do anything no longer holds that target off for the contact
 * cooldown (MC-310858). A spearman stands still and charges at a pig: nothing happens, as it should. In the same tick
 * the spearman is set running and charges again; vanilla had already remembered the pig as stabbed, so the second,
 * fast charge did nothing either. With the mend the pig is struck. With the mend switched off the old behaviour comes
 * back, which shows the test catches the fault.
 */
public final class MistinnSpearContactTest {
	/** The pig is struck by a fast charge that follows a still one in the same tick. */
	@GameTest(maxTicks = 20)
	public void aStillChargeLeavesTheTargetFree(final GameTestHelper helper) {
		helper.assertTrue(VanillaFixes.on(VanillaFixes.SPEAR_CONTACT), "the mend is on by default");
		helper.assertTrue(charge(helper, 1), "a fast charge strikes the pig after a still one in the same tick");
		helper.succeed();
	}

	/** With the switch off, the still charge still holds the pig off: vanilla's fault, kept for whoever wants it. */
	@GameTest(maxTicks = 20)
	public void theSwitchKeepsVanillasWay(final GameTestHelper helper) {
		VanillaFixes.set(VanillaFixes.SPEAR_CONTACT, false);
		try {
			helper.assertFalse(charge(helper, 5), "with the mend off, the still charge holds the pig off");
		} finally {
			VanillaFixes.set(VanillaFixes.SPEAR_CONTACT, true);
		}
		helper.succeed();
	}

	/** Charges once standing and once running at a pig two blocks ahead, both in this tick; whether the pig was hurt. */
	private static boolean charge(final GameTestHelper helper, final int lane) {
		Zombie spearman = helper.spawn(EntityTypes.ZOMBIE, new BlockPos(lane, 1, 1));
		Pig pig = helper.spawn(EntityTypes.PIG, new BlockPos(lane, 1, 3));
		for (var mob : new net.minecraft.world.entity.Mob[] {spearman, pig}) {
			mob.setNoAi(true);
			mob.setSilent(true);
		}
		// aim at the pig's middle: a level thrust from a zombie's eyes passes over a pig's back
		spearman.lookAt(EntityAnchorArgument.Anchor.EYES, pig.getBoundingBox().getCenter());
		spearman.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SPEAR));
		spearman.startUsingItem(InteractionHand.MAIN_HAND);
		ItemStack spear = spearman.getUseItem();
		KineticWeapon kinetic = spear.get(DataComponents.KINETIC_WEAPON);
		helper.assertTrue(kinetic != null, "an iron spear charges");
		// one tick past the charge's wind-up
		int remaining = spear.getUseDuration(spearman) - kinetic.delayTicks() - 1;
		float health = pig.getHealth();

		speed(spearman, Vec3.ZERO);
		kinetic.damageEntities(spear, remaining, spearman, EquipmentSlot.MAINHAND);
		helper.assertTrue(pig.getHealth() == health, "standing still, the charge does nothing to the pig");

		// half a block a tick along the look: ten blocks a second, well past every threshold
		speed(spearman, spearman.getLookAngle().scale(0.5));
		kinetic.damageEntities(spear, remaining, spearman, EquipmentSlot.MAINHAND);
		return pig.getHealth() < health;
	}

	/** Sets how far the entity moved over the last tick, which is all a charge reads of its speed. */
	private static void speed(final Entity entity, final Vec3 perTick) {
		try {
			Field known = Entity.class.getDeclaredField("lastKnownSpeed");
			known.setAccessible(true);
			known.set(entity, perTick);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException("an entity's known speed could not be set", e);
		}
	}
}
