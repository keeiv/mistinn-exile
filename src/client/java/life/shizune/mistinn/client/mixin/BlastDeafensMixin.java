package life.shizune.mistinn.client.mixin;

import life.shizune.mistinn.client.sound.Acoustics;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundExplodePacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A blast the server reports leaves the hunter's ears dull for a while, by how big it was, how near, and what stood
 * between. There is no event for a blast reaching the client; the packet's handling is where it arrives, once it has
 * been passed over to the game's own thread.
 */
@Mixin(ClientPacketListener.class)
public abstract class BlastDeafensMixin {
	@Inject(method = "handleExplosion", at = @At("TAIL"))
	private void mistinn$deafen(final ClientboundExplodePacket packet, final CallbackInfo ci) {
		Acoustics.blast(Minecraft.getInstance(), packet.center(), packet.radius());
	}
}
