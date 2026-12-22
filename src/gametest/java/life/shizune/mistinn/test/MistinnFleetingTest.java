package life.shizune.mistinn.test;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.fix.Fleeting;
import life.shizune.mistinn.hunt.BeastBlasts;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.server.level.ServerPlayer;

/**
 * What was going on in one world does not go on in the next: powder left burning on a hunter when the world is closed
 * is out, and what was kept about each hunter and about the world is forgotten. While the world is open it all stays.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnFleetingTest implements FabricClientGameTest {
	private static final Map<UUID, Integer> HUNTERS = Fleeting.byHunter();
	private static final List<String> WORLD = Fleeting.inWorld();

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		ServerPlayer[] burning = new ServerPlayer[1];
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				burning[0] = player;
				HUNTERS.put(player.getUUID(), 1);
				WORLD.add("a stone on its way down");
			});
			context.waitTicks(5);
			world.getServer().runOnServer(server -> {
				check(HUNTERS.size() == 1 && WORLD.size() == 1, "kept while the world is open");
				BeastBlasts.set(burning[0].level(), burning[0], null, 1.0F);
				check(BeastBlasts.lit(burning[0]), "the powder clings to the hunter");
			});
		}
		check(HUNTERS.isEmpty(), "each hunter's own is forgotten with the world");
		check(WORLD.isEmpty(), "the world's own is forgotten with it");
		check(!BeastBlasts.lit(burning[0]), "and the powder does not burn on into the next one");
	}

	private static void check(final boolean ok, final String what) {
		if (!ok) {
			throw new AssertionError("failed: " + what);
		}
		Mistinn.LOGGER.info("[mistinn fleeting] ok: {}", what);
	}
}
