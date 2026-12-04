package life.shizune.mistinn.mixin;

import life.shizune.mistinn.gear.SmokeRing;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A ring of smoke stands between two who would otherwise see each other: they do not ({@link SmokeRing}). */
@Mixin(LivingEntity.class)
public abstract class SmokeSightMixin {
	@Inject(method = "hasLineOfSight(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/level/ClipContext$Block;"
		+ "Lnet/minecraft/world/level/ClipContext$Fluid;D)Z", at = @At("RETURN"), cancellable = true)
	private void mistinn$smoke(final Entity target, final ClipContext.Block block, final ClipContext.Fluid fluid, final double eyeHeight,
		final CallbackInfoReturnable<Boolean> cir) {
		LivingEntity self = (LivingEntity) (Object) this;
		if (cir.getReturnValueZ() && SmokeRing.hides(self.level(), self.getEyePosition(), new Vec3(target.getX(), eyeHeight, target.getZ()))) {
			cir.setReturnValue(false);
		}
	}
}
