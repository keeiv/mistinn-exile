package life.shizune.mistinn.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * A wound does not eat the stomach: a hunter with a scratch and a full stomach stands still for a while, and their food
 * hardly moves (the body mends itself slowly for a little of it). It used to drain fast: the game's own healing, which
 * the body replaces, was still charged for every half second though it healed nothing.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnWoundHungerTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamemode survival @a");
			world.getServer().runCommand("difficulty easy");
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				player.damageCooldownTime = 0;
				player.hurtServer((ServerLevel) player.level(), player.damageSources().generic(), 4.0F);
				player.getFoodData().setFoodLevel(20);
				player.getFoodData().setSaturation(5.0F);
				check(player.isHurt(), "the hunter is wounded: " + player.getHealth() + " of " + player.getMaxHealth());
			});
			context.waitTicks(300);
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				int food = player.getFoodData().getFoodLevel();
				float saturation = player.getFoodData().getSaturationLevel();
				check(food >= 19, "fifteen seconds wounded, the stomach is still full: food " + food + ", saturation " + saturation);
				check(saturation >= 3.0F, "and most of the saturation is left: " + saturation);
			});
		}
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(final boolean ok, final String what) {
		if (!ok) {
			throw new AssertionError(what);
		}
		life.shizune.mistinn.Mistinn.LOGGER.info("[mistinn wound hunger] ok: {}", what);
	}
}
