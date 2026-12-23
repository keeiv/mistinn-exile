package life.shizune.mistinn.test;

import life.shizune.mistinn.body.Blows;
import life.shizune.mistinn.enemy.WindupService;
import life.shizune.mistinn.registry.MistinnAttachments;
import life.shizune.mistinn.stamina.StaminaService;
import life.shizune.mistinn.weapon.ParryService;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;

/** A vanilla spear in a zombie's hand strikes a blow like any other: a guard meets it. */
public final class MistinnSpearBlowsTest {
	@GameTest(maxTicks = 100)
	public void aGuardMeetsASpear(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		Zombie zombie = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, 3, 2, 3);
		zombie.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SPEAR));
		hunter.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(life.shizune.mistinn.Mistinn.id("iron_blade"))));
		helper.runAfterDelay(65, () -> {
			hunter.snapTo(zombie.getX(), zombie.getY(), zombie.getZ() - 1.5, 0.0F, 0.0F);
			hunter.setAttached(MistinnAttachments.STAMINA, StaminaService.max(hunter));
			helper.assertTrue(Blows.byHand(zombie.getWeaponItem().getDamageSource(zombie)), "a spear's thrust is a blow");
			helper.assertTrue(!Blows.byHand(helper.getLevel().damageSources().thorns(zombie)), "thorns are none");
			helper.assertTrue(ParryService.raise(hunter), "the guard goes up");
			int before = ParryService.perfects;
			float health = hunter.getHealth();
			WindupService.land(helper.getLevel(), zombie, hunter);
			helper.assertTrue(ParryService.perfects == before + 1 && hunter.getHealth() == health, "the guard turned it");
			helper.succeed();
		});
	}
}
