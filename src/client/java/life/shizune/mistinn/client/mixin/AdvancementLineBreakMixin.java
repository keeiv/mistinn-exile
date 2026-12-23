package life.shizune.mistinn.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.List;
import life.shizune.mistinn.client.text.LineBreak;
import net.minecraft.client.Minecraft;
import net.minecraft.client.StringSplitter;
import net.minecraft.client.gui.screens.advancements.AdvancementWidget;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** What an achievement asks for is wrapped by the rules of Chinese and Japanese too ({@link LineBreak}), at every width the game tries. */
@Mixin(AdvancementWidget.class)
public abstract class AdvancementLineBreakMixin {
	@WrapOperation(method = "findOptimalLines", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/StringSplitter;splitLines(Lnet/minecraft/network/chat/FormattedText;ILnet/minecraft/network/chat/Style;)Ljava/util/List;"))
	private List<FormattedText> mistinn$marks(final StringSplitter splitter, final FormattedText text, final int width, final Style style,
			final Operation<List<FormattedText>> original) {
		List<FormattedText> rows = original.call(splitter, text, width, style);
		return rows.size() > 1 && LineBreak.ours(text.getString()) ? List.copyOf(LineBreak.wrap(Minecraft.getInstance().font, text, width)) : rows;
	}
}
