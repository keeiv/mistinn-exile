package life.shizune.mistinn.mixin;

import life.shizune.mistinn.gear.WishRig;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Food and drink go down faster for a hunter whose rig hands them over, counted alike on both sides. */
@Mixin(LivingEntity.class)
public abstract class QuickMouthfulMixin {
	@Shadow
	protected int useItemRemaining;

	@Inject(method = "updateUsingItem", at = @At("HEAD"))
	private void mistinn$quicker(final ItemStack stack, final CallbackInfo callback) {
		this.useItemRemaining = WishRig.left((LivingEntity) (Object) this, stack, this.useItemRemaining);
	}
}
