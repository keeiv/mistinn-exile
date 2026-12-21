package life.shizune.mistinn.test;

import life.shizune.mistinn.body.BodyGear;
import life.shizune.mistinn.client.grid.GridPanel;
import life.shizune.mistinn.client.grid.HunterScreen;
import life.shizune.mistinn.grid.Area;
import life.shizune.mistinn.grid.GridInventory;
import life.shizune.mistinn.grid.GridLogic;
import life.shizune.mistinn.grid.GridService;
import life.shizune.mistinn.grid.Placed;
import life.shizune.mistinn.registry.MistinnAttachments;
import life.shizune.mistinn.registry.MistinnBlocks;
import life.shizune.mistinn.registry.MistinnItems;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import static life.shizune.mistinn.test.MistinnClientGameTest.LEFT;
import static life.shizune.mistinn.test.MistinnClientGameTest.at;
import static life.shizune.mistinn.test.MistinnClientGameTest.carried;
import static life.shizune.mistinn.test.MistinnClientGameTest.check;
import static life.shizune.mistinn.test.MistinnClientGameTest.menuSlot;
import static life.shizune.mistinn.test.MistinnClientGameTest.mouse;
import static life.shizune.mistinn.test.MistinnClientGameTest.returnToMission;
import static life.shizune.mistinn.test.MistinnClientGameTest.slotCentre;
import static life.shizune.mistinn.test.MistinnClientGameTest.socket;

/** The grid inventory checks of the client game test. */
public final class ClientGridChecks {
	private ClientGridChecks() {
	}

