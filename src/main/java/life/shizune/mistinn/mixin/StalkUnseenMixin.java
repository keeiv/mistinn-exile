package life.shizune.mistinn.mixin;

import life.shizune.mistinn.gear.NightVision;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A creature does not set its sights on a hunter in the night-vision goggles' stalking mode, however it came to look
 * their way (its own goals, a noise, a packmate's cry), unless the hunter has just struck it ({@link NightVision#noticed}).
 */
@Mixin(Mob.class)
public abstract class StalkUnseenMixin {
	@Inject(method = "setTarget", at = @At("HEAD"), cancellable = true)
	private void mistinn$unseen(final LivingEntity target, final CallbackInfo ci) {
		if (target != null && !NightVision.noticed((Mob) (Object) this, target)) {
			ci.cancel();
		}
	}
}
