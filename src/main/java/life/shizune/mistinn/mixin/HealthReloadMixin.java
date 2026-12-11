package life.shizune.mistinn.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import life.shizune.mistinn.fix.VanillaFixes;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Health saved above the bare maximum was cut to it on reading (MC-17876): the attributes read back hold only lasting
 * modifiers, and what worn and held items add comes back only at the first tick's equipment check, after the health
 * has been set. The saved health is kept aside here when the cut takes something, and put back, as far as the new
 * maximum allows, once that first check has run. A change of health in between, a blow or a heal, is left to stand.
 * Nothing new is saved. Switched by {@link VanillaFixes#HEALTH_RELOAD}.
 */
@Mixin(LivingEntity.class)
public abstract class HealthReloadMixin {
	/** The health as saved, while it waits for the equipment check; NaN when nothing waits. */
	@Unique
	private float mistinn$savedHealth = Float.NaN;

	/** The health the cut left, by which a change in between is told. */
	@Unique
	private float mistinn$cutHealth;

	@WrapOperation(method = "readAdditionalSaveData", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/entity/LivingEntity;setHealth(F)V"))
	private void mistinn$keepSavedHealth(final LivingEntity self, final float health, final Operation<Void> set) {
		set.call(self, health);
		this.mistinn$savedHealth = Float.NaN;
		if (health > self.getHealth() && VanillaFixes.on(VanillaFixes.HEALTH_RELOAD)) {
			this.mistinn$savedHealth = health;
			this.mistinn$cutHealth = self.getHealth();
		}
	}

	@Inject(method = "detectEquipmentUpdates", at = @At("TAIL"))
	private void mistinn$restoreSavedHealth(final CallbackInfo ci) {
		float saved = this.mistinn$savedHealth;
		if (Float.isNaN(saved)) {
			return;
		}
		this.mistinn$savedHealth = Float.NaN;
		LivingEntity self = (LivingEntity) (Object) this;
		if (self.isAlive() && self.getHealth() == this.mistinn$cutHealth) {
			self.setHealth(Math.min(saved, self.getMaxHealth()));
		}
	}
}
