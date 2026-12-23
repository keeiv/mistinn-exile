package life.shizune.mistinn.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import life.shizune.mistinn.grid.GridRules;
import life.shizune.mistinn.grid.GridService;
import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * What a hunter takes out of a screen with one shift-click (something crafted, smelted or traded for) goes on into the
 * packs once the hotbar is full: the storage places vanilla would look to are hidden, and it would stay where it is.
 */
@Mixin(AbstractContainerMenu.class)
public abstract class QuickMoveOutMixin {
	@Shadow
	@Final
	public NonNullList<Slot> slots;

	/** Whose shift-click out of the screen is being answered; null at any other time. */
	@Unique
	private @Nullable ServerPlayer mistinn$taking;

	@Inject(method = "doClick", at = @At("HEAD"))
	private void mistinn$begin(final int slotIndex, final int buttonNum, final ContainerInput input, final Player player, final CallbackInfo ci) {
		this.mistinn$taking = input == ContainerInput.QUICK_MOVE && player instanceof ServerPlayer hunter && GridRules.usesGrid(player)
			&& slotIndex >= 0 && slotIndex < this.slots.size()
			&& (!(this.slots.get(slotIndex).container instanceof Inventory) || this.slots.get(slotIndex).getContainerSlot() >= Inventory.INVENTORY_SIZE) ? hunter : null;
	}

	@Inject(method = "doClick", at = @At("RETURN"))
	private void mistinn$end(final int slotIndex, final int buttonNum, final ContainerInput input, final Player player, final CallbackInfo ci) {
		this.mistinn$taking = null;
	}

	@ModifyReturnValue(method = "moveItemStackTo", at = @At("RETURN"))
	private boolean mistinn$intoPacks(final boolean moved, final ItemStack stack, final int startSlot, final int endSlot, final boolean backwards) {
		if (this.mistinn$taking == null || stack.isEmpty()) {
			return moved;
		}
		for (int i = startSlot; i < endSlot; i++) {
			Slot slot = this.slots.get(i);
			if (slot.container instanceof Inventory inventory && GridRules.isHiddenSlot(inventory.player, slot.getContainerSlot())) {
				return GridService.insert(this.mistinn$taking, stack) || moved;
			}
		}
		return moved;
	}
}
