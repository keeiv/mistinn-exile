package life.shizune.mistinn.test;

import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.enemy.WindupService;
import life.shizune.mistinn.registry.MistinnAttachments;
import life.shizune.mistinn.skill.Skills;
import life.shizune.mistinn.stamina.StaminaService;
import life.shizune.mistinn.weapon.HeavyService;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import static life.shizune.mistinn.test.MistinnCombatTest.check;
import static life.shizune.mistinn.test.MistinnCombatTest.heavy;
import static life.shizune.mistinn.test.MistinnCombatTest.heavyLanded;
import static life.shizune.mistinn.test.MistinnCombatTest.husk;
import static life.shizune.mistinn.test.MistinnCombatTest.iron;
import static life.shizune.mistinn.test.MistinnCombatTest.lost;
import static life.shizune.mistinn.test.MistinnCombatTest.mob;
import static life.shizune.mistinn.test.MistinnCombatTest.player;
import static life.shizune.mistinn.test.MistinnCombatTest.pull;
import static life.shizune.mistinn.test.MistinnCombatTest.stand;

/** Each weapon's charged heavy blow in the combat test: how far it reaches and whom, what each kind does that the others do not, and that too little charge does nothing. */
public final class CombatHeavyChecks {
	private CombatHeavyChecks() {
	}

	/** The heavy blows, in the order the combat test has always run them. */
	static void run(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos arena) {
		heavyHitsTheWholeArc(context, world, arena);
		tooLittleChargeDoesNothing(context, world, arena);
		spearPiercesALine(context, world, arena);
		scytheDrawsThemIn(context, world, arena);
		daggerCutsTwice(context, world, arena);
		greatswordShakesTheGround(context, world, arena);
		hammerKnocksBack(context, world, arena);
		fullChargeBreaksAWindup(context, world, arena);
	}

	private static void heavyHitsTheWholeArc(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos arena) {
		stand(context, world, arena, iron(WeaponStyle.SLASH), Skills.EMPTY);
		int left = husk(world, arena, -1.2, 2.0);
		int centre = husk(world, arena, 0.0, 2.5);
		int right = husk(world, arena, 1.2, 2.0);
		int behind = husk(world, arena, 0.0, -2.0);
		int far = husk(world, arena, 0.0, 6.0);
		context.waitTicks(2);
		float stamina = world.getServer().computeOnServer(server -> StaminaService.get(player(server)));
		int wear = world.getServer().computeOnServer(server -> player(server).getMainHandItem().getDamageValue());
		heavy(context, world, 1.0F);
		for (int id : new int[] {left, centre, right}) {
			check(lost(world, id) > 8.0F, "a full heavy slash hits everything in its arc, about 12 each: lost " + lost(world, id));
		}
		check(lost(world, behind) == 0.0F && lost(world, far) == 0.0F, "but nothing behind or out of reach: " + lost(world, behind) + ", " + lost(world, far));
		float spent = stamina - world.getServer().computeOnServer(server -> StaminaService.get(player(server)));
		check(spent > 21.0F && spent < 23.5F, "it costs twice the swing, 22 stamina: " + spent);
		int worn = world.getServer().computeOnServer(server -> player(server).getMainHandItem().getDamageValue()) - wear;
		check(worn == HeavyService.DURABILITY, "and two durability: " + worn);
		// a light blow hits only the one it is aimed at
		context.waitTicks(40);
		world.getServer().runOnServer(server -> {
			ServerPlayer player = player(server);
			float[] before = {mob(server, left).getHealth(), mob(server, right).getHealth()};
			player.attack(mob(server, centre));
			check(mob(server, left).getHealth() == before[0] && mob(server, right).getHealth() == before[1], "a light swing hits only the one it is aimed at");
		});
	}

	private static void tooLittleChargeDoesNothing(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos arena) {
		stand(context, world, arena, iron(WeaponStyle.SLASH), Skills.EMPTY);
		int centre = husk(world, arena, 0.0, 2.5);
		world.getServer().runOnServer(server -> {
			ServerPlayer player = player(server);
			float stamina = StaminaService.get(player);
			check(!HeavyService.release(player, player.getMainHandItem(), 3), "let go after 3 of 16 ticks, under 30%: nothing happens");
			check(StaminaService.get(player) == stamina && player.getMainHandItem().getDamageValue() == 0, "and nothing is spent");
		});
		context.waitTicks(10);
		check(lost(world, centre) == 0.0F, "and nothing is hit");
	}

