package life.shizune.mistinn.test;

import java.nio.file.Path;
import java.util.Set;
import life.shizune.mistinn.enemy.CrystalShards;
import life.shizune.mistinn.registry.MistinnEntities;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.GameType;

/**
 * Shards off a crystal body. A hunter's blow on a rift walker throws off a spray of red shards; a blow on a zombie,
 * none; the rift walker is made of crystal, the zombie is not. Picture: the spray (crystal-shards.png).
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnCrystalShardsTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runCommand("gamerule advance_time false");
			world.getServer().runCommand("difficulty normal");
			world.getServer().runCommand("time set 6000");
			context.waitTicks(20);

			Mob[] walker = new Mob[1];
			Mob[] zombie = new Mob[1];
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				ServerPlayer player = player(server);
				player.setGameMode(GameType.CREATIVE);
				walker[0] = MistinnEntities.RIFT_WALKER.create(level, EntitySpawnReason.COMMAND);
				walker[0].snapTo(player.getX() + 2.5, player.getY(), player.getZ(), 90.0F, 0.0F);
				walker[0].setNoAi(true);
				level.addFreshEntity(walker[0]);
				zombie[0] = EntityTypes.ZOMBIE.create(level, EntitySpawnReason.COMMAND);
				zombie[0].snapTo(player.getX() - 2.5, player.getY(), player.getZ(), -90.0F, 0.0F);
				zombie[0].setNoAi(true);
				level.addFreshEntity(zombie[0]);
				check(CrystalShards.crystal(walker[0]) != null, "a rift walker is made of crystal");
				check(CrystalShards.crystal(zombie[0]) == null, "a zombie is not");
				player.teleportTo(level, player.getX(), player.getY(), player.getZ(), Set.of(), -90.0F, 10.0F, true);
			});
			context.waitTicks(20);

			int before = world.getServer().computeOnServer(server -> CrystalShards.sprays());
			world.getServer().runOnServer(server -> zombie[0].hurtServer(server.overworld(),
				server.overworld().damageSources().playerAttack(player(server)), 3.0F));
			check(world.getServer().computeOnServer(server -> CrystalShards.sprays()) == before, "a blow on a zombie throws off no shards");
			world.getServer().runOnServer(server -> walker[0].hurtServer(server.overworld(),
				server.overworld().damageSources().playerAttack(player(server)), 8.0F));
			check(world.getServer().computeOnServer(server -> CrystalShards.sprays()) == before + 1, "a blow on a rift walker throws off shards");
			context.runOnClient(mc -> mc.gui.hud.toggle());
			context.waitTicks(2);
			context.takeScreenshot(TestScreenshotOptions.of("crystal-shards").disableCounterPrefix().withDestinationDir(Path.of("photos")));
			context.runOnClient(mc -> mc.gui.hud.toggle());
		}
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError("failed: " + what);
		}
		System.out.println("[mistinn crystal shards] ok: " + what);
	}
}
