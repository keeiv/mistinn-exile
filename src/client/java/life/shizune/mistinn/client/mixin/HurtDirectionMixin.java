package life.shizune.mistinn.client.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Tells the hunter's own game where a blow on them came from (the server sends the hurt with its source). */
@Mixin(LivingEntity.class)
public abstract class HurtDirectionMixin {
	@Inject(method = "handleDamageEvent", at = @At("TAIL"))
	private void mistinn$whence(final DamageSource source, final CallbackInfo ci) {
		if ((Object) this == Minecraft.getInstance().player) {
			life.shizune.mistinn.client.combat.HurtDirection.hurt(source);
		}
	}
}
