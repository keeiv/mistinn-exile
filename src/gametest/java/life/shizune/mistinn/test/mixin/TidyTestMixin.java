package life.shizune.mistinn.test.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import life.shizune.mistinn.test.Tidy;
import net.minecraft.gametest.framework.GameTestException;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.gametest.framework.UnknownGameTestException;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Tells {@link Tidy} whose turn it is, has it do what the test does on each tick, and lets it clear up after one that is over. */
@Mixin(GameTestInfo.class)
public abstract class TidyTestMixin {
	@Shadow
	public abstract void fail(GameTestException error);

	/** Cleared up before anyone hears that the test is over: with the last one of a batch, the next batch is set out on the spot. */
	@WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/gametest/framework/GameTestInfo;tickInternal()V"))
	private void mistinn$turn(final GameTestInfo self, final Operation<Void> tick) {
		Tidy.begin(self);
		try {
			tick.call(self);
		} finally {
			Tidy.end(self);
		}
	}

	@Inject(method = "tickInternal", at = @At(value = "INVOKE", target = "Lit/unimi/dsi/fastutil/objects/Object2LongMap;object2LongEntrySet()Lit/unimi/dsi/fastutil/objects/ObjectSet;"))
	private void mistinn$eachTick(final CallbackInfo ci) {
		Exception wrong = Tidy.eachTick((GameTestInfo) (Object) this);
		if (wrong != null) {
			this.fail(wrong instanceof GameTestException failed ? failed : new UnknownGameTestException(wrong));
		}
	}
}
