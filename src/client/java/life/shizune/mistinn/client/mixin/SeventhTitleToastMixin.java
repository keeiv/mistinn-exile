package life.shizune.mistinn.client.mixin;

import life.shizune.mistinn.client.letter.SeventhTitle;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.client.gui.components.toasts.AdvancementToast;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;

/** The card that slides in: {@link SeventhTitle}. */
@Mixin(AdvancementToast.class)
public abstract class SeventhTitleToastMixin {
	@Shadow
	@Final
	private AdvancementHolder advancement;

	@Redirect(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/advancements/DisplayInfo;title()Lnet/minecraft/network/chat/Component;"))
	private Component mistinn$seventh(final DisplayInfo display) {
		return SeventhTitle.in(display.title());
	}

	@ModifyArg(method = "extractRenderState", index = 1, at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V"))
	private Identifier mistinn$drawn(final Identifier usual) {
		return this.advancement.value().display().filter(SeventhTitle::of).map(display -> SeventhTitle.drawn(display, usual)).orElse(usual);
	}
}
