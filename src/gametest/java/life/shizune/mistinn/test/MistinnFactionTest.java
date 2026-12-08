package life.shizune.mistinn.test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import life.shizune.mistinn.faction.Faction;
import life.shizune.mistinn.faction.FactionFighter;
import life.shizune.mistinn.faction.FactionLook;
import life.shizune.mistinn.faction.Rivals;
import life.shizune.mistinn.registry.MistinnEntities;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;

/**
 * The factions where they meet: every two that are not the villages and the station fight; those two stand together; the bandits come for a
 * hunter, and the militia and the patrol never do until struck, and then not for long.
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
			meet(context, server, MistinnEntities.BANDIT, MistinnEntities.MILITIA, true);
			meet(context, server, MistinnEntities.STATION_PATROL, MistinnEntities.RIFT_WALKER, true);
			meet(context, server, EntityTypes.PILLAGER, MistinnEntities.BANDIT, true);
			meet(context, server, MistinnEntities.RIFT_HOUND, EntityTypes.VINDICATOR, true);
			meet(context, server, MistinnEntities.STATION_PATROL, EntityTypes.ZOMBIE, true);
			meet(context, server, MistinnEntities.STATION_PATROL, MistinnEntities.MILITIA, false);
			meet(context, server, EntityTypes.IRON_GOLEM, MistinnEntities.STATION_PATROL, false);
			meet(context, server, MistinnEntities.STATION_PATROL, MistinnEntities.RUST_APOSTLE, false);
			hunter(context, server);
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
