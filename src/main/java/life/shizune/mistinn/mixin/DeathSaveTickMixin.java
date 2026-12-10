package life.shizune.mistinn.mixin;

import java.util.function.BooleanSupplier;
import life.shizune.mistinn.fix.DeathSnapshot;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The end of each server tick takes the save a death asked for, once its spacing allows (MC-63). */
@Mixin(MinecraftServer.class)
public abstract class DeathSaveTickMixin {
	@Inject(method = "tickServer", at = @At("TAIL"))
	private void mistinn$takeDeathSave(final BooleanSupplier haveTime, final CallbackInfo ci) {
		DeathSnapshot.tick((MinecraftServer) (Object) this);
	}
}
