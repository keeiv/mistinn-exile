package life.shizune.mistinn.test;

import io.netty.buffer.Unpooled;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;
import net.fabricmc.fabric.impl.attachment.sync.clientbound.ClientboundAttachmentSyncPayload;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.BundlePacket;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import org.jspecify.annotations.Nullable;

/**
 * What the server has sent its clients since the count was started, by kind: the game's own packets by class, the
 * mod's and Fabric's by payload id, and what is synced by its own name; a bundle counts each packet in it. Counted
 * only while switched on.
 */
public final class PacketCount {
	private static final Map<String, Integer> SENT = new HashMap<>();
	/** The bytes of the mod's and Fabric's own packets, by the same kinds. */
	private static final Map<String, Long> BYTES = new HashMap<>();
	private static volatile boolean counting;
	/** What the packets are written out with, once asked to weigh them. */
	private static @Nullable RegistryAccess registries;

	private PacketCount() {
	}

	/** Weighs the mod's packets too, written out with these registries. */
	public static synchronized void weigh(final RegistryAccess with) {
		registries = with;
	}

	public static synchronized void start() {
		SENT.clear();
		BYTES.clear();
		counting = true;
	}

	/** Stops the count and gives the {@code top} kinds sent most, with how many of each per second over {@code seconds}. */
	public static synchronized String stop(final int top, final double seconds) {
		counting = false;
		int total = SENT.values().stream().mapToInt(Integer::intValue).sum();
		return String.format("%.0f packets/s; ", total / seconds) + SENT.entrySet().stream()
			.sorted(Map.Entry.<String, Integer>comparingByValue(Comparator.reverseOrder()))
			.limit(top)
			.map(e -> e.getKey() + " " + String.format("%.1f", e.getValue() / seconds))
			.collect(Collectors.joining(", "));
	}

	/** The {@code top} heaviest kinds of the mod's packets, in bytes per second. */
	public static synchronized String heaviest(final int top, final double seconds) {
		long total = BYTES.values().stream().mapToLong(Long::longValue).sum();
		return String.format("%.0f bytes/s; ", total / seconds) + BYTES.entrySet().stream()
			.sorted(Map.Entry.<String, Long>comparingByValue(Comparator.reverseOrder()))
			.limit(top)
			.map(e -> e.getKey() + " " + String.format("%.0f", e.getValue() / seconds) + " in " + String.format("%.1f", SENT.getOrDefault(e.getKey(), 0) / seconds))
			.collect(Collectors.joining(", "));
	}

	public static void sent(final Packet<?> packet) {
		if (!counting) {
			return;
		}
		if (packet instanceof BundlePacket<?> bundle) {
			for (Packet<?> inner : bundle.subPackets()) {
				sent(inner);
			}
			return;
		}
		String kind = packet instanceof ClientboundCustomPayloadPacket custom ? custom.payload().type().id().toString()
			: packet.getClass().getSimpleName();
		long bytes = 0;
		if (packet instanceof ClientboundCustomPayloadPacket custom) {
			if (custom.payload() instanceof ClientboundAttachmentSyncPayload sync) {
				kind = "synced " + sync.attachment().type().identifier();
			}
			RegistryAccess with = registries;
			if (with != null) {
				RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), with);
				ClientboundCustomPayloadPacket.GAMEPLAY_STREAM_CODEC.encode(buf, custom);
				bytes = buf.readableBytes();
				buf.release();
			}
		}
		synchronized (PacketCount.class) {
			SENT.merge(kind, 1, Integer::sum);
			if (bytes > 0) {
				BYTES.merge(kind, bytes, Long::sum);
			}
		}
	}
}
