package life.shizune.mistinn.test;

import java.util.List;
import life.shizune.mistinn.achievement.Achievement;
import life.shizune.mistinn.achievement.AchievementService;
import life.shizune.mistinn.grid.GridInventory;
import life.shizune.mistinn.grid.GridService;
import life.shizune.mistinn.hunt.Hirari;
import life.shizune.mistinn.registry.MistinnAttachments;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.salt.SaltService;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;

/** The one paralysis in a hundred: up, the achievement and its salt on the way, dead on landing, and nothing lost by it. */
public final class MistinnHirariTest {
	@GameTest(maxTicks = 200)
	public void theFallCostsNothing(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		hunter.snapTo(helper.absoluteVec(new net.minecraft.world.phys.Vec3(1.5, 2.0, 1.5)));
		hunter.getInventory().setItem(2, new ItemStack(Items.DIAMOND_SWORD));
		hunter.getInventory().setItem(3, new ItemStack(Items.TOTEM_OF_UNDYING));
		hunter.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.TOTEM_OF_UNDYING));
		GridService.set(hunter, GridService.get(hunter).withBackpack(new ItemStack(MistinnItems.BACKPACKS.getFirst())));
		SaltService.set(hunter, 100);
		Hirari.fling(hunter);
		helper.assertTrue(hunter.getDeltaMovement().y > 9.0, "up they go: " + hunter.getDeltaMovement());
		helper.onEachTick(() -> {
			if (hunter.isAlive()) {
				hunter.setOnGround(helper.getTick() > 40);
			}
		});
		helper.runAfterDelay(35, () -> {
			helper.assertTrue(hunter.isAlive() && AchievementService.has(hunter, Achievement.HIRARI), "earned in the air");
			helper.assertTrue(SaltService.get(hunter) == 100 + 514, "and paid: " + SaltService.get(hunter));
		});
		helper.runAfterDelay(50, () -> {
			helper.assertTrue(!hunter.isAlive(), "and down: totem or no totem, it kills");
			helper.assertTrue(!hunter.hasAttached(MistinnAttachments.DEATH_MARK), "no stone is on its way");
			helper.assertTrue(helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, hunter.getBoundingBox().inflate(6.0)).isEmpty(),
				"nothing lies on the ground");
			ServerPlayer risen = helper.getLevel().getServer().getPlayerList().respawn(hunter, false, Entity.RemovalReason.KILLED);
			GridInventory grid = GridService.get(risen);
			helper.assertTrue(risen.getInventory().getItem(2).is(Items.DIAMOND_SWORD), "the sword is where it was: " + List.of(risen.getInventory().getItem(2)));
			helper.assertTrue(risen.getOffhandItem().is(Items.TOTEM_OF_UNDYING), "the totem was not spent");
			helper.assertTrue(!grid.backpack().isEmpty(), "the pack is still on their back");
			helper.assertTrue(SaltService.get(risen) == 100 + 514, "their salt is theirs: " + SaltService.get(risen));
			helper.assertTrue(!Hirari.is(risen), "and the next death is an ordinary one");
			helper.succeed();
		});
	}
}
