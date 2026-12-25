package life.shizune.mistinn.gear;

import io.netty.buffer.ByteBuf;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.registry.MistinnAttachments;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/** Lets those around a hunter see what hangs on them ({@link Hung}), and tells them again only when it looks different. */
public final class HungService {
	/** The hunter begins to hang up what is in their hand, or thinks better of it. Only ever for others to see. */
	public record StowPayload(boolean on) implements CustomPacketPayload {
		public static final Type<StowPayload> TYPE = new Type<>(Mistinn.id("stow"));
		public static final StreamCodec<ByteBuf, StowPayload> CODEC = ByteBufCodecs.BOOL.map(StowPayload::new, StowPayload::on);

		@Override
		public Type<StowPayload> type() {
			return TYPE;
		}
	}

	private HungService() {
	}

	public static void register() {
		PayloadTypeRegistry.serverboundPlay().register(StowPayload.TYPE, StowPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(StowPayload.TYPE, (payload, context) -> stow(context.player(), payload.on()));
		ServerTickEvents.END_SERVER_TICK.register(server -> server.getPlayerList().getPlayers().forEach(HungService::show));
	}

	private static void stow(final ServerPlayer hunter, final boolean on) {
		if (on != hunter.getAttachedOrElse(MistinnAttachments.STOWING, false)) {
			if (on) {
				hunter.setAttached(MistinnAttachments.STOWING, true);
			} else {
				hunter.removeAttached(MistinnAttachments.STOWING);
			}
		}
	}

	private static void show(final ServerPlayer hunter) {
		Hung now = hunter.isSpectator() ? Hung.NONE : Hung.lay(hunter);
		if (!now.same(hunter.getAttachedOrElse(MistinnAttachments.HUNG, Hung.NONE))) {
			// what was being hung up hangs
			stow(hunter, false);
			hunter.setAttached(MistinnAttachments.HUNG, now);
		}
	}
}
