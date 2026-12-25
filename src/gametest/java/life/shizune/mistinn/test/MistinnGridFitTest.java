package life.shizune.mistinn.test;

import java.util.List;
import life.shizune.mistinn.client.grid.GridPanel;
import life.shizune.mistinn.gear.Gear;
import life.shizune.mistinn.grid.Area;
import life.shizune.mistinn.grid.GridInventory;
import life.shizune.mistinn.grid.GridService;
import life.shizune.mistinn.grid.GridShape;
import life.shizune.mistinn.registry.MistinnItems;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.AbstractRecipeBookScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Every cell of the largest rigs and packs can be reached in the windows people play in, in the hunter's own screen, beside a
 * chest and beside a crafting table with its recipe book open; and the interface is its own size again afterwards.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnGridFitTest implements FabricClientGameTest {
	private static final int[][] WINDOWS = {{1920, 1080}, {1366, 768}, {1280, 720}, {854, 480}};
	/** A rig or a pack of this many cells is one of the large ones. */
	private static final int LARGE = 24;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		StringBuilder off = new StringBuilder();
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamemode survival @a");
			context.waitTicks(5);
			for (int[] window : WINDOWS) {
				context.getInput().resizeWindow(window[0], window[1]);
				context.waitTicks(2);
				int own = scale(context);
				for (int rig = 0; rig < Gear.RIGS.size(); rig++) {
					for (int pack = 0; pack < Gear.BACKPACKS.size(); pack++) {
						GridShape rigShape = Gear.RIGS.get(rig).shape();
						GridShape packShape = Gear.BACKPACKS.get(pack).shape();
						if (cells(rigShape) < LARGE - 4 || cells(packShape) < LARGE + 4) {
							continue;
						}
						// every large one of either with the largest of the other, and the two next largest together
						boolean ends = rig >= Gear.RIGS.size() - 2 && pack >= Gear.BACKPACKS.size() - 2;
						if (!ends && rig != Gear.RIGS.size() - 1 && pack != Gear.BACKPACKS.size() - 1) {
							continue;
						}
						wear(world, rig, pack);
						context.waitTicks(3);
						String where = window[0] + "x" + window[1] + " rig " + rig + " pack " + pack;
						context.runOnClient(mc -> mc.gui.setScreen(new InventoryScreen(mc.player)));
						look(context, where + " own", rigShape, packShape, off);
						if (rig == Gear.RIGS.size() - 1 && pack == Gear.BACKPACKS.size() - 1) {
							context.takeScreenshot("mistinn-grid-fit-" + window[1]);
						}
						context.runOnClient(mc -> mc.gui.setScreen(null));
						check(scale(context) == own, "the interface is its own size again after " + where + ": " + scale(context) + " for " + own);
						open(world, false);
						look(context, where + " chest", rigShape, packShape, off);
						open(world, true);
						context.waitTicks(3);
						bookOpen(context);
						look(context, where + " table and book", rigShape, packShape, off);
						world.getServer().runOnServer(server -> player(server).closeContainer());
						context.waitTicks(3);
						check(scale(context) == own, "and after the containers beside " + where);
					}
				}
				wear(world, 0, 0);
				context.waitTicks(3);
				context.runOnClient(mc -> mc.gui.setScreen(new InventoryScreen(mc.player)));
				context.waitTicks(2);
				check(scale(context) == own, "small gear leaves the interface as it is");
				context.runOnClient(mc -> mc.gui.setScreen(null));
			}
		}
		check(off.isEmpty(), "every cell and slot is on the screen:" + off);
		System.out.println("[mistinn grid fit] ok");
	}

	private static void look(final ClientGameTestContext context, final String where, final GridShape rig, final GridShape pack, final StringBuilder off) {
		context.waitTicks(4);
		context.runOnClient(mc -> {
			if (!(mc.gui.screen() instanceof AbstractContainerScreen<?> screen)) {
				off.append("\n").append(where).append(": no screen");
				return;
			}
			for (Slot slot : screen.getMenu().slots) {
				double[] at = GridPanel.slotCentre(slot);
				if (at[0] > -1000 && !within(mc, at)) {
					off.append("\n").append(where).append(": slot ").append(slot.index).append(" at ").append((int) at[0]).append(",").append((int) at[1]);
				}
			}
			area(mc, where, Area.RIG, rig, off);
			area(mc, where, Area.BACKPACK, pack, off);
		});
	}

	private static void area(final Minecraft mc, final String where, final Area area, final GridShape shape, final StringBuilder off) {
		for (int s = 0; s < shape.sections().size(); s++) {
			GridShape.Section section = shape.sections().get(s);
			double[] first = GridPanel.cellCentre(area, s, 0, 0);
			double[] last = GridPanel.cellCentre(area, s, section.width() - 1, section.height() - 1);
			if (first == null || last == null || !within(mc, first) || !within(mc, last)) {
				off.append("\n").append(where).append(": ").append(area).append(" ").append(s).append(" ")
					.append(first == null ? "gone" : (int) first[0] + "," + (int) first[1] + " to " + (int) last[0] + "," + (int) last[1])
					.append(" of ").append(mc.getWindow().getGuiScaledWidth()).append("x").append(mc.getWindow().getGuiScaledHeight());
				return;
			}
		}
	}

	private static boolean within(final Minecraft mc, final double[] centre) {
		double half = GridPanel.CELL / 2.0;
		return centre[0] >= half && centre[1] >= half && centre[0] <= mc.getWindow().getGuiScaledWidth() - half
			&& centre[1] <= mc.getWindow().getGuiScaledHeight() - half;
	}

	private static void bookOpen(final ClientGameTestContext context) {
		context.runOnClient(mc -> {
			if (mc.gui.screen() instanceof AbstractRecipeBookScreen<?> screen) {
				net.minecraft.client.gui.screens.recipebook.RecipeBookComponent<?> book = ((life.shizune.mistinn.client.mixin.RecipeBookScreenAccessor) screen).mistinn$book();
				if (!book.isVisible()) {
					screen.children().stream().filter(net.minecraft.client.gui.components.ImageButton.class::isInstance)
						.map(net.minecraft.client.gui.components.ImageButton.class::cast).findFirst().ifPresent(button -> button.onPress(null));
				}
				check(book.isVisible(), "the recipe book is open");
			}
		});
	}

	private static void open(final TestSingleplayerContext world, final boolean table) {
		world.getServer().runOnServer(server -> {
			ServerPlayer player = player(server);
			if (table) {
				BlockPos at = player.blockPosition();
				player.openMenu(new SimpleMenuProvider((id, inventory, p) -> new CraftingMenu(id, inventory, ContainerLevelAccess.NULL), Component.literal("table " + at.getX())));
			} else {
				player.openMenu(new SimpleMenuProvider((id, inventory, p) -> ChestMenu.sixRows(id, inventory, new SimpleContainer(54)), Component.literal("chest")));
			}
		});
	}

	private static void wear(final TestSingleplayerContext world, final int rig, final int pack) {
		world.getServer().runOnServer(server -> GridService.set(player(server), GridInventory.EMPTY
			.withBackpack(new ItemStack(MistinnItems.BACKPACKS.get(pack))).withRig(new ItemStack(MistinnItems.RIGS.get(rig)))));
	}

	private static int cells(final GridShape shape) {
		return shape.sections().stream().mapToInt(section -> section.width() * section.height()).sum();
	}

	private static int scale(final ClientGameTestContext context) {
		return context.computeOnClient(mc -> mc.getWindow().getGuiScale());
	}

	private static ServerPlayer player(final net.minecraft.server.MinecraftServer server) {
		return List.copyOf(server.getPlayerList().getPlayers()).getFirst();
	}

	private static void check(final boolean ok, final String what) {
		if (!ok) {
			throw new AssertionError("failed: " + what);
		}
	}
}
