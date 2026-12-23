package life.shizune.mistinn.test;

import java.util.List;
import life.shizune.mistinn.grid.Area;
import life.shizune.mistinn.grid.Carried;
import life.shizune.mistinn.grid.GridInventory;
import life.shizune.mistinn.grid.GridService;
import life.shizune.mistinn.grid.Placed;
import life.shizune.mistinn.registry.MistinnItems;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;

/** The clear command empties the pockets, the rig and the backpack with the rest, and counts what is in them. */
public final class MistinnClearPacksTest {
	@GameTest(maxTicks = 20)
	public void clearReachesThePacks(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		GridService.set(hunter, GridInventory.EMPTY.withBackpack(new ItemStack(MistinnItems.BACKPACKS.getFirst())));
		hunter.getInventory().setItem(0, new ItemStack(Items.DIAMOND, 3));
		GridService.insert(hunter, new ItemStack(Items.DIAMOND, 5));
		GridService.insert(hunter, new ItemStack(Items.STICK, 7));
		helper.assertTrue(Carried.count(hunter, Items.DIAMOND) == 8, "eight diamonds about them");
		helper.assertTrue(clear(hunter, true, 0) == 8, "all eight are counted");
		helper.assertTrue(clear(hunter, false, 4) == 4 && Carried.count(hunter, Items.DIAMOND) == 4, "four go, and four stay: " + Carried.count(hunter, Items.DIAMOND));
		helper.assertTrue(clear(hunter, false, -1) == 4 && Carried.count(hunter, Items.DIAMOND) == 0, "then the rest");
		helper.assertTrue(Carried.count(hunter, Items.STICK) == 7, "and nothing else has gone");
		GridService.set(hunter, GridService.get(hunter).with(Area.SAFE, List.of(new Placed(0, 0, 0, false, new ItemStack(Items.APPLE)))));
		hunter.getInventory().clearOrCountMatchingItems(stack -> true, false, -1, hunter.inventoryMenu.getCraftSlots());
		GridInventory left = GridService.get(hunter);
		helper.assertTrue(left.backpack().isEmpty() && left.pockets().isEmpty() && !left.safe().isEmpty(), "with no kind named all goes, but for the safe box");
		helper.succeed();
	}

	private static int clear(final ServerPlayer hunter, final boolean countingOnly, final int most) {
		return hunter.getInventory().clearOrCountMatchingItems(stack -> stack.is(Items.DIAMOND), countingOnly, most, hunter.inventoryMenu.getCraftSlots());
	}
}
