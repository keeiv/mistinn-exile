package life.shizune.mistinn.client.mixin;

import life.shizune.mistinn.client.look.WindowLook;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The title bar names the mod and its edition, not the base game. */
@Mixin(Minecraft.class)
public abstract class WindowTitleMixin {
	@Inject(method = "createTitle", at = @At("HEAD"), cancellable = true)
	private void mistinn$ourName(final CallbackInfoReturnable<String> cir) {
		cir.setReturnValue(WindowLook.title());
	}
}
