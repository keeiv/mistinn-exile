package life.shizune.mistinn.test;

import java.util.Arrays;
import java.util.Set;
import life.shizune.mistinn.Mistinn;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * A measure, not a check (run only when named): a hunter set down again and again in ordinary country nobody has been to,
 * as by a homestead's road or a bell, and how long the server's ticks are in the seconds after. With {@code -PslowTicks}
 * the log says where each long one went: nothing of the mod's should be found waiting for land.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnFarTravelTest implements FabricClientGameTest {
	private static final int JOURNEYS = 10;
	private static long began;
	private static long longest;
	private static int late;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (!Arrays.asList(System.getProperty("mistinn.only", "").split(",")).contains(getClass().getSimpleName())) {
			return;
		}
		ServerTickEvents.START_SERVER_TICK.register(server -> began = System.nanoTime());
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			long took = System.nanoTime() - began;
			longest = Math.max(longest, took);
			late += took > 50_000_000L ? 1 : 0;
		});
		try (TestSingleplayerContext world = context.worldBuilder().setUseConsistentSettings(false).adjustSettings(s -> s.setSeed("3412")).create()) {
			world.getServer().runCommand("effect give @a minecraft:resistance infinite 4 true");
			world.getServer().runCommand(System.getProperty("mistinn.time", "time set midnight"));
			context.waitTicks(100);
			for (int i = 1; i <= JOURNEYS; i++) {
				int x = i * 3000;
				world.getServer().runOnServer(server -> {
					ServerPlayer hunter = server.getPlayerList().getPlayers().getFirst();
					hunter.level().getChunk(x >> 4, 0);
					hunter.teleportTo(hunter.level(), x + 0.5, hunter.level().getHeight(Heightmap.Types.MOTION_BLOCKING, x, 0), 0.5, Set.of(), 0.0F, 0.0F, true);
				});
				longest = 0L;
				late = 0;
				context.waitTicks(80);
				Mistinn.LOGGER.info("[mistinn travel] {}: longest tick {} ms, {} over 50 ms", x, longest / 1_000_000L, late);
			}
		}
	}
}
