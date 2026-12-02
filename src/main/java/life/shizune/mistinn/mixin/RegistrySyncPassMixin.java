package life.shizune.mistinn.mixin;

import life.shizune.mistinn.net.Mnp;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerConfigurationPacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Fabric's registry syncing turns away a client that cannot take its numbers. A client on another loader that the
 * Mistinn Network Protocol let in at login has already shown its numbers line up with the server's ({@link Mnp}), so
 * Fabric's check is left out for it; every other client meets it as before. Where Fabric is not there, this does nothing.
 */
@Pseudo
@Mixin(targets = "net.fabricmc.fabric.impl.registry.sync.RegistrySyncManager", remap = false)
public abstract class RegistrySyncPassMixin {
	@Inject(method = "configureClient", at = @At("HEAD"), cancellable = true, remap = false)
	private static void mistinn$pass(final ServerConfigurationPacketListenerImpl handler, final MinecraftServer server, final CallbackInfo ci) {
		if (Mnp.crossing(handler.getOwner().name())) {
			ci.cancel();
		}
	}
}
