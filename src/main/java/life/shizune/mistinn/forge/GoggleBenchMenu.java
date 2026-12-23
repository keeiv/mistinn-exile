package life.shizune.mistinn.forge;

import life.shizune.mistinn.gear.NightVision;
import life.shizune.mistinn.grid.GridService;
import life.shizune.mistinn.registry.HuntBlocks;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * The goggle bench's window: a helmet, a lead and a pair of night-vision goggles in a row, and the helmet with the goggles
 * lashed to its brow in the place to the right. Taking it uses one of each; whatever is left goes back to the hunter when
 * the window closes.
 */
public final class GoggleBenchMenu extends AbstractContainerMenu {
	public static final int HELMET = 0;
	public static final int LEAD = 1;
	public static final int GOGGLES = 2;
	public static final int RESULT = 3;
	/** Where each place sits in the window, in pixels: helmet, lead, goggles, the result. */
	public static final int[][] AT = {{26, 38}, {52, 38}, {78, 38}, {134, 38}};
	public static final int HOTBAR_Y = 106;
	private final ContainerLevelAccess access;
	private final Container inputs = new SimpleContainer(3) {
		@Override
		public void setChanged() {
			super.setChanged();
			GoggleBenchMenu.this.slotsChanged(this);
		}
	};
	private final ResultContainer result = new ResultContainer();

	/** On the hunter's side. */
	public GoggleBenchMenu(final int id, final Inventory inventory) {
		this(id, inventory, ContainerLevelAccess.NULL);
	}

	public GoggleBenchMenu(final int id, final Inventory inventory, final ContainerLevelAccess access) {
		super(HuntBlocks.GOGGLE_BENCH_MENU, id);
		this.access = access;
		this.addSlot(new Slot(this.inputs, HELMET, AT[HELMET][0], AT[HELMET][1]) {
			@Override
			public boolean mayPlace(final ItemStack stack) {
				return MountedGoggles.takes(stack);
			}

			@Override
			public int getMaxStackSize() {
				return 1;
			}
		});
		this.addSlot(new Slot(this.inputs, LEAD, AT[LEAD][0], AT[LEAD][1]) {
			@Override
			public boolean mayPlace(final ItemStack stack) {
				return stack.is(Items.LEAD);
			}
		});
		this.addSlot(new Slot(this.inputs, GOGGLES, AT[GOGGLES][0], AT[GOGGLES][1]) {
			@Override
			public boolean mayPlace(final ItemStack stack) {
				return NightVision.is(stack);
			}

			@Override
			public int getMaxStackSize() {
				return 1;
			}
		});
		this.addSlot(new Slot(this.result, 0, AT[RESULT][0], AT[RESULT][1]) {
			@Override
			public boolean mayPlace(final ItemStack stack) {
				return false;
			}

			@Override
			public void onTake(final Player player, final ItemStack stack) {
				GoggleBenchMenu.this.inputs.removeItem(HELMET, 1);
				GoggleBenchMenu.this.inputs.removeItem(LEAD, 1);
				GoggleBenchMenu.this.inputs.removeItem(GOGGLES, 1);
				GoggleBenchMenu.this.access.execute((level, pos) ->
					level.playSound(null, pos, SoundEvents.LEAD_TIED, SoundSource.BLOCKS, 1.0F, 0.9F));
				super.onTake(player, stack);
			}
		});
		for (int i = 0; i < Inventory.getSelectionSize(); i++) {
			this.addSlot(new Slot(inventory, i, 8 + i * 18, HOTBAR_Y));
		}
	}

	/** What the three inputs make: the helmet with the goggles lashed on, or nothing. */
	public static ItemStack make(final ItemStack helmet, final ItemStack lead, final ItemStack goggles) {
		if (!MountedGoggles.takes(helmet) || !lead.is(Items.LEAD) || !NightVision.is(goggles)) {
			return ItemStack.EMPTY;
		}
		return MountedGoggles.mount(helmet, goggles);
	}

	@Override
	public void slotsChanged(final Container container) {
		super.slotsChanged(container);
		if (container == this.inputs) {
			this.result.setItem(0, make(this.inputs.getItem(HELMET), this.inputs.getItem(LEAD), this.inputs.getItem(GOGGLES)));
		}
	}

	@Override
	public void removed(final Player player) {
		super.removed(player);
		this.access.execute((level, pos) -> this.clearContainer(player, this.inputs));
	}

	@Override
	public boolean stillValid(final Player player) {
		return stillValid(this.access, player, HuntBlocks.GOGGLE_BENCH);
	}

	@Override
	public ItemStack quickMoveStack(final Player player, final int index) {
		Slot slot = this.slots.get(index);
		if (!slot.hasItem()) {
			return ItemStack.EMPTY;
		}
		ItemStack moving = slot.getItem();
		ItemStack before = moving.copy();
		if (index <= RESULT) {
			if (player instanceof ServerPlayer hunter && index != RESULT) {
				ItemStack left = moving.copy();
				GridService.store(hunter, left);
				slot.set(left);
				return ItemStack.EMPTY;
			}
			if (!this.moveItemStackTo(moving, RESULT + 1, this.slots.size(), true)) {
				// no room in the hotbar: the packs may have some
				if (index == RESULT && player instanceof ServerPlayer hunter && GridService.store(hunter, moving) && moving.isEmpty()) {
					slot.setByPlayer(ItemStack.EMPTY);
					slot.onTake(player, before);
				}
				return ItemStack.EMPTY;
			}
			if (index == RESULT) {
				slot.onTake(player, before);
			}
		} else if (!this.moveItemStackTo(moving, HELMET, RESULT, false)) {
			return ItemStack.EMPTY;
		}
		if (moving.isEmpty()) {
			slot.setByPlayer(ItemStack.EMPTY);
		} else {
			slot.setChanged();
		}
		return before;
	}
}
