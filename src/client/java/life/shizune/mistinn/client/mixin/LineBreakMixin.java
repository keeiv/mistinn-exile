package life.shizune.mistinn.client.mixin;

import java.util.List;
import life.shizune.mistinn.client.text.LineBreak;
import net.minecraft.client.gui.Font;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Chinese and Japanese text that takes more than one line is wrapped by its own rules ({@link LineBreak}), not by the game's, which only know spaces. */
@Mixin(Font.class)
public abstract class LineBreakMixin {
	@Inject(method = "split", at = @At("RETURN"), cancellable = true)
	private void mistinn$marks(final FormattedText text, final int width, final CallbackInfoReturnable<List<FormattedCharSequence>> cir) {
		if (cir.getReturnValue().size() > 1 && LineBreak.ours(text.getString())) {
			cir.setReturnValue(Language.getInstance().getVisualOrder(List.<FormattedText>copyOf(LineBreak.wrap((Font) (Object) this, text, width))));
		}
	}

	/** The same for the words of the game's own questions and notices, which are put into order later. */
	@Inject(method = "splitIgnoringLanguage", at = @At("RETURN"), cancellable = true)
	private void mistinn$notices(final FormattedText text, final int width, final CallbackInfoReturnable<List<FormattedText>> cir) {
		if (cir.getReturnValue().size() > 1 && LineBreak.ours(text.getString())) {
			cir.setReturnValue(List.copyOf(LineBreak.wrap((Font) (Object) this, text, width)));
		}
	}

	/** What asks how tall the text will be is told of the same rows. */
	@Inject(method = "wordWrapHeight", at = @At("RETURN"), cancellable = true)
	private void mistinn$height(final FormattedText text, final int width, final CallbackInfoReturnable<Integer> cir) {
		cir.setReturnValue(((Font) (Object) this).split(text, width).size() * 9);
	}
}
