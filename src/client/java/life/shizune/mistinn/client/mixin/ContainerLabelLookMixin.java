package life.shizune.mistinn.client.mixin;

import life.shizune.mistinn.client.look.ContainerInk;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.inventory.MerchantScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * The base game writes a container's title and the pack's label in dark grey, meant for its pale stone panels. On the
 * station's ink panels they take the salt white, so they can be read. The screens that write their own labels (the
 * plain and creative inventories, the trader) are covered too; other screens inherit the base one.
 */
@Mixin({AbstractContainerScreen.class, InventoryScreen.class, CreativeModeInventoryScreen.class, MerchantScreen.class})
public abstract class ContainerLabelLookMixin {
	@ModifyArg(method = "extractLabels", require = 0, at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IIIZ)V"),
		index = 4)
	private int mistinn$labelOnInk(final int colour) {
		return ContainerInk.recolour(colour);
	}

	@ModifyArg(method = "extractLabels", require = 0, at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;IIIZ)V"),
		index = 4)
	private int mistinn$sequenceOnInk(final int colour) {
		return ContainerInk.recolour(colour);
	}
}
