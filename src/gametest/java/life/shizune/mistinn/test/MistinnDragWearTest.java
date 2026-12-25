package life.shizune.mistinn.test;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import java.util.function.Function;
import life.shizune.mistinn.client.grid.GridPanel;
import life.shizune.mistinn.grid.Area;
import life.shizune.mistinn.grid.GridInventory;
import life.shizune.mistinn.grid.GridService;
import life.shizune.mistinn.grid.Placed;
import life.shizune.mistinn.registry.MistinnItems;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;

/** Dragged from a cell with the button held and let go over the place it is worn in, a piece is put on, whichever piece it is. */
public final class MistinnDragWearTest implements FabricClientGameTest {
	private static final int LEFT = InputConstants.MOUSE_BUTTON_LEFT;
	private static final int RIGHT = InputConstants.MOUSE_BUTTON_RIGHT;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst().setGameMode(GameType.SURVIVAL));
			context.waitTicks(10);
			context.setScreen(() -> new InventoryScreen(context.computeOnClient(mc -> mc.player)));
			context.waitTicks(8);
			dragged(context, world, MistinnItems.RIGS.get(2), GridPanel.Socket.RIG, GridInventory::rig);
			dragged(context, world, MistinnItems.BACKPACKS.get(2), GridPanel.Socket.BACKPACK, GridInventory::backpack);
			dragged(context, world, MistinnItems.MASKS.get(2), GridPanel.Socket.MASK, GridInventory::mask);
			// what is not worn there is neither put on nor lost
			drag(context, world, Items.BREAD, GridPanel.Socket.RIG);
			world.getServer().runOnServer(server -> {
				ServerPlayer hunter = server.getPlayerList().getPlayers().getFirst();
				GridInventory grid = GridService.get(hunter);
				boolean held = hunter.containerMenu.getCarried().is(Items.BREAD);
				boolean back = grid.items(Area.SAFE).stream().anyMatch(placed -> placed.stack().is(Items.BREAD));
				if (!grid.rig().isEmpty() || held == back) {
					throw new AssertionError("bread is no rig, and there is still one loaf: held " + held + ", put back " + back);
				}
			});
			context.setScreen(() -> null);
			context.waitTicks(4);
		}
	}

	private static void dragged(final ClientGameTestContext context, final TestSingleplayerContext world, final Item piece, final GridPanel.Socket socket,
		final Function<GridInventory, ItemStack> place) {
		drag(context, world, piece, socket);
		world.getServer().runOnServer(server -> {
			ServerPlayer hunter = server.getPlayerList().getPlayers().getFirst();
			ItemStack left = hunter.containerMenu.getCarried();
			if (!place.apply(GridService.get(hunter)).is(piece) || !left.isEmpty()) {
				throw new AssertionError("dragged onto its place, " + piece + " is put on; the cursor still has " + left);
			}
		});
	}

	private static void drag(final ClientGameTestContext context, final TestSingleplayerContext world, final Item piece, final GridPanel.Socket socket) {
		// a cell of the safe box, which is there whatever is worn
		world.getServer().runOnServer(server -> GridService.set(server.getPlayerList().getPlayers().getFirst(),
			GridInventory.EMPTY.withSafeSize(3).with(Area.SAFE, List.of(new Placed(0, 0, 0, false, new ItemStack(piece))))));
		context.waitTicks(8);
		if (socket == GridPanel.Socket.MASK) {
			// the helmet's place turns over to the face's
			move(context, context.computeOnClient(mc -> GridPanel.slotCentre(((AbstractContainerScreen<?>) mc.gui.screen()).getMenu().getSlot(InventoryMenu.ARMOR_SLOT_START))));
			context.getInput().pressMouse(RIGHT);
			context.waitTicks(4);
		}
		move(context, context.computeOnClient(mc -> GridPanel.cellCentre(Area.SAFE, 0, 0, 0)));
		context.getInput().holdMouse(LEFT);
		context.waitTicks(5);
		move(context, context.computeOnClient(mc -> GridPanel.socketCentre(socket)));
		context.getInput().releaseMouse(LEFT);
		context.waitTicks(6);
	}

	private static void move(final ClientGameTestContext context, final double[] gui) {
		double scale = context.computeOnClient(mc -> (double) mc.getWindow().getGuiScale());
		context.getInput().setCursorPos(gui[0] * scale, gui[1] * scale);
		context.waitTicks(3);
	}
}
