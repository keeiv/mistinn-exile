package life.shizune.mistinn.mixin;

import life.shizune.mistinn.weapon.ParryService;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileDeflection;
import net.minecraft.world.entity.projectile.hurtingprojectile.windcharge.BreezeWindCharge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** What a breeze throws is turned by a guard timed to it, before it bursts ({@link ParryService#sendBack}). */
@Mixin(Entity.class)
public abstract class GuardSendsBackMixin {
	@Inject(method = "deflection", at = @At("HEAD"), cancellable = true)
	private void mistinn$sendBack(final Projectile projectile, final CallbackInfoReturnable<ProjectileDeflection> cir) {
		if (projectile instanceof BreezeWindCharge && (Object) this instanceof ServerPlayer hunter) {
			ProjectileDeflection back = ParryService.sendBack(hunter, projectile);
			if (back != null) {
				cir.setReturnValue(back);
			}
		}
	}
}
