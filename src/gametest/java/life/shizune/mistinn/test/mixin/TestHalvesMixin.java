package life.shizune.mistinn.test.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import java.util.List;
import life.shizune.mistinn.test.TestHalves;
import net.minecraft.gametest.framework.GameTestBatch;
import net.minecraft.gametest.framework.GameTestServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Has the test server run the half of its tests it was asked for ({@link TestHalves}). */
@Mixin(GameTestServer.class)
public abstract class TestHalvesMixin {
	@ModifyReturnValue(method = "evaluateTestsToRun", at = @At("RETURN"))
	private List<GameTestBatch> mistinn$half(final List<GameTestBatch> all) {
		return TestHalves.of(all);
	}
}
