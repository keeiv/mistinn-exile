package life.shizune.mistinn.test;

import life.shizune.mistinn.food.HungerCap;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;

/** Damp food shrinks the stomach; nights in a bed bring it back, a drumstick each, and never past whole. */
public final class MistinnStomachTest {
	@GameTest
	public void settlesNightByNight(final GameTestHelper helper) {
		ServerPlayer player = MockHunter.in(helper, GameType.SURVIVAL);
		HungerCap.spoil(player);
		HungerCap.spoil(player);
		helper.assertTrue(HungerCap.of(player) == HungerCap.FULL - 2 * HungerCap.SPOIL, "two damp meals, two drumsticks: " + HungerCap.of(player));
		helper.assertTrue(HungerCap.settle(player) && HungerCap.of(player) == HungerCap.FULL - HungerCap.SPOIL, "a night brings one back: " + HungerCap.of(player));
		helper.assertTrue(HungerCap.settle(player) && HungerCap.of(player) == HungerCap.FULL, "and the next the other: " + HungerCap.of(player));
		helper.assertFalse(HungerCap.settle(player), "a whole stomach has nothing to settle");
		helper.assertTrue(HungerCap.of(player) == HungerCap.FULL, "and grows no larger: " + HungerCap.of(player));
		helper.succeed();
	}
}
