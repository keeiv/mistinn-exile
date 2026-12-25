package life.shizune.mistinn.client.mixin;

import life.shizune.mistinn.client.still.StillClient;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The game's own interface is put away while the scene draws its own; and nothing on it tells where the hunter is. */
@Mixin(Hud.class)
public abstract class StillHudMixin {
	@Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
	private void mistinn$putAway(final GuiGraphicsExtractor g, final DeltaTracker deltaTracker, final CallbackInfo ci) {
		if (StillClient.bare()) {
			ci.cancel();
		}
	}

	@Inject(method = "extractDebugOverlay", at = @At("HEAD"), cancellable = true)
	private void mistinn$untold(final GuiGraphicsExtractor g, final CallbackInfo ci) {
		if (StillClient.plays()) {
			ci.cancel();
		}
	}
}
