package life.shizune.mistinn.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import life.shizune.mistinn.client.anim.InHand;
import life.shizune.mistinn.client.bow.BowStringClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.player.LocalPlayer;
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
		LocalPlayer hunter = Minecraft.getInstance().player;
		// with an arrow on the string the wheel goes through the arrows
		int way = slot == (InHand.chosen(inventory.getSelectedSlot()) + 1) % Inventory.getSelectionSize() ? 1 : -1;
		if (hunter == null || !BowStringClient.turn(hunter, way)) {
			InHand.choose(inventory, slot);
		}
	}
}
