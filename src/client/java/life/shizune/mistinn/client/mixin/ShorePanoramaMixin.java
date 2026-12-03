package life.shizune.mistinn.client.mixin;

import life.shizune.mistinn.client.title.ShoreBackdrop;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Behind every menu opened outside a world (options, the world list, the server list, other mods' screens) lies the
 * mod's misty shore, blurred like the base game blurs its own backdrop, instead of the base game's spinning panorama.
 */
@Mixin(Screen.class)
public abstract class ShorePanoramaMixin {
	@Unique
	private static final long MISTINN_STARTED = System.nanoTime();

	@Shadow
	public int width;

	@Shadow
	public int height;

	@Inject(method = "extractPanorama", at = @At("HEAD"), cancellable = true)
	private void mistinn$shore(final GuiGraphicsExtractor g, final float partialTick, final CallbackInfo ci) {
		ci.cancel();
		ShoreBackdrop.draw(g, this.width, this.height, this.width / 2, this.height / 2, (System.nanoTime() - MISTINN_STARTED) / 1.0E9F, false);
	}
}
