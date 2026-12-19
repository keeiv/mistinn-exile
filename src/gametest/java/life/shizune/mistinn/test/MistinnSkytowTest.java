package life.shizune.mistinn.test;

import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.skytow.Skytow;
import life.shizune.mistinn.skytow.SkytowService;
import life.shizune.mistinn.stamina.StaminaService;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/**
 * 曳空蟲 on a dedicated server: the case gives two bugs, each pull spends one and a little stamina, the bugs come home
 * on their own clock, a catch needs a blow first, and a hunter with no arm to hold the line lets nothing go.
 */
public final class MistinnSkytowTest {
	/** Steps of the server's own clock it takes a bug to come home. */
	private static final int STEPS_HOME = SkytowService.BACK_TICKS / 4;

	@GameTest(maxTicks = 100)
	public void bugsAndPulls(final GameTestHelper helper) {
		ServerPlayer player = MockHunter.in(helper, GameType.SURVIVAL);
		Vec3 ahead = player.position().add(0.0, 3.0, 6.0);
		helper.assertFalse(SkytowService.request(player, SkytowService.Kind.PULL, ahead), "no case, no bug");

		player.getInventory().add(new ItemStack(MistinnItems.SKYTOW_CASE));
		SkytowService.keepNow(player);
		helper.assertTrue(Skytow.of(player).held() == SkytowService.BUGS && Skytow.of(player).ready() == SkytowService.BUGS,
			"a case carried holds two: " + Skytow.of(player));

		float stamina = StaminaService.get(player);
		helper.assertTrue(SkytowService.request(player, SkytowService.Kind.PULL, ahead), "a pull lets one go");
		helper.assertTrue(Skytow.of(player).ready() == 1, "one left in the case: " + Skytow.of(player));
		helper.assertTrue(Math.abs(stamina - StaminaService.get(player) - SkytowService.COST) < 1.0E-3F,
			"and the pull costs its stamina: " + (stamina - StaminaService.get(player)));
		helper.assertTrue(SkytowService.request(player, SkytowService.Kind.PULL, ahead), "the second goes too");
		helper.assertFalse(SkytowService.request(player, SkytowService.Kind.PULL, ahead), "with both out, nothing is left to let go");

		for (int i = 0; i < STEPS_HOME - 1; i++) {
			SkytowService.keepNow(player);
		}
		helper.assertTrue(Skytow.of(player).ready() == 0, "not home a step early: " + Skytow.of(player));
		SkytowService.keepNow(player);
		helper.assertTrue(Skytow.of(player).ready() == SkytowService.BUGS && Skytow.of(player).away().isEmpty(), "both home after eight seconds: " + Skytow.of(player));

		player.getInventory().clearContent();
		SkytowService.keepNow(player);
		helper.assertTrue(Skytow.of(player).held() == 0, "the case put down takes its bugs with it");
		player.getInventory().add(new ItemStack(MistinnItems.SKYTOW_CASE));
		SkytowService.keepNow(player);

		BodyService.set(player, BodyService.get(player).with(BodyPart.RIGHT_ARM, 0.0F));
		helper.assertTrue(SkytowService.handFree(player), "one arm still holds the line");
		BodyService.set(player, BodyService.get(player).with(BodyPart.LEFT_ARM, 0.0F));
		helper.assertFalse(SkytowService.handFree(player), "no arm left to hold it");
		helper.assertFalse(SkytowService.request(player, SkytowService.Kind.PULL, ahead), "so no bug goes");
		BodyService.restoreAll(player);

		helper.assertFalse(SkytowService.request(player, SkytowService.Kind.CATCH, ahead), "a catch with no blow to catch");
		// past the new hunter's moment of grace, so the blow lands
		helper.runAfterDelay(70, () -> {
			helper.assertTrue(player.hurtServer(helper.getLevel(), helper.getLevel().damageSources().generic(), 1.0F), "a hurt that is no blow lands");
			helper.assertFalse(SkytowService.request(player, SkytowService.Kind.CATCH, ahead), "but a bleed or a burn knocks no one off their feet");
			player.damageCooldownTime = 0;
			player.fallDistance = 6.0;
			helper.assertTrue(player.hurtServer(helper.getLevel(), helper.getLevel().damageSources().explosion(null, null), 1.0F), "a blast lands");
			float rested = StaminaService.get(player);
			helper.assertTrue(SkytowService.request(player, SkytowService.Kind.CATCH, ahead), "a catch after a blow");
			helper.assertTrue(player.fallDistance == 0.0, "the line forgives the fall");
			helper.assertTrue(StaminaService.get(player) >= rested, "and a catch costs a bug, not stamina");
			helper.succeed();
		});
	}
}
