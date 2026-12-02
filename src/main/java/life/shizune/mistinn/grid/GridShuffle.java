package life.shizune.mistinn.grid;

import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.registry.MistinnSounds;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import static life.shizune.mistinn.grid.GridService.ORDER;
import static life.shizune.mistinn.grid.GridService.cue;
import static life.shizune.mistinn.grid.GridService.get;
import static life.shizune.mistinn.grid.GridService.set;

/** Grid moves beyond a plain pick and place: swapping, sorting, halving a stack, placing one, and collecting a stack back together. */
public final class GridShuffle {
	private GridShuffle() {
	}

	/**
	 * A number key, or the offhand key, over a grid cell: what lies there trades places with that
	 * hotbar slot (40 for the offhand). Over an empty cell the slot's stack is put down there. What
	 * comes from the hotbar lies where the grid item lay if it fits, else anywhere in the grid.
	 */
	public static void swap(final ServerPlayer player, final Area area, final int section, final int x, final int y, final int hotbar, final boolean rotated) {
		if (hotbar != Inventory.SLOT_OFFHAND && (hotbar < 0 || hotbar >= Inventory.getSelectionSize())) {
			return;
		}
		Inventory inventory = player.getInventory();
		ItemStack held = inventory.getItem(hotbar);
		if (area == Area.SAFE && life.shizune.mistinn.expedition.Relics.atStake(held)) {
			// what is found out there is at stake until it is home
			cue(player, MistinnSounds.GRID_REJECT);
			return;
		}
		GridInventory inv = get(player);
		List<Placed> items = new ArrayList<>(inv.items(area));
		int index = GridLogic.itemAt(items, section, x, y);
		if (index < 0) {
			if (held.isEmpty()) {
				return;
			}
			Placed put = GridLogic.spotFor(inv.shape(area), items, held, rotated, new int[] {section, x, y});
			if (put == null || !sameCorner(put, section, x, y)) {
				cue(player, MistinnSounds.GRID_REJECT);
				return;
			}
			items.add(put);
			set(player, inv.with(area, items));
			inventory.setItem(hotbar, ItemStack.EMPTY);
			player.containerMenu.broadcastChanges();
			cue(player, GridSounds.place(held));
			return;
		}
		Placed lying = items.remove(index);
		GridInventory after = inv.with(area, items);
		if (!held.isEmpty()) {
			Placed put = GridLogic.spotFor(inv.shape(area), items, held, lying.rotated(), new int[] {lying.section(), lying.x(), lying.y()});
			if (put != null) {
				items.add(put);
				after = inv.with(area, items);
			} else {
				// no room in this part of the grid: anywhere else it fits, whole
				after = null;
				for (Area other : ORDER) {
					if (other == area || inv.shape(other).sections().isEmpty() || !GridLogic.canStore(held)) {
						continue;
					}
					Placed elsewhere = GridLogic.freeSpot(inv.shape(other), inv.items(other), held);
					if (elsewhere != null) {
						List<Placed> there = new ArrayList<>(inv.items(other));
						there.add(elsewhere);
						after = inv.with(area, items).with(other, there);
						break;
					}
				}
				if (after == null) {
					cue(player, MistinnSounds.GRID_REJECT);
					return;
				}
			}
		}
		set(player, after);
		inventory.setItem(hotbar, lying.stack().copy());
		player.containerMenu.broadcastChanges();
		cue(player, GridSounds.pickup(lying.stack()));
	}

	/**
	 * 整理 a backpack or a rig: its things laid out afresh, a kind's stacks merged, the largest
	 * first. When they would not all fit again that way nothing moves and the hunter hears so.
	 */
	public static void sort(final ServerPlayer player, final Area area) {
		if (area != Area.BACKPACK && area != Area.RIG) {
			return;
		}
		GridInventory inv = get(player);
		List<Placed> items = inv.items(area);
		if (items.isEmpty()) {
			return;
		}
		List<Placed> sorted = GridLogic.sorted(inv.shape(area), items);
		if (sorted == null) {
			cue(player, MistinnSounds.GRID_REJECT);
			return;
		}
		set(player, inv.with(area, sorted));
		player.containerMenu.broadcastChanges();
		cue(player, MistinnSounds.GRID_ROTATE);
	}

