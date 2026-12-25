package life.shizune.mistinn.grid;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * What a hunter carries, in the vanilla inventory and in the grid (pockets, rig, backpack): how
 * much of something they have, taking some of it, and giving them something.
 */
public final class Carried {
	private Carried() {
	}

	/** How many of an item a hunter has about them. */
	public static int count(final net.minecraft.world.entity.player.Player player, final Item item) {
		int count = player.getInventory().countItem(item);
		GridInventory grid = player.getAttachedOrElse(life.shizune.mistinn.registry.MistinnAttachments.GRID, GridInventory.EMPTY);
		for (Area area : GridService.ORDER) {
			for (Placed placed : grid.items(area)) {
				if (placed.stack().is(item)) {
					count += placed.stack().getCount();
				}
			}
		}
		return count;
	}

	/** Takes up to {@code amount} of an item, from the inventory first and then the grid; how many were taken. */
	public static int take(final ServerPlayer player, final Item item, final int amount) {
		int left = amount;
		Inventory inventory = player.getInventory();
		for (int slot = 0; slot < inventory.getContainerSize() && left > 0; slot++) {
			ItemStack stack = inventory.getItem(slot);
			if (stack.is(item)) {
				int taken = Math.min(left, stack.getCount());
				stack.shrink(taken);
				left -= taken;
			}
		}
		left -= takeStowed(player, stack -> stack.is(item), left);
		return amount - left;
	}

	/** Takes up to {@code amount} of what matches out of the pockets, the rig and the backpack; how many were taken. */
	private static int takeStowed(final ServerPlayer player, final Predicate<ItemStack> matches, final int amount) {
		int left = amount;
		GridInventory grid = GridService.get(player);
		for (Area area : GridService.ORDER) {
			if (left <= 0) {
				break;
			}
			List<Placed> items = new ArrayList<>(grid.items(area));
			boolean changed = false;
			for (int i = items.size() - 1; i >= 0 && left > 0; i--) {
				ItemStack there = items.get(i).stack();
				if (matches.test(there)) {
					int taken = Math.min(left, there.getCount());
					left -= taken;
					changed = true;
					if (taken >= there.getCount()) {
						items.remove(i);
					} else {
						items.set(i, items.get(i).withStack(there.copyWithCount(there.getCount() - taken)));
					}
				}
			}
			if (changed) {
				grid = grid.with(area, items);
			}
		}
		GridService.set(player, grid);
		return amount - left;
	}

	/** Takes out of the packs what will still go on top of {@code there}; with nothing there yet, the first thing that matches. */
	public static ItemStack takeLike(final ServerPlayer player, final ItemStack there, final Predicate<ItemStack> matches) {
		ItemStack like = there;
		GridInventory grid = GridService.get(player);
		for (int i = 0; like.isEmpty() && i < GridService.ORDER.length; i++) {
			like = grid.items(GridService.ORDER[i]).stream().map(Placed::stack).filter(matches).findFirst().orElse(ItemStack.EMPTY);
		}
		if (like.isEmpty()) {
			return ItemStack.EMPTY;
		}
		ItemStack kind = like.copy();
		int room = kind.getMaxStackSize() - there.getCount();
		return room <= 0 ? ItemStack.EMPTY : kind.copyWithCount(takeStowed(player, stack -> ItemStack.isSameItemSameComponents(stack, kind), room));
	}

	/** Brings a stack like {@code wanted} out of the packs onto the hotbar; what lay in its way goes into them, or nothing moves. */
	public static void bringOut(final ServerPlayer player, final ItemStack wanted) {
		GridInventory before = GridService.get(player);
		Inventory inventory = player.getInventory();
		int slot = inventory.getSuitableHotbarSlot();
		ItemStack out = takeLike(player, ItemStack.EMPTY, stack -> ItemStack.isSameItemSameComponents(stack, wanted));
		if (out.isEmpty()) {
			return;
		}
		ItemStack inTheWay = inventory.getItem(slot).copy();
		if (!inTheWay.isEmpty()) {
			GridService.insert(player, inTheWay);
		}
		if (inTheWay.isEmpty()) {
			inventory.setItem(slot, out);
		} else {
			GridService.set(player, before);
		}
	}

	/**
	 * What the clear command does to the packs, after it has been through the vanilla inventory: what is stowed goes first,
	 * then what is worn, a pack with all that is in it. The safe box is left alone, as an ender chest is.
	 */
	public static int clear(final ServerPlayer player, final Predicate<ItemStack> matches, final boolean countingOnly, final int amount) {
		GridInventory grid = GridService.get(player);
		if (countingOnly) {
			int count = 0;
			for (Area area : GridService.ORDER) {
				for (Placed placed : grid.items(area)) {
					count += matches.test(placed.stack()) ? placed.stack().getCount() : 0;
				}
			}
			for (ItemStack worn : new ItemStack[] {grid.backpack(), grid.rig(), grid.mask(), grid.mouth(), grid.belt(), grid.scabbard()}) {
				count += !worn.isEmpty() && matches.test(worn) ? worn.getCount() : 0;
			}
			return count;
		}
		int most = amount < 0 ? Integer.MAX_VALUE : amount;
		int gone = takeStowed(player, matches, most);
		grid = GridService.get(player);
		boolean[] off = new boolean[6];
		ItemStack[] worn = {grid.backpack(), grid.rig(), grid.mask(), grid.mouth(), grid.belt(), grid.scabbard()};
		for (int i = 0; i < worn.length; i++) {
			if (gone < most && !worn[i].isEmpty() && matches.test(worn[i])) {
				gone += worn[i].getCount();
				off[i] = true;
			}
		}
		grid = off[0] ? grid.withBackpack(ItemStack.EMPTY) : grid;
		grid = off[1] ? grid.withRig(ItemStack.EMPTY) : grid;
		grid = off[2] ? grid.withMask(ItemStack.EMPTY) : grid;
		grid = off[3] ? grid.withMouth(ItemStack.EMPTY) : grid;
		grid = off[4] ? grid.withBelt(ItemStack.EMPTY) : grid;
		grid = off[5] ? grid.withScabbard(ItemStack.EMPTY) : grid;
		GridService.set(player, grid);
		return gone;
	}

	/** Gives a hunter something: into the inventory, then the grid, and what still will not fit is dropped at their feet. */
	public static void give(final ServerPlayer player, final ItemStack stack) {
		ItemStack giving = stack.copy();
		if (!player.getInventory().add(giving) && !giving.isEmpty()) {
			GridService.insert(player, giving);
		}
		if (!giving.isEmpty()) {
			player.spawnAtLocation(player.level(), giving);
		}
	}
}
