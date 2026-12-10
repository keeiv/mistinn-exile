package life.shizune.mistinn.mixin;

import life.shizune.mistinn.fix.DeathSnapshot;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A player's death asks for the world and the players to be written down together (MC-63). */
@Mixin(ServerPlayer.class)
public abstract class DeathSaveMixin {
	@Inject(method = "die", at = @At("TAIL"))
	private void mistinn$saveAfterDeath(final DamageSource source, final CallbackInfo ci) {
		DeathSnapshot.request();
	}
}
