package life.shizune.mistinn.client.mixin;

import life.shizune.mistinn.client.look.StationLook;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.server.level.progress.ChunkLoadStatusView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * While a world loads, no coloured map of chunks: the shore waits behind the mist, and the progress is an iron gauge
 * filling with the edition's light, like the station's own.
 */
@Mixin(LevelLoadingScreen.class)
public abstract class LevelLoadingLookMixin {
	@Inject(method = "extractChunksForRendering", at = @At("HEAD"), cancellable = true)
	private static void mistinn$noChunkMap(final GuiGraphicsExtractor g, final int x, final int y, final int size, final int margin,
		final ChunkLoadStatusView view, final CallbackInfo ci) {
		ci.cancel();
	}

	@Inject(method = "drawProgressBar", at = @At("HEAD"), cancellable = true)
	private void mistinn$gauge(final GuiGraphicsExtractor g, final int x, final int y, final int width, final int height, final float progress,
		final CallbackInfo ci) {
		ci.cancel();
		StationLook.gauge(g, x, y, width, height, progress);
	}
}
