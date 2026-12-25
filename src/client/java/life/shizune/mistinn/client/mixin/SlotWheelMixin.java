package life.shizune.mistinn.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import life.shizune.mistinn.client.anim.InHand;
import net.minecraft.client.MouseHandler;
import net.minecraft.world.entity.player.Inventory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The wheel does as the keys do, going on from the slot already asked for. */
@Mixin(MouseHandler.class)
public abstract class SlotWheelMixin {
	@WrapOperation(method = "onScroll", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Inventory;getSelectedSlot()I"))
	private int mistinn$goOnFrom(final Inventory inventory, final Operation<Integer> get) {
		return InHand.chosen(get.call(inventory));
	}

	@WrapOperation(method = "onScroll", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Inventory;setSelectedSlot(I)V"))
	private void mistinn$hangUpFirst(final Inventory inventory, final int slot, final Operation<Void> set) {
		InHand.choose(inventory, slot);
	}
}
