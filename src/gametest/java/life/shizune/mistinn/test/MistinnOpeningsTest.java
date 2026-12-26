package life.shizune.mistinn.test;

import life.shizune.mistinn.enemy.Openings;
import life.shizune.mistinn.enemy.StaggerService;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.GameType;

/** The moment each creature of the wild leaves itself open, and that it is not open the rest of the time. */
public final class MistinnOpeningsTest {
	/** A phantom struck as it circles flies on; struck as it dives it drops, and is then wary. */
	@GameTest(maxTicks = 80)
	public void aDivingPhantomDrops(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		Mob phantom = helper.spawn(EntityTypes.PHANTOM, new BlockPos(3, 7, 3));
		strike(hunter, phantom);
		boolean circling = StaggerService.staggered(phantom);
		WrappedGoal dive = phantom.getGoalSelector().getAvailableGoals().stream().filter(goal -> goal.getGoal() instanceof Openings.Swoop).findFirst().orElseThrow();
		dive.start();
		strike(hunter, phantom);
		boolean diving = StaggerService.staggered(phantom);
		boolean over = !dive.isRunning();
		double from = phantom.getY();
		helper.runAfterDelay(8, () -> {
			double fell = from - phantom.getY();
			boolean wary = Openings.wary(phantom);
			phantom.discard();
			gone(hunter);
			helper.assertFalse(circling, "one that circles is not open");
			helper.assertTrue(diving && over, "one that dives is caught, and its dive is over");
			helper.assertTrue(fell > 2.0, "it drops: " + fell);
			helper.assertTrue(wary, "and is wary after");
			helper.succeed();
		});
	}

	/** A witch struck as she drinks loses the bottle, and what was in it. */
	@GameTest(maxTicks = 80)
	public void aDrinkingWitchSpills(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		Witch witch = helper.spawn(EntityTypes.WITCH, new BlockPos(3, 2, 3));
		strike(hunter, witch);
		boolean idle = StaggerService.staggered(witch);
		witch.setItemSlot(EquipmentSlot.MAINHAND, PotionContents.createItemStack(Items.POTION, Potions.HEALING));
		witch.setUsingItem(true);
		strike(hunter, witch);
		boolean caught = StaggerService.staggered(witch);
		boolean spilt = !witch.isDrinkingPotion() && witch.getMainHandItem().isEmpty();
		witch.discard();
		gone(hunter);
		helper.assertFalse(idle, "with nothing at her lips she is not open");
		helper.assertTrue(caught && spilt, "drinking, she is, and the bottle is gone: " + caught + ", " + spilt);
		helper.succeed();
	}

	/** A blow of a hunter's. */
	private static void strike(final ServerPlayer hunter, final Mob mob) {
		mob.damageCooldownTime = 0;
		mob.hurtServer(hunter.level(), hunter.damageSources().playerAttack(hunter), 1.0F);
	}

	private static void gone(final ServerPlayer hunter) {
		hunter.level().getServer().getPlayerList().remove(hunter);
	}
}
