package life.shizune.mistinn.client.mixin;

import life.shizune.mistinn.client.look.ToastInk;
import net.minecraft.client.gui.components.toasts.RecipeToast;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * The base game writes the new-recipe card in dark purple and black, meant for its pale card. On the station's ink card
 * the title takes the lamp's amber and the line under it the salt white, so both can be read.
 */
@Mixin(RecipeToast.class)
public abstract class ToastTextLookMixin {
	@ModifyArg(method = "extractRenderState", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IIIZ)V"),
		index = 4)
	private int mistinn$readableOnInk(final int colour) {
		return ToastInk.recolour(colour);
	}
}
