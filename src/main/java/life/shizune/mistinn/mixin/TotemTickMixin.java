package life.shizune.mistinn.mixin;

import life.shizune.mistinn.body.TotemCatch;
import life.shizune.mistinn.fix.VanillaFixes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * One totem a tick (MC-309606). Vanilla checked the hands afresh for every killing blow, so blows landing together
 * spent a totem from each hand in one tick. The tick a totem is used is now kept; a later killing blow in that same
 * tick leaves the holder on its last point of health and spends nothing, and the next tick is as vanilla's. Damage that
 * no totem stops (falling out of the world, /kill) is let through as before. Whatever catches a killing blow first in
 * the mod (a practice duel, 不屈, going down beside a teammate) still does so before any totem is looked at, and a
 * hunter's body comes back with the health here as it does when a totem is used ({@link TotemCatch}). Off unless
 * switched on by {@link VanillaFixes#TOTEM_TICK}, as it changes how fights end.
 */
@Mixin(LivingEntity.class)
public abstract class TotemTickMixin {
	/** The game tick this holder last used a totem in. */
	@Unique
	private long mistinn$totemTick = Long.MIN_VALUE;

	@Inject(method = "checkTotemDeathProtection", at = @At("HEAD"), cancellable = true)
	private void mistinn$onePerTick(final DamageSource source, final CallbackInfoReturnable<Boolean> cir) {
		LivingEntity self = (LivingEntity) (Object) this;
		if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || this.mistinn$totemTick != self.level().getGameTime()
			|| !VanillaFixes.on(VanillaFixes.TOTEM_TICK)) {
			return;
		}
		self.setHealth(1.0F);
		// the hunter's body is held with the health, as the totem that was used holds it (TotemBodyMixin)
		if (self instanceof ServerPlayer player) {
			TotemCatch.caught(player);
		}
		cir.setReturnValue(true);
	}

	@Inject(method = "checkTotemDeathProtection", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;setHealth(F)V"))
	private void mistinn$rememberTheTick(final DamageSource source, final CallbackInfoReturnable<Boolean> cir) {
		this.mistinn$totemTick = ((LivingEntity) (Object) this).level().getGameTime();
	}
}
