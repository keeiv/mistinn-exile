package life.shizune.mistinn.test;

import life.shizune.mistinn.hunt.BeastBalance;
import life.shizune.mistinn.hunt.BeastTrips;
import life.shizune.mistinn.hunt.Grindmaw;
import life.shizune.mistinn.registry.HuntEntities;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.stamina.StaminaService;
import life.shizune.mistinn.weapon.ParryService;
import life.shizune.mistinn.weapon.WeaponMaterial;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;

/** A great beast's blow is met as a keeper's is: never stopped whole, and three in a row take its feet from under it. */
public final class MistinnBeastParryTest {
	@GameTest(maxTicks = 40)
	public void threeInARow(final GameTestHelper helper) {
		ServerPlayer player = MockHunter.in(helper, GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MistinnItems.WEAPONS.get(WeaponStyle.SLASH).get(WeaponMaterial.IRON)));
		Grindmaw beast = helper.spawn(HuntEntities.GRINDMAW, new BlockPos(2, 2, 2));
		beast.setNoAi(true);
		player.snapTo(beast.getX(), beast.getY(), beast.getZ() - (beast.getBbWidth() + player.getBbWidth()) / 2.0 - 1.0, 0.0F, 0.0F);
		for (int i = 1; i <= BeastBalance.PARRIES; i++) {
			helper.assertFalse(BeastTrips.tripped(beast), "on its feet before parry " + i);
			ParryService.forget(player);
			StaminaService.restore(player, StaminaService.MAX);
			int perfects = ParryService.perfects;
			helper.assertTrue(ParryService.raise(player), "the guard goes up");
			ParryService.meet(player, helper.getLevel(), beast.damageSources().mobAttack(beast), 10.0F);
			helper.assertTrue(ParryService.perfects == perfects + 1, "the blow is met at the last moment");
			helper.assertTrue(Math.abs(ParryService.lastTaken - ParryService.lastFull * ParryService.GREAT) < 1.0E-4F, "three tenths of it still land: " + ParryService.lastTaken);
		}
		helper.assertTrue(BeastTrips.tripped(beast), "and the third brings it down");
		helper.succeed();
	}
}
