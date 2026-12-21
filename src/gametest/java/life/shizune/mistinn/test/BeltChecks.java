package life.shizune.mistinn.test;

import com.mojang.serialization.JsonOps;
import java.util.List;
import life.shizune.mistinn.client.grid.GridPanel;
import life.shizune.mistinn.grid.Area;
import life.shizune.mistinn.grid.GridInventory;
import life.shizune.mistinn.grid.GridService;
import life.shizune.mistinn.grid.GridWear;
import life.shizune.mistinn.grid.Placed;
import life.shizune.mistinn.registry.MistinnAttachments;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.residue.Kept;
import life.shizune.mistinn.residue.ResidueService;
import life.shizune.mistinn.skytow.Skytow;
import life.shizune.mistinn.skytow.SkytowService;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.resources.language.ClientLanguage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import static life.shizune.mistinn.test.MistinnClientGameTest.LEFT;
import static life.shizune.mistinn.test.MistinnClientGameTest.carried;
import static life.shizune.mistinn.test.MistinnClientGameTest.check;
import static life.shizune.mistinn.test.MistinnClientGameTest.mouse;
import static life.shizune.mistinn.test.MistinnClientGameTest.socket;

/** The skytow case on the belt, through the real inventory, a save, a change of gear and a recovery. */
@SuppressWarnings("UnstableApiUsage")
final class BeltChecks {
	private BeltChecks() {
	}

