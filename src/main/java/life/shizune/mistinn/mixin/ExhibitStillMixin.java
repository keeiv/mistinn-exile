package life.shizune.mistinn.mixin;

import life.shizune.mistinn.dev.DevWorld;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** An exhibit is not ticked: even one without a mind of its own would otherwise go on with its moves, its hum and its music. */
@Mixin(ServerLevel.class)
public abstract class ExhibitStillMixin {
	@Inject(method = "tickNonPassenger", at = @At("HEAD"), cancellable = true)
	private void mistinn$still(final Entity entity, final CallbackInfo ci) {
		if (DevWorld.exhibit(entity)) {
			ci.cancel();
		}
	}
}
