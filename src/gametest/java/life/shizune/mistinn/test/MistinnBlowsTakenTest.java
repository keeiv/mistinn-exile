package life.shizune.mistinn.test;

import life.shizune.mistinn.client.anim.CameraSwing;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.GameType;

/**
 * A blow taken, in the view. A light hurt leaves it to vanilla's small tilt; a heavy one throws the view back, and it
 * comes back again a moment later.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnBlowsTakenTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runCommand("difficulty normal");
			context.waitTicks(20);
			world.getServer().runOnServer(server -> player(server).setGameMode(GameType.SURVIVAL));
			context.waitTicks(10);

			// a light hurt
			world.getServer().runOnServer(server -> hit(server, 1.0F));
			float light = 0.0F;
			for (int i = 0; i < 6; i++) {
				context.waitTick();
				light = Math.max(light, context.computeOnClient(mc -> CameraSwing.struckLeft()));
			}
			check(light == 0.0F, "a light hurt does not throw the view");
			context.waitTicks(30);

			// a heavy one
			float before = world.getServer().computeOnServer(server -> player(server).getHealth());
			world.getServer().runOnServer(server -> hit(server, 14.0F));
			float heavy = 0.0F;
			for (int i = 0; i < 6 && heavy == 0.0F; i++) {
				context.waitTick();
				heavy = context.computeOnClient(mc -> CameraSwing.struckLeft());
			}
			float after = world.getServer().computeOnServer(server -> player(server).getHealth());
			check(heavy > 0.0F, "a heavy blow throws the view back: " + heavy + " (health " + before + " to " + after + ")");
			context.waitTicks(12);
			check(context.computeOnClient(mc -> CameraSwing.struckLeft()) == 0.0F, "and the view comes back");
		}
	}

	private static void hit(final MinecraftServer server, final float amount) {
		ServerLevel level = server.overworld();
		ServerPlayer player = player(server);
		Mob zombie = EntityTypes.ZOMBIE.create(level, EntitySpawnReason.COMMAND);
		zombie.setNoAi(true);
		zombie.setPos(player.getX() + 1.5, player.getY(), player.getZ());
		level.addFreshEntity(zombie);
		player.hurtServer(level, level.damageSources().mobAttack(zombie), amount);
		zombie.discard();
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError("failed: " + what);
		}
		System.out.println("[mistinn blows taken] ok: " + what);
	}
}
