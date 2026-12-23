package life.shizune.mistinn.client.mixin;

import life.shizune.mistinn.client.grid.GridFit;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Settles the interface's size for the screen about to open, before it is told how much room it has ({@link GridFit}). */
@Mixin(Gui.class)
public abstract class GridFitMixin {
	@Shadow
	private Screen screen;

	@Inject(method = "setScreen", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/platform/Window;getGuiScaledWidth()I"))
	private void mistinn$fit(final CallbackInfo ci) {
		GridFit.before(this.screen);
	}

	@Inject(method = "setScreen", at = @At("TAIL"))
	private void mistinn$back(final CallbackInfo ci) {
		if (this.screen == null) {
			GridFit.before(null);
		}
	}
}
