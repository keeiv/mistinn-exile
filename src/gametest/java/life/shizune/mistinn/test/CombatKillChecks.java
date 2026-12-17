package life.shizune.mistinn.test;

import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.skill.Skills;
import life.shizune.mistinn.weapon.HeavyService;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;

/** Checks of MistinnCombatTest on whose a kill is: dead arms let nothing go, and a fire's kill is the hunter's. */
final class CombatKillChecks {
	private CombatKillChecks() {
	}

	/** Both arms destroyed while charging: letting go strikes nothing, on the server as on the hunter's screen. */
	static void deadArmsLetNothingGo(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos arena) {
		MistinnCombatTest.stand(context, world, arena, MistinnCombatTest.iron(WeaponStyle.SLASH), Skills.EMPTY);
		int target = MistinnCombatTest.husk(world, arena, 0.0, 2.0);
		world.getServer().runOnServer(server -> {
			ServerPlayer player = MistinnCombatTest.player(server);
			BodyService.set(player, BodyService.get(player).with(life.shizune.mistinn.body.BodyPart.LEFT_ARM, 0.0F).with(life.shizune.mistinn.body.BodyPart.RIGHT_ARM, 0.0F));
			MistinnCombatTest.check(!HeavyService.canLetGo(player, player.getMainHandItem()), "two dead arms cannot let a heavy blow go");
			MistinnCombatTest.check(!HeavyService.release(player, player.getMainHandItem(), 40), "so the release does nothing");
			BodyService.restoreAll(player);
			MistinnCombatTest.check(HeavyService.canLetGo(player, player.getMainHandItem()), "whole arms can");
		});
		context.waitTicks(10);
		MistinnCombatTest.check(MistinnCombatTest.lost(world, target) == 0.0F, "and nothing is struck: lost " + MistinnCombatTest.lost(world, target));
	}

	/** A creature that dies of the lantern's fire after the burst is still the hunter's kill. */
	static void fireKillIsTheHunters(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos arena) {
		MistinnCombatTest.stand(context, world, arena, MistinnItems.LANTERN_STAFF, MistinnCombatTest.skills(0, 0, 4));
		int target = MistinnCombatTest.husk(world, arena, 0.0, 3.0);
		world.getServer().runOnServer(server -> life.shizune.mistinn.achievement.AchievementService.clear(MistinnCombatTest.player(server)));
		MistinnCombatTest.heavyLanded(context, world, 1.0F);
		// counted from after the burst, whose own achievement pays too
		int salt = world.getServer().computeOnServer(server -> {
			MistinnCombatTest.check(MistinnCombatTest.mob(server, target).getRemainingFireTicks() > 0 || MistinnCombatTest.mob(server, target).isOnFire(), "the burst sets it alight");
			MistinnCombatTest.mob(server, target).setHealth(1.0F);
			return life.shizune.mistinn.salt.SaltService.get(MistinnCombatTest.player(server));
		});
		for (int i = 0; i < 100 && world.getServer().computeOnServer(server -> MistinnCombatTest.mob(server, target) != null && MistinnCombatTest.mob(server, target).isAlive()); i++) {
			context.waitTicks(1);
		}
		world.getServer().runOnServer(server -> {
			ServerPlayer player = MistinnCombatTest.player(server);
			int gained = life.shizune.mistinn.salt.SaltService.get(player) - salt;
			MistinnCombatTest.check(gained >= 200, "the fire's kill pays the hunter the husk's salt: " + gained);
			MistinnCombatTest.check(life.shizune.mistinn.achievement.AchievementService.has(player, "kill:spear"), "and counts for the staff's branch");
		});
	}
}
