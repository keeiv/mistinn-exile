package life.shizune.mistinn.test;

import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.body.BodyService;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * A totem saves a hunter from a blow that lands between ticks, as another player's blow or a command does. The hunter
 * holds one totem and takes a blow that destroys every part; a few ticks later the hunter must be standing, the totem
 * spent and the body back. Before, the body stayed dead until the end of the tick, the totem's own regeneration
 * mended it first at the start of the hunter's next tick, found it dead and killed the hunter.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnTotemBodyTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamemode survival @a");
			world.getServer().runCommand("gamerule spawn_mobs false");
			context.waitTicks(20);
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				player.getInventory().clearContent();
				player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.TOTEM_OF_UNDYING));
			});
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				player.hurtServer(player.level(), player.damageSources().generic(), 1000.0F);
			});
			context.waitTicks(5);
			String after = world.getServer().computeOnServer(server -> {
				ServerPlayer player = player(server);
				return (player.isAlive() ? "alive" : "dead") + ", totem " + (player.getMainHandItem().is(Items.TOTEM_OF_UNDYING) ? "kept" : "spent")
					+ ", body " + (BodyService.get(player).lethal() ? "dead" : "back") + " " + BodyService.get(player);
			});
			Mistinn.LOGGER.info("[mistinn totem body] {}", after);
			check(after.startsWith("alive, totem spent, body back"), "the totem saves the hunter and the body comes back (" + after + ")");
		}
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(final boolean ok, final String what) {
		if (!ok) {
			throw new AssertionError("failed: " + what);
		}
		Mistinn.LOGGER.info("[mistinn totem body] ok: {}", what);
	}
}
