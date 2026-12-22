package life.shizune.mistinn.test;

import life.shizune.mistinn.stamina.StaminaService;
import life.shizune.mistinn.stamina.Stride;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.level.GameType;

/** Running costs its full price with something after the hunter, and little on a quiet road, which never takes it all. */
public final class MistinnStrideTest {
	private static final float COST = 0.3F;

	@GameTest(maxTicks = 80)
	public void roadAndFight(final GameTestHelper helper) {
		ServerPlayer player = MockHunter.in(helper, GameType.SURVIVAL);
		player.snapTo(helper.absoluteVec(new net.minecraft.world.phys.Vec3(1.5, 2.0, 1.5)));
		StaminaService.restore(player, StaminaService.MAX);
		helper.assertTrue(Math.abs(Stride.cost(player, COST) - COST * Stride.ROAD) < 1.0E-4F, "on a quiet road, a third: " + Stride.cost(player, COST));
		StaminaService.spend(player, StaminaService.max(player) * (1.0F - Stride.KEPT));
		helper.assertTrue(Stride.cost(player, COST) == 0.0F, "and never the last two fifths: " + Stride.cost(player, COST));

		Husk husk = helper.spawn(EntityTypes.HUSK, new BlockPos(3, 2, 3));
		husk.setNoAi(true);
		husk.setTarget(player);
		helper.runAfterDelay(15L, () -> {
			helper.assertTrue(Stride.cost(player, COST) == COST, "with something after them, the full price: " + Stride.cost(player, COST));
			husk.discard();
		});
		helper.runAfterDelay(40L, () -> {
			helper.assertTrue(Stride.cost(player, COST) == COST, "and still, a moment after it is gone");
			helper.succeed();
		});
	}
}
