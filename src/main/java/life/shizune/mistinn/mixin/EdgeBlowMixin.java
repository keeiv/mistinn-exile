package life.shizune.mistinn.mixin;

import life.shizune.mistinn.edge.Edge;
import life.shizune.mistinn.home.PracticePost;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A light hit that lands takes something off the weapon's edge ({@link Edge}). */
@Mixin(ItemStack.class)
public abstract class EdgeBlowMixin {
	/** Straw neither wears a weapon nor blunts it. */
	@Inject(method = "postHurtEnemy", at = @At("HEAD"), cancellable = true)
	private void mistinn$straw(final LivingEntity mob, final LivingEntity attacker, final CallbackInfo ci) {
		if (mob instanceof PracticePost) {
			ci.cancel();
		}
	}

	@Inject(method = "postHurtEnemy", at = @At("TAIL"))
	private void mistinn$dull(final LivingEntity mob, final LivingEntity attacker, final CallbackInfo ci) {
		if (attacker instanceof ServerPlayer hunter) {
			Edge.landed(hunter, (ItemStack) (Object) this, mob, Edge.LIGHT);
		}
	}
}
