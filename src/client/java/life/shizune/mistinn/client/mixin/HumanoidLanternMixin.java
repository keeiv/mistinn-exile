package life.shizune.mistinn.client.mixin;

import life.shizune.mistinn.client.gear.LanternArm;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A hunter's off arm holds its lantern out level ({@link LanternArm}). After the run's pumping arms, so a lantern is
 * still held up at a sprint, and before every pose that takes the whole body, which have the arm when they come.
 */
@Mixin(HumanoidModel.class)
public abstract class HumanoidLanternMixin {
	@Inject(method = "setupAnim", at = @At("TAIL"), order = 950)
	private void mistinn$lantern(final HumanoidRenderState state, final CallbackInfo ci) {
		LanternArm.pose((HumanoidModel<?>) (Object) this, state);
	}

	/** Last of all: the reach for their own eye, which only an arm nothing else has taken is given. */
	@Inject(method = "setupAnim", at = @At("TAIL"), order = 2000)
	private void mistinn$reach(final HumanoidRenderState state, final CallbackInfo ci) {
		LanternArm.reach((HumanoidModel<?>) (Object) this, state);
	}
}
