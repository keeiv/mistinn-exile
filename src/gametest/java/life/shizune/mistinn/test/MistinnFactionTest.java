package life.shizune.mistinn.test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import life.shizune.mistinn.enemy.WindupService;
import life.shizune.mistinn.faction.Faction;
import life.shizune.mistinn.faction.FactionFighter;
import life.shizune.mistinn.faction.FactionLook;
import life.shizune.mistinn.faction.Rivals;
import life.shizune.mistinn.hunt.BeastKind;
import life.shizune.mistinn.hunt.HuntKinds;
import life.shizune.mistinn.registry.MistinnEntities;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.block.Blocks;

/**
 * The factions where they meet: every two that are not the villages and the station fight; those two stand together; the bandits come for a
 * hunter, and the militia and the patrol never do until struck, and then not for long. The kind ones put down the undead and anything
 * hunting a person, 3412 and the great beasts among them, but never a creeper; the walking dead go for them in turn.
 */
public final class MistinnFactionTest implements FabricClientGameTest {
	private static final List<Mob> PUT = new ArrayList<>();

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		for (Faction one : Faction.values()) {
			for (Faction other : Faction.values()) {
				boolean friends = one == other || one.kind() && other.kind();
				check(one.hostile(other) != friends, one.id + " and " + other.id + (friends ? " stand together" : " fight"));
			}
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			TestServerContext server = world.getServer();
			server.runCommand("gamerule spawn_mobs false");
			server.runCommand("difficulty normal");
			server.runCommand("time set noon");
			server.runCommand("gamemode spectator @a");
			context.waitTicks(10);
			server.runOnServer(MistinnFactionTest::floor);
			line(context, server);
			village(context, server);
			armed(context, server);
			blow(context, server);
			meet(context, server, MistinnEntities.BANDIT, MistinnEntities.MILITIA, true);
			meet(context, server, MistinnEntities.STATION_PATROL, MistinnEntities.RIFT_WALKER, true);
			meet(context, server, EntityTypes.PILLAGER, MistinnEntities.BANDIT, true);
			meet(context, server, MistinnEntities.RIFT_HOUND, EntityTypes.VINDICATOR, true);
			meet(context, server, MistinnEntities.STATION_PATROL, EntityTypes.ZOMBIE, true);
			meet(context, server, MistinnEntities.STATION_PATROL, MistinnEntities.MILITIA, false);
			meet(context, server, EntityTypes.IRON_GOLEM, MistinnEntities.STATION_PATROL, false);
			meet(context, server, MistinnEntities.STATION_PATROL, MistinnEntities.RUST_APOSTLE, false);
			meet(context, server, MistinnEntities.MILITIA, EntityTypes.SKELETON, true);
			meet(context, server, MistinnEntities.MILITIA, EntityTypes.CREEPER, false);
			meet(context, server, MistinnEntities.STATION_PATROL, EntityTypes.SPIDER, false);
			hunter(context, server);
			threats(server);
			dead(context, server);
		}
	}

	/** Everyone in a row, to be looked at. */
	private static void line(final ClientGameTestContext context, final TestServerContext server) {
		server.runOnServer(s -> {
			ServerLevel level = s.overworld();
			for (FactionLook look : FactionLook.values()) {
				EntityType<? extends FactionFighter> type = look.faction == Faction.BANDIT ? MistinnEntities.BANDIT
					: look.faction == Faction.VILLAGE ? MistinnEntities.MILITIA : MistinnEntities.STATION_PATROL;
				FactionFighter fighter = (FactionFighter) put(level, type, (look.ordinal() - 4) * 1.4, 5.0);
				fighter.become(look);
				fighter.setNoAi(true);
			}
			s.getPlayerList().getPlayers().getFirst().teleportTo(level, 0.5, 200.2, -1.5, Set.of(), 0.0F, 5.0F, true);
		});
		context.waitTicks(20);
		context.takeScreenshot(TestScreenshotOptions.of("faction_line").disableCounterPrefix().withDestinationDir(Path.of("photos", "faction")));
		server.runOnServer(s -> clear());
	}

	/** The bandits and the patrol with their weapons: carried at rest, wound up, and through a blow. */
	private static void armed(final ClientGameTestContext context, final TestServerContext server) {
		server.runOnServer(s -> {
			ServerLevel level = s.overworld();
			FactionLook[] looks = {FactionLook.BANDIT_1, FactionLook.BANDIT_2, FactionLook.PATROL_1, FactionLook.PATROL_2};
			life.shizune.mistinn.naval.Pirate pirate = (life.shizune.mistinn.naval.Pirate) still(put(level, MistinnEntities.PIRATE, -4.0, 3.0));
			pirate.enlist(0, life.shizune.mistinn.naval.PirateRole.BOARDER, life.shizune.mistinn.naval.PirateLook.CUTLASS_1, pirate.blockPosition(), 0);
			life.shizune.mistinn.terra.Tiller guard = (life.shizune.mistinn.terra.Tiller) still(put(level, MistinnEntities.TILLER, 4.0, 3.0));
			guard.settle(java.util.Arrays.stream(life.shizune.mistinn.terra.Tiller.Role.values()).filter(role -> role.guards()).findFirst().orElseThrow(), guard.blockPosition());
			for (int i = 0; i < looks.length; i++) {
				((FactionFighter) still(put(level, i < 2 ? MistinnEntities.BANDIT : MistinnEntities.STATION_PATROL, (i - 1.5) * 1.6, 3.0))).become(looks[i]);
			}
			s.getPlayerList().getPlayers().getFirst().teleportTo(level, 0.5, 200.4, -1.2, Set.of(), 0.0F, 8.0F, true);
		});
		context.waitTicks(20);
		shot(context, "armed_rest");
		context.runOnClient(mc -> {
			for (var entity : mc.level.entitiesForRendering()) {
				if (entity instanceof FactionFighter fighter) {
					check(life.shizune.mistinn.weapon.WeaponStyle.of(fighter.getMainHandItem()) != null, null);
				}
			}
		});
		server.runOnServer(s -> PUT.forEach(mob -> mob.setAggressive(true)));
		context.waitTicks(10);
		shot(context, "armed_hunting");
		server.runOnServer(s -> PUT.forEach(mob -> mob.swing(InteractionHand.MAIN_HAND,
			mob.getMainHandItem().getOrDefault(DataComponents.ATTACK_ANIMATION, SwingAnimation.DEFAULT), true)));
		for (int i = 0; i < 6; i++) {
			context.waitTicks(2);
			context.takeScreenshot(TestScreenshotOptions.of("armed_swing_" + i).disableCounterPrefix().withDestinationDir(Path.of("photos", "faction")));
		}
		server.runOnServer(s -> clear());
	}

	/** A whole blow as it is thrown in a fight, tick by tick: raised, let go, and struck. */
	private static void blow(final ClientGameTestContext context, final TestServerContext server) {
		server.runOnServer(s -> {
			ServerLevel level = s.overworld();
			FactionLook[] looks = {FactionLook.BANDIT_1, FactionLook.PATROL_1};
			for (int i = 0; i < looks.length; i++) {
				FactionFighter fighter = (FactionFighter) still(put(level, i == 0 ? MistinnEntities.BANDIT : MistinnEntities.STATION_PATROL, i * 2.4 - 1.2, 2.4));
				fighter.become(looks[i]);
				fighter.setAggressive(true);
				fighter.snapTo(fighter.getX(), fighter.getY(), fighter.getZ(), 120.0F, 0.0F);
				fighter.setYHeadRot(120.0F);
				fighter.setYBodyRot(120.0F);
			}
			s.getPlayerList().getPlayers().getFirst().teleportTo(level, 0.5, 200.2, -1.2, Set.of(), 0.0F, 6.0F, true);
		});
		context.waitTicks(20);
		int length = 12;
		server.runOnServer(s -> PUT.forEach(mob -> mob.setAttached(WindupService.WINDUP, new WindupService.Windup(s.overworld().getGameTime(), length, 0, false))));
		context.waitTicks(length - 1);
		for (int i = -1; i < 11; i++) {
			context.takeScreenshot(TestScreenshotOptions.of("blow_" + (char) ('b' + i)).disableCounterPrefix().withDestinationDir(Path.of("photos", "faction")));
			boolean now = i == -1;
			boolean over = i == WindupService.FOLLOW_THROUGH;
			server.runOnServer(s -> PUT.forEach(mob -> {
				if (now) {
					WindupService.Windup windup = mob.getAttached(WindupService.WINDUP);
					mob.setAttached(WindupService.WINDUP, new WindupService.Windup(windup.start(), length, 0, true));
					mob.swingForAttack(InteractionHand.MAIN_HAND);
				} else if (over) {
					mob.removeAttached(WindupService.WINDUP);
				}
			}));
			context.waitTick();
		}
		server.runOnServer(s -> clear());
	}

	/** The militia beside a villager and a village's golem: at rest with their arms folded, then with weapons out, then from behind. */
	private static void village(final ClientGameTestContext context, final TestServerContext server) {
		server.runOnServer(s -> {
			ServerLevel level = s.overworld();
			still(put(level, EntityTypes.VILLAGER, -2.3, 3.0));
			for (FactionLook look : FactionLook.of(Faction.VILLAGE)) {
				FactionFighter fighter = (FactionFighter) still(put(level, MistinnEntities.MILITIA, (look.ordinal() - 4) * 1.3, 3.0));
				fighter.become(look);
				check(fighter.windupCry() == SoundEvents.VILLAGER_NO, "a militiaman winds up with a villager's voice: " + fighter.windupCry());
			}
			still(put(level, EntityTypes.IRON_GOLEM, 2.6, 3.4));
			s.getPlayerList().getPlayers().getFirst().teleportTo(level, 0.5, 200.4, -0.8, Set.of(), 0.0F, 8.0F, true);
		});
		context.waitTicks(20);
		shot(context, "militia_rest");
		server.runOnServer(s -> PUT.stream().filter(FactionFighter.class::isInstance).forEach(mob -> mob.setAggressive(true)));
		context.waitTicks(5);
		shot(context, "militia_armed");
		server.runOnServer(s -> PUT.forEach(mob -> {
			mob.snapTo(mob.getX(), mob.getY(), mob.getZ(), 0.0F, 0.0F);
			mob.setYHeadRot(0.0F);
			mob.setYBodyRot(0.0F);
		}));
		context.waitTicks(5);
		shot(context, "militia_back");
		server.runOnServer(s -> clear());
		// a snowy village's militia wear what its villagers wear
		server.runCommand("fillbiome -8 190 -4 8 215 10 minecraft:snowy_plains");
		server.runOnServer(s -> {
			ServerLevel level = s.overworld();
			still(put(level, EntityTypes.VILLAGER, -2.3, 3.0));
			for (FactionLook look : FactionLook.of(Faction.VILLAGE)) {
				((FactionFighter) still(put(level, MistinnEntities.MILITIA, (look.ordinal() - 4) * 1.3, 3.0))).become(look);
			}
		});
		context.waitTicks(20);
		shot(context, "militia_snow");
		server.runOnServer(s -> clear());
		server.runCommand("fillbiome -8 190 -4 8 215 10 minecraft:plains");
	}

	private static void shot(final ClientGameTestContext context, final String name) {
		context.runOnClient(mc -> mc.gui.hud.getChat().clearMessages(false));
		context.waitTick();
		context.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix().withDestinationDir(Path.of("photos", "faction")));
	}

	/** Three of each, eight blocks apart: whether anyone goes for anyone. */
	private static void meet(final ClientGameTestContext context, final TestServerContext server, final EntityType<? extends Mob> one, final EntityType<? extends Mob> other,
		final boolean fight) {
		server.runOnServer(s -> {
			for (int i = -1; i <= 1; i++) {
				put(s.overworld(), one, i * 2.0, 1.0);
				put(s.overworld(), other, i * 2.0, 9.0);
			}
		});
		boolean quarrel = false;
		for (int i = 0; i < 160 && !(quarrel && fight); i++) {
			context.waitTick();
			quarrel |= server.computeOnServer(s -> PUT.stream().anyMatch(mob -> mob.getTarget() != null && PUT.contains(mob.getTarget())));
		}
		String names = EntityType.getKey(one).getPath() + " and " + EntityType.getKey(other).getPath();
		check(quarrel == fight, names + (fight ? " go for each other" : " leave each other be"));
		if (fight) {
			for (int i = 0; i < 60; i++) {
				context.waitTick();
			}
			context.takeScreenshot(TestScreenshotOptions.of("faction_" + names.replace(" ", "_")).disableCounterPrefix().withDestinationDir(Path.of("photos", "faction")));
			for (int i = 0; i < 400 && server.computeOnServer(s -> PUT.stream().allMatch(mob -> mob.getHealth() >= mob.getMaxHealth())); i++) {
				context.waitTick();
			}
			check(server.computeOnServer(s -> PUT.stream().anyMatch(mob -> mob.getHealth() < mob.getMaxHealth())), "and blood is drawn");
		}
		server.runOnServer(s -> clear());
	}

	private static void hunter(final ClientGameTestContext context, final TestServerContext server) {
		server.runCommand("gamemode survival @a");
		server.runCommand("effect give @a minecraft:resistance infinite 4 true");
		server.runOnServer(s -> {
			s.getPlayerList().getPlayers().getFirst().teleportTo(s.overworld(), 0.5, 200.0, 0.5, Set.of(), 0.0F, 0.0F, true);
			put(s.overworld(), MistinnEntities.STATION_PATROL, 1.0, 5.0);
			put(s.overworld(), MistinnEntities.MILITIA, -1.0, 5.0);
		});
		for (int i = 0; i < 120; i++) {
			context.waitTick();
			check(server.computeOnServer(s -> PUT.stream().allMatch(mob -> mob.getTarget() == null)), i == 0 ? "the patrol and the militia leave a hunter be" : null);
		}
		server.runOnServer(s -> {
			ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
			PUT.getFirst().hurtServer(s.overworld(), s.overworld().damageSources().playerAttack(player), 2.0F);
		});
		context.waitTicks(10);
		check(server.computeOnServer(s -> PUT.getFirst().getTarget() instanceof ServerPlayer), "struck, they strike back");
		context.waitTicks(FactionFighter.FORGIVES + 20);
		check(server.computeOnServer(s -> PUT.stream().allMatch(mob -> mob.getTarget() == null)), "and then let it go");
		server.runOnServer(s -> {
			clear();
			put(s.overworld(), MistinnEntities.BANDIT, 1.0, 8.0);
		});
		context.waitTicks(80);
		check(server.computeOnServer(s -> PUT.getFirst().getTarget() instanceof ServerPlayer), "a bandit needs no reason");
		check(server.computeOnServer(s -> !Rivals.quarrels(PUT.getFirst(), s.getPlayerList().getPlayers().getFirst())), "though a hunter is of no faction");
		server.runOnServer(s -> clear());
	}

	/** What hunts a person is gone for, whoever it is; what minds its own business is not, and never a creeper. */
	private static void threats(final TestServerContext server) {
		server.runOnServer(s -> {
			ServerLevel level = s.overworld();
			ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
			Mob patrol = still(put(level, MistinnEntities.STATION_PATROL, 1.0, 5.0));
			Mob golem = still(put(level, EntityTypes.IRON_GOLEM, -3.0, 5.0));
			Mob villager = still(put(level, EntityTypes.VILLAGER, 5.0, 5.0));
			BeastKind rockjaw = HuntKinds.byId("rockjaw");
			check(rockjaw != null, null);
			Mob beast = still(put(level, rockjaw.type(), 0.0, 16.0));
			check(!Rivals.quarrels(patrol, beast), "a great beast minding its own business is left be");
			beast.setTarget(player);
			check(Rivals.quarrels(patrol, beast) && Rivals.quarrels(golem, beast), "hunting a hunter, the patrol and a village's golem go for it");
			Mob apostle = still(put(level, MistinnEntities.RUST_APOSTLE, 6.0, 16.0));
			check(!Rivals.quarrels(patrol, apostle), "3412 at rest is left be");
			apostle.setTarget(villager);
			check(Rivals.quarrels(patrol, apostle), "hunting a villager, 3412 is gone for too");
			Mob creeper = still(put(level, EntityTypes.CREEPER, -6.0, 16.0));
			creeper.setTarget(player);
			check(!Rivals.quarrels(patrol, creeper), "never a creeper, hunting or not");
			Mob piglin = still(put(level, EntityTypes.ZOMBIFIED_PIGLIN, -9.0, 16.0));
			check(!Rivals.quarrels(patrol, piglin), "the piglins' dead mind their own business");
			check(Rivals.quarrels(patrol, still(put(level, EntityTypes.SKELETON, 9.0, 16.0))), "the bony dead are put down on sight");
			clear();
		});
	}

	/** The walking dead go for the militia as they go for villagers. */
	private static void dead(final ClientGameTestContext context, final TestServerContext server) {
		server.runCommand("gamemode spectator @a");
		server.runOnServer(s -> {
			still(put(s.overworld(), MistinnEntities.MILITIA, 1.0, 4.0));
			put(s.overworld(), EntityTypes.ZOMBIE, 1.0, 12.0);
		});
		boolean hunted = false;
		for (int i = 0; i < 160 && !hunted; i++) {
			context.waitTick();
			hunted = server.computeOnServer(s -> PUT.get(1).getTarget() == PUT.getFirst());
		}
		check(hunted, "a zombie goes for the militia");
		server.runOnServer(s -> clear());
	}

	private static Mob still(final Mob mob) {
		mob.setNoAi(true);
		return mob;
	}

	private static Mob put(final ServerLevel level, final EntityType<? extends Mob> type, final double x, final double z) {
		Mob mob = type.create(level, EntitySpawnReason.COMMAND);
		check(mob != null, null);
		mob.snapTo(x + 0.5, 200.0, z + 0.5, 180.0F, 0.0F);
		mob.setYHeadRot(180.0F);
		mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), EntitySpawnReason.COMMAND, null);
		level.addFreshEntity(mob);
		PUT.add(mob);
		return mob;
	}

	private static void clear() {
		PUT.forEach(Mob::discard);
		PUT.clear();
	}

	private static void floor(final MinecraftServer server) {
		for (BlockPos stone : BlockPos.betweenClosed(new BlockPos(-24, 199, -24), new BlockPos(24, 199, 24))) {
			server.overworld().setBlockAndUpdate(stone, Blocks.STONE.defaultBlockState());
		}
		server.getPlayerList().getPlayers().getFirst().teleportTo(server.overworld(), 0.5, 203.0, -5.5, Set.of(), 0.0F, 20.0F, true);
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError("failed: " + what);
		}
		if (what != null) {
			System.out.println("[mistinn faction] ok: " + what);
		}
	}
}
