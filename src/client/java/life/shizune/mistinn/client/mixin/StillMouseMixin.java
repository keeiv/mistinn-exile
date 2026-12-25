package life.shizune.mistinn.client.mixin;

import life.shizune.mistinn.client.still.StillInput;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonInfo;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** While the scene has the mouse, the game does not hear of it ({@link StillInput}). */
@Mixin(MouseHandler.class)
public abstract class StillMouseMixin {
	@Shadow
	@Final
	private Minecraft minecraft;

	@Inject(method = "onMove", at = @At("HEAD"), cancellable = true)
	private void mistinn$moved(final long handle, final double xpos, final double ypos, final double xrel, final double yrel, final CallbackInfo ci) {
		if (handle == this.minecraft.getWindow().handle() && StillInput.moved(xrel, yrel)) {
			ci.cancel();
		}
	}

	@Inject(method = "onButton", at = @At("HEAD"), cancellable = true)
	private void mistinn$pressed(final long handle, final MouseButtonInfo button, final int action, final CallbackInfo ci) {
		if (handle == this.minecraft.getWindow().handle() && StillInput.pressed()) {
			ci.cancel();
		}
	}

	@Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
	private void mistinn$scrolled(final long handle, final double x, final double y, final CallbackInfo ci) {
		if (handle == this.minecraft.getWindow().handle() && StillInput.pressed()) {
			ci.cancel();
		}
	}
}
