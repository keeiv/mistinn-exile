package life.shizune.mistinn.client.mixin;

import life.shizune.mistinn.client.wild.Dozing;
import net.minecraft.client.model.QuadrupedModel;
import net.minecraft.client.model.animal.sheep.SheepFurModel;
import net.minecraft.client.model.animal.sheep.SheepModel;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Lays cattle and pigs down at night; a sheep's head is turned after this, so it is laid down by {@link SheepDozeMixin}. */
@Mixin(QuadrupedModel.class)
public abstract class QuadrupedDozeMixin {
	@Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;)V", at = @At("TAIL"))
	private void mistinn$lieDown(final LivingEntityRenderState state, final CallbackInfo ci) {
		QuadrupedModel<?> model = (QuadrupedModel<?>) (Object) this;
		if (!(model instanceof SheepModel) && !(model instanceof SheepFurModel)) {
			Dozing.fold(model.root(), state);
		}
	}
}
