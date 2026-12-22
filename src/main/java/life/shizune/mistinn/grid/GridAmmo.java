package life.shizune.mistinn.grid;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import life.shizune.mistinn.registry.MistinnAttachments;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Arrows, and whatever else a bow or a crossbow looses, carried in the pockets, the rig and the backpack: with none in
 * hand or on the hotbar, a drawn bow finds them there, in that order. The weapon is handed a copy; what it spends of
 * that copy is taken from the grid as soon as the shot is drawn ({@code ProjectileWeaponItem.draw}), the way any other
 * change to it is made, so it is saved and shown to the hunter as it should be; whatever is left over is settled at the
 * end of the tick. Should the stack have moved meanwhile, what was spent is taken from another of the same in the grid.
 */
public final class GridAmmo {
	/** Where a weapon looks, in turn. */
	public static final Area[] ORDER = {Area.POCKETS, Area.RIG, Area.BACKPACK};

	private record Lent(ServerPlayer player, Area area, int index, ItemStack original, ItemStack handed) {
	}

	private static final List<Lent> LENT = life.shizune.mistinn.fix.Fleeting.inWorld();

	private GridAmmo() {
	}

	public static void register() {
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(server -> settle());
	}

	/** What a weapon that shoots what {@code fits} would find in the grid, as a copy; empty if nothing there fits. */
	public static ItemStack find(final Player player, final Predicate<ItemStack> fits) {
		if (!GridRules.usesGrid(player)) {
			return ItemStack.EMPTY;
		}
		GridInventory grid = player.getAttachedOrElse(MistinnAttachments.GRID, GridInventory.EMPTY);
		for (Area area : ORDER) {
			List<Placed> items = grid.items(area);
			for (int i = 0; i < items.size(); i++) {
				ItemStack there = items.get(i).stack();
				if (!there.isEmpty() && fits.test(there)) {
					ItemStack handed = there.copy();
					if (player instanceof ServerPlayer server) {
						LENT.add(new Lent(server, area, i, there, handed));
					}
					return handed;
				}
			}
		}
		return ItemStack.EMPTY;
	}

	/** Takes from the grid what was spent of every copy handed out (also a test hook). */
	public static void settle() {
		settle(null);
	}

	/** Takes from the grid what was spent of the copies handed to this hunter (null: to anyone). */
	public static void settle(final @org.jspecify.annotations.Nullable ServerPlayer only) {
		if (LENT.isEmpty()) {
			return;
		}
		List<Lent> all = new ArrayList<>();
		LENT.removeIf(lent -> {
			if (only == null || lent.player() == only) {
				all.add(lent);
				return true;
			}
			return false;
		});
		for (Lent lent : all) {
			int spent = lent.original().getCount() - lent.handed().getCount();
			if (spent <= 0 || lent.player().isRemoved()) {
				continue;
			}
			take(lent.player(), lent.area(), lent.index(), lent.original(), spent);
		}
	}

	/** Takes this many of what was lent from the grid: from where it was lent, or else from any of the same. */
	private static void take(final ServerPlayer player, final Area lentFrom, final int lentAt, final ItemStack like, final int spent) {
		int owed = spent;
		GridInventory grid = GridService.get(player);
		List<Area> areas = new ArrayList<>();
		areas.add(lentFrom);
		for (Area area : ORDER) {
			if (area != lentFrom) {
				areas.add(area);
			}
		}
		for (Area area : areas) {
			List<Placed> items = new ArrayList<>(grid.items(area));
			boolean changed = false;
			// where it was lent first, then the rest in order
			List<Integer> order = new ArrayList<>();
			if (area == lentFrom && lentAt < items.size()) {
				order.add(lentAt);
			}
			for (int i = 0; i < items.size(); i++) {
				if (!order.contains(i)) {
					order.add(i);
				}
			}
			List<Integer> emptied = new ArrayList<>();
			for (int i : order) {
				if (owed <= 0) {
					break;
				}
				ItemStack there = items.get(i).stack();
				if (!ItemStack.isSameItemSameComponents(there, like)) {
					continue;
				}
				int from = Math.min(owed, there.getCount());
				owed -= from;
				changed = true;
				if (from >= there.getCount()) {
					emptied.add(i);
				} else {
					items.set(i, items.get(i).withStack(there.copyWithCount(there.getCount() - from)));
				}
			}
			if (changed) {
				emptied.sort(java.util.Comparator.reverseOrder());
				for (int i : emptied) {
					items.remove(i);
				}
				grid = grid.with(area, items);
			}
			if (owed <= 0) {
				break;
			}
		}
		GridService.set(player, grid);
	}
}
