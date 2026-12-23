package life.shizune.mistinn.forge;

import life.shizune.mistinn.registry.HuntBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CookingFuel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt;
import org.jspecify.annotations.Nullable;

/**
 * 精煉爐: the base, catalyst and additive go in, the fuel under them, and the batch comes out after minutes of burning
 * (see {@link CarbonFurnaceRecipes}). Taking anything out of the three input places before the batch is done loses what had
 * been burnt so far; letting the fire go out only holds it.
 */
public class CarbonFurnaceBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer {
	public static final int BASE = 0;
	public static final int CATALYST = 1;
	public static final int ADDITIVE = 2;
	public static final int FUEL = 3;
	public static final int OUTPUT = 4;
	public static final int SLOTS = 5;
	/** What a hopper reaches: the inputs from above, the fuel from the sides, what is made (and a spent bucket) from below. */
	private static final int[] ABOVE = {BASE, CATALYST, ADDITIVE};
	private static final int[] BESIDE = {FUEL};
	private static final int[] BELOW = {OUTPUT, FUEL};
	/** The menu's numbers: fire left, the last fuel's whole burn, ticks into the batch, and the batch's whole time. */
	public static final int DATA = 4;

	private NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
	private int lit;
	private int litTotal;
	private int progress;
	private int total;
	/** What is being made; null until the first tick after loading. */
	private CarbonFurnaceRecipes.@Nullable Recipe making;
	private final ContainerData data = new ContainerData() {
		@Override
		public int get(final int index) {
			return switch (index) {
				case 0 -> CarbonFurnaceBlockEntity.this.lit;
				case 1 -> CarbonFurnaceBlockEntity.this.litTotal;
				case 2 -> CarbonFurnaceBlockEntity.this.progress;
				default -> CarbonFurnaceBlockEntity.this.total;
			};
		}

		@Override
		public void set(final int index, final int value) {
			switch (index) {
				case 0 -> CarbonFurnaceBlockEntity.this.lit = value;
				case 1 -> CarbonFurnaceBlockEntity.this.litTotal = value;
				case 2 -> CarbonFurnaceBlockEntity.this.progress = value;
				default -> CarbonFurnaceBlockEntity.this.total = value;
			}
		}

		@Override
		public int getCount() {
			return DATA;
		}
	};

	public CarbonFurnaceBlockEntity(final BlockPos pos, final BlockState state) {
		super(HuntBlocks.CARBON_FURNACE_ENTITY, pos, state);
	}

	@Override
	protected Component getDefaultName() {
		return Component.translatable("container.mistinn.carbon_furnace");
	}

	@Override
	protected NonNullList<ItemStack> getItems() {
		return this.items;
	}

	@Override
	protected void setItems(final NonNullList<ItemStack> items) {
		this.items = items;
	}

	@Override
	protected AbstractContainerMenu createMenu(final int containerId, final Inventory inventory) {
		return new CarbonFurnaceMenu(containerId, inventory, this, this.data);
	}

	@Override
	public int getContainerSize() {
		return SLOTS;
	}

	@Override
	public boolean canPlaceItem(final int slot, final ItemStack stack) {
		return fits(slot, stack);
	}

	/** Whether this belongs in that place: fuel under the rest, and each part of a recipe in its own. */
	public static boolean fits(final int slot, final ItemStack stack) {
		return slot == FUEL ? stack.has(DataComponents.COOKING_FUEL) : slot != OUTPUT && CarbonFurnaceRecipes.takes(slot, stack);
	}

	@Override
	public int[] getSlotsForFace(final Direction direction) {
		return direction == Direction.UP ? ABOVE : direction == Direction.DOWN ? BELOW : BESIDE;
	}

	@Override
	public boolean canPlaceItemThroughFace(final int slot, final ItemStack stack, final @Nullable Direction direction) {
		return this.canPlaceItem(slot, stack);
	}

	@Override
	public boolean canTakeItemThroughFace(final int slot, final ItemStack stack, final Direction direction) {
		return slot == OUTPUT || slot == FUEL && direction == Direction.DOWN && stack.is(ItemTags.FURNACE_FUEL_BOTTOM_TAKEABLE);
	}

