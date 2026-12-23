package life.shizune.mistinn.client.mixin;

import life.shizune.mistinn.weapon.WeaponItem;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Another hunter who puts their shield down for a heavy blow does both within one tick, so only the hand in use changes for
 * those looking on, and the game would go on taking the shield for what is in it. It is let go of here, and the game picks
 * up the weapon in its place.
 */
@Mixin(LivingEntity.class)
public abstract class ShieldPutDownMixin {
	@Shadow
	protected ItemStack useItem;

	@Inject(method = "onSyncedDataUpdated(Lnet/minecraft/network/syncher/EntityDataAccessor;)V", at = @At("HEAD"))
	private void mistinn$letGoOfTheShield(final EntityDataAccessor<?> accessor, final CallbackInfo ci) {
		LivingEntity self = (LivingEntity) (Object) this;
		if (self.level().isClientSide() && this.useItem != null && this.useItem.has(DataComponents.BLOCKS_ATTACKS) && self.isUsingItem()
			&& self.getUsedItemHand() == InteractionHand.MAIN_HAND && self.getMainHandItem().getItem() instanceof WeaponItem) {
			this.useItem = ItemStack.EMPTY;
		}
	}
}
