package life.shizune.mistinn.skin;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import life.shizune.mistinn.Mistinn;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * Passes each player's own skin, and cape, to everyone else in the world. A room asks nobody for an account, so
 * nobody in it has a skin server to be looked up on: the launcher hands the skin (an offline account's own, or
 * the one a signed-in account wears) to the game and the game sends it here; the server checks it is a 64×64 PNG
 * (a cape: 64×32), keeps it while the player is online and sends it to every player, including newcomers.
 */
public final class SkinSync {
	/** The largest skin file accepted. */
	public static final int MAX_BYTES = 24 * 1024;
	/** The largest cape file accepted. */
	public static final int MAX_CAPE_BYTES = 16 * 1024;
	private static final long MIN_GAP_MS = 2000;
	private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'};
	private static final Map<UUID, Skin> SKINS = new ConcurrentHashMap<>();
	private static final Map<UUID, Long> LAST = new ConcurrentHashMap<>();
	private static final Map<UUID, Cape> CAPES = new ConcurrentHashMap<>();
	private static final Map<UUID, Long> LAST_CAPE = new ConcurrentHashMap<>();

	private SkinSync() {
	}

	/** A player's own skin, sent to the server. */
	public record Upload(boolean slim, byte[] png) implements CustomPacketPayload {
		public static final Type<Upload> TYPE = new Type<>(Mistinn.id("skin_upload"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Upload> CODEC = StreamCodec.composite(
			ByteBufCodecs.BOOL, Upload::slim,
			ByteBufCodecs.byteArray(MAX_BYTES), Upload::png,
			Upload::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** A player's skin, sent to everyone. */
	public record Skin(UUID player, boolean slim, byte[] png) implements CustomPacketPayload {
		public static final Type<Skin> TYPE = new Type<>(Mistinn.id("skin"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Skin> CODEC = StreamCodec.composite(
			UUIDUtil.STREAM_CODEC, Skin::player,
			ByteBufCodecs.BOOL, Skin::slim,
			ByteBufCodecs.byteArray(MAX_BYTES), Skin::png,
			Skin::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** A player's own cape, sent to the server. Its own message, so a world on an older version still reads the skin. */
	public record CapeUpload(byte[] png) implements CustomPacketPayload {
		public static final Type<CapeUpload> TYPE = new Type<>(Mistinn.id("cape_upload"));
		public static final StreamCodec<RegistryFriendlyByteBuf, CapeUpload> CODEC = StreamCodec.composite(
			ByteBufCodecs.byteArray(MAX_CAPE_BYTES), CapeUpload::png,
			CapeUpload::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** A player's cape, sent to everyone. */
	public record Cape(UUID player, byte[] png) implements CustomPacketPayload {
		public static final Type<Cape> TYPE = new Type<>(Mistinn.id("cape"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Cape> CODEC = StreamCodec.composite(
			UUIDUtil.STREAM_CODEC, Cape::player,
			ByteBufCodecs.byteArray(MAX_CAPE_BYTES), Cape::png,
			Cape::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** Registers the packets and the server's side. */
	public static void register() {
		PayloadTypeRegistry.serverboundPlay().register(Upload.TYPE, Upload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Skin.TYPE, Skin.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(CapeUpload.TYPE, CapeUpload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Cape.TYPE, Cape.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Upload.TYPE, (payload, context) -> receive(context.server(), context.player(), payload));
		ServerPlayNetworking.registerGlobalReceiver(CapeUpload.TYPE, (payload, context) -> receive(context.server(), context.player(), payload));
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			for (Skin skin : SKINS.values()) {
				if (ServerPlayNetworking.canSend(handler.getPlayer(), Skin.TYPE)) {
					ServerPlayNetworking.send(handler.getPlayer(), skin);
				}
			}
			for (Cape cape : CAPES.values()) {
				if (ServerPlayNetworking.canSend(handler.getPlayer(), Cape.TYPE)) {
					ServerPlayNetworking.send(handler.getPlayer(), cape);
				}
			}
		});
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
			SKINS.remove(handler.getPlayer().getUUID());
			LAST.remove(handler.getPlayer().getUUID());
			CAPES.remove(handler.getPlayer().getUUID());
			LAST_CAPE.remove(handler.getPlayer().getUUID());
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			SKINS.clear();
			LAST.clear();
			CAPES.clear();
			LAST_CAPE.clear();
		});
	}

	private static void receive(final MinecraftServer server, final ServerPlayer player, final Upload upload) {
		if (!valid(upload.png())) {
			return;
		}
		long now = System.currentTimeMillis();
		Long last = LAST.get(player.getUUID());
		if (last != null && now - last < MIN_GAP_MS) {
			return;
		}
		LAST.put(player.getUUID(), now);
		Skin skin = new Skin(player.getUUID(), upload.slim(), upload.png());
		SKINS.put(player.getUUID(), skin);
		for (ServerPlayer other : server.getPlayerList().getPlayers()) {
			if (ServerPlayNetworking.canSend(other, Skin.TYPE)) {
				ServerPlayNetworking.send(other, skin);
			}
		}
	}

	private static void receive(final MinecraftServer server, final ServerPlayer player, final CapeUpload upload) {
		if (!validCape(upload.png())) {
			return;
		}
		long now = System.currentTimeMillis();
		Long last = LAST_CAPE.get(player.getUUID());
		if (last != null && now - last < MIN_GAP_MS) {
			return;
		}
		LAST_CAPE.put(player.getUUID(), now);
		Cape cape = new Cape(player.getUUID(), upload.png());
		CAPES.put(player.getUUID(), cape);
		for (ServerPlayer other : server.getPlayerList().getPlayers()) {
			if (ServerPlayNetworking.canSend(other, Cape.TYPE)) {
				ServerPlayNetworking.send(other, cape);
			}
		}
	}

	/** Whether {@code png} is a small PNG of 64×64 pixels, read from its header without decoding it. */
	public static boolean valid(final byte[] png) {
		return sized(png, MAX_BYTES, 64, 64);
	}

	/** Whether {@code png} is a small PNG of 64×32 pixels, a cape's sheet. */
	public static boolean validCape(final byte[] png) {
		return sized(png, MAX_CAPE_BYTES, 64, 32);
	}

	private static boolean sized(final byte[] png, final int most, final int width, final int height) {
		if (png.length < 33 || png.length > most) {
			return false;
		}
		for (int i = 0; i < PNG.length; i++) {
			if (png[i] != PNG[i]) {
				return false;
			}
		}
		boolean header = png[12] == 'I' && png[13] == 'H' && png[14] == 'D' && png[15] == 'R';
		return header && readInt(png, 16) == width && readInt(png, 20) == height;
	}

	private static int readInt(final byte[] data, final int at) {
		return (data[at] & 0xFF) << 24 | (data[at + 1] & 0xFF) << 16 | (data[at + 2] & 0xFF) << 8 | data[at + 3] & 0xFF;
	}
}
