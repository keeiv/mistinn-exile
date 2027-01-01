package life.shizune.mistinn.test.mixin;

import life.shizune.mistinn.test.Tidy;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInfo;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** What a test does on each tick is written down once, not once for every tick there may be ({@link Tidy}). */
@Mixin(GameTestHelper.class)
public abstract class EachTickMixin {
	@Shadow
	@Final
	private GameTestInfo testInfo;

	@Inject(method = "onEachTick", at = @At("HEAD"), cancellable = true)
	private void mistinn$once(final Runnable action, final CallbackInfo ci) {
		Tidy.onEachTick(this.testInfo, action);
		ci.cancel();
	}
}
