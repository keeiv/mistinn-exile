package life.shizune.mistinn.test;

import java.util.List;
import life.shizune.mistinn.achievement.AchievementService;
import life.shizune.mistinn.enemy.WindupService;
import life.shizune.mistinn.keeper.Snuffer;
import life.shizune.mistinn.registry.MistinnAttachments;
import life.shizune.mistinn.registry.MistinnEntities;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.skill.SkillService;
import life.shizune.mistinn.skill.Skills;
import life.shizune.mistinn.stamina.StaminaService;
import life.shizune.mistinn.weapon.HeavyService;
import life.shizune.mistinn.weapon.RimRoll;
import life.shizune.mistinn.weapon.SpecialWeapon;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;
import static life.shizune.mistinn.test.MistinnCombatTest.check;
import static life.shizune.mistinn.test.MistinnCombatTest.heavy;
import static life.shizune.mistinn.test.MistinnCombatTest.heavyLanded;
import static life.shizune.mistinn.test.MistinnCombatTest.husk;
import static life.shizune.mistinn.test.MistinnCombatTest.iron;
import static life.shizune.mistinn.test.MistinnCombatTest.lost;
import static life.shizune.mistinn.test.MistinnCombatTest.mob;
import static life.shizune.mistinn.test.MistinnCombatTest.player;
import static life.shizune.mistinn.test.MistinnCombatTest.pull;
import static life.shizune.mistinn.test.MistinnCombatTest.skills;
import static life.shizune.mistinn.test.MistinnCombatTest.stand;
import life.shizune.mistinn.weapon.HeavyNumbers;

/** The special weapons in the combat test: the snuffer's hook, the lantern, the maul, the clapper and the rim, each doing what only it does. */
public final class CombatSpecialChecks {
	private CombatSpecialChecks() {
	}

	/** The special weapons, in the order the combat test has always run them. */
	static void run(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos arena) {
		snufferLeavesItsHook(context, world, arena);
		hookDragsTheFarthest(context, world, arena);
		lanternBursts(context, world, arena);
		maulTollsAllAround(context, world, arena);
		clapperBreaksEveryWindup(context, world, arena);
		rimRollsThrough(context, world, arena);
	}

	private static void snufferLeavesItsHook(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos arena) {
		stand(context, world, arena, iron(WeaponStyle.SLASH), Skills.EMPTY);
		world.getServer().runOnServer(server -> {
			ServerPlayer player = player(server);
			AchievementService.clear(player);
			check(!AchievementService.has(player, AchievementService.SNUFFER), "no achievement yet");
			Snuffer keeper = MistinnEntities.SNUFFER.create(server.overworld(), EntitySpawnReason.COMMAND);
			keeper.setNoAi(true);
			keeper.snapTo(arena.getX() + 0.5, arena.getY(), arena.getZ() + 6.5, 180.0F, 0.0F);
			server.overworld().addFreshEntity(keeper);
			keeper.kill(server.overworld());
		});
		context.waitTicks(5);
		world.getServer().runOnServer(server -> {
			ServerPlayer player = player(server);
			check(AchievementService.has(player, AchievementService.SNUFFER), "seeing the Snuffer fall is remembered");
			List<ItemEntity> hooks = server.overworld().getEntitiesOfClass(ItemEntity.class, new AABB(arena).inflate(16.0), e -> e.getItem().is(MistinnItems.SNUFFER_HOOK));
			check(hooks.size() == 1, "and it leaves its hook behind: " + hooks.size());
			SkillService.set(player, skills(2, 0, 0));
			check(!SpecialWeapon.SNUFFER_HOOK.fits(player), "the hook asks strength 3 as well");
			SkillService.set(player, skills(3, 0, 0));
			check(SpecialWeapon.SNUFFER_HOOK.fits(player), "with it and the Snuffer down, the hook answers");
		});
		world.getServer().runOnServer(server -> {
			ServerPlayer player = player(server);
			AchievementService.clear(player);
			SkillService.set(player, skills(3, 0, 0));
			check(!SpecialWeapon.SNUFFER_HOOK.fits(player), "strength alone is not enough for the hook");
			AchievementService.grant(player, AchievementService.SNUFFER);
		});
	}

