package life.shizune.mistinn.test.mixin;

import io.netty.channel.ChannelFutureListener;
import life.shizune.mistinn.test.PacketCount;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Counts what the server sends its clients, by kind, while the load test is measuring ({@link PacketCount}). */
@Mixin(Connection.class)
public abstract class PacketCountMixin {
	@Inject(method = "send(Lnet/minecraft/network/protocol/Packet;Lio/netty/channel/ChannelFutureListener;Z)V", at = @At("HEAD"))
	private void mistinn$count(final Packet<?> packet, final ChannelFutureListener listener, final boolean flush, final CallbackInfo ci) {
		if (((Connection) (Object) this).getSending() == PacketFlow.CLIENTBOUND) {
			PacketCount.sent(packet);
		}
	}
}
