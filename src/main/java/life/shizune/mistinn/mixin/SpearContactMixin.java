package life.shizune.mistinn.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import life.shizune.mistinn.fix.VanillaFixes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.component.KineticWeapon;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * A spear's charge remembered every target in reach as stabbed before asking whether the charge was fast enough to do
 * anything to it, so a charge begun standing still held a target off for the whole contact cooldown and the sprint
 * that followed struck nothing (MC-310858). The target is now remembered only when the charge reaches it, the moment
 * vanilla hands it to the stab; a charge that is too slow leaves it free. Switched by {@link VanillaFixes#SPEAR_CONTACT}.
 */
@Mixin(KineticWeapon.class)
public abstract class SpearContactMixin {
	@WrapWithCondition(method = "damageEntities", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/entity/LivingEntity;rememberStabbedEntity(Lnet/minecraft/world/entity/Entity;)V"))
	private boolean mistinn$notYet(final LivingEntity attacker, final Entity target) {
		return !VanillaFixes.on(VanillaFixes.SPEAR_CONTACT);
	}

	@WrapOperation(method = "damageEntities", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/entity/LivingEntity;stabAttack(Lnet/minecraft/world/entity/EquipmentSlot;Lnet/minecraft/world/entity/Entity;FZZZ)Z"))
	private boolean mistinn$rememberWhenReached(final LivingEntity attacker, final EquipmentSlot slot, final Entity target, final float damage,
		final boolean hurts, final boolean knocks, final boolean dismounts, final Operation<Boolean> stab) {
		if (VanillaFixes.on(VanillaFixes.SPEAR_CONTACT)) {
			attacker.rememberStabbedEntity(target);
		}
		return stab.call(attacker, slot, target, damage, hurts, knocks, dismounts);
	}
}
