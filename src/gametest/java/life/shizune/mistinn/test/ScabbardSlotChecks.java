package life.shizune.mistinn.test;

import static life.shizune.mistinn.test.MistinnClientGameTest.LEFT;
import static life.shizune.mistinn.test.MistinnClientGameTest.carried;
import static life.shizune.mistinn.test.MistinnClientGameTest.check;
import static life.shizune.mistinn.test.MistinnClientGameTest.mouse;
import static life.shizune.mistinn.test.MistinnClientGameTest.socket;

import com.mojang.serialization.JsonOps;
import java.util.List;
import life.shizune.mistinn.client.grid.GridPanel;
import life.shizune.mistinn.grid.Area;
import life.shizune.mistinn.grid.Carried;
import life.shizune.mistinn.grid.GridInventory;
import life.shizune.mistinn.grid.GridService;
import life.shizune.mistinn.grid.GridWear;
import life.shizune.mistinn.grid.Placed;
import life.shizune.mistinn.registry.MistinnAttachments;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.residue.Kept;
import life.shizune.mistinn.residue.ResidueService;
import life.shizune.mistinn.weapon.WeaponMaterial;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** The scabbard's own place, through the real inventory: put on, taken off, dragged in, saved, lost and given back. */
@SuppressWarnings("UnstableApiUsage")
final class ScabbardSlotChecks {
	private ScabbardSlotChecks() {
	}

