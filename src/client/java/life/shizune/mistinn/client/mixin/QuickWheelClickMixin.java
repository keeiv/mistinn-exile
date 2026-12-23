package life.shizune.mistinn.client.mixin;

import life.shizune.mistinn.client.grid.QuickWheel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** While the quick-use wheel is open the mouse keys are the wheel's: a click meant for it must not strike, dig or raise a shield. */
@Mixin(value = Minecraft.class, priority = 900)
public abstract class QuickWheelClickMixin {
	@Shadow
	@Final
	public Options options;

	/** The mouse keys belong to the wheel this tick. */
	@Unique
	private boolean mistinn$wheels;

	@Inject(method = "handleKeybinds", at = @At("HEAD"))
	private void mistinn$clicksOnTheWheel(final CallbackInfo ci) {
		this.mistinn$wheels = QuickWheel.clicks(this.options);
	}

	@ModifyVariable(method = "continueAttack", at = @At("HEAD"), argsOnly = true)
	private boolean mistinn$digNothing(final boolean down) {
		return down && !this.mistinn$wheels;
	}

	@Inject(method = "startUseItem", at = @At("HEAD"), cancellable = true)
	private void mistinn$useNothing(final CallbackInfo ci) {
		if (this.mistinn$wheels) {
			ci.cancel();
		}
	}
}
