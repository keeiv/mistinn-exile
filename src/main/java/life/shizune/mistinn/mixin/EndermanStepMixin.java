package life.shizune.mistinn.mixin;

import life.shizune.mistinn.enemy.Openings;
import life.shizune.mistinn.enemy.StaggerService;
import net.minecraft.world.entity.monster.Enderman;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** An enderman is off its balance where it has just stepped to ({@link Openings}), and a staggered one steps nowhere. */
@Mixin(Enderman.class)
public abstract class EndermanStepMixin {
	@Inject(method = "teleport(DDD)Z", at = @At("HEAD"), cancellable = true)
	private void mistinn$holds(final double x, final double y, final double z, final CallbackInfoReturnable<Boolean> cir) {
		if (StaggerService.staggered((Enderman) (Object) this)) {
			cir.setReturnValue(false);
		}
	}

	@Inject(method = "teleport(DDD)Z", at = @At("RETURN"))
	private void mistinn$arrives(final double x, final double y, final double z, final CallbackInfoReturnable<Boolean> cir) {
		if (cir.getReturnValueZ()) {
			Openings.arrived((Enderman) (Object) this);
		}
	}
}
