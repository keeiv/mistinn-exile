package life.shizune.mistinn.mixin;

import life.shizune.mistinn.gear.NightVision;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * A blow from a hunter in the night-vision goggles' stalking mode lands twice as hard on a creature, whatever dealt it
 * (a swing, a heavy blow, a shot, an arrow). The blows they take are doubled where the hunter's own damage is worked out.
 */
@Mixin(LivingEntity.class)
public abstract class StalkStrikeMixin {
	@ModifyVariable(method = "hurtServer", at = @At("HEAD"), argsOnly = true)
	private float mistinn$stalkerStrikes(final float amount, @com.llamalad7.mixinextras.sugar.Local(argsOnly = true) final DamageSource source) {
		if ((Object) this instanceof Enemy && source.getEntity() instanceof Player player && NightVision.stalking(player)) {
			return amount * NightVision.STALK_DAMAGE;
		}
		return amount;
	}
}
