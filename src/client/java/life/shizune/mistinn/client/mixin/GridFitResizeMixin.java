package life.shizune.mistinn.client.mixin;

import life.shizune.mistinn.client.grid.GridFit;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A window made larger or smaller, or another interface size chosen: the open screen's gear is fitted anew ({@link GridFit}). */
@Mixin(Minecraft.class)
public abstract class GridFitResizeMixin {
	@Shadow
	@Final
	public Gui gui;

	@Inject(method = "resizeGui", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/platform/Window;setGuiScale(I)V", shift = At.Shift.AFTER))
	private void mistinn$fit(final CallbackInfo ci) {
		GridFit.before(this.gui.screen());
	}
}
