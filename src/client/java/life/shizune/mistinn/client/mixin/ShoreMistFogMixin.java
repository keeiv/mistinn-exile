package life.shizune.mistinn.client.mixin;

import life.shizune.mistinn.client.mist.ShoreMistClient;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.FogRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The shore mist thickens whatever fog the world was going to be drawn with, before it is sent to the screen (and the
 * night-vision goggles darken it). It has its say before any renderer put in the game's place: one of those takes its own
 * copy of the fog as it is handed over, and draws the ground in whatever it was by then.
 */
@Mixin(value = FogRenderer.class, priority = 900)
public abstract class ShoreMistFogMixin {
	@Inject(method = "setupFog", at = @At("RETURN"))
	private void mistinn$shoreMist(final Camera camera, final int renderDistance, final DeltaTracker deltaTracker, final float darken,
		final ClientLevel level, final CallbackInfoReturnable<FogData> cir) {
		ShoreMistClient.apply(cir.getReturnValue(), camera);
		if (camera.getFluidInCamera() != net.minecraft.world.level.material.FogType.NONE) {
			// under water none of them has a say
			life.shizune.mistinn.client.gear.NightVisionClient.fog(cir.getReturnValue(), deltaTracker.getGameTimeDeltaPartialTick(false));
			return;
		}
		life.shizune.mistinn.client.naval.NavalClient.fog(cir.getReturnValue(), deltaTracker.getGameTimeDeltaPartialTick(false));
		life.shizune.mistinn.client.tide.TideClient.fog(cir.getReturnValue());
		life.shizune.mistinn.client.terra.SquallClient.fog(cir.getReturnValue());
		life.shizune.mistinn.client.wild.DustStormClient.fog(cir.getReturnValue());
		life.shizune.mistinn.client.wild.WispNightClient.fog(cir.getReturnValue());
		life.shizune.mistinn.client.wild.AftershockClient.fog(cir.getReturnValue());
		life.shizune.mistinn.client.dragon.DragonAir.fog(cir.getReturnValue(), deltaTracker.getGameTimeDeltaPartialTick(false));
		life.shizune.mistinn.client.gear.NightVisionClient.fog(cir.getReturnValue(), deltaTracker.getGameTimeDeltaPartialTick(false));
	}
}
