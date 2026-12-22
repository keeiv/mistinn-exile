package life.shizune.mistinn.mixin;

import life.shizune.mistinn.gear.Battered;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The mod's own gear comes away worn through instead of being lost ({@link Battered}). */
@Mixin(ServerPlayer.class)
public abstract class GearBreakMixin {
	@Inject(method = "onEquippedItemBroken", at = @At("TAIL"))
	private void mistinn$comeAway(final ItemStack brokenItem, final EquipmentSlot inSlot, final CallbackInfo ci) {
		Battered.comeAway((ServerPlayer) (Object) this, brokenItem);
	}
}
