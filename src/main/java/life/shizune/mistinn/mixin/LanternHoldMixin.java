package life.shizune.mistinn.mixin;

import life.shizune.mistinn.gear.LanternHold;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.UseOnContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A lantern carried in the off hand is not set down ({@link LanternHold}); passed over on both sides, so neither shows one the other takes back. */
@Mixin(BlockItem.class)
public abstract class LanternHoldMixin {
	@Inject(method = "useOn", at = @At("HEAD"), cancellable = true)
	private void mistinn$carried(final UseOnContext context, final CallbackInfoReturnable<InteractionResult> cir) {
		if (LanternHold.carried(context.getHand(), context.getItemInHand())) {
			cir.setReturnValue(InteractionResult.PASS);
		}
	}
}
