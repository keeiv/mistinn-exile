package life.shizune.mistinn.test;

import java.util.List;
import life.shizune.mistinn.grid.Area;
import life.shizune.mistinn.grid.Carried;
import life.shizune.mistinn.grid.GridInventory;
import life.shizune.mistinn.grid.GridService;
import life.shizune.mistinn.registry.MistinnItems;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ServerboundPickItemFromBlockPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.inventory.ShulkerBoxSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.phys.Vec3;

/** Where vanilla reaches into the storage a hunter no longer has, the packs answer. */
public final class MistinnPacksInScreensTest {
	/** With a full hotbar, one shift-click on what is crafted sends all of it into the packs, and nothing is lost or made. */
	@GameTest
	public void craftedThingsGoIntoThePacks(final GameTestHelper helper) {
		ServerPlayer hunter = full(helper);
		CraftingMenu menu = new CraftingMenu(1, hunter.getInventory(), ContainerLevelAccess.create(helper.getLevel(), helper.absolutePos(BlockPos.ZERO)));
		menu.getSlot(1).set(new ItemStack(Items.OAK_LOG, 3));
		helper.assertTrue(menu.getSlot(0).getItem().is(Items.OAK_PLANKS), "three logs make planks");
		menu.clicked(0, 0, ContainerInput.QUICK_MOVE, hunter);
		helper.assertTrue(Carried.count(hunter, Items.OAK_PLANKS) == 12, "all twelve are carried: " + Carried.count(hunter, Items.OAK_PLANKS));
		helper.assertTrue(menu.getSlot(1).getItem().isEmpty(), "and the logs are used up");
		helper.succeed();
	}

	/** With no room anywhere, what is crafted stays where it is. */
	@GameTest
	public void withNoRoomNothingMoves(final GameTestHelper helper) {
		ServerPlayer hunter = full(helper);
		while (GridService.insert(hunter, new ItemStack(Items.STONE_SWORD))) {
			helper.assertTrue(Carried.count(hunter, Items.STONE_SWORD) < 200, "the packs have an end");
		}
		while (GridService.insert(hunter, new ItemStack(Items.TOTEM_OF_UNDYING))) {
			helper.assertTrue(Carried.count(hunter, Items.TOTEM_OF_UNDYING) < 200, "the packs have an end");
		}
		CraftingMenu menu = new CraftingMenu(1, hunter.getInventory(), ContainerLevelAccess.create(helper.getLevel(), helper.absolutePos(BlockPos.ZERO)));
		menu.getSlot(1).set(new ItemStack(Items.OAK_LOG));
		menu.clicked(0, 0, ContainerInput.QUICK_MOVE, hunter);
		helper.assertTrue(menu.getSlot(1).getItem().is(Items.OAK_LOG) && Carried.count(hunter, Items.OAK_PLANKS) == 0, "the log is not spent");
		helper.succeed();
	}

	/** With room for part of a pile only, the rest falls at the hunter's feet, or goes on lying where it was. */
	@GameTest
	public void theRestOfAPileIsNotLost(final GameTestHelper helper) {
		ServerPlayer hunter = full(helper);
		while (GridService.insert(hunter, new ItemStack(Items.FLINT, 64))) {
			helper.assertTrue(Carried.count(hunter, Items.FLINT) < 64 * 200, "the packs have an end");
		}
		hunter.getInventory().setItem(0, new ItemStack(Items.CLAY_BALL, 60));
		hunter.handleExtraItemsCreatedOnUse(new ItemStack(Items.CLAY_BALL, 10));
		helper.assertTrue(Carried.count(hunter, Items.CLAY_BALL) == 64, "what fits is taken: " + Carried.count(hunter, Items.CLAY_BALL));
		List<ItemEntity> dropped = helper.getLevel().getEntitiesOfClass(ItemEntity.class, hunter.getBoundingBox().inflate(4.0), e -> e.getItem().is(Items.CLAY_BALL));
		helper.assertTrue(dropped.size() == 1 && dropped.getFirst().getItem().getCount() == 6, "the other six are dropped: " + dropped);
		hunter.getInventory().setItem(0, new ItemStack(Items.CLAY_BALL, 62));
		dropped.getFirst().setNoPickUpDelay();
		dropped.getFirst().playerTouch(hunter);
		helper.assertTrue(Carried.count(hunter, Items.CLAY_BALL) == 64 && dropped.getFirst().getItem().getCount() == 4, "picked up again, the part that fits comes along");
		// the ground every hunter here is put on is kept with the world, and the next run would count it
		dropped.getFirst().discard();
		helper.succeed();
	}

