package life.shizune.mistinn.mixin;

import life.shizune.mistinn.grid.Carried;
import life.shizune.mistinn.grid.GridRules;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Picking the block looked at brings it out of the packs, when there is none on the hotbar. */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class PickFromPacksMixin {
	@Shadow
	public ServerPlayer player;

	@Inject(method = "tryPickItem", at = @At("HEAD"))
	private void mistinn$bringOut(final ItemStack wanted, final CallbackInfo ci) {
		if (GridRules.usesGrid(this.player) && this.player.getInventory().findSlotMatchingItem(wanted) == -1) {
			Carried.bringOut(this.player, wanted);
		}
	}
}
