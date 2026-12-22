package life.shizune.mistinn.test;

import life.shizune.mistinn.medical.TreatmentItem;
import life.shizune.mistinn.medical.TreatmentService;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.skill.SkillService;
import life.shizune.mistinn.supply.SupplyService;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;

/**
 * What a hunter paid for is theirs. An order on its way outlives the hunter who made it, and a repair kit is not spent on
 * another breastplate put on halfway through.
 */
public final class MistinnPaidForTest {
	@GameTest
	public void orderOutlivesDeath(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.CREATIVE);
		SupplyService.Order order = new SupplyService.Order("tourniquet", helper.getLevel().getGameTime() + 12000L);
		SupplyService.Drop drop = new SupplyService.Drop(helper.absolutePos(new BlockPos(1, 2, 1)), order.due(), order.due() + SupplyService.MARKED);
		hunter.setAttached(SupplyService.ORDER, order);
		hunter.setAttached(SupplyService.DROP, drop);
		ServerPlayer again = helper.getLevel().getServer().getPlayerList().respawn(hunter, false, Entity.RemovalReason.KILLED);
		SupplyService.Order kept = again.getAttached(SupplyService.ORDER);
		SupplyService.Drop falling = again.getAttached(SupplyService.DROP);
		helper.getLevel().getServer().getPlayerList().remove(again);
		helper.assertTrue(order.equals(kept), "an order paid for is still on its way after a death");
		helper.assertTrue(drop.equals(falling), "and a barrel coming down still comes down where it was seen");
		helper.succeed();
	}

	@GameTest(maxTicks = 100)
	public void repairStaysWithItsPiece(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		BlockPos at = helper.absolutePos(new BlockPos(2, 2, 2));
		hunter.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
		ItemStack worn = new ItemStack(MistinnItems.ARMORS.get(3));
		worn.setDamageValue(worn.getMaxDamage() / 2);
		hunter.setItemSlot(EquipmentSlot.CHEST, worn);
		ItemStack kit = new ItemStack(MistinnItems.ARMOR_REPAIR_KITS.getFirst());
		hunter.setItemInHand(InteractionHand.MAIN_HAND, kit);
		TreatmentService.start(hunter, InteractionHand.MAIN_HAND, kit, (TreatmentItem) kit.getItem());
		helper.runAfterDelay(5, () -> {
			boolean going = TreatmentService.active(hunter);
			// a blow lands on it meanwhile: still the same piece
			hunter.getItemBySlot(EquipmentSlot.CHEST).setDamageValue(worn.getDamageValue() + 1);
			helper.runAfterDelay(5, () -> {
				boolean still = TreatmentService.active(hunter);
				hunter.setItemSlot(EquipmentSlot.CHEST, new ItemStack(MistinnItems.ARMORS.get(3)));
				helper.runAfterDelay(5, () -> {
					boolean on = TreatmentService.active(hunter);
					helper.getLevel().getServer().getPlayerList().remove(hunter);
					helper.assertTrue(going && still, "a repair goes on while its piece is worn, struck or not");
					helper.assertFalse(on, "and stops when another is put on in its place");
					helper.succeed();
				});
			});
		});
	}

	/** A treatment broken off half way goes on from there when it is taken up again, and is not done any sooner than that. */
	@GameTest(maxTicks = 200)
	public void brokenOffIsNotAllLost(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		BlockPos at = helper.absolutePos(new BlockPos(2, 2, 2));
		hunter.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
		ItemStack pills = new ItemStack(MistinnItems.PAINKILLERS);
		hunter.setItemInHand(InteractionHand.MAIN_HAND, pills);
		TreatmentItem item = (TreatmentItem) pills.getItem();
		int whole = SkillService.treatmentTicks(hunter, item.ticks(hunter, pills));
		TreatmentService.start(hunter, InteractionHand.MAIN_HAND, pills, item);
		helper.runAfterDelay(whole * 3 / 4, () -> {
			TreatmentService.interrupt(hunter);
			TreatmentService.start(hunter, InteractionHand.MAIN_HAND, pills, item);
			helper.runAfterDelay(whole / 4, () -> {
				boolean going = TreatmentService.active(hunter);
				helper.runAfterDelay(whole / 2, () -> {
					boolean over = !TreatmentService.active(hunter) && TreatmentService.numb(hunter);
					helper.getLevel().getServer().getPlayerList().remove(hunter);
					helper.assertTrue(going, "only half of it is kept");
					helper.assertTrue(over, "and the rest takes the time that is left");
					helper.succeed();
				});
			});
		});
	}
}
