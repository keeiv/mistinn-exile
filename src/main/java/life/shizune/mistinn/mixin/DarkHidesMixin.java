package life.shizune.mistinn.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import life.shizune.mistinn.enemy.NoiseService;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The dark hides a hunter who keeps low and carries no light: a creature looking for a mark sees them from a share of its
 * usual reach ({@link NoiseService#hidden}), on top of what crouching already hides in the game's own reckoning. Standing
 * up, or a light in hand, gives them away again. One of the mist (霧裡人) is seen from less far at any time.
 */
@Mixin(LivingEntity.class)
public abstract class DarkHidesMixin {
	@ModifyReturnValue(method = "getVisibilityPercent", at = @At("RETURN"))
	private double mistinn$dark(final double visible, final ServerLevel level, final Entity looker) {
		if (!((Object) this instanceof ServerPlayer hunter) || !(looker instanceof Mob)) {
			return visible;
		}
		// 霧裡人: one of the mist is seen from less far, dark or not
		double seen = visible * life.shizune.mistinn.skill.SpeedPerks.sight(hunter);
		// and at night, one who knows the fog from half as far
		seen *= life.shizune.mistinn.trial.BoonSteps.sight(hunter);
		return NoiseService.hidden(hunter) ? seen * NoiseService.IN_THE_DARK : seen;
	}
}
