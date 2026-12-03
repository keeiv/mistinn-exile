package life.shizune.mistinn.client.mixin;

import life.shizune.mistinn.client.look.StationLook;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Puts the station's frame over the pause menu and the screens shown while a world loads, saves or connects. */
@Mixin(Screen.class)
public abstract class StationFrameMixin {
	@Shadow
	@Final
	protected Font font;

	@Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At("TAIL"))
	private void mistinn$frame(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float partialTick, final CallbackInfo ci) {
		StationLook.frame((Screen) (Object) this, g, this.font);
	}
}
