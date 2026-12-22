package life.shizune.mistinn.test;

import life.shizune.mistinn.food.RustAnchorFood;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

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
}