	private static void hookDragsTheFarthest(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos arena) {
		stand(context, world, arena, MistinnItems.SNUFFER_HOOK, skills(3, 0, 0));
		int close = husk(world, arena, 0.0, 2.0);
		int farthest = husk(world, arena, 0.8, 4.4);
		context.waitTicks(2);
		heavyLanded(context, world, 0.5F);
		check(lost(world, close) > 4.0F && lost(world, farthest) > 4.0F, "the hook reaps both");
		double hooked = pull(world, farthest);
		double reaped = pull(world, close);
		check(hooked > 1.1, "and drags the farthest toward the hunter's feet, about 3 blocks' worth: " + hooked);
		check(reaped < hooked, "harder than the reap draws the rest: " + reaped);
	}

	private static void lanternBursts(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos arena) {
		stand(context, world, arena, MistinnItems.LANTERN_STAFF, skills(0, 0, 4));
		int ahead = husk(world, arena, 0.0, 3.0);
		int aside = husk(world, arena, 2.6, 2.4);
		int behind = husk(world, arena, 0.0, -3.5);
		context.waitTicks(2);
		world.getServer().runOnServer(server -> check(SpecialWeapon.LANTERN_STAFF.fits(player(server)), "intellect 4 lights the lantern"));
		heavy(context, world, 1.0F);
		check(lost(world, ahead) > 14.0F && lost(world, aside) > 14.0F, "the burst burns all near it with intellect's strength, about 20: " + lost(world, ahead) + ", " + lost(world, aside));
		check(lost(world, behind) == 0.0F, "but not what is behind the hunter");
		check(world.getServer().computeOnServer(server -> mob(server, ahead).getRemainingFireTicks() > 0 || mob(server, ahead).isOnFire()), "and sets them alight");
	}

	private static void maulTollsAllAround(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos arena) {
		stand(context, world, arena, MistinnItems.TIDE_MAUL, skills(5, 3, 0));
		int[] ring = {husk(world, arena, 0.0, 2.5), husk(world, arena, 0.0, -2.5), husk(world, arena, -3.0, 0.0), husk(world, arena, 3.0, 0.0)};
		int far = husk(world, arena, 0.0, 7.0);
		context.waitTicks(2);
		boolean[] lifted = {true};
		world.getServer().runOnServer(server -> HeavyService.release(player(server), player(server).getMainHandItem(), 40));
		context.waitTicks(HeavyNumbers.shape(WeaponStyle.SMASH, SpecialWeapon.TIDE_MAUL).landTicks() + 1);
		world.getServer().runOnServer(server -> {
			for (int id : ring) {
				if (mob(server, id).getDeltaMovement().y < 0.2 && mob(server, id).getY() < arena.getY() + 0.2) {
					lifted[0] = false;
				}
			}
		});
		context.waitTicks(10);
		for (int id : ring) {
			check(lost(world, id) > 20.0F, "the toll strikes all around, front, back and sides: " + lost(world, id));
		}
		check(lifted[0], "and throws them up");
		check(lost(world, far) == 0.0F, "but not past its reach");
	}

	/** 鐘舌: a full heavy blow rings out all round and breaks off every windup within six blocks, struck or not; a partial one does not. */
	private static void clapperBreaksEveryWindup(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos arena) {
		stand(context, world, arena, MistinnItems.BELL_CLAPPER, skills(4, 0, 0));
		world.getServer().runOnServer(server -> AchievementService.grant(player(server), AchievementService.SUNKEN_BELL));
		int ahead = husk(world, arena, 0.0, 2.0);
		int behind = husk(world, arena, 0.0, -4.0);
		int aside = husk(world, arena, 4.5, 0.0);
		int far = husk(world, arena, 0.0, 9.0);
		int[] all = {ahead, behind, aside, far};
		java.util.function.Consumer<MinecraftServer> windUp = server -> {
			for (int id : all) {
				mob(server, id).setAttached(WindupService.WINDUP, new WindupService.Windup(server.overworld().getGameTime(), 400, player(server).getId(), false));
			}
		};
		world.getServer().runOnServer(server -> {
			check(SpecialWeapon.BELL_CLAPPER.fits(player(server)), "the Sunken Bell down and strength 4: the clapper answers");
			windUp.accept(server);
		});
		heavy(context, world, 0.6F);
		check(world.getServer().computeOnServer(server -> WindupService.winding((net.minecraft.world.entity.Mob) mob(server, behind))),
			"a partial charge rings nothing out");
		world.getServer().runOnServer(server -> {
			player(server).setAttached(MistinnAttachments.STAMINA, StaminaService.max(player(server)));
			windUp.accept(server);
		});
		heavy(context, world, 1.0F);
		world.getServer().runOnServer(server -> {
			check(!WindupService.winding((net.minecraft.world.entity.Mob) mob(server, behind)), "a full one breaks off the windup of one behind, never struck");
			check(!WindupService.winding((net.minecraft.world.entity.Mob) mob(server, aside)), "and of one off to the side");
			check(WindupService.winding((net.minecraft.world.entity.Mob) mob(server, far)), "but not past six blocks");
		});
	}

