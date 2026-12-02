package life.shizune.mistinn.grid;

import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.registry.MistinnAttachments;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.StackedItemContents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * The recipe book reckons with what is carried in the pockets, the rig and the backpack: it counts them among what a
 * hunter has (so a recipe shows as craftable), and when a recipe is placed it takes from them whatever the hotbar
 * cannot give, in the order {@link GridAmmo#ORDER}. What the crafting grid hands back already goes into the grid
 * ({@code InventoryMixin}).
 */
public final class GridCrafting {
	private GridCrafting() {
	}

	/** Counts what the grid holds among what this hunter has to craft with. */
	public static void account(final Player player, final StackedItemContents contents) {
		if (!GridRules.usesGrid(player)) {
			return;
		}
		GridInventory grid = player.getAttachedOrElse(MistinnAttachments.GRID, GridInventory.EMPTY);
		for (Area area : GridAmmo.ORDER) {
			for (Placed placed : grid.items(area)) {
				contents.accountSimpleStack(placed.stack());
			}
		}
	}

	/**
	 * Takes up to {@code count} of {@code item} from one stack in the grid, one that could join {@code joining} (the
	 * crafting slot it goes into); empty if the grid has none that fits, as vanilla finds no slot.
	 */
	public static ItemStack take(final ServerPlayer player, final Holder<Item> item, final ItemStack joining, final int count) {
		if (!GridRules.usesGrid(player) || count <= 0) {
			return ItemStack.EMPTY;
		}
		GridInventory grid = GridService.get(player);
		for (Area area : GridAmmo.ORDER) {
			List<Placed> items = new ArrayList<>(grid.items(area));
			for (int i = 0; i < items.size(); i++) {
				ItemStack there = items.get(i).stack();
				if (there.isEmpty() || !there.is(item) || !Inventory.isUsableForCrafting(there)
					|| !joining.isEmpty() && !ItemStack.isSameItemSameComponents(joining, there)) {
					continue;
				}
				int taken = Math.min(count, there.getCount());
				if (taken >= there.getCount()) {
					items.remove(i);
				} else {
					items.set(i, items.get(i).withStack(there.copyWithCount(there.getCount() - taken)));
				}
				GridService.set(player, grid.with(area, items));
				return there.copyWithCount(taken);
			}
		}
		return ItemStack.EMPTY;
	}
}
