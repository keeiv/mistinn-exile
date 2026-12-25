package life.shizune.mistinn.client.mixin;

import life.shizune.mistinn.client.still.StillInput;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** While the scene has the keys, the game does not hear of them ({@link StillInput}). */
@Mixin(KeyboardHandler.class)
public abstract class StillKeyMixin {
	@Shadow
	@Final
	private Minecraft minecraft;

	@Inject(method = "keyPress", at = @At("HEAD"), cancellable = true)
	private void mistinn$pressed(final long handle, final int action, final KeyEvent event, final CallbackInfo ci) {
		if (handle == this.minecraft.getWindow().handle() && StillInput.key(action, event.key())) {
			ci.cancel();
		}
	}

	@Inject(method = "charTyped", at = @At("HEAD"), cancellable = true)
	private void mistinn$typed(final long handle, final CharacterEvent event, final CallbackInfo ci) {
		if (handle == this.minecraft.getWindow().handle() && StillInput.pressed()) {
			ci.cancel();
		}
	}
}
