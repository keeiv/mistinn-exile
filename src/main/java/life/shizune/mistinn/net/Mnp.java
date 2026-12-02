package life.shizune.mistinn.net;

import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.edition.Edition;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.fabric.api.networking.v1.ServerLoginConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerLoginNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerLoginPacketListenerImpl;
import org.jspecify.annotations.Nullable;

/**
 * The Mistinn Network Protocol: how two copies of the mod, on whatever loaders, agree they can play together. The
 * loader underneath only carries bytes; what the mod says, in what order, and who may stay, is decided here.
 *
 * <p>At login the server asks every client one question, before either loader's own checks run ({@link #HELLO}):
 * which version of the protocol it speaks, which version of the mod and which edition it is, what the mod's content
 * comes to ({@link Atlas#content}), what number order its registries hold ({@link Atlas#orders}), and which dialect its
 * loader speaks. A client that does not know the question has no mod, and the loaders deal with it as before. One that
 * does is let in only if the two can understand each other, and turned away with the exact reason otherwise:
 * <ul>
 * <li>another protocol version, or another version of the mod;</li>
 * <li>other content (one has blocks or items the other lacks);</li>
 * <li>on another loader dialect, registries whose numbers do not line up, which the loader's own syncing would put
 * right between two of the same dialect but cannot across them.</li>
 * </ul>
 * What the server learns of each hunter, their edition above all, is kept as their {@link Peer} while they play.
 */
public final class Mnp {
	/** The protocol's version: bumped whenever what is said, or how, changes. */
	public static final int VERSION = 1;
	/** The login question's channel. */
	public static final Identifier HELLO = Mistinn.id("mnp_hello");

	/** The dialect this build's loader speaks, declared by the loader's entry point; Fabric's unless told otherwise. */
	private static String dialect = "fabric";
	/** Each login's answer until the hunter is in the world; let go of when its connection closes first. */
	private static final Map<ServerLoginPacketListenerImpl, Waiting> LOGGING_IN = new LinkedHashMap<>();
	/** How long a name the other side may send, and how many registries it may list. */
	private static final int NAME = 64;
	private static final int MOST_REGISTRIES = 512;
	private static final Map<UUID, Peer> PEERS = new ConcurrentHashMap<>();

	/** What the server knows of a hunter's copy of the mod. */
	public record Peer(int protocol, String version, Edition edition, String dialect) {
	}

	/** A login's answer. */
	private record Waiting(Peer peer) {
	}

	private Mnp() {
	}

	/** Has the loader's entry point say which dialect its loader speaks (for the registry check), before the mod starts. */
	public static void declareDialect(final String name) {
		dialect = name.toLowerCase(Locale.ROOT);
	}

	/** The dialect this build's loader speaks. */
	public static String dialect() {
		return dialect;
	}

	/** This copy of the mod's version. */
	public static String modVersion() {
		return FabricLoader.getInstance().getModContainer(Mistinn.MOD_ID)
			.map(mod -> mod.getMetadata().getVersion().getFriendlyString()).orElse("?");
	}

