package life.shizune.mistinn.comrade;

import io.netty.buffer.ByteBuf;
import java.util.List;
import life.shizune.mistinn.Mistinn;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/** What the hunter hears of them: one line, or several that follow upon one another. It takes the place of whatever was being said; none at all is silence. */
public record ComradeSaid(List<Said> lines) implements CustomPacketPayload {
	public static final Type<ComradeSaid> TYPE = new Type<>(Mistinn.id("comrade_said"));
	public static final StreamCodec<ByteBuf, ComradeSaid> CODEC = Said.CODEC.apply(ByteBufCodecs.list(8)).map(ComradeSaid::new, ComradeSaid::lines);

	/** One line: by whom, what it is called in the language files, what of theirs is put into it, and for how many ticks it stands. */
	public record Said(int who, String key, List<String> with, int ticks) {
		static final StreamCodec<ByteBuf, Said> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, Said::who,
			ByteBufCodecs.STRING_UTF8, Said::key,
			ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list(4)), Said::with,
			ByteBufCodecs.VAR_INT, Said::ticks,
			Said::new);

		static Said of(final ComradeLines.Line line, final List<String> with) {
			return new Said(line.who().ordinal(), line.key(), with, line.ticks());
		}
	}

	@Override
	public Type<ComradeSaid> type() {
		return TYPE;
	}

	public static void init() {
		PayloadTypeRegistry.clientboundPlay().register(TYPE, CODEC);
	}

	/** Has the hunter hear this. */
	static void to(final ServerPlayer hunter, final List<Said> lines) {
		if (ServerPlayNetworking.canSend(hunter, TYPE)) {
			ServerPlayNetworking.send(hunter, new ComradeSaid(lines));
		}
	}

	/** Nobody says anything any more. */
	public static void hush(final ServerPlayer hunter) {
		to(hunter, List.of());
	}
}
