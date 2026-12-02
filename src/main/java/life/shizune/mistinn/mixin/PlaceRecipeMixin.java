package life.shizune.mistinn.mixin;

import life.shizune.mistinn.grid.GridCrafting;
import net.minecraft.core.Holder;
import net.minecraft.recipebook.ServerPlaceRecipe;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A recipe placed from the recipe book takes what the hotbar cannot give from the pockets, the rig and the backpack
 * ({@link GridCrafting}); what is on the hotbar is still taken first, as vanilla would.
 */
@Mixin(ServerPlaceRecipe.class)
public abstract class PlaceRecipeMixin {
	@Shadow
	@Final
	private Inventory inventory;

	@Inject(method = "moveItemToGrid", at = @At("HEAD"), cancellable = true)
	private void mistinn$fromGrid(final Slot target, final Holder<Item> item, final int count, final CallbackInfoReturnable<Integer> cir) {
		if (!(this.inventory.player instanceof ServerPlayer player)) {
			return;
		}
		ItemStack there = target.getItem();
		if (this.inventory.findSlotMatchingCraftingIngredient(item, there) != -1) {
			return;
		}
		ItemStack taken = GridCrafting.take(player, item, there, count);
		if (taken.isEmpty()) {
			return;
		}
		if (there.isEmpty()) {
			target.set(taken);
		} else {
			there.grow(taken.getCount());
		}
		cir.setReturnValue(count - taken.getCount());
	}
}