	/** Right-click on a grid item with nothing carried: half of it (the larger half) onto the cursor. */
	public static void half(final ServerPlayer player, final Area area, final int index) {
		AbstractContainerMenu menu = player.containerMenu;
		if (!menu.getCarried().isEmpty()) {
			return;
		}
		GridInventory inv = get(player);
		List<Placed> items = new ArrayList<>(inv.items(area));
		if (index < 0 || index >= items.size()) {
			return;
		}
		Placed lying = items.get(index);
		int count = lying.stack().getCount();
		int taken = (count + 1) / 2;
		if (taken >= count) {
			items.remove(index);
		} else {
			items.set(index, lying.withStack(lying.stack().copyWithCount(count - taken)));
		}
		set(player, inv.with(area, items));
		menu.setCarried(lying.stack().copyWithCount(taken));
		menu.broadcastChanges();
		cue(player, GridSounds.pickup(lying.stack()));
	}

	/** Right-click on a grid cell while carrying: one of the carried stack is put down there. */
	public static void placeOne(final ServerPlayer player, final Area area, final int section, final int x, final int y, final boolean rotated) {
		AbstractContainerMenu menu = player.containerMenu;
		ItemStack carried = menu.getCarried();
		if (carried.isEmpty()) {
			return;
		}
		if (!GridLogic.canStore(carried)) {
			cue(player, MistinnSounds.GRID_REJECT);
			return;
		}
		if (area == Area.SAFE && life.shizune.mistinn.expedition.Relics.atStake(carried)) {
			// what is found out there is at stake until it is home
			cue(player, MistinnSounds.GRID_REJECT);
			return;
		}
		GridInventory inv = get(player);
		List<Placed> items = new ArrayList<>(inv.items(area));
		int target = GridLogic.itemAt(items, section, x, y);
		ItemStack kind = carried.copyWithCount(1);
		if (target >= 0) {
			ItemStack there = items.get(target).stack();
			if (!ItemStack.isSameItemSameComponents(there, carried) || there.getCount() >= there.getMaxStackSize()) {
				cue(player, MistinnSounds.GRID_REJECT);
				return;
			}
			items.set(target, items.get(target).withStack(there.copyWithCount(there.getCount() + 1)));
		} else {
			int[] size = ItemSizes.of(carried);
			int w = rotated ? size[1] : size[0];
			int h = rotated ? size[0] : size[1];
			if (!GridLogic.fits(inv.shape(area), items, section, x, y, w, h, -1)) {
				cue(player, MistinnSounds.GRID_REJECT);
				return;
			}
			items.add(new Placed(section, x, y, rotated, kind.copy()));
		}
		carried.shrink(1);
		set(player, inv.with(area, items));
		menu.setCarried(carried);
		menu.broadcastChanges();
		cue(player, GridSounds.place(kind));
	}

	/**
	 * A double click while carrying: the carried stack gathers what matches it from the pockets, the
	 * backpack, the rig and the hotbar, up to a full stack. The safe box keeps what it holds.
	 */
	public static void collect(final ServerPlayer player) {
		AbstractContainerMenu menu = player.containerMenu;
		ItemStack carried = menu.getCarried();
		if (carried.isEmpty() || carried.getCount() >= carried.getMaxStackSize()) {
			return;
		}
		int before = carried.getCount();
		GridInventory inv = get(player);
		for (Area area : ORDER) {
			List<Placed> items = new ArrayList<>(inv.items(area));
			boolean changed = false;
			for (int i = items.size() - 1; i >= 0 && carried.getCount() < carried.getMaxStackSize(); i--) {
				ItemStack there = items.get(i).stack();
				if (!ItemStack.isSameItemSameComponents(there, carried)) {
					continue;
				}
				int move = Math.min(there.getCount(), carried.getMaxStackSize() - carried.getCount());
				carried.grow(move);
				if (move >= there.getCount()) {
					items.remove(i);
				} else {
					items.set(i, items.get(i).withStack(there.copyWithCount(there.getCount() - move)));
				}
				changed = true;
			}
			if (changed) {
				inv = inv.with(area, items);
			}
		}
		Inventory inventory = player.getInventory();
		for (int i = 0; i < Inventory.getSelectionSize() && carried.getCount() < carried.getMaxStackSize(); i++) {
			ItemStack there = inventory.getItem(i);
			if (ItemStack.isSameItemSameComponents(there, carried)) {
				int move = Math.min(there.getCount(), carried.getMaxStackSize() - carried.getCount());
				carried.grow(move);
				there.shrink(move);
			}
		}
		if (carried.getCount() == before) {
			return;
		}
		set(player, inv);
		menu.setCarried(carried);
		menu.broadcastChanges();
		cue(player, GridSounds.pickup(carried));
	}

	static boolean sameCorner(final Placed placed, final Placed other) {
		return sameCorner(placed, other.section(), other.x(), other.y());
	}

	static boolean sameCorner(final Placed placed, final int section, final int x, final int y) {
		return placed.section() == section && placed.x() == x && placed.y() == y;
	}
}
