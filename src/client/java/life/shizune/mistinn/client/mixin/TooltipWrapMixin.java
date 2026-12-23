package life.shizune.mistinn.client.mixin;

import java.util.List;
import java.util.Optional;
import life.shizune.mistinn.client.text.TooltipWrap;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Breaks a tooltip's long lines where they are about to be drawn ({@link TooltipWrap}), so that the tooltip itself is still told whole to whoever asks. */
@Mixin(GuiGraphicsExtractor.class)
public abstract class TooltipWrapMixin {
	private static final String LINES = "setTooltipForNextFrame(Lnet/minecraft/client/gui/Font;Ljava/util/List;Ljava/util/Optional;IILnet/minecraft/resources/Identifier;Z)V";
	private static final String ONE = "setTooltipForNextFrame(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IILnet/minecraft/resources/Identifier;)V";

	@Shadow
	public abstract int guiWidth();

	@Shadow
	public abstract int guiHeight();

	@Shadow
	public abstract void setTooltipForNextFrame(Font font, List<Component> texts, Optional<TooltipComponent> image, int x, int y, @Nullable Identifier style);

	@ModifyVariable(method = LINES, at = @At("HEAD"), argsOnly = true)
	private List<Component> mistinn$wrapped(final List<Component> texts, final Font font) {
		return TooltipWrap.fit(font, texts, this.guiWidth(), this.guiHeight());
	}

	@Inject(method = ONE, at = @At("HEAD"), cancellable = true)
	private void mistinn$wrapOne(final Font font, final Component text, final int x, final int y, final @Nullable Identifier style, final CallbackInfo ci) {
		List<Component> rows = TooltipWrap.fit(font, List.of(text), this.guiWidth(), this.guiHeight());
		if (rows.size() > 1) {
			this.setTooltipForNextFrame(font, rows, Optional.empty(), x, y, style);
			ci.cancel();
		}
	}
}