	/** The hunter has just used an iron scabbard, held in the hand. */
	static void run(final ClientGameTestContext context, final TestSingleplayerContext world) {
		Item iron = MistinnItems.SCABBARDS.get(WeaponMaterial.IRON);
		Item diamond = MistinnItems.SCABBARDS.get(WeaponMaterial.DIAMOND);
		world.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			check(GridService.get(player).scabbard().is(iron) && player.getMainHandItem().isEmpty(), "the use key hangs a held scabbard at the hip");
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(diamond));
			check(GridWear.wearFromHand(player, InteractionHand.MAIN_HAND) && player.getMainHandItem().is(iron), "another swaps with it");
			player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
			ItemStack used = GridService.get(player).scabbard().copy();
			used.setDamageValue(40);
			GridInventory inv = GridService.get(player).withScabbard(used).with(Area.POCKETS, List.of());
			GridService.set(player, inv);
			var ops = RegistryOps.create(JsonOps.INSTANCE, player.registryAccess());
			var saved = GridInventory.CODEC.encodeStart(ops, inv).getOrThrow().getAsJsonObject();
			check(ItemStack.matches(GridInventory.CODEC.parse(ops, saved).getOrThrow().scabbard(), used), "it and its wear survive a save");
			saved.remove("scabbard");
			check(GridInventory.CODEC.parse(ops, saved).getOrThrow().scabbard().isEmpty(), "an earlier save starts with a bare hip");
			player.containerMenu.setCarried(new ItemStack(Items.DIAMOND));
			GridWear.scabbardSlot(player);
			check(player.containerMenu.getCarried().is(Items.DIAMOND) && GridService.get(player).scabbard().is(diamond), "nothing else goes there");
			player.containerMenu.setCarried(ItemStack.EMPTY);
		});
		context.waitTicks(6);
		check(context.computeOnClient(mc -> GridPanel.inventory(mc.player).scabbard().getDamageValue() == 40
			&& mc.player.getAttachedOrElse(MistinnAttachments.WORN_SCABBARD, -1) == WeaponMaterial.DIAMOND.ordinal()), "the owner sees its wear and all see its metal");
		context.setScreen(() -> new InventoryScreen(context.computeOnClient(mc -> mc.player)));
		context.waitTicks(8);
		socket(context, GridPanel.Socket.SCABBARD);
		context.waitTicks(3);
		context.takeScreenshot("scabbard-worn");
		context.getInput().pressMouse(LEFT);
		context.waitTicks(6);
		carried(world, diamond, "a click takes it off");
		context.takeScreenshot("scabbard-off");
		mouse(context, Area.POCKETS, 0, 0, 0);
		// one by four: too long for a pocket, so the hand still has it
		context.getInput().pressMouse(LEFT);
		context.waitTicks(5);
		carried(world, diamond, "it is too long for a pocket");
		socket(context, GridPanel.Socket.SCABBARD);
		context.getInput().pressMouse(LEFT);
		context.waitTicks(6);
		dragged(context, world, iron, diamond);
		given(world, iron, diamond);
		context.setScreen(() -> null);
		context.waitTicks(4);
		beside(context, world, diamond);
	}

	/** Out of the pack by the mouse, and by the quick way. */
	private static void dragged(final ClientGameTestContext context, final TestSingleplayerContext world, final Item iron, final Item diamond) {
		world.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			GridInventory inv = GridService.get(player);
			check(inv.scabbard().is(diamond) && player.containerMenu.getCarried().isEmpty(), "a click hangs it back");
			GridService.set(player, inv.withScabbard(ItemStack.EMPTY).withBackpack(new ItemStack(MistinnItems.BACKPACKS.getLast()))
				.with(Area.BACKPACK, List.of(new Placed(0, 0, 0, false, new ItemStack(iron)))));
		});
		context.waitTicks(8);
		mouse(context, Area.BACKPACK, 0, 0, 0);
		context.getInput().holdMouse(LEFT);
		context.waitTicks(5);
		socket(context, GridPanel.Socket.SCABBARD);
		context.getInput().releaseMouse(LEFT);
		context.waitTicks(6);
		world.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			GridInventory inv = GridService.get(player);
			check(inv.scabbard().is(iron) && inv.items(Area.BACKPACK).isEmpty() && player.containerMenu.getCarried().isEmpty(), "dragged from the pack to the hip");
			GridService.set(player, inv.withScabbard(ItemStack.EMPTY).with(Area.BACKPACK, List.of(new Placed(0, 0, 0, false, inv.scabbard()))));
			GridService.quickMove(player, Area.BACKPACK, 0);
			check(GridService.get(player).scabbard().is(iron) && GridService.get(player).items(Area.BACKPACK).isEmpty(), "and with a shift-click");
		});
	}

	/** What a fallen hunter's stone does with it. */
	private static void given(final TestSingleplayerContext world, final Item iron, final Item diamond) {
		world.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			GridInventory inv = GridService.get(player);
			check(inv.onlySafe().scabbard().isEmpty(), "it is outside the safe box");
			GridService.set(player, inv.withScabbard(ItemStack.EMPTY));
			ResidueService.giveBack(player, List.of(new Kept(Kept.SCABBARD, 0, new ItemStack(diamond))));
			check(GridService.get(player).scabbard().is(diamond), "the stone gives it back to the hip");
			ResidueService.giveBack(player, List.of(new Kept(Kept.SCABBARD, 0, new ItemStack(iron))));
			check(GridService.get(player).scabbard().is(diamond) && Carried.count(player, iron) == 1, "a second goes into the pack");
			Carried.take(player, iron, 1);
			check(Carried.count(player, iron) == 0, "which can be taken from there");
		});
	}

	/** Beside an open chest, with the largest safe box there is. */
	private static void beside(final ClientGameTestContext context, final TestSingleplayerContext world, final Item worn) {
		world.getServer().runOnServer(server -> {
			ServerPlayer hunter = server.getPlayerList().getPlayers().getFirst();
			GridService.set(hunter, GridService.get(hunter).withSafeSize(3));
			hunter.openMenu(new SimpleMenuProvider((id, inventory, p) -> ChestMenu.threeRows(id, inventory, new SimpleContainer(27)), Component.literal("Chest")));
		});
		context.waitTicks(8);
		check(context.computeOnClient(mc -> {
			double[] corner = GridPanel.cellCentre(Area.SAFE, 0, 2, 2);
			double[] place = GridPanel.socketCentre(GridPanel.Socket.SCABBARD);
			double[] belt = GridPanel.socketCentre(GridPanel.Socket.BELT);
			return corner != null && place != null && belt != null && corner[0] + GridPanel.CELL < place[0] && belt[1] + GridPanel.CELL <= place[1];
		}), "it is clear of the safe box and the case");
		context.takeScreenshot("scabbard-chest");
		socket(context, GridPanel.Socket.SCABBARD);
		context.getInput().pressMouse(LEFT);
		context.waitTicks(5);
		carried(world, worn, "it comes off beside a chest");
		context.getInput().pressMouse(LEFT);
		context.waitTicks(5);
		world.getServer().runOnServer(server -> {
			ServerPlayer hunter = server.getPlayerList().getPlayers().getFirst();
			check(GridService.get(hunter).scabbard().is(worn) && hunter.containerMenu.getCarried().isEmpty(), "and goes back");
			hunter.closeContainer();
		});
		context.waitTicks(4);
	}
}