	/**
	 * 鏽輪緣: a full heavy blow carries the hunter on in a roll, and everything in the path takes it, past the blade's
	 * own reach; nothing beside the path does. A partial one stays where it is. A wall ahead stops the roll short and
	 * leaves the hunter dazed.
	 */
	private static void rimRollsThrough(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos arena) {
		stand(context, world, arena, MistinnItems.RUST_RIM, skills(0, 4, 0));
		world.getServer().runOnServer(server -> AchievementService.grant(player(server), AchievementService.RUST_WHEEL));
		int near = husk(world, arena, 0.0, 2.0);
		// past the cleave's reach and its impact, which carry some six blocks
		int mid = husk(world, arena, 0.0, 6.8);
		int far = husk(world, arena, 0.5, 7.4);
		int beside = husk(world, arena, 3.6, 4.0);
		world.getServer().runOnServer(server -> check(SpecialWeapon.RUST_RIM.fits(player(server)), "the Rust Wheel down and constitution 4: the rim answers"));
		double start = world.getServer().computeOnServer(server -> player(server).getZ());
		heavyLanded(context, world, 0.6F);
		context.waitTicks(RimRoll.RIM_TICKS + 6);
		double partial = world.getServer().computeOnServer(server -> player(server).getZ()) - start;
		check(partial < 0.5, "a partial charge does not roll: " + partial);
		check(lost(world, mid) == 0.0F, "and does not reach past the blade: " + lost(world, mid));
		world.getServer().runOnServer(server -> player(server).setAttached(MistinnAttachments.STAMINA, StaminaService.max(player(server))));
		heavyLanded(context, world, 1.0F);
		context.waitTicks(RimRoll.RIM_TICKS + 6);
		double rolled = world.getServer().computeOnServer(server -> player(server).getZ()) - start;
		check(rolled >= 5.0, "a full one rolls the hunter on: " + rolled);
		check(lost(world, near) > 0.0F, "the blow lands on the one in reach: " + lost(world, near));
		check(lost(world, mid) > 0.0F && lost(world, far) > 0.0F, "and the roll runs over the ones in the path past it: " + lost(world, mid) + ", " + lost(world, far));
		check(lost(world, beside) == 0.0F, "but not one beside the path: " + lost(world, beside));
		check(world.getServer().computeOnServer(server -> !player(server).hasEffect(net.minecraft.world.effect.MobEffects.SLOWNESS)), "an open path leaves the hunter steady");

		// a wall two blocks ahead
		stand(context, world, arena, MistinnItems.RUST_RIM, skills(0, 4, 0));
		world.getServer().runOnServer(server -> {
			for (int x = -2; x <= 2; x++) {
				for (int y = 0; y <= 2; y++) {
					server.overworld().setBlockAndUpdate(arena.offset(x, y, 3), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
				}
			}
		});
		heavyLanded(context, world, 1.0F);
		context.waitTicks(RimRoll.RIM_TICKS + 6);
		world.getServer().runOnServer(server -> {
			ServerPlayer player = player(server);
			check(player.getZ() < arena.getZ() + 3.0 - 0.25, "the wall stops the roll short: " + player.getZ());
			check(player.hasEffect(net.minecraft.world.effect.MobEffects.SLOWNESS), "and the hunter who ran into it is dazed");
			for (int x = -2; x <= 2; x++) {
				for (int y = 0; y <= 2; y++) {
					server.overworld().setBlockAndUpdate(arena.offset(x, y, 3), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
				}
			}
			player.removeEffect(net.minecraft.world.effect.MobEffects.SLOWNESS);
		});
	}
}
