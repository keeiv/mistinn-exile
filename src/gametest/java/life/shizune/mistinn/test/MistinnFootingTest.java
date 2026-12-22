package life.shizune.mistinn.test;

import java.util.Set;
import life.shizune.mistinn.hunt.BeastTrips;
import life.shizune.mistinn.hunt.Grindmaw;
import life.shizune.mistinn.registry.HuntEntities;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.skill.SkillService;
import life.shizune.mistinn.skill.Skills;
import life.shizune.mistinn.skill.StrengthPerks;
import life.shizune.mistinn.weapon.HeavyService;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;

/** What a hunter's blow moves: a husk is flung by the tide maul's ring, and a great beast beside it stands where it stood. */
public final class MistinnFootingTest {
	@GameTest(maxTicks = 80)
	public void bellRing(final GameTestHelper helper) {
		ServerPlayer player = MockHunter.in(helper, GameType.SURVIVAL);
		SkillService.set(player, new Skills(Set.of("slide", "strength_1", "strength_2", "strength_3", "strength_4", "strength_5",
			"constitution_1", "constitution_2", "constitution_3")));
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MistinnItems.TIDE_MAUL));
		Husk husk = helper.spawn(EntityTypes.HUSK, new BlockPos(2, 2, 4));
		Grindmaw beast = helper.spawn(HuntEntities.GRINDMAW, new BlockPos(4, 2, 2));
		husk.setNoAi(true);
		beast.setNoAi(true);
		player.snapTo(husk.getX(), husk.getY(), husk.getZ() - 1.5, 0.0F, 0.0F);
		float whole = beast.getHealth();
		helper.assertTrue(HeavyService.release(player, player.getMainHandItem(), 200), "a full charge is let go");
		double[] furthest = new double[1];
		helper.onEachTick(() -> furthest[0] = Math.max(furthest[0], beast.getDeltaMovement().length()));
		helper.runAfterDelay(30, () -> {
			helper.assertTrue(beast.getHealth() < whole, "the ring reaches the beast");
			helper.assertTrue(husk.getDeltaMovement().horizontalDistance() > 0.3, "the husk is flung: " + husk.getDeltaMovement());
			helper.assertTrue(furthest[0] < 0.1, "and the beast is not: " + furthest[0]);
			helper.succeed();
		});
	}

	@GameTest
	public void downIsAnOpening(final GameTestHelper helper) {
		Grindmaw beast = helper.spawn(HuntEntities.GRINDMAW, new BlockPos(2, 2, 2));
		helper.assertFalse(StrengthPerks.staggered(beast), "on its feet it gives none");
		BeastTrips.trip(beast, helper.getLevel());
		helper.assertTrue(StrengthPerks.staggered(beast), "down, it is as open as anything rocked back");
		helper.succeed();
	}
}
