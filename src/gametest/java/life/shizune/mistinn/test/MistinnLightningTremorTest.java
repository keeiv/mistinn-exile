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
import net.minecraft.world.entity.LightningBolt;

/**
 * A bolt striking close by shakes the ground under the hunter; one striking well off does not.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnLightningTremorTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamemode creative @a");
			world.getServer().runCommand("gamerule spawn_mobs false");
			context.waitTicks(40);
			check(!felt(context, world, 30.0), "a bolt striking thirty blocks off is not felt");
			context.waitTicks(20);
			check(felt(context, world, 5.0), "a bolt striking five blocks off shakes the ground");
		}
	}

	/** Strikes a bolt so far off and watches a while for the ground to shake. */
	private static boolean felt(final ClientGameTestContext context, final TestSingleplayerContext world, final double off) {
		world.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			ServerPlayer player = player(server);
			LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(level, EntitySpawnReason.TRIGGERED);
			bolt.snapTo(player.getX() + off, player.getY(), player.getZ());
			bolt.setVisualOnly(true);
			level.addFreshEntity(bolt);
		});
		for (int i = 0; i < 6; i++) {
			context.waitTick();
			if (context.computeOnClient(mc -> CameraSwing.shaking())) {
				return true;
			}
		}
		return false;
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError("failed: " + what);
		}
		System.out.println("[mistinn lightning tremor] ok: " + what);
	}
}
