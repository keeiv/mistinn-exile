package life.shizune.mistinn.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import life.shizune.mistinn.client.anim.InHand;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Inventory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A key for another slot has what is in the hand hung up first. */
@Mixin(Minecraft.class)
public abstract class SlotKeyMixin {
	@WrapOperation(method = "handleKeybinds", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Inventory;setSelectedSlot(I)V"))
	private void mistinn$hangUpFirst(final Inventory inventory, final int slot, final Operation<Void> set) {
		InHand.choose(inventory, slot);
	}
}
