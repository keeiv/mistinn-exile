package life.shizune.mistinn.client.mixin;

import life.shizune.mistinn.client.sound.Acoustics;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Where the acoustics meet the sound engine: the filters and the ring are made each time the device opens and forgotten
 * as it closes, and a sound starting is heard through the walls from its very first moment. The engine queues a sound's
 * setting up, then its sound data and its start, on the sound thread in that order; the filters are queued between the
 * two, so not even the first instant of a shot behind a wall rings out clear.
 */
@Mixin(SoundEngine.class)
public abstract class AcousticsMixin {
	@Inject(method = "loadLibrary", at = @At("TAIL"))
	private void mistinn$open(final CallbackInfo ci) {
		Acoustics.opened();
	}

	@Inject(method = "destroy", at = @At("HEAD"))
	private void mistinn$close(final CallbackInfo ci) {
		Acoustics.closed();
	}

	@Inject(method = "play", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/sounds/ChannelAccess$ChannelHandle;execute(Ljava/util/function/Consumer;)V", ordinal = 0, shift = At.Shift.AFTER))
	private void mistinn$heard(final SoundInstance instance, final CallbackInfoReturnable<SoundEngine.PlayResult> cir) {
		Acoustics.started((SoundEngine) (Object) this, instance);
	}
}
