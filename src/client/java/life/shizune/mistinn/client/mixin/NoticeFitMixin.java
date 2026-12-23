package life.shizune.mistinn.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.List;
import life.shizune.mistinn.client.TitleFit;
import life.shizune.mistinn.client.text.LineBreak;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The line over the hotbar: the game shows each for three seconds and on one row, whatever it says. A longer one stays
 * until it can have been read, and one too wide for the screen takes more rows, going up from where it always is.
 */
@Mixin(Hud.class)
public abstract class NoticeFitMixin {
	@Shadow
	private int overlayMessageTime;

	@Inject(method = "setOverlayMessage", at = @At("TAIL"))
	private void mistinn$stay(final Component words, final boolean animate, final CallbackInfo ci) {
		this.overlayMessageTime = Math.max(this.overlayMessageTime, TitleFit.stay(words));
	}

	@WrapOperation(method = "extractOverlayMessage", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;textWithBackdrop(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IIII)V"))
	private void mistinn$rows(final GuiGraphicsExtractor graphics, final Font font, final Component words, final int x, final int y, final int width, final int colour,
			final Operation<Void> original) {
		int room = TitleFit.room(graphics.guiWidth());
		if (width <= room) {
			original.call(graphics, font, words, x, y, width, colour);
			return;
		}
		List<Component> rows = LineBreak.wrap(font, words, room);
		for (int i = 0; i < rows.size(); i++) {
			int wide = font.width(rows.get(i));
			original.call(graphics, font, rows.get(i), -wide / 2, y - (rows.size() - 1 - i) * TitleFit.ROW, wide, colour);
		}
	}
}
