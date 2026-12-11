package life.shizune.mistinn.mixin;

import life.shizune.mistinn.fix.HeldSwap;
import net.minecraft.network.protocol.game.ServerboundAttackPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Brings a player up to the item in the hand before an attack or a spear's thrust is handled (MC-28289); see
 * {@link HeldSwap}. Both hooks sit after the packet has been moved onto the server thread, where the tick's own
 * check would run.
 */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class AttributeSwapMixin {
	private static final String ON_SERVER_THREAD = "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread"
		+ "(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/server/level/ServerLevel;)V";

	@Shadow
	public ServerPlayer player;

	@Inject(method = "handleAttack", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
		target = ON_SERVER_THREAD))
	private void mistinn$catchUpBeforeAttack(final ServerboundAttackPacket packet, final CallbackInfo ci) {
		HeldSwap.catchUp(this.player);
	}

	@Inject(method = "handlePlayerAction", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
		target = ON_SERVER_THREAD))
	private void mistinn$catchUpBeforeThrust(final ServerboundPlayerActionPacket packet, final CallbackInfo ci) {
		if (packet.getAction() == ServerboundPlayerActionPacket.Action.STAB) {
			HeldSwap.catchUp(this.player);
		}
	}
}
