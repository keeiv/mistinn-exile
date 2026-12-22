package life.shizune.mistinn.grid;

import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.registry.MistinnSounds;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ShulkerBoxMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * 歸位: with a chest open, everything in the backpack that the chest already holds some of goes in with it. Pockets, rig,
 * safe box and hotbar are left as they are: what a hunter keeps at hand stays at hand.
 */
public final class GridStow {
	private GridStow() {
	}

	/** Whether this is a screen of plain storage, with things to put away into. */
	public static boolean storage(final AbstractContainerMenu menu) {
		return menu instanceof ChestMenu || menu instanceof ShulkerBoxMenu;
	}

	/** Puts away what the open chest holds the like of; what does not fit stays where it lay in the backpack. */
	public static void stow(final ServerPlayer player) {
		AbstractContainerMenu menu = player.containerMenu;
		if (!storage(menu) || !menu.getCarried().isEmpty()) {
			return;
		}
		List<Slot> slots = menu.slots.stream().filter(slot -> slot.container != player.getInventory()).toList();
		GridInventory inv = GridService.get(player);
		List<Placed> kept = new ArrayList<>();
		boolean moved = false;
		for (Placed lying : inv.items(Area.BACKPACK)) {
			ItemStack stack = lying.stack().copy();
			if (slots.stream().anyMatch(slot -> ItemStack.isSameItemSameComponents(slot.getItem(), lying.stack()))) {
				stack = put(slots, put(slots, stack, true), false);
			}
			moved |= stack.getCount() != lying.stack().getCount();
			if (!stack.isEmpty()) {
				kept.add(stack.getCount() == lying.stack().getCount() ? lying : lying.withStack(stack));
			}
		}
		if (!moved) {
			GridService.cue(player, MistinnSounds.GRID_REJECT);
			return;
		}
		GridService.set(player, inv.with(Area.BACKPACK, kept));
		menu.broadcastChanges();
		GridService.cue(player, MistinnSounds.GRID_ROTATE);
	}

	/** Fills the stacks already begun, or the empty places; returns what is left over. */
	private static ItemStack put(final List<Slot> slots, final ItemStack stack, final boolean begun) {
		ItemStack left = stack;
		for (Slot slot : slots) {
			if (left.isEmpty()) {
				break;
			}
			if (slot.hasItem() == begun) {
				left = slot.safeInsert(left);
			}
		}
		return left;
	}
}
