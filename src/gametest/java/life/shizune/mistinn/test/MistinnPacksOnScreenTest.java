package life.shizune.mistinn.test;

import life.shizune.mistinn.grid.Carried;
import life.shizune.mistinn.grid.GridInventory;
import life.shizune.mistinn.grid.GridService;
import life.shizune.mistinn.registry.MistinnItems;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** A hunter's own game sees the same as the server when something crafted goes into the packs with one shift-click. */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnPacksOnScreenTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamemode survival @a");
			context.waitTicks(5);
			world.getServer().runOnServer(server -> {
				ServerPlayer hunter = server.getPlayerList().getPlayers().getFirst();
				GridService.set(hunter, GridInventory.EMPTY.withBackpack(new ItemStack(MistinnItems.BACKPACKS.get(3))));
				for (int i = 0; i < 9; i++) {
					hunter.getInventory().setItem(i, new ItemStack(Items.STONE_SWORD));
				}
				hunter.openMenu(new SimpleMenuProvider((id, inventory, player) -> new CraftingMenu(id, inventory,
					ContainerLevelAccess.create(hunter.level(), hunter.blockPosition())) {
					@Override
					public boolean stillValid(final net.minecraft.world.entity.player.Player user) {
						return true;
					}
				}, Component.literal("bench")));
				hunter.containerMenu.getSlot(1).set(new ItemStack(Items.OAK_LOG, 3));
			});
			context.waitTicks(10);
			context.runOnClient(mc -> {
				check(mc.player.containerMenu.getSlot(0).getItem().is(Items.OAK_PLANKS), "the planks are offered");
				mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, 0, 0, ContainerInput.QUICK_MOVE, mc.player);
			});
			context.waitTicks(10);
			context.runOnClient(mc -> {
				check(mc.player.containerMenu.getSlot(1).getItem().isEmpty() && mc.player.containerMenu.getSlot(0).getItem().isEmpty(), "the logs are gone here too");
				check(mc.player.containerMenu.getCarried().isEmpty(), "and nothing hangs on the cursor");
			});
			context.takeScreenshot(TestScreenshotOptions.of("crafted").withDestinationDir(context.computeOnClient(mc -> mc.gameDirectory.toPath().resolve("packs"))));
			world.getServer().runOnServer(server -> {
				int planks = Carried.count(server.getPlayerList().getPlayers().getFirst(), Items.OAK_PLANKS);
				check(planks == 12, "all twelve are carried: " + planks);
			});
		}
	}

	private static void check(final boolean ok, final String what) {
		if (!ok) {
			throw new AssertionError(what);
		}
	}
}