	private static void spearPiercesALine(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos arena) {
		stand(context, world, arena, iron(WeaponStyle.THRUST), Skills.EMPTY);
		int[] line = {husk(world, arena, 0.0, 2.0), husk(world, arena, 0.0, 3.6), husk(world, arena, 0.0, 5.2)};
		int aside = husk(world, arena, 2.4, 3.0);
		context.waitTicks(2);
		heavy(context, world, 1.0F);
		for (int id : line) {
			check(lost(world, id) > 8.0F, "the heavy thrust runs through the whole line: lost " + lost(world, id));
		}
		check(lost(world, aside) == 0.0F, "but not what stands aside: " + lost(world, aside));
	}

	private static void scytheDrawsThemIn(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos arena) {
		stand(context, world, arena, iron(WeaponStyle.REAP), Skills.EMPTY);
		int left = husk(world, arena, -2.5, 2.0);
		int right = husk(world, arena, 2.5, 2.0);
		int back = husk(world, arena, 0.0, -3.0);
		context.waitTicks(2);
		heavyLanded(context, world, 1.0F);
		check(lost(world, left) > 8.0F && lost(world, right) > 8.0F, "the reap's 200 degrees take both sides");
		check(lost(world, back) == 0.0F, "but not what is behind");
		double[] pulled = {pull(world, left), pull(world, right)};
		check(pulled[0] > 0.4 && pulled[1] > 0.4, "and draws them in, about 0.5 a tick toward the hunter: " + pulled[0] + ", " + pulled[1]);
	}

	private static void daggerCutsTwice(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos arena) {
		stand(context, world, arena, iron(WeaponStyle.FLURRY), Skills.EMPTY);
		int target = husk(world, arena, 0.0, 2.0);
		context.waitTicks(2);
		world.getServer().runOnServer(server -> HeavyService.release(player(server), player(server).getMainHandItem(), 12));
		// the server's clock and the husk's health, every tick: the cuts are two separate drops
		List<long[]> drops = new ArrayList<>();
		float last = 0.0F;
		for (int i = 0; i < 16; i++) {
			float now = lost(world, target);
			long time = world.getServer().computeOnServer(server -> server.overworld().getGameTime());
			if (now > last + 0.5F) {
				drops.add(new long[] {time, Math.round((now - last) * 10.0F)});
				last = now;
			}
			context.waitTicks(1);
		}
		List<String> seen = drops.stream().map(d -> "t" + d[0] + " -" + d[1] / 10.0F).toList();
		check(drops.size() == 2, "the heavy dagger cuts twice: " + seen);
		check(drops.get(0)[1] > 30 && drops.get(1)[1] > 30, "each cut lands about 5: " + seen);
		long gap = drops.get(1)[0] - drops.get(0)[0];
		check(gap >= HeavyService.FLURRY_GAP - 1 && gap <= HeavyService.FLURRY_GAP + 1, "the second " + HeavyService.FLURRY_GAP + " ticks after the first: " + seen);
	}

	private static void greatswordShakesTheGround(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos arena) {
		stand(context, world, arena, iron(WeaponStyle.CLEAVE), Skills.EMPTY);
		int near = husk(world, arena, 0.0, 3.0);
		int beyond = husk(world, arena, 0.0, 5.6);
		context.waitTicks(2);
		heavy(context, world, 1.0F);
		float full = lost(world, near);
		float shaken = lost(world, beyond);
		check(full > 14.0F, "the chop hits what it falls on, about 18: " + full);
		check(shaken > 5.0F && shaken < full * 0.7F, "and the ground it lands on shakes what is just past it, about half: " + shaken);
	}

	private static void hammerKnocksBack(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos arena) {
		stand(context, world, arena, iron(WeaponStyle.SMASH), Skills.EMPTY);
		int target = husk(world, arena, 0.0, 2.0);
		context.waitTicks(2);
		heavyLanded(context, world, 1.0F);
		double thrown = -pull(world, target);
		check(thrown > 0.9, "the heavy sweep throws it back hard: " + thrown);
	}

	private static void fullChargeBreaksAWindup(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos arena) {
		stand(context, world, arena, iron(WeaponStyle.SLASH), Skills.EMPTY);
		int target = husk(world, arena, 0.0, 2.0);
		world.getServer().runOnServer(server -> mob(server, target).setAttached(WindupService.WINDUP,
			new WindupService.Windup(server.overworld().getGameTime(), 200, player(server).getId(), false)));
		heavy(context, world, 0.6F);
		check(world.getServer().computeOnServer(server -> WindupService.winding((net.minecraft.world.entity.Mob) mob(server, target))),
			"a partial charge does not break the windup");
		world.getServer().runOnServer(server -> player(server).setAttached(MistinnAttachments.STAMINA, StaminaService.max(player(server))));
		heavy(context, world, 1.0F);
		check(!world.getServer().computeOnServer(server -> WindupService.winding((net.minecraft.world.entity.Mob) mob(server, target))),
			"a full charge breaks it off");
	}
}