	/** The server's side: the question at login, the answer weighed, and each hunter's peer kept while they play. */
	public static void init() {
		Edition.WORLD.identifier();
		Mirror.init();
		ServerLoginConnectionEvents.QUERY_START.register((handler, server, sender, synchronizer) -> {
			FriendlyByteBuf question = new FriendlyByteBuf(Unpooled.buffer());
			question.writeVarInt(VERSION);
			question.writeUtf(modVersion());
			question.writeUtf(Edition.of(server).key());
			question.writeUtf(dialect);
			sender.sendPacket(HELLO, question);
		});
		ServerLoginNetworking.registerGlobalReceiver(HELLO, (server, handler, understood, buf, synchronizer, responseSender) -> {
			if (!understood) {
				return;
			}
			String name = handler.getUserName();
			Answer answer;
			int size = buf.readableBytes();
			if (Boolean.getBoolean("mistinn.mnp.trace")) {
				Mistinn.LOGGER.info("[mistinn mnp] answer from {}: {}", handler.getUserName(),
					io.netty.buffer.ByteBufUtil.hexDump(buf, buf.readerIndex(), Math.min(240, size)));
			}
			try {
				answer = Answer.read(buf);
			} catch (RuntimeException broken) {
				Mistinn.LOGGER.warn("[mistinn mnp] could not read {}'s answer ({} bytes, {} left)", handler.getUserName(), size, buf.readableBytes(), broken);
				handler.disconnect(reason("garbled", Mistinn.MOD_ID));
				return;
			}
			Component refusal = weigh(answer);
			if (refusal != null) {
				Mistinn.LOGGER.info("[mistinn mnp] turned {} away: {}", name, refusal.getString());
				handler.disconnect(refusal);
				return;
			}
			Peer peer = new Peer(answer.protocol(), answer.version(), answer.edition(), answer.dialect());
			synchronized (LOGGING_IN) {
				LOGGING_IN.keySet().removeIf(login -> !login.isAcceptingMessages());
				LOGGING_IN.put(handler, new Waiting(peer));
			}
		});
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			ServerPlayer player = handler.getPlayer();
			Peer peer = joining(player.getGameProfile().name());
			if (peer != null) {
				PEERS.put(player.getUUID(), peer);
			}
		});
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> PEERS.remove(handler.getPlayer().getUUID()));
	}

	/** The answer given at the login of the hunter of that name, taken out of the logins waiting. */
	private static @Nullable Peer joining(final String name) {
		synchronized (LOGGING_IN) {
			for (Map.Entry<ServerLoginPacketListenerImpl, Waiting> entry : LOGGING_IN.entrySet()) {
				if (name.equalsIgnoreCase(nameOf(entry.getKey()))) {
					LOGGING_IN.remove(entry.getKey());
					return entry.getValue().peer();
				}
			}
		}
		return null;
	}

	/**
	 * Whether the hunter of that name, still logging in, was let in on another loader's dialect: their numbers were
	 * checked to line up with the server's, so the loader's own registry check need not turn them away.
	 */
	public static boolean crossing(final String name) {
		synchronized (LOGGING_IN) {
			for (Map.Entry<ServerLoginPacketListenerImpl, Waiting> entry : LOGGING_IN.entrySet()) {
				if (name.equalsIgnoreCase(nameOf(entry.getKey()))) {
					return !entry.getValue().peer().dialect().equals(dialect);
				}
			}
		}
		return false;
	}

	/** The name a hunter logs in with: the game tells it with their address after it, which names never hold a space for. */
	private static String nameOf(final ServerLoginPacketListenerImpl login) {
		String told = login.getUserName();
		int address = told.indexOf(' ');
		return address < 0 ? told : told.substring(0, address);
	}

	/** What the server knows of a hunter's copy of the mod, or null for one it never asked (a hunter in their own world). */
	public static @Nullable Peer peer(final ServerPlayer player) {
		return PEERS.get(player.getUUID());
	}

	/** The edition a hunter plays: their copy's, or for one never asked, this build's (they are on the same copy). */
	public static Edition edition(final ServerPlayer player) {
		Peer peer = peer(player);
		return peer == null ? Edition.build() : peer.edition();
	}

	/** Why a client's answer cannot be let in, or null when it can. */
	static @Nullable Component weigh(final Answer answer) {
		if (answer.protocol() != VERSION) {
			return reason("protocol", VERSION, answer.protocol());
		}
		if (!answer.version().equals(modVersion())) {
			return reason("version", modVersion(), answer.version());
		}
		if (answer.content() != Atlas.content()) {
			return reason("content", modVersion());
		}
		if (!answer.dialect().equals(dialect)) {
			List<Identifier> differing = Atlas.differing(answer.orders());
			if (!differing.isEmpty()) {
				return reason("order", list(differing));
			}
		}
		return null;
	}

	/** A client's answer to the login question. */
	record Answer(int protocol, String version, Edition edition, String dialect, long content, Map<Identifier, Long> orders) {
		static Answer read(final FriendlyByteBuf buf) {
			int protocol = buf.readVarInt();
			String version = buf.readUtf(NAME);
			Edition edition = Edition.byName(buf.readUtf(NAME));
			String dialect = buf.readUtf(NAME);
			long content = buf.readLong();
			int count = buf.readVarInt();
			if (count < 0 || count > MOST_REGISTRIES) {
				throw new IllegalArgumentException("too many registries: " + count);
			}
			Map<Identifier, Long> orders = new LinkedHashMap<>();
			for (int i = 0; i < count; i++) {
				orders.put(buf.readIdentifier(), buf.readLong());
			}
			return new Answer(protocol, version, edition, dialect, content, orders);
		}

		/** This build's answer. */
		static Answer ours() {
			return new Answer(VERSION, modVersion(), Edition.build(), Mnp.dialect(), Atlas.content(), Atlas.orders());
		}

		void write(final FriendlyByteBuf buf) {
			buf.writeVarInt(this.protocol);
			buf.writeUtf(this.version);
			buf.writeUtf(this.edition.key());
			buf.writeUtf(this.dialect);
			buf.writeLong(this.content);
			buf.writeVarInt(this.orders.size());
			for (Map.Entry<Identifier, Long> entry : this.orders.entrySet()) {
				buf.writeIdentifier(entry.getKey());
				buf.writeLong(entry.getValue());
			}
		}
	}

	/** This build's answer, written out (the client's side). */
	public static FriendlyByteBuf answer() {
		FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
		Answer.ours().write(buf);
		return buf;
	}

	/** The server's question as the client reads it: what the server is. */
	public record Hello(int protocol, String version, Edition edition, String dialect) {
		public static Hello read(final FriendlyByteBuf buf) {
			return new Hello(buf.readVarInt(), buf.readUtf(NAME), Edition.byName(buf.readUtf(NAME)), buf.readUtf(NAME));
		}
	}

	private static String list(final List<Identifier> ids) {
		List<String> shown = new ArrayList<>();
		for (Identifier id : ids.subList(0, Math.min(4, ids.size()))) {
			shown.add(id.getNamespace().equals("minecraft") ? id.getPath() : id.toString());
		}
		return String.join(", ", shown) + (ids.size() > 4 ? " (+" + (ids.size() - 4) + ")" : "");
	}

	/** A login refusal: a client with the mod reads it in its language, the exact cause and both sides' values in it. */
	public static Component reason(final String key, final Object... args) {
		String fallback = switch (key) {
			case "protocol" -> "霧宿網路協定不同：伺服器是第 %1$s 版，你的是第 %2$s 版。 / Mistinn Network Protocol mismatch: the server speaks version %1$s, you speak %2$s.";
			case "version" -> "霧宿版本不同：伺服器是 %1$s，你的是 %2$s。請裝同一版。 / Mistinn versions differ: the server runs %1$s, you run %2$s. Install the same one.";
			case "content" -> "霧宿的內容和伺服器的不一樣（伺服器是 %1$s），可能是改過的版本。 / Your Mistinn holds different content from the server's (%1$s); one of them has been altered.";
			case "order" -> "兩邊載入器給方塊、物品的編號對不上：%1$s。 / The two loaders number blocks and items differently: %1$s.";
			default -> "霧宿的連線握手讀不懂（%1$s）。 / The Mistinn handshake could not be read (%1$s).";
		};
		return Component.translatableWithFallback("mnp.mistinn.refused." + key, fallback, args);
	}
}
