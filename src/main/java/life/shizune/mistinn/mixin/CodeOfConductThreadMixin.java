package life.shizune.mistinn.mixin;

import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketUtils;
import net.minecraft.network.protocol.configuration.ServerboundAcceptCodeOfConductPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerCommonPacketListenerImpl;
import net.minecraft.server.network.ServerConfigurationPacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Accepting a server's code of conduct finished the joining task on the network thread, which then raced the server
 * thread over chunk loading and the spawn search and now and then crashed the server (MC-312695). The accept now hops
 * onto the server thread first, the way every other configuration packet already does: off it, the call throws the
 * usual marker and runs again on the right thread.
 */
@Mixin(ServerConfigurationPacketListenerImpl.class)
public abstract class CodeOfConductThreadMixin extends ServerCommonPacketListenerImpl {
	// never called: a mixin only borrows the listener's own constructor
	private CodeOfConductThreadMixin(final MinecraftServer server, final Connection connection, final CommonListenerCookie cookie) {
		super(server, connection, cookie);
	}

	@Inject(method = "handleAcceptCodeOfConduct", at = @At("HEAD"))
	private void mistinn$onServerThread(final ServerboundAcceptCodeOfConductPacket packet, final CallbackInfo ci) {
		PacketUtils.ensureRunningOnSameThread(packet, (ServerConfigurationPacketListenerImpl) (Object) this, this.server.packetProcessor());
	}
}
