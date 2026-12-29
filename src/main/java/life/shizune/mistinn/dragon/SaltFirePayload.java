package life.shizune.mistinn.dragon;

import life.shizune.mistinn.Mistinn;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Salt that is going to burn, for whoever sees it; or that it will not after all, wherever it does not burn yet. */
public record SaltFirePayload(SaltFire fire, boolean quenched) implements CustomPacketPayload {
	public static final Type<SaltFirePayload> TYPE = new Type<>(Mistinn.id("salt_fire"));
	public static final StreamCodec<RegistryFriendlyByteBuf, SaltFirePayload> CODEC = StreamCodec.composite(SaltFire.CODEC, SaltFirePayload::fire, ByteBufCodecs.BOOL, SaltFirePayload::quenched,
		SaltFirePayload::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	public static void register() {
		PayloadTypeRegistry.clientboundPlay().register(TYPE, CODEC);
	}
}
