package life.shizune.mistinn.client.mixin;

import net.minecraft.client.gui.components.FocusableTextWidget;
import net.minecraft.util.ARGB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * The base game's boxed message (the "saving world" notice, the notes on the safety and link screens) is drawn in plain
 * black with a white or grey rule. The station's terminal glass takes its place: ink inside, worn iron round it, the
 * lamp's amber when the box has focus.
 */
@Mixin(FocusableTextWidget.class)
public abstract class MessageBoxLookMixin {
	private static final int INK = 0x0E1014;
	private static final int IRON = 0x4E525A;
	private static final int AMBER = 0xE0A848;

	@ModifyArg(method = "extractWidgetRenderState", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;fill(IIIII)V"), index = 4)
	private int mistinn$inkFill(final int colour) {
		return ARGB.alpha(colour) << 24 | INK;
	}

	@ModifyArg(method = "extractWidgetRenderState", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;outline(IIIII)V"), index = 4)
	private int mistinn$ironRule(final int colour) {
		// white marks focus in the base game; grey is the resting rule
		boolean focused = ARGB.red(colour) == 0xFF;
		return ARGB.alpha(colour) << 24 | (focused ? AMBER : IRON);
	}
}