	private CarbonFurnaceRecipes.@Nullable Recipe recipe() {
		return CarbonFurnaceRecipes.find(this.items.get(BASE), this.items.get(CATALYST), this.items.get(ADDITIVE));
	}

	/** Whether the output can take one more batch of this. */
	private boolean room(final CarbonFurnaceRecipes.Recipe recipe) {
		ItemStack out = this.items.get(OUTPUT);
		return out.isEmpty() || out.is(recipe.result()) && out.getCount() + recipe.resultCount() <= out.getMaxStackSize();
	}

	public static void tick(final Level level, final BlockPos pos, final BlockState state, final CarbonFurnaceBlockEntity forge) {
		if (!(level instanceof ServerLevel server)) {
			return;
		}
		boolean wasLit = forge.lit > 0;
		if (forge.lit > 0) {
			forge.lit--;
		}
		CarbonFurnaceRecipes.Recipe recipe = forge.recipe();
		boolean changed = false;
		// a batch broken into partway (an input taken out, or swapped for another) starts over
		if (recipe == null || recipe.time() != forge.total || forge.making != null && !recipe.equals(forge.making)) {
			forge.progress = 0;
			forge.total = recipe == null ? 0 : recipe.time();
		}
		forge.making = recipe;
		if (recipe != null && forge.room(recipe)) {
			if (forge.lit <= 0) {
				changed |= forge.refuel(server);
			}
			if (forge.lit > 0) {
				forge.progress++;
				if (forge.progress >= forge.total) {
					forge.finish(server, pos, recipe);
					changed = true;
				}
			}
		}
		boolean isLit = forge.lit > 0;
		if (wasLit != isLit) {
			level.setBlock(pos, state.setValue(CarbonFurnaceBlock.LIT, isLit), 3);
			changed = true;
		}
		if (changed) {
			setChanged(level, pos, state);
		}
	}

	/** Burns the next piece of fuel, if there is any: a quarter as long as it would last in a furnace. */
	private boolean refuel(final ServerLevel level) {
		ItemStack fuel = this.items.get(FUEL);
		CookingFuel cooking = fuel.get(DataComponents.COOKING_FUEL);
		if (cooking == null) {
			return false;
		}
		int burn = ResolvableInt.getFromItem(fuel, DataComponents.COOKING_FUEL, CookingFuel::burnTime, this.getLootContext(level), 0)
			/ CarbonFurnaceRecipes.FUEL_HUNGER;
		if (burn <= 0) {
			return false;
		}
		this.lit = burn;
		this.litTotal = burn;
		net.minecraft.world.item.ItemStackTemplate remainder = fuel.getItem().getCraftingRemainder();
		fuel.shrink(1);
		if (fuel.isEmpty() && remainder != null) {
			this.items.set(FUEL, remainder.create());
		}
		return true;
	}

	private void finish(final ServerLevel level, final BlockPos pos, final CarbonFurnaceRecipes.Recipe recipe) {
		this.items.get(BASE).shrink(recipe.baseCount());
		this.items.get(CATALYST).shrink(1);
		this.items.get(ADDITIVE).shrink(recipe.additiveCount());
		ItemStack out = this.items.get(OUTPUT);
		if (out.isEmpty()) {
			this.items.set(OUTPUT, recipe.output());
		} else {
			out.grow(recipe.resultCount());
		}
		this.progress = 0;
		level.playSound(null, pos, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.6F, 0.7F);
		level.playSound(null, pos, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 0.5F, 1.2F);
	}

	@Override
	protected void loadAdditional(final ValueInput input) {
		super.loadAdditional(input);
		this.items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
		ContainerHelper.loadAllItems(input, this.items);
		this.lit = input.getIntOr("lit", 0);
		this.litTotal = input.getIntOr("lit_total", 0);
		this.progress = input.getIntOr("progress", 0);
		this.total = input.getIntOr("total", 0);
	}

	@Override
	protected void saveAdditional(final ValueOutput output) {
		super.saveAdditional(output);
		ContainerHelper.saveAllItems(output, this.items);
		output.putInt("lit", this.lit);
		output.putInt("lit_total", this.litTotal);
		output.putInt("progress", this.progress);
		output.putInt("total", this.total);
	}
}
