package life.shizune.mistinn.mixin;

import life.shizune.mistinn.trial.Bouts;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Anything eaten or drunk in the middle of a fight, however it came to the mouth, is remembered of that fight ({@link Bouts#mended}). */
@Mixin(Consumable.class)
public abstract class ConsumableTrialMixin {
	@Inject(method = "onConsume", at = @At("HEAD"))
	private void mistinn$ate(final Level level, final LivingEntity user, final ItemStack stack, final CallbackInfoReturnable<ItemStack> cir) {
		Bouts.mended(user);
	}
}
