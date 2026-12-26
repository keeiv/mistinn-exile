package life.shizune.mistinn.client.mixin;

import life.shizune.mistinn.client.letter.SeventhTitle;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.client.gui.screens.advancements.AdvancementWidget;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;

/** The achievements screen: {@link SeventhTitle}. */
@Mixin(AdvancementWidget.class)
public abstract class SeventhTitleWidgetMixin {
	@Shadow
	@Final
	private DisplayInfo display;

	@Redirect(method = "<init>", at = @At(value = "INVOKE", target = "Lnet/minecraft/advancements/DisplayInfo;title()Lnet/minecraft/network/chat/Component;"))
	private Component mistinn$seventh(final DisplayInfo display) {
		return SeventhTitle.in(display.title());
	}

	@ModifyArg(method = {"extractRenderState", "extractHover"}, index = 1, at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V"))
	private Identifier mistinn$drawn(final Identifier usual) {
		return SeventhTitle.of(this.display) ? SeventhTitle.drawn(this.display, usual) : usual;
	}
}
