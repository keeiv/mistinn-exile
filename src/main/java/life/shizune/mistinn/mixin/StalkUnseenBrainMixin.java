package life.shizune.mistinn.mixin;

import life.shizune.mistinn.gear.NightVision;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The creatures that think with a brain (piglins, hoglins, the warden) pass a stalking hunter over as the others do ({@link StalkUnseenMixin}). */
@Mixin(LivingEntity.class)
public abstract class StalkUnseenBrainMixin {
	@Inject(method = "canAttack(Lnet/minecraft/world/entity/LivingEntity;)Z", at = @At("HEAD"), cancellable = true)
	private void mistinn$unseen(final LivingEntity target, final CallbackInfoReturnable<Boolean> cir) {
		if ((Object) this instanceof Mob mob && !NightVision.noticed(mob, target)) {
			cir.setReturnValue(false);
		}
	}
}
