package life.shizune.mistinn.mixin;

import life.shizune.mistinn.skill.StrengthPerks;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** A hunter's blow goes in deeper on a staggered foe, and light hits in a row deeper still ({@link StrengthPerks#blow}). */
@Mixin(LivingEntity.class)
public abstract class StrengthBlowMixin {
	@ModifyVariable(method = "hurtServer", at = @At("HEAD"), argsOnly = true)
	private float mistinn$strengthBlow(final float amount, final ServerLevel level, final DamageSource source, final float original) {
		return StrengthPerks.blow((LivingEntity) (Object) this, source, life.shizune.mistinn.hardship.RustAnchorWeapons.loosed(source, amount));
	}
}
