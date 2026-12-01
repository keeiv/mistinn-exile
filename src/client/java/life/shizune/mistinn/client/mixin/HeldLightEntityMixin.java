package life.shizune.mistinn.client.mixin;

import life.shizune.mistinn.client.light.HeldLight;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A creature standing in carried light ({@link HeldLight}) is lit by it: a hunter's lantern shows what comes at them,
 * and their own hands and what they hold. Creatures read their light apart from the ground, here.
 */
@Mixin(EntityRenderer.class)
public abstract class HeldLightEntityMixin {
	@Inject(method = "getBlockLightLevel", at = @At("RETURN"), cancellable = true)
	private void mistinn$carried(final Entity entity, final BlockPos pos, final CallbackInfoReturnable<Integer> cir) {
		int carried = HeldLight.at(pos);
		if (carried > cir.getReturnValueI()) {
			cir.setReturnValue(carried);
		}
	}
}
