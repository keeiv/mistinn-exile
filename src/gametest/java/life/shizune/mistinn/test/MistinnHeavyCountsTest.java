package life.shizune.mistinn.test;

import life.shizune.mistinn.registry.MistinnAttachments;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.stamina.StaminaService;
import life.shizune.mistinn.weapon.HeavyService;
import life.shizune.mistinn.weapon.WeaponMaterial;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;

/** A heavy blow is a blow like any other of the hunter's: its weapon's knockback tells, their hounds hear of it, and it is counted. */
public final class MistinnHeavyCountsTest {
	/** The tick a thrust let go on the second has landed by: a quarter of its fourteen. */
	private static final int LANDS = 7;

	@GameTest(maxTicks = 60)
	public void plain(final GameTestHelper helper) {
		struck(helper, false);
	}

	@GameTest(maxTicks = 60)
	public void enchanted(final GameTestHelper helper) {
		struck(helper, true);
	}

	/** One full thrust at a husk two blocks off: thrown well back with the enchantment, hardly without. */
	private static void struck(final GameTestHelper helper, final boolean knockback) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		ItemStack spear = new ItemStack(MistinnItems.WEAPONS.get(WeaponStyle.THRUST).get(WeaponMaterial.IRON));
		if (knockback) {
			spear.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.KNOCKBACK), 2);
		}
		hunter.setItemInHand(InteractionHand.MAIN_HAND, spear);
		hunter.setAttached(MistinnAttachments.STAMINA, StaminaService.max(hunter));
		Husk husk = helper.spawn(EntityTypes.HUSK, 3, 2, 4);
		husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(500.0);
		husk.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(0.0);
		husk.setHealth(500.0F);
		husk.setNoAi(true);
		hunter.snapTo(husk.getX(), husk.getY(), husk.getZ() - 2.0, 0.0F, 0.0F);
		helper.runAfterDelay(2, () -> helper.assertTrue(HeavyService.release(hunter, spear, 200), "the blow is let go"));
		helper.runAfterDelay(LANDS, () -> {
			helper.assertTrue(husk.getHealth() < 500.0F, "it lands, " + hunter.position() + " at " + husk.position());
			double thrown = husk.getDeltaMovement().horizontalDistance();
			helper.assertTrue(knockback ? thrown > 0.9 : thrown < 0.6, "thrown back at " + thrown);
			helper.assertTrue(hunter.getLastHurtMob() == husk, "the hunter's hounds know what was struck");
			helper.assertTrue(hunter.getStats().getValue(Stats.CUSTOM.get(Stats.DAMAGE_DEALT)) > 0, "and it is counted");
			husk.discard();
			helper.succeed();
		});
	}
}
