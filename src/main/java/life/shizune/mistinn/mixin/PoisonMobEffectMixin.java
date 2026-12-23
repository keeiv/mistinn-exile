package life.shizune.mistinn.mixin;

import life.shizune.mistinn.body.Ailments;
import life.shizune.mistinn.body.BodyService;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.PoisonMobEffect;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Poison never kills: the game stops it at the last point of health. A hunter dies of the parts they have lost, with health
 * to spare, so for them it stops at the last part they can do without ({@link Ailments#bearsPoison}).
 */
@Mixin(PoisonMobEffect.class)
public abstract class PoisonMobEffectMixin {
	@Inject(method = "applyEffectTick", at = @At("HEAD"), cancellable = true)
	private void mistinn$stopsAtTheLast(final ServerLevel level, final LivingEntity mob, final int amplification, final CallbackInfoReturnable<Boolean> cir) {
		if (mob instanceof ServerPlayer hunter && BodyService.applies(hunter) && !Ailments.bearsPoison(hunter)) {
			cir.setReturnValue(true);
		}
	}
}
