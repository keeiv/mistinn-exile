package life.shizune.mistinn.mixin;

import life.shizune.mistinn.fix.DeathSnapshot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.PlayerDataStorage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Vanilla writing a player's file makes any copy taken after a death before it too old to write (MC-63). */
@Mixin(PlayerDataStorage.class)
public abstract class PlayerFileSavedMixin {
	@Inject(method = "save", at = @At("HEAD"))
	private void mistinn$noteSave(final Player player, final CallbackInfo ci) {
		DeathSnapshot.vanillaSaved(player.getUUID());
	}
}
