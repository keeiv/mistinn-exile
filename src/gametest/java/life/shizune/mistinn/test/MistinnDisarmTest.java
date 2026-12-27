package life.shizune.mistinn.test;

import life.shizune.mistinn.enemy.Disarm;
import life.shizune.mistinn.enemy.StaggerService;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.weapon.HeavyService;
import life.shizune.mistinn.weapon.WeaponMaterial;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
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

	/** A war hammer swung in full takes a helmet off; a sword's heavy blow does not. */
	@GameTest(maxTicks = 80)
	public void aHammerTakesTheHelmet(final GameTestHelper helper) {
		this.heavy(helper, WeaponStyle.SMASH, true);
	}

	@GameTest(maxTicks = 80)
	public void aSwordDoesNot(final GameTestHelper helper) {
		this.heavy(helper, WeaponStyle.SLASH, false);
	}

	/** One thrown against a wall is hurt by it and takes longer to come round; with room behind it, it only flies. */
	@GameTest(maxTicks = 80, padding = 6)
	public void theWallHurtsToo(final GameTestHelper helper) {
		BlockPos.betweenClosed(0, 1, 0, 7, 1, 7).forEach(pos -> helper.setBlock(pos, Blocks.STONE));
		BlockPos.betweenClosed(1, 2, 5, 2, 4, 5).forEach(pos -> helper.setBlock(pos, Blocks.STONE_BRICKS));
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		Vec3 at = helper.absoluteVec(new Vec3(3.5, 2.0, 2.2));
		hunter.snapTo(at.x, at.y, at.z, 0.0F, 0.0F);
		hunter.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MistinnItems.WEAPONS.get(WeaponStyle.SMASH).get(WeaponMaterial.IRON)));
		Mob[] thrown = new Mob[2];
		for (int i = 0; i < 2; i++) {
			thrown[i] = helper.spawnWithNoFreeWill(EntityTypes.HUSK, new Vec3(i == 0 ? 2.4 : 4.6, 2.0, 3.6));
			thrown[i].getAttribute(Attributes.MAX_HEALTH).setBaseValue(400.0);
			thrown[i].getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(0.0);
			thrown[i].setHealth(400.0F);
		}
		HeavyService.release(hunter, hunter.getMainHandItem(), 60);
		// before the other one comes to the edge of the test's own ground
		helper.runAfterDelay(9, () -> {
			float walled = 400.0F - thrown[0].getHealth();
			float free = 400.0F - thrown[1].getHealth();
			check(helper, free > 0.0F && walled > free + 1.5F, "the wall adds to it: " + walled + " to " + free);
			int walledFor = StaggerService.remaining(thrown[0]);
			int freeFor = StaggerService.remaining(thrown[1]);
			check(helper, walledFor > freeFor, "and it takes longer to come round: " + walledFor + " to " + freeFor);
			hunter.level().getServer().getPlayerList().remove(hunter);
			helper.succeed();
		});
	}

	private void heavy(final GameTestHelper helper, final WeaponStyle style, final boolean off) {
		BlockPos.betweenClosed(0, 1, 0, 7, 1, 7).forEach(pos -> helper.setBlock(pos, Blocks.STONE));
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		Vec3 at = helper.absoluteVec(new Vec3(3.5, 2.0, 2.0));
		hunter.snapTo(at.x, at.y, at.z, 0.0F, 0.0F);
		hunter.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MistinnItems.WEAPONS.get(style).get(WeaponMaterial.IRON)));
		Mob zombie = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, new Vec3(3.5, 2.0, 3.8));
		zombie.getAttribute(Attributes.MAX_HEALTH).setBaseValue(400.0);
		zombie.setHealth(400.0F);
		zombie.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
		check(helper, HeavyService.release(hunter, hunter.getMainHandItem(), 60), "the blow is on its way");
		helper.runAfterDelay(20, () -> {
			check(helper, zombie.getHealth() < 400.0F, "it lands");
			check(helper, zombie.getItemBySlot(EquipmentSlot.HEAD).isEmpty() == off, "the helmet is off: " + off);
			check(helper, helper.getEntities(EntityTypes.ITEM).size() == (off ? 1 : 0), "and lies there: " + off);
			hunter.level().getServer().getPlayerList().remove(hunter);
			helper.succeed();
		});
	}
}
