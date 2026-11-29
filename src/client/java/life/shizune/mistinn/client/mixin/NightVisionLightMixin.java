package life.shizune.mistinn.client.mixin;

import life.shizune.mistinn.client.gear.NightVisionClient;
import net.minecraft.client.renderer.LightmapRenderStateExtractor;
import net.minecraft.client.renderer.state.LightmapRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The night-vision goggles, switched on, dim the light and lift the dark once the lightmap has been worked out. */
@Mixin(LightmapRenderStateExtractor.class)
public abstract class NightVisionLightMixin {
	@Inject(method = "extract", at = @At("TAIL"))
	private void mistinn$nightVision(final LightmapRenderState state, final float partialTick, final CallbackInfo ci) {
		NightVisionClient.light(state, partialTick);
	}
}
