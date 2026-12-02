package life.shizune.mistinn.net;

import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import life.shizune.mistinn.Mistinn;
import net.fabricmc.fabric.api.attachment.v1.AttachmentTarget;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityLevelChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.jspecify.annotations.Nullable;

/**
 * The mod's data carried by the protocol itself, to a hunter whose loader is not the server's ({@link Synced}). Every
 * few ticks, for each such hunter, what they should see is written out as the wire would carry it and compared with what
 * was sent last: their own data, the data everyone may see on the creatures their client is shown, and their world's;
 * what changed is sent, and what is gone is sent as gone. A hunter on the server's own loader is left to the loader, as
 * before.
 */
public final class Mirror {
	/** How often the data is looked over, in ticks. */
	private static final int EVERY = 4;
	/** How far round a hunter what others' data is kept on is looked for. */
	private static final double NEAR = 96.0;
	/** How much one message carries at most before the rest goes in the next. */
	private static final int MOST = 256 * 1024;
	/** What was last sent to each hunter, by what it was kept on and which data. */
	private static final Map<UUID, Map<Key, byte[]>> SENT = new ConcurrentHashMap<>();
	private static final boolean TRACE = Boolean.getBoolean("mistinn.mnp.trace");

	/** What data is kept on: a creature (by its number in the world) or the world itself. */
	record Key(boolean world, int entity, Identifier type) {
	}

	/** One piece of data come, changed or gone: its bytes as the wire carries them, or null when gone. */
	public record Change(boolean world, int entity, Identifier type, byte @Nullable [] value) {
	}

	/** The data that changed for one hunter. */
	public record Payload(List<Change> changes) implements CustomPacketPayload {
		public static final Type<Payload> TYPE = new Type<>(Mistinn.id("mnp_mirror"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Payload> CODEC = StreamCodec.of((buf, payload) -> {
			buf.writeVarInt(payload.changes().size());
			for (Change change : payload.changes()) {
				buf.writeBoolean(change.world());
				buf.writeVarInt(change.entity());
				buf.writeIdentifier(change.type());
				buf.writeBoolean(change.value() != null);
				if (change.value() != null) {
					buf.writeByteArray(change.value());
				}
			}
		}, buf -> {
			int count = buf.readVarInt();
			List<Change> changes = new ArrayList<>(Math.min(count, 4096));
			for (int i = 0; i < count; i++) {
				boolean world = buf.readBoolean();
				int entity = buf.readVarInt();
				Identifier type = buf.readIdentifier();
				byte[] value = buf.readBoolean() ? buf.readByteArray(MOST) : null;
				changes.add(new Change(world, entity, type, value));
			}
			return new Payload(changes);
		});

		@Override
		public Type<Payload> type() {
			return TYPE;
		}
	}

	private Mirror() {
	}

	public static void init() {
		PayloadTypeRegistry.clientboundPlay().register(Payload.TYPE, Payload.CODEC);
		ServerTickEvents.END_SERVER_TICK.register(Mirror::tick);
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> SENT.remove(handler.getPlayer().getUUID()));
		// a hunter who changes worlds or comes back from death is a new creature on their client, in a new world there:
		// everything is sent again
		ServerEntityLevelChangeEvents.AFTER_PLAYER_CHANGE_LEVEL.register((player, from, to) -> SENT.remove(player.getUUID()));
		ServerPlayerEvents.AFTER_RESPAWN.register((was, now, alive) -> SENT.remove(now.getUUID()));
	}

	/** Whether the protocol carries a hunter's data itself: they are on another loader than the server. */
	public static boolean carries(final ServerPlayer player) {
		Mnp.Peer peer = Mnp.peer(player);
		return peer != null && !peer.dialect().equals(Mnp.dialect());
	}

	private static void tick(final MinecraftServer server) {
		if (server.getTickCount() % EVERY != 0) {
			return;
		}
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (TRACE && server.getTickCount() % 100 == 0) {
				Mistinn.LOGGER.info("[mistinn mnp] mirror: {} peer {} carries {} can send {}", player.getGameProfile().name(), Mnp.peer(player), carries(player),
					ServerPlayNetworking.canSend(player, Payload.TYPE));
			}
			if (carries(player) && ServerPlayNetworking.canSend(player, Payload.TYPE)) {
				send(player, changes(player));
			}
		}
	}

	/** What a hunter should now see that differs from what was sent them last. */
	static List<Change> changes(final ServerPlayer player) {
		Map<Key, byte[]> sent = SENT.computeIfAbsent(player.getUUID(), id -> new HashMap<>());
		Map<Key, byte[]> now = new HashMap<>();
		ServerLevel level = player.level();
		for (Synced.Kind<?> kind : Synced.kinds()) {
			look(now, level, false, player.getId(), player, kind);
			if (kind.reach() == Synced.Reach.ALL) {
				look(now, level, true, 0, level, kind);
			}
		}
		// only what the hunter's client is shown: a creature it does not track is not told of
		for (Entity near : level.getEntities(player, player.getBoundingBox().inflate(NEAR), entity -> PlayerLookup.tracking(entity).contains(player))) {
			for (Synced.Kind<?> kind : Synced.kinds()) {
				if (kind.reach() == Synced.Reach.ALL) {
					look(now, level, false, near.getId(), near, kind);
				}
			}
		}
		List<Change> changes = new ArrayList<>();
		for (Map.Entry<Key, byte[]> entry : now.entrySet()) {
			byte[] was = sent.get(entry.getKey());
			if (was == null || !Arrays.equals(was, entry.getValue())) {
				Key key = entry.getKey();
				changes.add(new Change(key.world(), key.entity(), key.type(), entry.getValue()));
			}
		}
		Set<Key> gone = new HashSet<>(sent.keySet());
		gone.removeAll(now.keySet());
		for (Key key : gone) {
			changes.add(new Change(key.world(), key.entity(), key.type(), null));
		}
		sent.clear();
		sent.putAll(now);
		return changes;
	}

	private static <A> void look(final Map<Key, byte[]> now, final ServerLevel level, final boolean world, final int entity,
		final AttachmentTarget target, final Synced.Kind<A> kind) {
		A value = target.getAttached(kind.type());
		if (value == null) {
			return;
		}
		RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), level.registryAccess());
		try {
			kind.codec().encode(buf, value);
		} catch (RuntimeException broken) {
			Mistinn.LOGGER.warn("[mistinn mnp] could not write {} for the mirror", kind.type().identifier(), broken);
			return;
		}
		byte[] bytes = new byte[buf.readableBytes()];
		buf.readBytes(bytes);
		now.put(new Key(world, entity, kind.type().identifier()), bytes);
	}

	private static void send(final ServerPlayer player, final List<Change> changes) {
		List<Change> part = new ArrayList<>();
		int size = 0;
		for (Change change : changes) {
			int bytes = change.value() == null ? 0 : change.value().length;
			if (!part.isEmpty() && size + bytes > MOST) {
				ServerPlayNetworking.send(player, new Payload(part));
				part = new ArrayList<>();
				size = 0;
			}
			part.add(change);
			size += bytes + 64;
		}
		if (!part.isEmpty()) {
			ServerPlayNetworking.send(player, new Payload(part));
		}
	}
}
