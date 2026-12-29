package life.shizune.mistinn.client.mixin;

import life.shizune.mistinn.client.gear.NightVisionClient;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.client.renderer.state.level.SkyRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The night-vision goggles, switched on, darken the sky as they dim the world. */
@Mixin(SkyRenderer.class)
public abstract class NightVisionSkyMixin {
	@Inject(method = "extractRenderState", at = @At("TAIL"))
	private void mistinn$nightVision(final ClientLevel level, final float partialTick, final Camera camera, final SkyRenderState state, final CallbackInfo ci) {
		life.shizune.mistinn.client.dragon.DragonAir.sky(state, partialTick);
		NightVisionClient.sky(state, partialTick);
	}
}
