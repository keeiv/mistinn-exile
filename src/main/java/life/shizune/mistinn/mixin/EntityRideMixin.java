package life.shizune.mistinn.mixin;

import life.shizune.mistinn.hunt.GreatBeast;
import life.shizune.mistinn.registry.MistinnEntities;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The great ones ride in no boat or cart and leave by no portal, as the wither does not: a hunter cannot row one out of its fight. */
@Mixin(Entity.class)
public abstract class EntityRideMixin {
	@Inject(method = {"canRide", "canUsePortal"}, at = @At("HEAD"), cancellable = true)
	private void mistinn$stays(final CallbackInfoReturnable<Boolean> cir) {
		Entity self = (Entity) (Object) this;
		if (self instanceof GreatBeast || self.is(MistinnEntities.RIDES_NOTHING)) {
			cir.setReturnValue(false);
		}
	}
}
