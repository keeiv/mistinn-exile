package life.shizune.mistinn.client.mixin;

import life.shizune.mistinn.client.wild.Dozing;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.animal.chicken.AdultChickenModel;
import net.minecraft.client.renderer.entity.state.ChickenRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Sits a hen down at night, once her head has been turned. */
@Mixin(AdultChickenModel.class)
public abstract class HenDozeMixin {
	@Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/ChickenRenderState;)V", at = @At("TAIL"))
	private void mistinn$roost(final ChickenRenderState state, final CallbackInfo ci) {
		Dozing.roost(((EntityModel<?>) (Object) this).root(), state);
	}
}