	/** The grid inventory: tiers, worn gear, the hunter screen with the real mouse, and what death leaves behind. */
	static void run(final ClientGameTestContext context, final TestSingleplayerContext world) {
		// ── Grid inventory, tiers and gear ──────────────────────
		world.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			GridService.set(player, GridInventory.EMPTY.withBackpack(new ItemStack(MistinnItems.BACKPACKS.get(3))));
			check(GridService.insert(player, new ItemStack(Items.DIAMOND, 5)), "diamonds go in");
			check(GridService.insert(player, new ItemStack(Items.STICK, 8)), "sticks go in");
			check(GridService.insert(player, new ItemStack(Items.DIAMOND_ORE)), "diamond ore goes in");
			check(GridService.insert(player, new ItemStack(Items.IRON_SWORD)), "a sword goes in");
			check(GridService.insert(player, new ItemStack(MistinnItems.ANCHOR_BLADE)), "the anchor blade goes in");
			check(GridService.insert(player, new ItemStack(Items.GOLDEN_APPLE, 3)), "apples go in");
			GridInventory inv = GridService.get(player);
			check(inv.pockets().getFirst().stack().is(Items.DIAMOND), "a 1x1 diamond lands in the first pocket");
			check(inv.items(Area.BACKPACK).stream().noneMatch(p -> p.stack().is(Items.DIAMOND)), "all diamonds stacked in one pocket");
			check(inv.items(Area.BACKPACK).stream().anyMatch(p -> p.stack().is(Items.STICK)), "a 1x2 stick cannot fit a 1x1 pocket, so it goes to the backpack");
			Placed ore = inv.items(Area.BACKPACK).stream().filter(p -> p.stack().is(Items.DIAMOND_ORE)).findFirst().orElseThrow();
			check(ore.width() == 2 && ore.height() == 2, "diamond ore takes 2x2");
			check(!GridService.insert(player, new ItemStack(MistinnItems.MIST_SPEAR)), "a 1x5 spear does not fit a backpack whose longest side is 4");

			GridService.set(player, GridService.get(player).with(Area.SAFE, java.util.List.of(new Placed(0, 0, 0, false, new ItemStack(MistinnItems.RUST_GOD_SALT)))));
			player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new ItemStack(MistinnItems.HELMETS.get(5)));
			player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new ItemStack(MistinnItems.ARMORS.get(6)));
			player.getInventory().setItem(0, new ItemStack(MistinnItems.BELL_GREATSWORD));
			player.getInventory().setItem(1, new ItemStack(Items.BREAD, 12));
		});
		context.waitTicks(10);
		context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
		context.waitTicks(10);
		context.takeScreenshot("gear-worn");

		// the worn backpack on the back and the rig on the chest, for everyone to see
		world.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			GridService.set(player, GridService.get(player).withRig(new ItemStack(MistinnItems.RIGS.get(3))));
		});
		context.waitTicks(10);
		context.runOnClient(mc -> check(mc.player.getAttachedOrElse(MistinnAttachments.WORN_BACKPACK, -1) == 3
			&& mc.player.getAttachedOrElse(MistinnAttachments.WORN_RIG, -1) == 3, "the client knows which backpack and rig are worn"));
		context.takeScreenshot("gear-worn-rig");
		context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
		context.waitTicks(10);
		context.takeScreenshot("gear-worn-back");

		// a rig fills its footprint with a grid sprite; other items keep their square icons
		GridInventory[] saved = new GridInventory[1];
		world.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			saved[0] = GridService.get(player);
			GridService.set(player, GridInventory.EMPTY.withBackpack(new ItemStack(MistinnItems.BACKPACKS.get(6))).with(Area.BACKPACK, java.util.List.of(
				new Placed(3, 0, 0, false, new ItemStack(MistinnItems.WEAPONS.get(life.shizune.mistinn.weapon.WeaponStyle.SMASH).get(life.shizune.mistinn.weapon.WeaponMaterial.IRON))),
				new Placed(3, 2, 0, false, new ItemStack(MistinnItems.ARMORS.get(3))),
				new Placed(3, 0, 3, false, new ItemStack(MistinnItems.LEGGINGS.get(4))),
				new Placed(3, 2, 3, false, new ItemStack(MistinnItems.RIGS.get(5))),
				new Placed(3, 4, 0, false, new ItemStack(MistinnItems.ANCHOR_BLADE))
			)));
		});
		context.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
		context.setScreen(() -> new InventoryScreen(context.computeOnClient(mc -> mc.player)));
		context.waitTicks(10);
		context.takeScreenshot("grid-previews");
		context.runOnClient(mc -> check(life.shizune.mistinn.client.grid.GridSprites.of(MistinnItems.RIGS.get(5)) != null
			&& life.shizune.mistinn.client.grid.GridSprites.of(MistinnItems.ARMORS.get(3)) == null
			&& life.shizune.mistinn.client.grid.GridSprites.of(MistinnItems.ANCHOR_BLADE) == null, "a rig has a grid sprite, a chestplate and a blade keep their icons"));

		// the medical and repair items in the main bag: repair kits grow with their tier
		world.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			java.util.List<net.minecraft.world.item.Item> armorKits = MistinnItems.ARMOR_REPAIR_KITS;
			java.util.List<net.minecraft.world.item.Item> helmetKits = MistinnItems.HELMET_REPAIR_KITS;
			int[][] expected = {{1, 2}, {1, 3}, {2, 2}, {2, 2}, {1, 2}, {1, 2}, {1, 3}, {2, 2}};
			for (int i = 0; i < 4; i++) {
				int[] armor = life.shizune.mistinn.grid.ItemSizes.of(new ItemStack(armorKits.get(i)));
				int[] helmet = life.shizune.mistinn.grid.ItemSizes.of(new ItemStack(helmetKits.get(i)));
				check(armor[0] == expected[i][0] && armor[1] == expected[i][1], "armor repair kit " + i + " footprint " + armor[0] + "x" + armor[1]);
				check(helmet[0] == expected[4 + i][0] && helmet[1] == expected[4 + i][1], "helmet repair kit " + i + " footprint " + helmet[0] + "x" + helmet[1]);
			}
			int[] surgery = life.shizune.mistinn.grid.ItemSizes.of(new ItemStack(MistinnItems.SURGERY_KIT));
			check(surgery[0] == 1 && surgery[1] == 2, "the surgery kit takes 1x2");
			check(java.util.Arrays.equals(life.shizune.mistinn.grid.ItemSizes.of(new ItemStack(MistinnItems.POTENT_INJECTOR)), new int[] {1, 1})
				&& java.util.Arrays.equals(life.shizune.mistinn.grid.ItemSizes.of(new ItemStack(MistinnItems.PAINKILLERS)), new int[] {1, 1}), "the injector and painkillers take one cell");
			java.util.List<Placed> kit = java.util.List.of(
				new Placed(3, 0, 0, false, new ItemStack(armorKits.get(3))),
				new Placed(3, 2, 0, false, new ItemStack(armorKits.get(2))),
				new Placed(3, 4, 0, false, new ItemStack(armorKits.get(1))),
				new Placed(3, 0, 2, false, new ItemStack(helmetKits.get(3))),
				new Placed(3, 2, 2, false, new ItemStack(helmetKits.get(2))),
				new Placed(3, 3, 2, false, new ItemStack(armorKits.get(0))),
				new Placed(3, 4, 3, false, new ItemStack(helmetKits.get(1))),
				new Placed(3, 0, 4, false, new ItemStack(helmetKits.get(0))),
				new Placed(3, 1, 4, false, new ItemStack(MistinnItems.SURGERY_KIT)),
				new Placed(3, 2, 5, false, new ItemStack(MistinnItems.POTENT_INJECTOR)),
				new Placed(3, 3, 4, false, new ItemStack(MistinnItems.PAINKILLERS)));
			life.shizune.mistinn.grid.GridShape shape = GridInventory.EMPTY.withBackpack(new ItemStack(MistinnItems.BACKPACKS.get(6))).shape(Area.BACKPACK);
			for (int i = 0; i < kit.size(); i++) {
				Placed placed = kit.get(i);
				check(GridLogic.fits(shape, kit, placed.section(), placed.x(), placed.y(), placed.width(), placed.height(), i), "medical item " + i + " fits where it is laid out");
			}
			GridService.set(player, GridInventory.EMPTY.withBackpack(new ItemStack(MistinnItems.BACKPACKS.get(6))).with(Area.BACKPACK, kit));
		});
		context.waitTicks(10);
		context.takeScreenshot("grid-medical");
		context.runOnClient(mc -> check(life.shizune.mistinn.client.grid.GridSprites.of(MistinnItems.SURGERY_KIT) != null
			&& life.shizune.mistinn.client.grid.GridSprites.of(MistinnItems.ARMOR_REPAIR_KITS.get(1)) != null
			&& life.shizune.mistinn.client.grid.GridSprites.of(MistinnItems.HELMET_REPAIR_KITS.get(2)) != null
			&& life.shizune.mistinn.client.grid.GridSprites.of(MistinnItems.ARMOR_REPAIR_KITS.get(3)) == null
			&& life.shizune.mistinn.client.grid.GridSprites.of(MistinnItems.POTENT_INJECTOR) == null
			&& life.shizune.mistinn.client.grid.GridSprites.uprightIcon(MistinnItems.ARMOR_REPAIR_KITS.get(3))
			&& !life.shizune.mistinn.client.grid.GridSprites.uprightIcon(MistinnItems.ANCHOR_BLADE),
			"column kits and the surgery roll have grid art; square kits stay upright icons; a blade keeps the diagonal"));
		// the same column items lying on their side
		world.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			GridService.set(player, GridInventory.EMPTY.withBackpack(new ItemStack(MistinnItems.BACKPACKS.get(6))).with(Area.BACKPACK, java.util.List.of(
				new Placed(3, 0, 0, true, new ItemStack(MistinnItems.ARMOR_REPAIR_KITS.get(0))),
				new Placed(3, 2, 0, true, new ItemStack(MistinnItems.HELMET_REPAIR_KITS.get(2))),
				new Placed(3, 0, 1, true, new ItemStack(MistinnItems.SURGERY_KIT)),
				new Placed(3, 2, 1, true, new ItemStack(MistinnItems.HELMET_REPAIR_KITS.get(0))),
				new Placed(3, 0, 2, true, new ItemStack(MistinnItems.ARMOR_REPAIR_KITS.get(1))),
				new Placed(3, 3, 2, true, new ItemStack(MistinnItems.HELMET_REPAIR_KITS.get(1))),
				new Placed(3, 0, 3, false, new ItemStack(MistinnItems.ARMOR_REPAIR_KITS.get(2))),
				new Placed(3, 2, 3, true, new ItemStack(MistinnItems.ARMOR_REPAIR_KITS.get(3)))
			)));
		});
		context.waitTicks(10);
		context.takeScreenshot("grid-medical-rotated");
		context.setScreen(() -> null);
		world.getServer().runOnServer(server -> GridService.set(server.getPlayerList().getPlayers().getFirst(), saved[0].withRig(ItemStack.EMPTY)));
		context.waitTicks(4);
		context.setScreen(() -> new InventoryScreen(context.computeOnClient(mc -> mc.player)));
		context.waitTicks(10);
		context.takeScreenshot("grid-inventory");
		check(context.computeOnClient(mc -> mc.gui.screen() instanceof HunterScreen), "the inventory key opens the hunter screen");

		// pick the ore up and put it down turned elsewhere, through the menu's cursor
		world.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			java.util.List<Placed> pack = GridService.get(player).items(Area.BACKPACK);
			int oreIndex = -1;
			for (int i = 0; i < pack.size(); i++) {
				if (pack.get(i).stack().is(Items.DIAMOND_ORE)) {
					oreIndex = i;
				}
			}
			GridService.pick(player, Area.BACKPACK, oreIndex);
			check(player.containerMenu.getCarried().is(Items.DIAMOND_ORE), "the ore is on the cursor");
		});
		context.waitTicks(5);
		context.takeScreenshot("grid-carrying");
		world.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			GridService.place(player, Area.BACKPACK, 3, 2, 1, false);
			check(player.containerMenu.getCarried().isEmpty(), "the ore was put down");
			Placed ore = GridService.get(player).items(Area.BACKPACK).stream().filter(p -> p.stack().is(Items.DIAMOND_ORE)).findFirst().orElseThrow();
			check(ore.section() == 3 && ore.x() == 2 && ore.y() == 1, "the ore sits where it was put: " + ore);
		});
		context.waitTicks(5);
		context.takeScreenshot("grid-moved");

		// the same moves with the real mouse: click to pick up and put down, drag to move,
		// drag onto the hotbar
		mouse(context, Area.POCKETS, 0, 0, 0);
		context.getInput().pressMouse(LEFT);
		context.waitTicks(4);
		carried(world, Items.DIAMOND, "a left click picks the diamonds up");
		mouse(context, Area.POCKETS, 2, 0, 0);
		context.getInput().pressMouse(LEFT);
		context.waitTicks(4);
		at(world, Area.POCKETS, 2, Items.DIAMOND, "a left click puts them down in the third pocket");

		// a click as a hand makes it: the button stays down for a few ticks, long enough for the
		// pick-up to reach the cursor before the release; the release must not throw it away
		mouse(context, Area.POCKETS, 2, 0, 0);
		context.getInput().holdMouse(LEFT);
		context.waitTicks(4);
		context.getInput().releaseMouse(LEFT);
		context.waitTicks(4);
		carried(world, Items.DIAMOND, "a slow click keeps the diamonds on the cursor");
		context.getInput().pressMouse(LEFT);
		context.waitTicks(4);
		at(world, Area.POCKETS, 2, Items.DIAMOND, "a second click puts them back");

		mouse(context, Area.POCKETS, 2, 0, 0);
		context.getInput().holdMouse(LEFT);
		context.waitTicks(4);
		mouse(context, Area.POCKETS, 3, 0, 0);
		context.getInput().releaseMouse(LEFT);
		context.waitTicks(4);
		at(world, Area.POCKETS, 3, Items.DIAMOND, "dragging moves them to the fourth pocket");

		mouse(context, Area.POCKETS, 3, 0, 0);
		context.getInput().holdMouse(LEFT);
		context.waitTicks(4);
		double[] hotbar = context.computeOnClient(mc -> {
			net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?> screen = (net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>) mc.gui.screen();
			net.minecraft.world.inventory.Slot slot = screen.getMenu().slots.stream()
				.filter(s -> s.container instanceof net.minecraft.world.entity.player.Inventory && s.getContainerSlot() == 8).findFirst().orElseThrow();
			double[] gui = GridPanel.slotCentre(slot);
			double scale = mc.getWindow().getGuiScale();
			return new double[] {gui[0] * scale, gui[1] * scale};
		});
		context.getInput().setCursorPos(hotbar[0], hotbar[1]);
		context.waitTicks(2);
		context.getInput().releaseMouse(LEFT);
		context.waitTicks(4);
		world.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			check(player.getInventory().getItem(8).is(Items.DIAMOND), "dragging out of the grid onto the hotbar: " + player.getInventory().getItem(8));
			check(player.containerMenu.getCarried().isEmpty(), "nothing is left on the cursor");
		});

		// and back: from the hotbar slot onto the first pocket
		context.getInput().setCursorPos(hotbar[0], hotbar[1]);
		context.waitTicks(2);
		context.getInput().holdMouse(LEFT);
		context.waitTicks(4);
		mouse(context, Area.POCKETS, 0, 0, 0);
		context.getInput().releaseMouse(LEFT);
		context.waitTicks(4);
		at(world, Area.POCKETS, 0, Items.DIAMOND, "dragging from the hotbar onto a pocket");
		world.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			check(player.getInventory().getItem(8).isEmpty(), "the hotbar slot was emptied");
			check(player.containerMenu.getCarried().isEmpty(), "nothing is left on the cursor after the drag in");
		});

		// ── Chest rig, mask and leg gear ────────────────────────
		world.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			GridService.set(player, GridService.get(player).withRig(new ItemStack(MistinnItems.RIGS.get(4))));
			player.getInventory().setItem(7, new ItemStack(MistinnItems.RIGS.get(2)));
			player.getInventory().setItem(6, new ItemStack(MistinnItems.MASKS.get(4)));
			check(GridService.insert(player, new ItemStack(Items.IRON_INGOT, 3)), "ingots go in");
			GridInventory inv = GridService.get(player);
			check(inv.items(Area.BACKPACK).stream().anyMatch(pl -> pl.stack().is(Items.IRON_INGOT)) || inv.pockets().stream().anyMatch(pl -> pl.stack().is(Items.IRON_INGOT)),
				"the grid takes things into the pockets, then the backpack, before the rig: " + inv.items(Area.BACKPACK));
			check(inv.items(Area.RIG).stream().noneMatch(pl -> pl.stack().is(Items.IRON_INGOT)), "not into the rig while the backpack has room");
		});
		context.waitTicks(4);
		context.takeScreenshot("hunter-rig");
		// wear the tier II rig through the screen: pick it from the hotbar, click the rig socket
		double[] slot7 = slotCentre(context, 7);
		context.getInput().setCursorPos(slot7[0], slot7[1]);
		context.waitTicks(2);
		context.getInput().pressMouse(LEFT);
		context.waitTicks(4);
		carried(world, MistinnItems.RIGS.get(2), "the rig is on the cursor");
		socket(context, GridPanel.Socket.RIG);
		context.getInput().pressMouse(LEFT);
		context.waitTicks(4);
		world.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			check(GridService.get(player).rig().is(MistinnItems.RIGS.get(2)), "the tier II rig is worn");
			check(player.containerMenu.getCarried().is(MistinnItems.RIGS.get(4)), "the old rig, with what it held, is on the cursor");
			check(GridService.get(player).items(Area.RIG).stream().noneMatch(pl -> pl.stack().is(Items.IRON_INGOT)), "its contents went with it");
		});
		context.getInput().setCursorPos(slot7[0], slot7[1]);
		context.waitTicks(2);
		context.getInput().pressMouse(LEFT);
		context.waitTicks(4);

		// right-click the helmet slot for the mask slot, then put the mask on
		double[] head = context.computeOnClient(mc -> {
			net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?> screen = (net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>) mc.gui.screen();
			double[] gui = GridPanel.slotCentre(screen.getMenu().slots.get(5));
			double scale = mc.getWindow().getGuiScale();
			return new double[] {gui[0] * scale, gui[1] * scale};
		});
		context.getInput().setCursorPos(head[0], head[1]);
		context.waitTicks(2);
		context.getInput().pressMouse(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_RIGHT);
		context.waitTicks(2);
		check(context.computeOnClient(mc -> ((HunterScreen) mc.gui.screen()).showsMask()), "right-clicking the helmet slot shows the mask slot");
		double[] slot6 = slotCentre(context, 6);
		context.getInput().setCursorPos(slot6[0], slot6[1]);
		context.waitTicks(2);
		context.getInput().pressMouse(LEFT);
		context.waitTicks(4);
		socket(context, GridPanel.Socket.MASK);
		context.getInput().pressMouse(LEFT);
		context.waitTicks(4);
		context.takeScreenshot("hunter-mask");
		world.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			check(GridService.get(player).mask().is(MistinnItems.MASKS.get(4)), "the mask is worn");
			check(BodyGear.faceArmor(player, false) == 3.0F && BodyGear.faceArmor(player, true) == 3.0F, "a tier IV mask gives the face 3 armour");
			check(player.containerMenu.getCarried().isEmpty(), "nothing left on the cursor");
		});

		// ── The hunter screen with the largest gear: nothing overlaps the hotbar ──
		world.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			GridService.set(player, GridService.get(player).withRig(new ItemStack(MistinnItems.RIGS.get(6))).withBackpack(new ItemStack(MistinnItems.BACKPACKS.get(6))));
		});
		context.waitTicks(4);
		context.takeScreenshot("hunter-largest");
		context.runOnClient(mc -> {
			net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?> screen = (net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>) mc.gui.screen();
			double lowest = 0;
			for (Area area : new Area[] {Area.RIG, Area.BACKPACK}) {
				GridInventory inv = GridPanel.inventory(mc.player);
				for (int section = 0; section < inv.shape(area).sections().size(); section++) {
					int h = inv.shape(area).sections().get(section).height();
					double[] centre = GridPanel.cellCentre(area, section, 0, h - 1);
					check(centre != null, "every " + area + " section is shown");
					lowest = Math.max(lowest, centre[1] + GridPanel.CELL / 2.0);
				}
			}
			for (int i = 36; i < 45; i++) {
				double top = GridPanel.slotCentre(screen.getMenu().slots.get(i))[1] - GridPanel.CELL / 2.0;
				check(top >= lowest, "the hotbar sits below the backpack: slot top " + top + ", grid bottom " + lowest);
			}
		});

		// with all four pockets full: a pocket item into the (emptied) safe box by clicking, and
		// back by dragging; the safe box's salt block goes back afterwards for the death check
		world.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			GridInventory inv = GridService.get(player);
			GridService.set(player, inv.with(Area.POCKETS, java.util.List.of(
				new Placed(0, 0, 0, false, new ItemStack(Items.BREAD, 3)),
				new Placed(1, 0, 0, false, new ItemStack(Items.DANDELION)),
				new Placed(2, 0, 0, false, new ItemStack(Items.COPPER_INGOT, 2)),
				new Placed(3, 0, 0, false, new ItemStack(Items.FEATHER)))).with(Area.SAFE, java.util.List.of()));
		});
		context.waitTicks(4);
		mouse(context, Area.POCKETS, 1, 0, 0);
		context.getInput().holdMouse(LEFT);
		context.waitTicks(4);
		context.getInput().releaseMouse(LEFT);
		context.waitTicks(3);
		carried(world, Items.DANDELION, "a slow click picks up a pocket item");
		mouse(context, Area.SAFE, 0, 1, 1);
		context.getInput().holdMouse(LEFT);
		context.waitTicks(4);
		context.getInput().releaseMouse(LEFT);
		context.waitTicks(3);
		at(world, Area.SAFE, 0, Items.DANDELION, "and a slow click puts it in the safe box");
		mouse(context, Area.SAFE, 0, 1, 1);
		context.getInput().holdMouse(LEFT);
		context.waitTicks(4);
		mouse(context, Area.POCKETS, 1, 0, 0);
		context.getInput().releaseMouse(LEFT);
		context.waitTicks(4);
		at(world, Area.POCKETS, 1, Items.DANDELION, "dragged back from the safe box to the pocket");
		world.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			GridService.set(player, GridService.get(player).with(Area.SAFE, java.util.List.of(new Placed(0, 0, 0, false, new ItemStack(MistinnItems.RUST_GOD_SALT)))));
		});

		// crafting in the hunter screen: a log in with the left button, the planks out the same way
		world.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst().getInventory().setItem(5, new ItemStack(Items.OAK_LOG)));
		context.waitTicks(3);
		double[] logSlot = slotCentre(context, 5);
		context.getInput().setCursorPos(logSlot[0], logSlot[1]);
		context.waitTicks(2);
		context.getInput().pressMouse(LEFT);
		context.waitTicks(3);
		double[] craft = menuSlot(context, 1);
		context.getInput().setCursorPos(craft[0], craft[1]);
		context.waitTicks(2);
		context.getInput().holdMouse(LEFT);
		context.waitTicks(4);
		context.getInput().releaseMouse(LEFT);
		context.waitTicks(3);
		double[] result = menuSlot(context, 0);
		context.getInput().setCursorPos(result[0], result[1]);
		context.waitTicks(2);
		context.getInput().holdMouse(LEFT);
		context.waitTicks(4);
		context.getInput().releaseMouse(LEFT);
		context.waitTicks(3);
		carried(world, Items.OAK_PLANKS, "the crafted planks come out with a left click");
		context.getInput().setCursorPos(logSlot[0], logSlot[1]);
		context.waitTicks(2);
		context.getInput().pressMouse(LEFT);
		context.waitTicks(3);

		// a layout change leaves an item outside its compartment: it is placed again, not lost
		world.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			GridInventory inv = GridService.get(player);
			java.util.List<Placed> pack = new java.util.ArrayList<>(inv.items(Area.BACKPACK));
			pack.add(new Placed(0, 9, 9, false, new ItemStack(Items.LAPIS_LAZULI, 7)));
			GridService.set(player, inv.with(Area.BACKPACK, pack));
		});
		context.waitTicks(25);
		world.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			GridInventory inv = GridService.get(player);
			int lapis = 0;
			for (Area area : Area.values()) {
				for (Placed placed : inv.items(area)) {
					check(GridLogic.fits(inv.shape(area), java.util.List.of(), placed.section(), placed.x(), placed.y(), placed.width(), placed.height(), -1),
						"every item lies inside its compartment: " + placed);
					if (placed.stack().is(Items.LAPIS_LAZULI)) {
						lapis += placed.stack().getCount();
					}
				}
			}
			for (int i = 0; i < 9; i++) {
				if (player.getInventory().getItem(i).is(Items.LAPIS_LAZULI)) {
					lapis += player.getInventory().getItem(i).getCount();
				}
			}
			check(lapis == 7, "all 7 lapis were placed again, found " + lapis);
		});
		context.setScreen(() -> null);

		// the hidden vanilla storage slots never keep anything
		world.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst().getInventory().setItem(20, new ItemStack(Items.EMERALD, 4)));
		context.waitTicks(3);
		world.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			check(player.getInventory().getItem(20).isEmpty(), "a hidden slot was emptied");
			GridInventory inv = GridService.get(player);
			boolean inGrid = java.util.stream.Stream.of(Area.POCKETS, Area.RIG, Area.BACKPACK).flatMap(a -> inv.items(a).stream()).anyMatch(pl -> pl.stack().is(Items.EMERALD));
			boolean onHotbar = java.util.stream.IntStream.range(0, 9).anyMatch(i -> player.getInventory().getItem(i).is(Items.EMERALD));
			check(inGrid || onHotbar, "the emeralds moved somewhere the hunter can reach");
		});

		// death: pockets, belt and backpack fall, the safe box stays
		world.getServer().runOnServer(server -> {
			ServerPlayer hunter = server.getPlayerList().getPlayers().getFirst();
			GridService.set(hunter, GridService.get(hunter).withBelt(new ItemStack(MistinnItems.SKYTOW_CASE)));
		});
		world.getServer().runCommand("kill @a");
		context.waitForScreen(DeathScreen.class);
		world.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			GridInventory inv = GridService.get(player);
			check(inv.pockets().isEmpty() && inv.backpack().isEmpty(), "pockets and backpack were dropped");
			check(inv.rig().isEmpty() && inv.mask().isEmpty(), "the rig and mask were dropped too");
			check(inv.belt().isEmpty(), "the case left the hunter's belt");
			check(inv.safe().size() == 1 && inv.safe().getFirst().stack().is(MistinnItems.RUST_GOD_SALT), "the safe box kept its salt block");
		});
		// something set down where the stone would rise is kept; the stone finds another spot
		BlockPos taken = world.getServer().computeOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			BlockPos at = player.getAttached(MistinnAttachments.DEATH_MARK).pos().pos();
			server.overworld().setBlockAndUpdate(at, net.minecraft.world.level.block.Blocks.CHEST.defaultBlockState());
			((net.minecraft.world.level.block.entity.ChestBlockEntity) server.overworld().getBlockEntity(at)).setItem(0, new net.minecraft.world.item.ItemStack(Items.DIAMOND, 3));
			return at;
		});
		context.waitTicks(36);
		context.takeScreenshot("death-scene-collapse");
		context.waitTicks(74);
		world.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			check(server.overworld().getBlockEntity(taken) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity chest && chest.getItem(0).is(Items.DIAMOND),
				"the chest on the stone's spot was left alone");
			BlockPos moved = player.getAttached(MistinnAttachments.DEATH_MARK).pos().pos();
			check(!moved.equals(taken) && server.overworld().getBlockState(moved).is(MistinnBlocks.GRAVESTONE), "the stone rose beside it and the mark followed: " + moved);
			server.overworld().setBlockAndUpdate(taken, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
		});
		returnToMission(context);
		context.waitTicks(20);
	}
}
