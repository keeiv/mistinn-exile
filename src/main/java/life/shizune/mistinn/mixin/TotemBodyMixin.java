package life.shizune.mistinn.mixin;

import life.shizune.mistinn.body.TotemCatch;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** When a totem catches a hunter's killing blow, the hunter's body comes back with it at once ({@link TotemCatch}). */
@Mixin(LivingEntity.class)
public abstract class TotemBodyMixin {
	@Inject(method = "checkTotemDeathProtection", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;setHealth(F)V", shift = At.Shift.AFTER))
	private void mistinn$reviveTheBody(final DamageSource source, final CallbackInfoReturnable<Boolean> cir) {
		if ((Object) this instanceof ServerPlayer player) {
			TotemCatch.caught(player);
		}
	}
}
