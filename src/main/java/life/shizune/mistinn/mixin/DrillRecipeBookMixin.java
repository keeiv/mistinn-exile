package life.shizune.mistinn.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import life.shizune.mistinn.story.WorldMode;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundRecipeBookAddPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.stats.ServerRecipeBook;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * In a world of practice only (the station's course, the head-on fights) the kit is handed over on the quay, and every piece
 * of it would unlock its recipes with a card calling them out over the pages being chosen from. The recipes are still learnt;
 * only the cards are left out.
 */
@Mixin(ServerRecipeBook.class)
public abstract class DrillRecipeBookMixin {
	@WrapOperation(method = "addRecipes", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;send(Lnet/minecraft/network/protocol/Packet;)V"))
	private void mistinn$quietInDrills(final ServerGamePacketListenerImpl connection, final Packet<?> packet, final Operation<Void> original,
		@Local(argsOnly = true) final ServerPlayer player) {
		if (packet instanceof ClientboundRecipeBookAddPacket add && WorldMode.of(player.level().getServer()).drill()) {
			original.call(connection, new ClientboundRecipeBookAddPacket(add.entries().stream()
				.map(entry -> new ClientboundRecipeBookAddPacket.Entry(entry.contents(), false, entry.highlight())).toList(), add.replace()));
			return;
		}
		original.call(connection, packet);
	}
}
