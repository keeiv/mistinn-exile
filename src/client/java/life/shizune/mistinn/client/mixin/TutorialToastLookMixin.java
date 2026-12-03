package life.shizune.mistinn.client.mixin;

import life.shizune.mistinn.client.look.ToastInk;
import net.minecraft.client.gui.components.toasts.TutorialToast;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * The tutorial card (how to move, how to open the inventory) is written for the base game's pale card: a dark purple
 * title, black lines, a white track under a green or red progress line. On the station's ink card it takes the amber
 * title, salt-white lines, an iron track and the lamp's light for progress.
 */
@Mixin(TutorialToast.class)
public abstract class TutorialToastLookMixin {
	@ModifyArg(method = "<init>", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/network/chat/MutableComponent;withColor(I)Lnet/minecraft/network/chat/MutableComponent;"))
	private int mistinn$amberTitle(final int colour) {
		return ToastInk.recolour(colour);
	}

	@ModifyArg(method = "extractRenderState", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;IIIZ)V"),
		index = 4)
	private int mistinn$saltLines(final int colour) {
		return ToastInk.recolour(colour);
	}

	@ModifyConstant(method = "extractRenderState", constant = @Constant(intValue = -1))
	private int mistinn$ironTrack(final int colour) {
		return ToastInk.TRACK;
	}

	@ModifyConstant(method = "extractRenderState", constant = @Constant(intValue = -16755456))
	private int mistinn$lampProgress(final int colour) {
		return ToastInk.TITLE;
	}

	@ModifyConstant(method = "extractRenderState", constant = @Constant(intValue = -11206656))
	private int mistinn$rustProgress(final int colour) {
		return ToastInk.RUST;
	}
}