	/** A trade picked from the list is paid from the packs, and another picked after it takes the first one's place. */
	@GameTest
	public void tradesArePaidFromThePacks(final GameTestHelper helper) {
		ServerPlayer hunter = full(helper);
		GridService.insert(hunter, new ItemStack(Items.EMERALD, 20));
		GridService.insert(hunter, new ItemStack(Items.WHEAT, 30));
		Villager villager = helper.spawn(EntityTypes.VILLAGER, 1, 1, 1);
		MerchantOffers offers = new MerchantOffers();
		offers.add(new MerchantOffer(new ItemCost(Items.EMERALD, 5), new ItemStack(Items.BREAD), 9, 1, 1.0F));
		offers.add(new MerchantOffer(new ItemCost(Items.WHEAT, 20), new ItemStack(Items.EMERALD), 9, 1, 1.0F));
		villager.setOffers(offers);
		villager.setTradingPlayer(hunter);
		MerchantMenu menu = new MerchantMenu(1, hunter.getInventory(), villager);
		menu.setSelectionHint(0);
		menu.tryMoveItems(0);
		helper.assertTrue(menu.getSlot(0).getItem().is(Items.EMERALD) && menu.getSlot(0).getItem().getCount() == 20, "the emeralds are on the table");
		helper.assertTrue(Carried.count(hunter, Items.EMERALD) == 0, "and out of the packs");
		menu.setSelectionHint(1);
		menu.tryMoveItems(1);
		helper.assertTrue(menu.getSlot(0).getItem().is(Items.WHEAT) && Carried.count(hunter, Items.EMERALD) == 20, "then the wheat, and the emeralds are back");
		menu.clicked(2, 0, ContainerInput.QUICK_MOVE, hunter);
		helper.assertTrue(Carried.count(hunter, Items.EMERALD) == 21, "what is bought goes into the packs: " + Carried.count(hunter, Items.EMERALD));
		villager.setTradingPlayer(null);
		helper.succeed();
	}

	/** Picking a block brings it out of the packs, and what was in hand goes in. */
	@GameTest
	public void aPickedBlockComesOut(final GameTestHelper helper) {
		ServerPlayer hunter = full(helper);
		GridService.insert(hunter, new ItemStack(Items.COBBLESTONE, 32));
		helper.setBlock(new BlockPos(1, 1, 1), Blocks.COBBLESTONE);
		BlockPos at = helper.absolutePos(new BlockPos(1, 1, 1));
		hunter.snapTo(at.getX() + 0.5, at.getY() + 1.0, at.getZ() + 0.5);
		hunter.connection.handlePickItemFromBlock(new ServerboundPickItemFromBlockPacket(at, false));
		helper.assertTrue(hunter.getMainHandItem().is(Items.COBBLESTONE) && hunter.getMainHandItem().getCount() == 32, "the cobblestone is in hand");
		helper.assertTrue(Carried.count(hunter, Items.STICK) == 9 && Carried.count(hunter, Items.COBBLESTONE) == 32, "and nothing is lost");
		helper.succeed();
	}

	/** A pack with something in it goes into no shulker box, by hand or by hopper, and no bundle; an empty one still does. */
	@GameTest
	public void fullPacksGoIntoNoBox(final GameTestHelper helper) {
		ItemStack empty = new ItemStack(MistinnItems.BACKPACKS.get(1));
		ServerPlayer hunter = full(helper);
		GridService.insert(hunter, new ItemStack(Items.WHEAT), Area.BACKPACK);
		ItemStack packed = GridService.get(hunter).backpack();
		helper.setBlock(new BlockPos(1, 1, 1), Blocks.SHULKER_BOX);
		ShulkerBoxBlockEntity box = helper.getBlockEntity(new BlockPos(1, 1, 1), ShulkerBoxBlockEntity.class);
		ShulkerBoxSlot slot = new ShulkerBoxSlot(box, 0, 0, 0);
		helper.assertTrue(slot.mayPlace(empty) && box.canPlaceItemThroughFace(0, empty, Direction.UP) && BundleContents.canItemBeInBundle(empty), "an empty pack goes in");
		helper.assertFalse(slot.mayPlace(packed), "a full one does not, by hand");
		helper.assertFalse(box.canPlaceItemThroughFace(0, packed, Direction.UP), "nor by hopper");
		helper.assertFalse(BundleContents.canItemBeInBundle(packed), "nor into a bundle");
		helper.succeed();
	}

	/** A hunter with empty packs and a stick, of a kind of its own, in every place on the hotbar. */
	private static ServerPlayer full(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		// on the test's own ground, which is awake: what they drop can be found
		hunter.snapTo(helper.absoluteVec(new Vec3(1.5, 2.0, 1.5)));
		GridService.set(hunter, GridInventory.EMPTY.withBackpack(new ItemStack(MistinnItems.BACKPACKS.get(3))));
		for (int i = 0; i < Inventory.getSelectionSize(); i++) {
			ItemStack stick = new ItemStack(Items.STICK);
			stick.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("stick " + i));
			hunter.getInventory().setItem(i, stick);
		}
		helper.assertTrue(GridService.get(hunter).items(Area.BACKPACK).isEmpty(), "the packs are empty");
		return hunter;
	}
}
