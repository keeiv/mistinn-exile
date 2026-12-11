package life.shizune.mistinn.test;

import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.fix.VanillaFixes;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * MC-240720 as a player meets it: the drop key and the swap-hands key pressed in the same tick, with a stack of dirt in
 * the hand. Afterwards what the client shows in each hand must be what the server holds there: both ways round, for
 * one item and for the whole stack, with the other hand empty and with stone in it. A round that differs is named,
 * null when it matches. With the mend switched off the first round shows vanilla's ghost.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnGhostItemTest implements FabricClientGameTest {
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
			// with the mend off, vanilla's ghost: the hand the swap emptied keeps the dirt on the client
			VanillaFixes.set(VanillaFixes.GHOST_ITEM, false);
			String vanilla;
			try {
				vanilla = round(context, world, true, false, false);
			} finally {
				VanillaFixes.set(VanillaFixes.GHOST_ITEM, true);
			}
			check(vanilla != null, "with the mend off, the ghost item appears");

			StringBuilder wrong = new StringBuilder();
			for (boolean offhand : new boolean[] {false, true}) {
				for (boolean swapFirst : new boolean[] {true, false}) {
					for (boolean all : new boolean[] {false, true}) {
						String miss = round(context, world, swapFirst, all, offhand);
						if (miss != null) {
							wrong.append("\n  ").append(miss);
						}
					}
				}
			}
			check(wrong.isEmpty(), "with the mend on, every hand on the client matches the server" + wrong);
		}
	}

	/**
	 * One press of both keys together; swapFirst is the order the packets leave in, all whether the whole stack is
	 * dropped, offhand whether stone waits in the other hand to be swapped in.
	 */
	private static String round(final ClientGameTestContext context, final TestSingleplayerContext world, final boolean swapFirst, final boolean all,
		final boolean offhand) {
		world.getServer().runOnServer(server -> {
			ServerPlayer player = player(server);
			player.getInventory().clearContent();
			player.getInventory().setSelectedSlot(0);
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIRT, 64));
			player.setItemInHand(InteractionHand.OFF_HAND, offhand ? new ItemStack(Items.STONE, 16) : ItemStack.EMPTY);
			player.inventoryMenu.broadcastChanges();
		});
		world.getServer().runCommand("kill @e[type=item]");
		context.waitTicks(10);
		context.runOnClient(mc -> {
			if (swapFirst) {
				swap(mc);
				mc.gameMode.dropItem(mc.player, all);
			} else {
				mc.gameMode.dropItem(mc.player, all);
				swap(mc);
			}
		});
		context.waitTicks(10);
		String client = context.computeOnClient(mc -> hands(mc.player.getMainHandItem(), mc.player.getOffhandItem()));
		String server = world.getServer().computeOnServer(s -> hands(player(s).getMainHandItem(), player(s).getOffhandItem()));
		String what = (swapFirst ? "swap then drop" : "drop then swap") + (all ? " (whole stack)" : " (one)") + (offhand ? " with stone in the other hand" : "")
			+ ": client " + client + ", server " + server;
		Mistinn.LOGGER.info("[mistinn ghost item] {}", what);
		return client.equals(server) ? null : what;
	}

	private static void swap(final Minecraft mc) {
		mc.getConnection().send(new ServerboundPlayerActionPacket(ServerboundPlayerActionPacket.Action.SWAP_ITEM_WITH_OFFHAND, BlockPos.ZERO, Direction.DOWN));
	}

	private static String hands(final ItemStack main, final ItemStack off) {
		return "main " + main.getCount() + " " + main.getItem() + " / off " + off.getCount() + " " + off.getItem();
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(final boolean ok, final String what) {
		if (!ok) {
			throw new AssertionError("failed: " + what);
		}
		Mistinn.LOGGER.info("[mistinn ghost item] ok: {}", what);
	}
}
