package life.shizune.mistinn.client.mixin;

import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.client.text.LineBreak;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.ComponentRenderUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Chinese and Japanese in the chat is wrapped by its own rules as well ({@link LineBreak}); a line that goes on is still set in by a space. */
@Mixin(ComponentRenderUtils.class)
public abstract class ChatLineBreakMixin {
	@Inject(method = "wrapComponents", at = @At("RETURN"), cancellable = true)
	private static void mistinn$characters(final FormattedText message, final int width, final Font font,
			final CallbackInfoReturnable<List<FormattedCharSequence>> cir) {
		String text = message.getString();
		// (one broken by hand is left as it is: only the game knows which of its lines go on)
		if (cir.getReturnValue().size() < 2 || text.indexOf('\n') >= 0 || !LineBreak.ours(text)) {
			return;
		}
		List<FormattedCharSequence> rows = new ArrayList<>();
		for (Component row : LineBreak.wrap(font, message, width)) {
			FormattedCharSequence words = row.getVisualOrderText();
			rows.add(rows.isEmpty() ? words : FormattedCharSequence.composite(FormattedCharSequence.codepoint(' ', Style.EMPTY), words));
		}
		cir.setReturnValue(rows);
	}
}
