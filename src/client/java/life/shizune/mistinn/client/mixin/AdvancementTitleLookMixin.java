package life.shizune.mistinn.client.mixin;

import life.shizune.mistinn.client.look.ContainerInk;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * The advancements window writes its tab's name in the base game's dark grey, meant for a pale stone frame. On the
 * station's ink frame it takes the salt white, as the container titles do.
 */
@Mixin(AdvancementsScreen.class)
public abstract class AdvancementTitleLookMixin {
	@ModifyArg(method = "extractWindow", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IIIZ)V"),
		index = 4)
	private int mistinn$titleOnInk(final int colour) {
		return ContainerInk.recolour(colour);
	}
}
