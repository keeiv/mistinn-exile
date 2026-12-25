package life.shizune.mistinn.client.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import life.shizune.mistinn.client.still.StillClient;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The scene is drawn over all the game draws, screens and all. */
@Mixin(Gui.class)
public abstract class StillOverMixin {
	@Inject(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;applyCursor(Lcom/mojang/blaze3d/platform/Window;)V"))
	private void mistinn$over(final DeltaTracker deltaTracker, final boolean shouldRenderLevel, final boolean resourcesLoaded, final CallbackInfo ci,
		@Local final GuiGraphicsExtractor graphics) {
		StillClient.over(graphics, deltaTracker.getGameTimeDeltaPartialTick(false));
	}
}
