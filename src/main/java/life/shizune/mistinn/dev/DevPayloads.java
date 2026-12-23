package life.shizune.mistinn.dev;

import java.util.List;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.dev.DevCatalog.Tool;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/** What the developer world tells a client: the panel's lines, which switches are on, and what the inspector reads. */
public final class DevPayloads {
	/** Lines to a packet: a whole catalogue in one could grow past what a packet may hold. */
	private static final int BATCH = 200;

	private DevPayloads() {
	}

	/** Some of the panel's lines; {@code first} begins the list anew. */
	public record Rows(boolean first, List<DevRow> rows) implements CustomPacketPayload {
		public static final Type<Rows> TYPE = new Type<>(Mistinn.id("dev_rows"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Rows> CODEC = StreamCodec.composite(
			ByteBufCodecs.BOOL, Rows::first,
			DevRow.STREAM_CODEC.apply(ByteBufCodecs.list()), Rows::rows,
			Rows::new
		);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** The keys of the switches that are on. */
	public record State(List<String> on) implements CustomPacketPayload {
		public static final Type<State> TYPE = new Type<>(Mistinn.id("dev_state"));
		public static final StreamCodec<RegistryFriendlyByteBuf, State> CODEC = StreamCodec.composite(
			ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), State::on,
			State::new
		);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** What the inspector reads of whatever is looked at, line by line; none when there is nothing to say. */
	public record Reading(List<Component> lines) implements CustomPacketPayload {
		public static final Type<Reading> TYPE = new Type<>(Mistinn.id("dev_reading"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Reading> CODEC = StreamCodec.composite(
			ComponentSerialization.STREAM_CODEC.apply(ByteBufCodecs.list()), Reading::lines,
			Reading::new
		);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	static void register() {
		PayloadTypeRegistry.clientboundPlay().register(Rows.TYPE, Rows.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(State.TYPE, State.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Reading.TYPE, Reading.CODEC);
	}

	static void sendCatalog(final ServerPlayer player) {
		if (!ServerPlayNetworking.canSend(player, Rows.TYPE)) {
			return;
		}
		MinecraftServer server = player.level().getServer();
		List<String> fresh = server.overworld().getAttachedOrElse(DevWorld.MEMORY, DevWorld.Memory.NONE).fresh();
		List<DevRow> rows = DevCatalog.all(server).stream().map(Tool::row).map(row -> row.fresh(fresh.contains(row.key()))).toList();
		for (int from = 0; from < rows.size(); from += BATCH) {
			ServerPlayNetworking.send(player, new Rows(from == 0, rows.subList(from, Math.min(rows.size(), from + BATCH))));
		}
	}

	static void sendState(final ServerPlayer player) {
		if (ServerPlayNetworking.canSend(player, State.TYPE)) {
			ServerPlayNetworking.send(player, new State(DevCatalog.all(player.level().getServer()).stream()
				.filter(tool -> tool.on() != null && tool.on().test(player)).map(tool -> tool.row().key()).toList()));
		}
	}
}
