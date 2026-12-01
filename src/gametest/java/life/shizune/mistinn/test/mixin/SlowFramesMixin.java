package life.shizune.mistinn.test.mixin;

import life.shizune.mistinn.test.SlowTicks;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Times each of the client's frames for {@link SlowTicks#FRAMES}, so a long one is written down with where it went. */
@Mixin(Minecraft.class)
public abstract class SlowFramesMixin {
	@Inject(method = "runTick", at = @At("HEAD"))
	private void mistinn$frameBegins(final boolean advanceGameTime, final CallbackInfo ci) {
		SlowTicks.FRAMES.begin();
	}

	@Inject(method = "runTick", at = @At("RETURN"))
	private void mistinn$frameEnds(final boolean advanceGameTime, final CallbackInfo ci) {
		SlowTicks.FRAMES.end();
	}
}
