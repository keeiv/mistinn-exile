package life.shizune.mistinn.mixin;

import life.shizune.mistinn.team.Respite;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * No creature is set on a hunter who lies on the ground or was only just lifted, whoever sets it on them: its own goals
 * ask first, but a siege, a rift or a raid that sends its creatures at the nearest hunter does not.
 */
@Mixin(value = Mob.class, priority = 900)
public abstract class DownedNoPreyMixin {
	@Inject(method = "setTarget", at = @At("HEAD"), cancellable = true)
	private void mistinn$downed(final LivingEntity target, final CallbackInfo ci) {
		if (Respite.letBe(target)) {
			ci.cancel();
		}
	}
}
