package life.shizune.mistinn.client.mixin;

import life.shizune.mistinn.client.gear.NightVisionLens;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Through the goggles a creature is drawn as far off as the tube reaches (further at focus), not only as far as the game
 * would draw a thing its size: the tube is what shows it.
 */
@Mixin(Entity.class)
public abstract class NightVisionReachMixin {
	@Inject(method = "shouldRender(DDD)Z", at = @At("HEAD"), cancellable = true)
	private void mistinn$reach(final double camX, final double camY, final double camZ, final CallbackInfoReturnable<Boolean> cir) {
		Entity self = (Entity) (Object) this;
		if (self.level().isClientSide() && NightVisionLens.reaches(self)) {
			cir.setReturnValue(true);
		}
	}
}
