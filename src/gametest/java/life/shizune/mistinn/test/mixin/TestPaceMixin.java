package life.shizune.mistinn.test.mixin;

import life.shizune.mistinn.test.TestPace;
import net.minecraft.gametest.framework.GameTestServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The test server goes from one tick to the next at once, but for the land that is still being made ({@link TestPace}). */
@Mixin(GameTestServer.class)
public abstract class TestPaceMixin {
	@Inject(method = "waitUntilNextTick", at = @At("TAIL"))
	private void mistinn$keepPace(final CallbackInfo ci) {
		TestPace.keep((GameTestServer) (Object) this);
	}
}
