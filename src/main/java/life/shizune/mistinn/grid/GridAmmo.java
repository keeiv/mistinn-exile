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
 * that copy is taken from the grid at the end of the tick, the way any other change to it is made, so it is saved and
 * shown to the hunter as it should be.
 */
public final class GridAmmo {
	/** Where a weapon looks, in turn. */
	public static final Area[] ORDER = {Area.POCKETS, Area.RIG, Area.BACKPACK};

	private record Lent(ServerPlayer player, Area area, int index, ItemStack original, ItemStack handed) {
	}

	private static final List<Lent> LENT = new ArrayList<>();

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

	/** Takes from the grid what was spent of the copies handed out this tick (also a test hook). */
	public static void settle() {
		if (LENT.isEmpty()) {
			return;
		}
		List<Lent> all = List.copyOf(LENT);
		LENT.clear();
		for (Lent lent : all) {
			int spent = lent.original().getCount() - lent.handed().getCount();
			if (spent <= 0 || lent.player().isRemoved()) {
				continue;
			}
			GridInventory grid = GridService.get(lent.player());
			List<Placed> items = new ArrayList<>(grid.items(lent.area()));
			if (lent.index() >= items.size()) {
				continue;
			}
			ItemStack there = items.get(lent.index()).stack();
			// the grid may have moved since: only the same stack, still there, gives up what was spent of it
			if (!ItemStack.isSameItemSameComponents(there, lent.original())) {
				continue;
			}
			int left = there.getCount() - spent;
			if (left <= 0) {
				items.remove(lent.index());
			} else {
				items.set(lent.index(), items.get(lent.index()).withStack(there.copyWithCount(left)));
			}
			GridService.set(lent.player(), grid.with(lent.area(), items));
		}
	}
}
