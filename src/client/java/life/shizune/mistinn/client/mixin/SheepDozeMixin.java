package life.shizune.mistinn.client.mixin;

import life.shizune.mistinn.client.wild.Dozing;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.animal.sheep.SheepFurModel;
import net.minecraft.client.model.animal.sheep.SheepModel;
import net.minecraft.client.renderer.entity.state.SheepRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Lays a sheep down at night, and its fleece with it. */
@Mixin({SheepModel.class, SheepFurModel.class})
public abstract class SheepDozeMixin {
	@Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/SheepRenderState;)V", at = @At("TAIL"))
	private void mistinn$lieDown(final SheepRenderState state, final CallbackInfo ci) {
		Dozing.fold(((EntityModel<?>) (Object) this).root(), state);
	}
}
