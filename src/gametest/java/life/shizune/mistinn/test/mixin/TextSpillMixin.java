package life.shizune.mistinn.test.mixin;

import life.shizune.mistinn.test.TextSpill;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.client.renderer.state.gui.GuiTextRenderState;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Every word drawn on the screen passes through here, whoever draws it. */
@Mixin(GuiRenderState.class)
public abstract class TextSpillMixin {
	@Inject(method = "addText", at = @At("HEAD"))
	private void mistinn$drawn(final GuiTextRenderState text, final CallbackInfo ci) {
		if (TextSpill.LANGUAGE != null) {
			TextSpillAccessor words = (TextSpillAccessor) (Object) text;
			Font font = words.mistinn$font();
			FormattedCharSequence said = words.mistinn$text();
			TextSpill.drawn(font, said, text.pose, words.mistinn$x(), words.mistinn$y(), words.mistinn$color(), text.scissor);
		}
	}

	@Inject(method = {"nextStratum", "reset"}, at = @At("HEAD"))
	private void mistinn$layer(final CallbackInfo ci) {
		TextSpill.layer();
	}
}
