package life.shizune.mistinn.test;

import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.fix.VanillaFixes;
import life.shizune.mistinn.mixin.LivingEntityInvoker;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;

/**
 * Health above the bare maximum survives being saved and read back (MC-17876). A zombie holds a sword that adds twenty
 * to its maximum and is left at thirty-five; written out and read back, vanilla cut it to the bare twenty before the
 * sword's modifier was on again. With the mend the thirty-five comes back once the first tick has put the sword's
 * modifier back on, and a blow taken in between is not undone.
 */
public final class MistinnHealthReloadTest {
	/** Read back, the zombie has its thirty-five again once its equipment is counted. */
	@GameTest(maxTicks = 20)
	public void healthAboveTheBareMaximumComesBack(final GameTestHelper helper) {
		float health = reload(helper, false);
		helper.assertTrue(health == 35.0F, "the saved thirty-five comes back (" + health + ")");
		helper.succeed();
	}

	/** A blow taken between reading and the first tick stands; the saved health is not put back over it. */
	@GameTest(maxTicks = 20)
	public void aBlowBeforeTheFirstTickStands(final GameTestHelper helper) {
		float health = reload(helper, true);
		helper.assertTrue(health == 15.0F, "the blow taken before the first tick stands (" + health + ")");
		helper.succeed();
	}

	/** With the switch off, vanilla's cut stands. */
	@GameTest(maxTicks = 20)
	public void theSwitchKeepsVanillasWay(final GameTestHelper helper) {
		VanillaFixes.set(VanillaFixes.HEALTH_RELOAD, false);
		try {
			float health = reload(helper, false);
			helper.assertTrue(health == 20.0F, "with the mend off, health is cut to the bare maximum (" + health + ")");
		} finally {
			VanillaFixes.set(VanillaFixes.HEALTH_RELOAD, true);
		}
		helper.succeed();
	}

	/** Writes a zombie at thirty-five of forty out and reads it into a fresh one; its health after the first equipment check. */
	private static float reload(final GameTestHelper helper, final boolean hurtBetween) {
		ServerLevel level = helper.getLevel();
		// never put into the world: there it would grow for the hunters of whichever tests stand next to this one
		Zombie zombie = EntityTypes.ZOMBIE.create(level, EntitySpawnReason.LOAD);
		ItemStack sword = new ItemStack(Items.IRON_SWORD);
		sword.set(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.builder()
			.add(Attributes.MAX_HEALTH, new AttributeModifier(Mistinn.id("test_health_reload"), 20.0, AttributeModifier.Operation.ADD_VALUE),
				EquipmentSlotGroup.MAINHAND)
			.build());
		zombie.setItemSlot(EquipmentSlot.MAINHAND, sword);
		((LivingEntityInvoker) zombie).mistinn$detectEquipmentUpdates();
		helper.assertTrue(zombie.getMaxHealth() == 40.0F, "the sword raises the maximum to forty (" + zombie.getMaxHealth() + ")");
		zombie.setHealth(35.0F);

		TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
		zombie.saveWithoutId(out);
		zombie.discard();
		Zombie again = EntityTypes.ZOMBIE.create(level, EntitySpawnReason.LOAD);
		again.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), out.buildResult()));
		if (hurtBetween) {
			again.setHealth(15.0F);
		}
		((LivingEntityInvoker) again).mistinn$detectEquipmentUpdates();
		float health = again.getHealth();
		again.discard();
		return health;
	}
}
