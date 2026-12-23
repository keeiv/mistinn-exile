package life.shizune.mistinn.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A pile only part of which finds room is still a pickup, seen and heard; what is left goes on lying there. */
@Mixin(ItemEntity.class)
public abstract class ItemPickupMixin {
	@WrapOperation(method = "playerTouch", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/entity/player/Inventory;add(Lnet/minecraft/world/item/ItemStack;)Z"))
	private boolean mistinn$part(final Inventory inventory, final ItemStack stack, final Operation<Boolean> add) {
		int before = stack.getCount();
		return add.call(inventory, stack) || stack.getCount() < before;
	}
}
