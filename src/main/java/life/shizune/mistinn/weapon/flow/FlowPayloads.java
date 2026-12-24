package life.shizune.mistinn.weapon.flow;

import io.netty.buffer.ByteBuf;
import life.shizune.mistinn.Mistinn;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** What the two sides tell each other of a long sword's moves. */
public final class FlowPayloads {
	/** What a {@link ShowPayload} tells: a move begun, one that struck someone, one a blow went past, one broken off. */
	public static final int BEGUN = 0;
	public static final int HIT = 1;
	public static final int MET = 2;
	public static final int ENDED = 3;

	private FlowPayloads() {
	}

	static void register() {
		PayloadTypeRegistry.serverboundPlay().register(AskPayload.TYPE, AskPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(ShowPayload.TYPE, ShowPayload.CODEC);
	}

	/** The hunter begins a move, going this way: neither a target nor a damage amount, which are the server's. */
	public record AskPayload(int move, int way) implements CustomPacketPayload {
		public static final Type<AskPayload> TYPE = new Type<>(Mistinn.id("flow"));
		public static final StreamCodec<ByteBuf, AskPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, AskPayload::move, ByteBufCodecs.VAR_INT, AskPayload::way, AskPayload::new);

		@Override
		public Type<AskPayload> type() {
			return TYPE;
		}
	}

	/** What became of a hunter's move, for them and for those watching. */
	public record ShowPayload(int hunter, int what, int move, int way, int level) implements CustomPacketPayload {
		public static final Type<ShowPayload> TYPE = new Type<>(Mistinn.id("flow_show"));
		public static final StreamCodec<ByteBuf, ShowPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, ShowPayload::hunter, ByteBufCodecs.VAR_INT, ShowPayload::what, ByteBufCodecs.VAR_INT, ShowPayload::move,
			ByteBufCodecs.VAR_INT, ShowPayload::way, ByteBufCodecs.VAR_INT, ShowPayload::level, ShowPayload::new);

		@Override
		public Type<ShowPayload> type() {
			return TYPE;
		}
	}
}