	static void run(final ClientGameTestContext context, final TestSingleplayerContext world) {
		world.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			check(GridInventory.fitsBelt(GridService.get(player).belt()), "the case is worn");
			SkytowService.keepNow(player);
			check(Skytow.of(player).ready() == 2, "a case on the belt supplies two bugs");
			check(!GridInventory.fitsBelt(new ItemStack(MistinnItems.SKYTOW_CASE, 2)), "a stack cannot go into the socket");
			ItemStack named = new ItemStack(MistinnItems.SKYTOW_CASE);
			named.set(DataComponents.CUSTOM_NAME, Component.literal("Hearth"));
			GridInventory outfit = GridService.get(player);
			List<Placed> full = java.util.stream.IntStream.range(0, 4).mapToObj(i -> new Placed(i, 0, 0, false, new ItemStack(Items.DIRT, 64))).toList();
			GridService.set(player, GridInventory.EMPTY.with(Area.POCKETS, full).withBelt(outfit.belt()));
			player.setItemInHand(InteractionHand.MAIN_HAND, named.copy());
			check(GridWear.wearFromHand(player, InteractionHand.MAIN_HAND), "a second case swaps with the first");
			check(player.getMainHandItem().is(MistinnItems.SKYTOW_CASE) && !player.getMainHandItem().has(DataComponents.CUSTOM_NAME), "the first case came back");
			check(GridService.get(player).pockets().equals(full), "a full inventory does not block a swap or displace another item");
			GridService.set(player, outfit.withBelt(GridService.get(player).belt()));
			SkytowService.keepNow(player);
			check(Skytow.of(player).ready() == 2, "the spare case adds no bugs");
			player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
			var ops = RegistryOps.create(JsonOps.INSTANCE, player.registryAccess());
			GridInventory inv = GridService.get(player);
			var saved = GridInventory.CODEC.encodeStart(ops, inv).getOrThrow().getAsJsonObject();
			check(ItemStack.matches(GridInventory.CODEC.parse(ops, saved).getOrThrow().belt(), named), "the case and its name survive a save");
			saved.remove("belt");
			check(GridInventory.CODEC.parse(ops, saved).getOrThrow().belt().isEmpty(), "an earlier save starts with a free belt");
			player.containerMenu.setCarried(new ItemStack(Items.DIAMOND));
			GridWear.beltSlot(player);
			check(player.containerMenu.getCarried().is(Items.DIAMOND) && ItemStack.matches(GridService.get(player).belt(), named), "a diamond cannot replace the case");
			player.containerMenu.setCarried(ItemStack.EMPTY);
			GridService.set(player, inv.with(Area.POCKETS, List.of()));
		});
		context.waitTicks(6);
		check(context.computeOnClient(mc -> GridPanel.inventory(mc.player).belt().getHoverName().getString().equals("Hearth")
			&& mc.player.getAttachedOrElse(MistinnAttachments.WORN_CASE, -1) == 2), "the owner sees the name and two lights shine in the case");
		context.setScreen(() -> new InventoryScreen(context.computeOnClient(mc -> mc.player)));
		context.waitTicks(8);
		screens(context);
		socket(context, GridPanel.Socket.BELT);
		context.getInput().pressMouse(LEFT);
		context.waitTicks(6);
		carried(world, MistinnItems.SKYTOW_CASE, "the case comes off the belt");
		check(context.computeOnClient(mc -> GridPanel.inventory(mc.player).belt().isEmpty() && mc.player.getAttachedOrElse(MistinnAttachments.WORN_CASE, -1) < 0),
			"the case disappears from the hip");
		mouse(context, Area.POCKETS, 0, 0, 0);
		context.getInput().pressMouse(LEFT);
		context.waitTicks(5);
		context.getInput().holdMouse(LEFT);
		context.waitTicks(5);
		socket(context, GridPanel.Socket.BELT);
		context.getInput().releaseMouse(LEFT);
		context.waitTicks(6);
		world.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			GridInventory inv = GridService.get(player);
			check(inv.pockets().isEmpty() && player.containerMenu.getCarried().isEmpty() && inv.belt().is(MistinnItems.SKYTOW_CASE), "dragging frees the pocket");
			check(inv.belt().getHoverName().getString().equals("Hearth"), "the name stays on the case");
			check(inv.onlySafe().belt().isEmpty(), "the case is outside the safe box");
			GridService.set(player, inv.withBelt(ItemStack.EMPTY).with(Area.POCKETS, List.of(new Placed(0, 0, 0, false, inv.belt()))));
			GridService.quickMove(player, Area.POCKETS, 0);
			check(GridService.get(player).pockets().isEmpty() && ItemStack.matches(GridService.get(player).belt(), inv.belt()), "shift-click equips from a pocket");
			GridService.set(player, inv.withBelt(ItemStack.EMPTY));
			ResidueService.giveBack(player, List.of(new Kept(Kept.BELT, 0, inv.belt())));
			check(ItemStack.matches(GridService.get(player).belt(), inv.belt()), "the stone gives the case back to the belt");
			ResidueService.giveBack(player, List.of(new Kept(Kept.BELT, 0, new ItemStack(MistinnItems.SKYTOW_CASE))));
			GridInventory returned = GridService.get(player);
			check(ItemStack.matches(returned.belt(), inv.belt()) && returned.pockets().size() == 1
				&& returned.pockets().getFirst().stack().is(MistinnItems.SKYTOW_CASE), "an occupied belt sends the other case to a pocket");
		});
		context.setScreen(() -> null);
		context.waitTicks(4);
		sidebar(context, world);
		illustrate(context, world);
	}

	private static void sidebar(final ClientGameTestContext context, final TestSingleplayerContext world) {
		world.getServer().runOnServer(server -> {
			ServerPlayer hunter = server.getPlayerList().getPlayers().getFirst();
			GridInventory grid = GridService.get(hunter);
			GridService.set(hunter, grid.withSafeSize(3).with(Area.POCKETS, List.of()));
			hunter.openMenu(new SimpleMenuProvider((id, inventory, p) -> ChestMenu.threeRows(id, inventory, new SimpleContainer(27)), Component.literal("Chest")));
		});
		context.waitTicks(8);
		check(context.computeOnClient(mc -> {
			double[] corner = GridPanel.cellCentre(Area.SAFE, 0, 2, 0);
			double[] belt = GridPanel.socketCentre(GridPanel.Socket.BELT);
			return corner != null && belt != null && corner[0] + GridPanel.CELL < belt[0];
		}), "a three-wide safe box leaves room for the belt");
		context.takeScreenshot("belt-chest");
		socket(context, GridPanel.Socket.BELT);
		context.getInput().pressMouse(LEFT);
		context.waitTicks(5);
		carried(world, MistinnItems.SKYTOW_CASE, "the case comes off beside a chest");
		context.getInput().pressMouse(LEFT);
		context.waitTicks(5);
		world.getServer().runOnServer(server -> {
			ServerPlayer hunter = server.getPlayerList().getPlayers().getFirst();
			check(GridService.get(hunter).belt().getHoverName().getString().equals("Hearth") && hunter.containerMenu.getCarried().isEmpty(), "the case goes back");
			hunter.closeContainer();
		});
		context.waitTicks(4);
	}

	private static void illustrate(final ClientGameTestContext context, final TestSingleplayerContext world) {
		world.getServer().runOnServer(server -> {
			ServerPlayer hunter = server.getPlayerList().getPlayers().getFirst();
			BlockPos centre = hunter.blockPosition().atY(160);
			for (BlockPos pos : BlockPos.betweenClosed(centre.offset(-9, -1, -9), centre.offset(9, -1, 9))) {
				hunter.level().setBlock(pos, Blocks.SPRUCE_PLANKS.defaultBlockState(), 2);
			}
			hunter.teleportTo(hunter.level(), centre.getX() + 0.5, centre.getY(), centre.getZ() + 0.5, java.util.Set.of(), 0.0F, 0.0F, true);
		});
		context.waitTicks(5);
		int lens = context.computeOnClient(mc -> mc.options.fov().get());
		context.runOnClient(mc -> {
			mc.player.setXRot(-12.0F);
			mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT);
			mc.options.fov().set(36);
			mc.gui.hud.toggle();
		});
		try {
			world.getServer().runCommand("time set 6000");
			world.getServer().runCommand("weather clear");
			context.waitTicks(12);
			context.takeScreenshot("belt-hip");
			context.getInput().holdKey(options -> options.keyShift);
			context.waitTicks(6);
			context.takeScreenshot("belt-hip-sneak");
			context.getInput().releaseKey(options -> options.keyShift);
			world.getServer().runOnServer(server -> {
				ServerPlayer hunter = server.getPlayerList().getPlayers().getFirst();
				hunter.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
				hunter.setItemSlot(net.minecraft.world.entity.EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
				hunter.setAttached(Skytow.BUGS, Skytow.of(hunter).withWild(1800));
			});
			context.waitTicks(10);
			check(context.computeOnClient(mc -> mc.player.getAttachedOrElse(MistinnAttachments.WORN_CASE, -1) == 3), "the wild bug lights the third window");
			context.takeScreenshot("belt-hip-armour");
			GridInventory outfit = world.getServer().computeOnServer(server -> {
				ServerPlayer hunter = server.getPlayerList().getPlayers().getFirst();
				GridInventory previous = GridService.get(hunter);
				GridService.set(hunter, previous.withRig(new ItemStack(MistinnItems.RIGS.get(1))));
				return previous;
			});
			context.waitTicks(10);
			check(context.computeOnClient(mc -> mc.player.getAttachedOrElse(MistinnAttachments.WORN_RIG, -1) == 1
				&& mc.player.getAttachedOrElse(MistinnAttachments.WORN_CASE, -1) == 3), "the tool pouches and the lit case are worn together");
			context.takeScreenshot("belt-hip-toolbelt");
			world.getServer().runOnServer(server -> {
				ServerPlayer hunter = server.getPlayerList().getPlayers().getFirst();
				GridService.set(hunter, outfit);
				hunter.setAttached(Skytow.BUGS, Skytow.of(hunter).spend(150).spend(150));
			});
			context.waitTicks(10);
			check(context.computeOnClient(mc -> mc.player.getAttachedOrElse(MistinnAttachments.WORN_CASE, -1) == 1), "two bugs away, one light remains");
			context.takeScreenshot("belt-hip-away");
		} finally {
			context.runOnClient(mc -> {
				mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
				mc.options.fov().set(lens);
				mc.gui.hud.toggle();
			});
		}
	}

	private static void screens(final ClientGameTestContext context) {
		Language before = context.computeOnClient(mc -> Language.getInstance());
		try {
			for (String code : List.of("en_us", "zh_tw", "ja_jp")) {
				context.runOnClient(mc -> Language.inject(ClientLanguage.loadFrom(mc.getResourceManager(), List.of("en_us", code), false)));
				context.waitTicks(3);
				context.takeScreenshot("belt-worn-" + code);
			}
		} finally {
			context.runOnClient(mc -> Language.inject(before));
		}
	}
}
