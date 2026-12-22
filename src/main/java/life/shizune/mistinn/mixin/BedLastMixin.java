package life.shizune.mistinn.mixin;

import life.shizune.mistinn.bell.RestService;
import net.minecraft.server.level.ServerPlayer;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A bed or an anchor that takes a hunter in comes before their golden bell from then on; and an anchor spends no charge on a
 * hunter whom the bell brings back.
 */
@Mixin(ServerPlayer.class)
public abstract class BedLastMixin {
	/** The game announces the place only when a hunter chose it themselves, at a bed or an anchor. */
	@Inject(method = "setRespawnPosition", at = @At("TAIL"))
	private void mistinn$bedLast(final ServerPlayer.@Nullable RespawnConfig config, final boolean announced, final CallbackInfo ci) {
		if (announced && config != null && !config.forced()) {
			RestService.bed((ServerPlayer) (Object) this, config.respawnData().globalPos());
		}
	}

	@ModifyVariable(method = "findRespawnPositionAndUseSpawnBlock", at = @At("HEAD"), argsOnly = true)
	private boolean mistinn$sparesTheAnchor(final boolean consume) {
		return consume && !RestService.bellFirst((ServerPlayer) (Object) this);
	}
}
