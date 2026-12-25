package life.shizune.mistinn.client.mixin;

import life.shizune.mistinn.client.still.StillActor;
import life.shizune.mistinn.client.still.StillClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Seen from outside, the hunter is played by another: their own body, waiting where the server has it, is not drawn; the one who plays them always is. */
@Mixin(EntityRenderDispatcher.class)
public abstract class StillUnseenMixin {
	@Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
	private <E extends Entity> void mistinn$leftOut(final E entity, final Frustum frustum, final double x, final double y, final double z, final float partial,
		final CallbackInfoReturnable<Boolean> cir) {
		if (entity == Minecraft.getInstance().player && StillClient.outside()) {
			cir.setReturnValue(false);
		} else if (StillActor.is(entity)) {
			// drawn where the clip has them, which at such a speed can be a long way from where the game would look for them
			cir.setReturnValue(true);
		}
	}
}
