package life.shizune.mistinn.mixin;

import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.enemy.WindupService;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Melee goals and brain behaviours both end in {@code doHurtTarget}, with no event before the blow;
 * holding it here gives every melee creature the same windup. Movement is pinned after the AI step.
 */
@Mixin(Mob.class)
public abstract class MobWindupMixin {
	@Inject(method = "doHurtTarget", at = @At("HEAD"), cancellable = true)
	private void mistinn$windup(final ServerLevel level, final Entity target, final CallbackInfoReturnable<Boolean> cir) {
		if (life.shizune.mistinn.enemy.StaggerService.staggered((Mob) (Object) this) && !WindupService.releasing()) {
			// rocked back on its heels: no blow, and none wound up either
			cir.setReturnValue(false);
			return;
		}
		Mob mob = (Mob) (Object) this;
		if (!WindupService.releasing()) {
			if (life.shizune.mistinn.cunning.Moves.holding(mob)) {
				// mid-roll, or just up from one: no blow yet
				cir.setReturnValue(false);
				return;
			}
			// a shield comes down before the blow is wound up
			life.shizune.mistinn.cunning.Guard.lower(mob, life.shizune.mistinn.cunning.Guard.REST);
		}
		if (WindupService.intercept(mob, level, target)) {
			cir.setReturnValue(false);
		}
	}

	@Shadow
	protected abstract void customServerAiStep(ServerLevel level);

	/** Rocked back, it neither looks for a quarry nor draws a bow nor walks: its goals and its brain wait. */
	@Inject(method = "serverAiStep", at = @At("HEAD"), cancellable = true)
	private void mistinn$rocked(final CallbackInfo ci) {
		Mob mob = (Mob) (Object) this;
		if (!life.shizune.mistinn.enemy.StaggerService.staggered(mob)) {
			return;
		}
		if (mob.level() instanceof ServerLevel level && EntityType.getKey(mob.getType()).getNamespace().equals(Mistinn.MOD_ID)) {
			// the mod's own creatures keep their state here, and see for themselves that they are rocked
			this.customServerAiStep(level);
		}
		life.shizune.mistinn.enemy.StaggerService.holdStance(mob);
		ci.cancel();
	}

	@Inject(method = "serverAiStep", at = @At("TAIL"))
	private void mistinn$holdStance(final CallbackInfo ci) {
		WindupService.holdStance((Mob) (Object) this);
		life.shizune.mistinn.cunning.Moves.holdStance((Mob) (Object) this);
		life.shizune.mistinn.cunning.Rod.holdStance((Mob) (Object) this);
	}
}
