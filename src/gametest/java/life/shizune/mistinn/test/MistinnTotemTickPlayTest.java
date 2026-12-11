package life.shizune.mistinn.test;

import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.fix.VanillaFixes;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * MC-309606 on a hunter in a world, with the mod's body behind the health: a totem in each hand, two killing blows in
 * one tick. With the mend switched on one totem goes and the hunter is standing a few ticks later, the body mended by
 * the totem; with it off, as it ships, both totems go as in vanilla.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnTotemTickPlayTest implements FabricClientGameTest {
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
			VanillaFixes.set(VanillaFixes.TOTEM_TICK, true);
			String on;
			try {
				on = round(context, world);
			} finally {
				VanillaFixes.set(VanillaFixes.TOTEM_TICK, false);
			}
			check(on.equals("alive, 1 totem"), "with the mend on, one totem goes and the hunter stands (" + on + ")");

			String off = round(context, world);
			check(off.equals("alive, 0 totems"), "off as it ships, both totems go in the one tick (" + off + ")");
		}
	}

	/** Two killing blows in one tick on a hunter holding a totem in each hand; what is left a few ticks later. */
	private static String round(final ClientGameTestContext context, final TestSingleplayerContext world) {
		world.getServer().runOnServer(server -> {
			ServerPlayer player = player(server);
			player.getInventory().clearContent();
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.TOTEM_OF_UNDYING));
			player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.TOTEM_OF_UNDYING));
			player.removeAllEffects();
		});
		world.getServer().runCommand("effect clear @a");
		context.waitTicks(40);
		world.getServer().runOnServer(server -> {
			ServerPlayer player = player(server);
			player.hurtServer(player.level(), player.damageSources().generic(), 1000.0F);
			player.hurtServer(player.level(), player.damageSources().generic(), 5000.0F);
		});
		context.waitTicks(5);
		String left = world.getServer().computeOnServer(server -> {
			ServerPlayer player = player(server);
			int totems = 0;
			for (InteractionHand hand : InteractionHand.values()) {
				if (player.getItemInHand(hand).is(Items.TOTEM_OF_UNDYING)) {
					totems += player.getItemInHand(hand).getCount();
				}
			}
			return (player.isAlive() ? "alive, " : "dead, ") + totems + (totems == 1 ? " totem" : " totems");
		});
		Mistinn.LOGGER.info("[mistinn totem tick] {}", left);
		world.getServer().runCommand("effect clear @a");
		context.waitTicks(40);
		return left;
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(final boolean ok, final String what) {
		if (!ok) {
			throw new AssertionError("failed: " + what);
		}
		Mistinn.LOGGER.info("[mistinn totem tick] ok: {}", what);
	}
}
