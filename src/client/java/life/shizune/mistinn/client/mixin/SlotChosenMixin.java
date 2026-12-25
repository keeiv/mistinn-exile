package life.shizune.mistinn.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import life.shizune.mistinn.client.anim.InHand;
import net.minecraft.client.gui.Hud;
import net.minecraft.world.entity.player.Inventory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The hotbar marks the slot asked for at once, whatever the hand is still putting away. */
@Mixin(Hud.class)
public abstract class SlotChosenMixin {
	@WrapOperation(method = "extractItemHotbar", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Inventory;getSelectedSlot()I"))
	private int mistinn$asked(final Inventory inventory, final Operation<Integer> get) {
		return InHand.chosen(get.call(inventory));
	}
}
