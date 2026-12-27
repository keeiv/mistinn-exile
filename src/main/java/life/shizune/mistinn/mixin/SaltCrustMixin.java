package life.shizune.mistinn.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import life.shizune.mistinn.elite.Gloomfed;
import life.shizune.mistinn.elite.SaltCrust;
import life.shizune.mistinn.elite.SharedFate;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** A blow on an elite tied to another goes mostly to that one, and on one grown over with salt loses most of its force, before armour and the rest are asked. */
@Mixin(LivingEntity.class)
public abstract class SaltCrustMixin {
	@ModifyVariable(method = "hurtServer", at = @At("HEAD"), argsOnly = true)
	private float mistinn$crust(final float amount, @Local(argsOnly = true) final DamageSource source) {
		LivingEntity struck = (LivingEntity) (Object) this;
		return SaltCrust.met(struck, source, SharedFate.met(struck, source, Gloomfed.met(struck, source, amount)));
	}
}
