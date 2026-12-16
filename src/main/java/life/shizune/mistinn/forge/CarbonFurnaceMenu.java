package life.shizune.mistinn.forge;

import life.shizune.mistinn.grid.GridService;
import life.shizune.mistinn.registry.HuntBlocks;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** The carbon furnace's window: three inputs in a row, the fuel under the middle one, the output to the right, the hotbar below. */
public final class CarbonFurnaceMenu extends AbstractContainerMenu {
	/** Where each place sits in the window, in pixels: the base, catalyst and additive, the fuel, the output. */
	public static final int[][] AT = {{30, 20}, {52, 20}, {74, 20}, {52, 56}, {130, 38}};
	public static final int HOTBAR_Y = 106;
	private final Container forge;
	private final ContainerData data;

	/** On the hunter's side. */
	public CarbonFurnaceMenu(final int id, final Inventory inventory) {
		this(id, inventory, new SimpleContainer(CarbonFurnaceBlockEntity.SLOTS), new SimpleContainerData(CarbonFurnaceBlockEntity.DATA));
	}

	public CarbonFurnaceMenu(final int id, final Inventory inventory, final Container forge, final ContainerData data) {
		super(HuntBlocks.CARBON_FURNACE_MENU, id);
		checkContainerSize(forge, CarbonFurnaceBlockEntity.SLOTS);
		this.forge = forge;
		this.data = data;
		for (int i = 0; i < CarbonFurnaceBlockEntity.SLOTS; i++) {
			final int index = i;
			this.addSlot(new Slot(forge, i, AT[i][0], AT[i][1]) {
				@Override
				public boolean mayPlace(final ItemStack stack) {
					return index != CarbonFurnaceBlockEntity.OUTPUT && (index != CarbonFurnaceBlockEntity.FUEL || stack.has(DataComponents.COOKING_FUEL));
				}
			});
		}
		for (int i = 0; i < Inventory.getSelectionSize(); i++) {
			this.addSlot(new Slot(inventory, i, 8 + i * 18, HOTBAR_Y));
		}
		this.addDataSlots(data);
	}

	/** How far the fire has burnt down, 0 to 1 (1 just lit). */
	public float fire() {
		int total = this.data.get(1);
		return total <= 0 ? 0.0F : this.data.get(0) / (float) total;
	}

	/** How far the batch has come, 0 to 1. */
	public float batch() {
		int total = this.data.get(3);
		return total <= 0 ? 0.0F : Math.min(1.0F, this.data.get(2) / (float) total);
	}

	/** Seconds left on the batch, for the tooltip. */
	public int secondsLeft() {
		return Math.max(0, this.data.get(3) - this.data.get(2)) / 20;
	}

	@Override
	public boolean stillValid(final Player player) {
		return this.forge.stillValid(player);
	}

	@Override
	public ItemStack quickMoveStack(final Player player, final int index) {
		Slot slot = this.slots.get(index);
		if (!slot.hasItem()) {
			return ItemStack.EMPTY;
		}
		ItemStack moving = slot.getItem();
		ItemStack before = moving.copy();
		if (index < CarbonFurnaceBlockEntity.SLOTS) {
			// out of the forge, into the hunter's grid (or the hotbar, if they carry no grid)
			if (player instanceof ServerPlayer hunter) {
				ItemStack left = moving.copy();
				GridService.store(hunter, left);
				slot.set(left);
				return ItemStack.EMPTY;
			}
			if (!this.moveItemStackTo(moving, CarbonFurnaceBlockEntity.SLOTS, this.slots.size(), false)) {
				return ItemStack.EMPTY;
			}
		} else {
			// what a recipe takes goes up to the inputs; fuel that is nothing else goes under them
			boolean placed = CarbonFurnaceRecipes.uses(moving) && this.moveItemStackTo(moving, 0, CarbonFurnaceBlockEntity.FUEL, false);
			if (!placed && !(moving.has(DataComponents.COOKING_FUEL)
				&& this.moveItemStackTo(moving, CarbonFurnaceBlockEntity.FUEL, CarbonFurnaceBlockEntity.FUEL + 1, false))) {
				return ItemStack.EMPTY;
			}
		}
		if (moving.isEmpty()) {
			slot.setByPlayer(ItemStack.EMPTY);
		} else {
			slot.setChanged();
		}
		return moving.getCount() == before.getCount() ? ItemStack.EMPTY : before;
	}
}
