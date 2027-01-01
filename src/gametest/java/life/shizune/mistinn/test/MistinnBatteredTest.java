package life.shizune.mistinn.test;

import life.shizune.mistinn.gear.Battered;
import life.shizune.mistinn.gear.NightVision;
import life.shizune.mistinn.registry.MistinnItems;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** The mod's own gear comes away worn through, one point of durability left; the base game's breaks as ever. */
public final class MistinnBatteredTest {
	@GameTest
	public void wornThroughItComesAway(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		// on the test's own ground: what falls where nobody keeps the land awake is not to be found
		hunter.snapTo(helper.absoluteVec(new Vec3(1.5, 2.0, 1.5)));
		ItemStack blade = new ItemStack(MistinnItems.ANCHOR_BLADE);
		blade.setDamageValue(blade.getMaxDamage() - 1);
		hunter.setItemSlot(EquipmentSlot.MAINHAND, blade);
		hunter.getMainHandItem().hurtAndBreak(3, hunter, EquipmentSlot.MAINHAND);
		helper.assertTrue(hunter.getMainHandItem().isEmpty(), "the hand is bare: " + hunter.getMainHandItem());
		// a bare hunter has no room for it, so it lies at their feet
		ItemEntity fallen = hunter.level().getEntitiesOfClass(ItemEntity.class, hunter.getBoundingBox().inflate(4.0),
			entity -> entity.getItem().is(MistinnItems.ANCHOR_BLADE)).stream().findFirst().orElse(null);
		helper.assertTrue(fallen != null && fallen.getItem().getMaxDamage() - fallen.getItem().getDamageValue() == 1, "the blade lies there with one point left");
		fallen.discard();

		ItemStack sword = new ItemStack(Items.IRON_SWORD);
		sword.setDamageValue(sword.getMaxDamage() - 1);
		hunter.setItemSlot(EquipmentSlot.MAINHAND, sword);
		hunter.getMainHandItem().hurtAndBreak(3, hunter, EquipmentSlot.MAINHAND);
		helper.assertTrue(hunter.level().getEntitiesOfClass(ItemEntity.class, hunter.getBoundingBox().inflate(4.0),
			entity -> entity.getItem().is(Items.IRON_SWORD)).isEmpty(), "an iron sword is gone");
		helper.assertTrue(!Battered.outlasts(new ItemStack(MistinnItems.NIGHT_VISION)) && NightVision.is(new ItemStack(MistinnItems.NIGHT_VISION)), "the goggles still burst");
		helper.assertTrue(!Battered.outlasts(new ItemStack(MistinnItems.SURGERY_KIT)), "and a kit is used up");
		hunter.discard();
		helper.succeed();
	}
}
