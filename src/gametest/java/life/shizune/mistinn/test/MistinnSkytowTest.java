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
 * on their own clock, a catch needs a blow first, and a hunter with no arm to hold the line lets nothing go; then the
 * ways that are this world's own: one hand, the fog tide, a wild bug and a snapped line.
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

	/** 單臂, 霧養, 斷絲 and 野蟲: the ways of the bugs that are this world's own. */
	@GameTest(maxTicks = 100)
	public void ownWays(final GameTestHelper helper) {
		ServerPlayer player = MockHunter.in(helper, GameType.SURVIVAL);
		Vec3 ahead = player.position().add(0.0, 3.0, 6.0);
		player.getInventory().add(new ItemStack(MistinnItems.SKYTOW_CASE));
		SkytowService.keepNow(player);

		// one hand holds the whole of it
		helper.assertTrue(SkytowService.hands(player) == 2 && SkytowService.pullTicks(player) == SkytowService.PULL_TICKS, "two hands, the full pull");
		BodyService.set(player, BodyService.get(player).with(BodyPart.RIGHT_ARM, 0.0F));
		helper.assertTrue(SkytowService.hands(player) == 1 && SkytowService.pullTicks(player) == SkytowService.ONE_HAND_TICKS, "one hand, a shorter pull");
		helper.assertFalse(SkytowService.rightHand(player), "and the line is in the hand that can hold it");
		float arm = BodyService.get(player).get(BodyPart.LEFT_ARM);
		helper.assertTrue(SkytowService.request(player, SkytowService.Kind.PULL, ahead), "a one-handed pull");
		helper.assertTrue(Math.abs(arm - BodyService.get(player).get(BodyPart.LEFT_ARM) - SkytowService.ONE_HAND_STRAIN) < 1.0E-3F,
			"the arm that held it feels it: " + BodyService.get(player));
		BodyService.restoreAll(player);

		// home faster in the fog tide
		player.setAttached(Skytow.BUGS, new Skytow(SkytowService.BUGS, java.util.List.of(SkytowService.BACK_TICKS), 0));
		player.setAttached(life.shizune.mistinn.tide.TideService.FOG, true);
		helper.assertTrue(SkytowService.rate(player) == SkytowService.FOG_RATE, "the fog tide brings them home faster");
		SkytowService.keepNow(player);
		helper.assertTrue(Skytow.of(player).away().getFirst() == SkytowService.BACK_TICKS - Math.round(4 * SkytowService.FOG_RATE), "by a bigger step: " + Skytow.of(player));
		player.removeAttached(life.shizune.mistinn.tide.TideService.FOG);
		helper.assertTrue(SkytowService.rate(player) == 1.0F, "and at the usual pace out of it");

		// coaxing one in leaves the bugs still out on their own clocks, however often the hand goes in
		player.setAttached(Skytow.BUGS, new Skytow(SkytowService.BUGS, java.util.List.of(100), 0));
		life.shizune.mistinn.skytow.WildBugs.coax(player, player.blockPosition());
		life.shizune.mistinn.skytow.WildBugs.coax(player, player.blockPosition());
		helper.assertTrue(Skytow.of(player).away().equals(java.util.List.of(100)) && Skytow.of(player).held() == 3,
			"the clock of the bug still out is untouched: " + Skytow.of(player));

		// a wild bug: a third, while it stays
		player.setAttached(Skytow.BUGS, new Skytow(SkytowService.BUGS, java.util.List.of(), 0));
		life.shizune.mistinn.skytow.WildBugs.coax(player, player.blockPosition());
		helper.assertTrue(Skytow.of(player).held() == 3 && Skytow.of(player).ready() == 3, "a wild bug makes three: " + Skytow.of(player));
		for (int i = 0; i < 3; i++) {
			helper.assertTrue(SkytowService.request(player, SkytowService.Kind.PULL, ahead), "pull " + (i + 1) + " of three");
			StaminaService.restore(player, 100.0F);
		}
		// its time all but up while all three are out
		player.setAttached(Skytow.BUGS, Skytow.of(player).withWild(4));
		SkytowService.keepNow(player);
		Skytow left = Skytow.of(player);
		helper.assertTrue(left.wild() == 0 && left.held() == 2 && left.away().size() == 2 && left.ready() == 0,
			"its time up, it goes its own way, and the two of the case are still out: " + left);

		// struck while towed, the silk snaps
		player.setAttached(Skytow.BUGS, new Skytow(SkytowService.BUGS, java.util.List.of(), 0));
		helper.runAfterDelay(70, () -> {
			helper.assertTrue(SkytowService.request(player, SkytowService.Kind.PULL, ahead), "a pull");
			helper.assertTrue(player.hurtServer(helper.getLevel(), helper.getLevel().damageSources().explosion(null, null), 1.0F), "and a blast while it lasts");
			helper.assertTrue(Skytow.of(player).away().getFirst() >= 2 * SkytowService.BACK_TICKS - 8,
				"the line snaps: that bug takes as long again to come home: " + Skytow.of(player));

			// feet on a wall, the line has done its work: a blow there snaps nothing
			player.setAttached(Skytow.BUGS, new Skytow(SkytowService.BUGS, java.util.List.of(), 0));
			StaminaService.restore(player, 100.0F);
			player.damageCooldownTime = 0;
			helper.assertTrue(SkytowService.request(player, SkytowService.Kind.PULL, ahead), "a pull into a wall");
			SkytowService.wallNow(player, true);
			helper.assertTrue(SkytowService.wallRun(player), "and up it");
			helper.assertTrue(player.hurtServer(helper.getLevel(), helper.getLevel().damageSources().explosion(null, null), 1.0F), "a blast on the wall");
			helper.assertTrue(Skytow.of(player).away().getFirst() <= SkytowService.BACK_TICKS && SkytowService.wallRun(player),
				"the line held and the run goes on: " + Skytow.of(player));
			SkytowService.wallNow(player, false);
			helper.succeed();
		});
	}
}
