package life.shizune.mistinn.mixin;

import life.shizune.mistinn.enemy.GreatDeath;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The great creatures die at their own pace ({@link GreatDeath}). */
@Mixin(LivingEntity.class)
public abstract class GreatDeathMixin {
	@Inject(method = "tickDeath", at = @At("HEAD"), cancellable = true)
	private void mistinn$greatDeath(final CallbackInfo ci) {
		if (GreatDeath.tick((LivingEntity) (Object) this)) {
			ci.cancel();
		}
	}
}
