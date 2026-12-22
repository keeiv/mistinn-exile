package life.shizune.mistinn.test;

import life.shizune.mistinn.food.RustAnchorFood;
import life.shizune.mistinn.grid.GridInventory;
import life.shizune.mistinn.grid.GridService;
import life.shizune.mistinn.grid.QuickUse;
import life.shizune.mistinn.hardship.Hardship;
import life.shizune.mistinn.story.WorldMode;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;

/** In a Rust Anchor world what is planted, brewed or fed to beasts keeps in the hand; what is only eaten goes damp. */
public final class MistinnSeedStockTest {
	@GameTest
	public void whatIsPlantedKeeps(final GameTestHelper helper) {
		for (Item kept : new Item[] {Items.CARROT, Items.POTATO, Items.SPIDER_EYE, Items.GOLDEN_APPLE, Items.SWEET_BERRIES}) {
			helper.assertTrue(RustAnchorFood.ordinary(new ItemStack(kept)) && !RustAnchorFood.spoils(new ItemStack(kept)), kept + " keeps, though it is still not the station's");
		}
		for (Item damp : new Item[] {Items.BREAD, Items.APPLE, Items.COOKED_BEEF, Items.MUSHROOM_STEW, Items.BAKED_POTATO}) {
			helper.assertTrue(RustAnchorFood.spoils(new ItemStack(damp)), damp + " goes damp");
		}
		helper.succeed();
	}

	/** On the tillers' own way what their fields grow is eaten from the pouch as from the hand; a Rust Anchor hunter's bread is not. */
	@GameTest(maxTicks = 20)
	public void theTillersBread(final GameTestHelper helper) {
		ServerPlayer player = MockHunter.in(helper, GameType.SURVIVAL);
		player.getFoodData().setFoodLevel(10);
		GridService.set(player, GridInventory.EMPTY);
		GridService.insert(player, new ItemStack(Items.BREAD));
		ServerLevel overworld = helper.getLevel().getServer().overworld();
		WorldMode mode = overworld.getAttached(WorldMode.ATTACHMENT);
		Hardship hardship = overworld.getAttached(Hardship.WORLD);
		boolean tiller;
		boolean hunter;
		try {
			overworld.setAttached(Hardship.WORLD, Hardship.RUST_ANCHOR);
			overworld.setAttached(WorldMode.ATTACHMENT, WorldMode.PATH);
			tiller = eats(player);
			overworld.setAttached(WorldMode.ATTACHMENT, WorldMode.FREE);
			hunter = eats(player);
		} finally {
			overworld.setAttached(WorldMode.ATTACHMENT, mode);
			overworld.setAttached(Hardship.WORLD, hardship);
		}
		player.level().getServer().getPlayerList().remove(player);
		helper.assertTrue(tiller, "a tiller eats their bread from the pouch");
		helper.assertFalse(hunter, "at Rust Anchor a hunter's has gone damp");
		helper.succeed();
	}

	private static boolean eats(final ServerPlayer player) {
		QuickUse.request(player, QuickUse.spots(player).getFirst());
		boolean eating = QuickUse.eating(player);
		QuickUse.stopEating(player);
		return eating;
	}
}
