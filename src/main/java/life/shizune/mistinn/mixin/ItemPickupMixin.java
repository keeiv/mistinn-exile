package life.shizune.mistinn.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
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

	/** Whoever watches is told how much was really taken, or what is left would be drawn as gone. */
	@WrapOperation(method = "playerTouch", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/entity/player/Player;take(Lnet/minecraft/world/entity/Entity;I)V"))
	private void mistinn$taken(final Player player, final Entity item, final int count, final Operation<Void> take) {
		take.call(player, item, item instanceof ItemEntity pile && !pile.getItem().isEmpty() ? Math.max(1, count - pile.getItem().getCount()) : count);
	}
}
