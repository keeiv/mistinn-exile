package life.shizune.mistinn.client.mixin;

import com.mojang.authlib.GameProfile;
import life.shizune.mistinn.client.skin.SyncedSkins;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.world.entity.player.PlayerSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A player who sent their own skin wears it, wherever the game asks the player list for skins;
 * on the path of longing, everyone wears a crystal tiller's clothes instead.
 */
@Mixin(PlayerInfo.class)
public abstract class PlayerInfoSkinMixin {
	@Shadow
	public abstract GameProfile getProfile();

	@Inject(method = "getSkin", at = @At("HEAD"), cancellable = true)
	private void mistinn$sentSkin(final CallbackInfoReturnable<PlayerSkin> cir) {
		PlayerSkin tiller = life.shizune.mistinn.client.path.PathSkins.skin(getProfile().id());
		if (tiller != null) {
			cir.setReturnValue(tiller);
			return;
		}
		PlayerSkin sent = SyncedSkins.get(getProfile().id());
		if (sent != null) {
			cir.setReturnValue(SyncedSkins.caped(getProfile().id(), sent));
		}
	}

	@Inject(method = "getSkin", at = @At("RETURN"), cancellable = true)
	private void mistinn$sentCape(final CallbackInfoReturnable<PlayerSkin> cir) {
		// a cape sent without a skin goes over whatever skin the player has
		if (SyncedSkins.cape(getProfile().id()) != null && SyncedSkins.get(getProfile().id()) == null
			&& life.shizune.mistinn.client.path.PathSkins.skin(getProfile().id()) == null) {
			cir.setReturnValue(SyncedSkins.caped(getProfile().id(), cir.getReturnValue()));
		}
	}
}
